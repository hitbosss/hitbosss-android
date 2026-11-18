package com.hitbosss.presentation.feature.auth

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.R
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.TermsRepository
import com.hitbosss.domain.repository.UsernameRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Ficha de competición, paso del nombre (LOG-06.1–06.4) y términos en frío (LOG-07.3 sobre 06.2) con repositorios falsos:
 * la espera de 400 ms con el reloj virtual, la cancelación de la petición anterior, el formato D14, cada respuesta y
 * fallo del API, el paso a los pasos de la 3.x y la vuelta, y la hoja de términos cuando la cuenta no los aceptó en este
 * móvil (arranque en frío). Robolectric: los textos de error necesitan Android.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class ProfileSetupViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Como el repositorio real: `runCatching` también convierte la cancelación en un fallo. */
    private class FakeUsernames : UsernameRepository {
        val asked = mutableListOf<String>()
        var answer: (String) -> Result<Boolean> = { Result.success(true) }
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun isAvailable(username: String): Result<Boolean> = runCatching {
            asked += username
            gate?.await()
            answer(username).getOrThrow()
        }
    }

    private class FakeAuth(var user: AuthUser?) : AuthRepository {
        var signOuts = 0
        override fun currentUser(): AuthUser? = user
        override fun signOut() {
            signOuts++
            user = null
        }
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun sendPasswordReset(email: String) = error("no usado")
        override suspend fun verifyPasswordResetCode(code: String) = error("no usado")
        override suspend fun confirmPasswordReset(code: String, newPassword: String) = error("no usado")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no usado")
    }

    private class FakeTerms(vararg accepted: String) : TermsRepository {
        val accepted = accepted.toMutableSet()
        override fun isAccepted(uid: String) = uid in accepted
        override fun accept(uid: String) {
            accepted += uid
        }
    }

    private val usernames = FakeUsernames()
    private val auth = FakeAuth(AuthUser(uid = UID, email = null, displayName = null, photoUrl = null))
    private val terms = FakeTerms(UID)

    private fun viewModel(savedState: SavedStateHandle = SavedStateHandle()) =
        ProfileSetupViewModel(usernames, auth, terms, context, savedState)

    private fun ProfileSetupViewModel.type(value: String) = onAction(ProfileSetupAction.UsernameChanged(value))

    /** Escribe [name] y deja pasar la espera y la respuesta. */
    private fun TestScope.typeAndCheck(vm: ProfileSetupViewModel, name: String) {
        vm.type(name)
        advanceUntilIdle()
    }

    private fun httpError(code: Int, body: String) = HttpException(
        Response.error<Any>(code, body.toResponseBody("application/json".toMediaType())),
    )

    // Bienvenida y términos

    @Test
    fun `con los terminos aceptados sale la bienvenida y al cerrarla no vuelve aunque se recree`() {
        val saved = SavedStateHandle()
        val vm = viewModel(saved)
        assertTrue(vm.state.value.welcome)
        assertFalse(vm.state.value.termsSheet)

        vm.onAction(ProfileSetupAction.WelcomeContinue)

        assertFalse(vm.state.value.welcome)
        assertFalse(viewModel(saved).state.value.welcome)
    }

    /**
     * Arranque en frío sin haber aceptado (la app se cerró con la hoja de Google abierta, o la cuenta es de otro móvil): la
     * hoja LOG-07.3 sale sobre el nombre, sin la bienvenida (como el Figma).
     */
    @Test
    fun `arranque en frio sin los terminos aceptados por esta cuenta abre la hoja sin la bienvenida`() {
        terms.accepted.clear()
        terms.accept("otra-cuenta")

        val vm = viewModel()

        assertTrue(vm.state.value.termsSheet)
        assertFalse(vm.state.value.welcome)
    }

    @Test
    fun `continuar en la hoja solo con las dos casillas guarda la aceptacion de la cuenta y abre la bienvenida`() {
        terms.accepted.clear()
        val vm = viewModel()

        vm.onAction(ProfileSetupAction.PrivacyChanged(true))
        vm.onAction(ProfileSetupAction.TermsContinue)
        assertTrue(vm.state.value.termsSheet)
        assertFalse(terms.isAccepted(UID))

        vm.onAction(ProfileSetupAction.TermsChanged(true))
        vm.onAction(ProfileSetupAction.TermsContinue)

        assertTrue(terms.isAccepted(UID))
        assertFalse(vm.state.value.termsSheet)
        assertTrue(vm.state.value.welcome)
        // El siguiente arranque ya no la enseña.
        assertFalse(viewModel().state.value.termsSheet)
    }

    @Test
    fun `cerrar la hoja o atras con ella abierta cierra la sesion y sale a Acceso sin guardar nada`() = runTest {
        terms.accepted.clear()
        listOf(ProfileSetupAction.TermsClose, ProfileSetupAction.Back).forEach { action ->
            auth.user = AuthUser(uid = UID, email = null, displayName = null, photoUrl = null)
            val vm = viewModel()
            vm.events.test {
                vm.onAction(action)

                assertEquals(ProfileSetupEvent.Leave, awaitItem())
            }
            assertFalse(vm.state.value.termsSheet)
        }
        assertEquals(2, auth.signOuts)
        assertFalse(terms.isAccepted(UID))
    }

    @Test
    fun `atras en el nombre o en la bienvenida sale a Acceso sin cerrar la sesion, como la 3x`() = runTest {
        val vm = viewModel()

        vm.events.test {
            vm.onAction(ProfileSetupAction.Back)
            assertEquals(ProfileSetupEvent.Leave, awaitItem())

            vm.onAction(ProfileSetupAction.WelcomeContinue)
            vm.onAction(ProfileSetupAction.Back)
            assertEquals(ProfileSetupEvent.Leave, awaitItem())
        }
        assertEquals(0, auth.signOuts)
    }

    // Comprobación del nombre: espera y cancelación

    /** A21: 400 ms desde la última tecla; las teclas de antes no preguntan. */
    @Test
    fun `espera 400 ms desde la ultima tecla y solo pregunta por el nombre final`() = runTest {
        val vm = viewModel()

        vm.state.test {
            assertEquals(UsernameStatus.Editing, awaitItem().status)
            "marcos_82".indices.forEach { i ->
                vm.type("marcos_82".substring(0, i + 1))
                assertEquals("marcos_82".substring(0, i + 1), awaitItem().username)
                advanceTimeBy(ProfileSetupViewModel.DEBOUNCE_MILLIS - 1)
            }
            runCurrent()
            assertTrue(usernames.asked.isEmpty())

            advanceTimeBy(1)
            runCurrent()

            assertEquals(UsernameStatus.Checking, awaitItem().status)
            val available = awaitItem()
            assertEquals(UsernameStatus.Available, available.status)
            assertTrue(available.canContinue)
        }
        assertEquals(listOf("marcos_82"), usernames.asked)
    }

    @Test
    fun `escribir mientras se comprueba cancela la peticion y su respuesta no se pinta`() = runTest {
        usernames.gate = CompletableDeferred()
        usernames.answer = { name -> Result.success(name != "marcos_82") }
        val vm = viewModel()

        vm.type("marcos_82")
        advanceTimeBy(ProfileSetupViewModel.DEBOUNCE_MILLIS)
        runCurrent()
        assertEquals(UsernameStatus.Checking, vm.state.value.status)

        vm.type("marcos_83")
        runCurrent()
        assertEquals(UsernameStatus.Editing, vm.state.value.status)
        // La primera ya no está esperando: abrir la puerta no la resucita.
        usernames.gate!!.complete(Unit)
        runCurrent()
        assertEquals(UsernameStatus.Editing, vm.state.value.status)
        assertNull(vm.state.value.failureMessage)

        advanceUntilIdle()

        assertEquals(listOf("marcos_82", "marcos_83"), usernames.asked)
        assertEquals("marcos_83", vm.state.value.username)
        assertEquals(UsernameStatus.Available, vm.state.value.status)
    }

    @Test
    fun `un caracter que no vale no cambia el nombre ni reinicia la espera`() = runTest {
        val vm = viewModel()
        vm.type("marcos")
        advanceTimeBy(300)

        vm.type("marcos ")
        vm.type("marcosñ")
        advanceTimeBy(100)
        runCurrent()

        assertEquals("marcos", vm.state.value.username)
        assertEquals(listOf("marcos"), usernames.asked)
    }

    @Test
    fun `pegar recorta a 16 y quita lo que no vale sin tocar las mayusculas`() = runTest {
        val vm = viewModel()

        typeAndCheck(vm, "Marcos 82 del Gimnasio!")

        assertEquals("Marcos82delGimna", vm.state.value.username)
        assertEquals(listOf("Marcos82delGimna"), usernames.asked)
    }

    @Test
    fun `vaciar el campo no pregunta y vuelve a la ayuda`() = runTest {
        val vm = viewModel()
        typeAndCheck(vm, "marcos_82")

        typeAndCheck(vm, "")

        assertEquals(UsernameStatus.Editing, vm.state.value.status)
        assertFalse(vm.state.value.canContinue)
        assertEquals(listOf("marcos_82"), usernames.asked)
    }

    // Formato y respuestas

    @Test
    fun `formato D14 no valido no llama al API y tras la espera es error de formato`() = runTest {
        val vm = viewModel()
        listOf("ma", "_marcos", "mar__cos", "marcos.").forEach { name ->
            vm.type(name)
            runCurrent()
            assertEquals(UsernameStatus.Editing, vm.state.value.status)

            advanceUntilIdle()

            assertEquals(name, UsernameStatus.Invalid, vm.state.value.status)
            assertTrue(vm.state.value.nameError)
            assertFalse(vm.state.value.canContinue)
        }
        assertTrue(usernames.asked.isEmpty())
    }

    @Test
    fun `cogido es 06_3 y continuar no hace nada`() = runTest {
        usernames.answer = { Result.success(false) }
        val vm = viewModel()

        typeAndCheck(vm, "marcos_82")
        vm.onAction(ProfileSetupAction.Continue)

        assertEquals(UsernameStatus.Taken, vm.state.value.status)
        assertTrue(vm.state.value.nameError)
        assertEquals(ProfileSetupPhase.Username, vm.state.value.phase)
    }

    @Test
    fun `USERNAME_INVALID del API es error de formato`() = runTest {
        usernames.answer = {
            Result.failure(httpError(400, """{"error":"Invalid username format","code":7015,"errorCode":"USERNAME_INVALID"}"""))
        }
        val vm = viewModel()

        typeAndCheck(vm, "marcos_82")

        assertEquals(UsernameStatus.Invalid, vm.state.value.status)
    }

    /** Sin dibujo (propuesta de login.md): el mensaje en la línea de ayuda y reintento al volver a escribir. */
    @Test
    fun `sin conexion, demasiadas peticiones u otro fallo dejan su mensaje y se reintenta al escribir`() = runTest {
        val vm = viewModel()
        val cases = listOf(
            Result.failure<Boolean>(IOException("sin red")) to R.string.err_network,
            Result.failure<Boolean>(
                httpError(429, """{"error":"Too many requests","code":1005,"errorCode":"RATE_LIMITED"}"""),
            ) to R.string.err_too_many_requests,
            Result.failure<Boolean>(httpError(500, """{"error":"boom"}""")) to R.string.auth_profile_username_check_failed,
        )
        cases.forEachIndexed { i, (answer, message) ->
            usernames.answer = { answer }
            typeAndCheck(vm, "marcos_8$i")

            assertEquals(UsernameStatus.Failed, vm.state.value.status)
            assertEquals(context.getString(message), vm.state.value.failureMessage)
            assertFalse(vm.state.value.canContinue)
            assertFalse(vm.state.value.nameError)
        }

        usernames.answer = { Result.success(true) }
        typeAndCheck(vm, "marcos_8")

        assertEquals(UsernameStatus.Available, vm.state.value.status)
        assertNull(vm.state.value.failureMessage)
    }

    // Paso a la 3.x y vuelta

    @Test
    fun `continuar con el nombre libre pasa a los pasos de la 3x y atras alli vuelve con el nombre`() = runTest {
        val vm = viewModel()
        typeAndCheck(vm, "marcos_82")

        vm.onAction(ProfileSetupAction.Continue)
        assertEquals(ProfileSetupPhase.Legacy, vm.state.value.phase)

        vm.onAction(ProfileSetupAction.LegacyBack)
        assertEquals(ProfileSetupPhase.Username, vm.state.value.phase)
        assertEquals("marcos_82", vm.state.value.username)
        assertEquals(UsernameStatus.Available, vm.state.value.status)
    }

    @Test
    fun `USERNAME_TAKEN al guardar vuelve al nombre en el estado 06_3`() = runTest {
        val vm = viewModel()
        typeAndCheck(vm, "marcos_82")
        vm.onAction(ProfileSetupAction.Continue)

        vm.onAction(ProfileSetupAction.UsernameTakenOnSave)

        assertEquals(ProfileSetupPhase.Username, vm.state.value.phase)
        assertEquals(UsernameStatus.Taken, vm.state.value.status)
        assertFalse(vm.state.value.canContinue)
    }

    @Test
    fun `tras la muerte del proceso vuelve con el nombre y lo comprueba otra vez, o sigue en la 3x`() = runTest {
        val saved = SavedStateHandle()
        val first = viewModel(saved)
        first.onAction(ProfileSetupAction.WelcomeContinue)
        typeAndCheck(first, "marcos_82")

        val restored = viewModel(saved)
        assertEquals("marcos_82", restored.state.value.username)
        assertFalse(restored.state.value.welcome)
        advanceUntilIdle()
        assertEquals(UsernameStatus.Available, restored.state.value.status)
        assertEquals(listOf("marcos_82", "marcos_82"), usernames.asked)

        restored.onAction(ProfileSetupAction.Continue)
        val inLegacy = viewModel(saved)
        assertEquals(ProfileSetupPhase.Legacy, inLegacy.state.value.phase)
        assertEquals(UsernameStatus.Available, inLegacy.state.value.status)
    }

    private companion object {
        const val UID = "uid-ficha"
    }
}
