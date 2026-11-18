package com.hitbosss.presentation.feature.auth

import android.content.Context
import android.telephony.TelephonyManager
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.R
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.BodyWeight
import com.hitbosss.domain.model.CreateUserData
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Height
import com.hitbosss.domain.model.HeightUnit
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.ProfilePhotoRepository
import com.hitbosss.domain.repository.TermsRepository
import com.hitbosss.domain.repository.UserRepository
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import retrofit2.HttpException
import retrofit2.Response
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.Locale

/**
 * Ficha de competición con repositorios falsos. Nombre (LOG-06.1–06.4) y términos en frío (LOG-07.3 sobre 06.2): la
 * espera de 400 ms con el reloj virtual, la cancelación de la petición anterior, el formato D14, cada respuesta y fallo
 * del API y la hoja de términos cuando la cuenta no los aceptó en este móvil. Pasos LOG-06.5–06.12: foto (cámara,
 * galería, «Ahora no», fallo), país preseleccionado por la región y buscador, género que avanza solo, fecha, altura y
 * peso con sus unidades (B14), atrás paso a paso, guardado (valores enviados, `USERNAME_TAKEN`, ya existía, sin conexión)
 * y la muerte del proceso. Robolectric: los textos y la región del móvil necesitan Android.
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

    private class FakeUsers : UserRepository {
        val created = mutableListOf<Pair<String, CreateUserData>>()
        var answer: Result<Unit> = Result.success(Unit)
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun createUser(userId: String, data: CreateUserData): Result<Unit> {
            created += userId to data
            gate?.await()
            return answer
        }
        override suspend fun getUserProfile(userId: String) = error("no usado")
        override suspend fun getPersonalInfo(userId: String) = error("no usado")
        override suspend fun deleteAccount(userId: String) = error("no usado")
        override suspend fun reportUser(userId: String, comment: String?) = error("no usado")
        override suspend fun updateProfile(userId: String, fields: Map<String, String>, profilePic: File?, coverPic: File?) =
            error("no usado")
    }

    private class FakePhotos : ProfilePhotoRepository {
        val prepared = mutableListOf<String>()
        var answer: (String) -> Result<String> = { Result.success("/cache/profile_setup/photo-1.jpg") }

        override fun cameraTarget() = CAMERA_TARGET
        override suspend fun prepare(source: String): Result<String> {
            prepared += source
            return answer(source)
        }
    }

    private val usernames = FakeUsernames()
    private val auth = FakeAuth(AuthUser(uid = UID, email = null, displayName = null, photoUrl = null))
    private val terms = FakeTerms(UID)
    private val users = FakeUsers()
    private val photos = FakePhotos()

    @Before
    fun simRegion() {
        // Preselección del país: la SIM manda sobre la red y la configuración regional (es-ES).
        shadowOf(context.getSystemService(TelephonyManager::class.java)).setSimCountryIso("fr")
    }

    private fun viewModel(savedState: SavedStateHandle = SavedStateHandle()) =
        ProfileSetupViewModel(usernames, auth, terms, users, photos, context, savedState, dispatcher)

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
        assertEquals(ProfileSetupStep.Username, vm.state.value.step)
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

    // Del nombre a los pasos y vuelta

    @Test
    fun `continuar con el nombre libre pasa a la foto y atras vuelve al nombre libre`() = runTest {
        val vm = viewModel()
        typeAndCheck(vm, "marcos_82")

        vm.onAction(ProfileSetupAction.Continue)
        assertEquals(ProfileSetupStep.Photo, vm.state.value.step)

        vm.onAction(ProfileSetupAction.Back)
        assertEquals(ProfileSetupStep.Username, vm.state.value.step)
        assertEquals("marcos_82", vm.state.value.username)
        assertEquals(UsernameStatus.Available, vm.state.value.status)
    }

    // LOG-06.5 Foto

    @Test
    fun `la camara pide su destino, prepara la foto hecha y avanza al pais`() = runTest {
        val vm = atStep(ProfileSetupStep.Photo)
        vm.events.test {
            vm.onAction(ProfileSetupAction.TakePhoto)
            assertEquals(ProfileSetupEvent.OpenCamera(CAMERA_TARGET), awaitItem())
        }
        vm.onAction(ProfileSetupAction.CameraResult(saved = false))
        advanceUntilIdle()
        assertTrue(photos.prepared.isEmpty())
        assertEquals(ProfileSetupStep.Photo, vm.state.value.step)

        vm.onAction(ProfileSetupAction.CameraResult(saved = true))
        advanceUntilIdle()

        assertEquals(listOf(CAMERA_TARGET), photos.prepared)
        assertEquals("/cache/profile_setup/photo-1.jpg", vm.state.value.photo)
        assertEquals(ProfileSetupStep.Country, vm.state.value.step)
    }

    @Test
    fun `la galeria abre el selector y la foto elegida se prepara`() = runTest {
        val vm = atStep(ProfileSetupStep.Photo)
        vm.events.test {
            vm.onAction(ProfileSetupAction.ChoosePhoto)
            assertEquals(ProfileSetupEvent.OpenGallery, awaitItem())
        }

        vm.onAction(ProfileSetupAction.PhotoPicked("content://media/picker/1"))
        assertTrue(vm.state.value.preparingPhoto)
        assertFalse(vm.state.value.canContinue)
        advanceUntilIdle()

        assertEquals(listOf("content://media/picker/1"), photos.prepared)
        assertFalse(vm.state.value.preparingPhoto)
        assertEquals(ProfileSetupStep.Country, vm.state.value.step)
        // Al volver a la foto, con la foto ya puesta, «Continuar» se puede pulsar.
        vm.onAction(ProfileSetupAction.Back)
        assertTrue(vm.state.value.canContinue)
    }

    @Test
    fun `ahora no sigue sin foto`() = runTest {
        val vm = atStep(ProfileSetupStep.Photo)

        vm.onAction(ProfileSetupAction.SkipPhoto)

        assertEquals(ProfileSetupStep.Country, vm.state.value.step)
        assertNull(vm.state.value.photo)
    }

    @Test
    fun `una foto que no se puede leer o la camara sin permiso dejan un Toast y se queda en la foto`() = runTest {
        photos.answer = { Result.failure(IOException("no es una imagen")) }
        val vm = atStep(ProfileSetupStep.Photo)
        vm.events.test {
            vm.onAction(ProfileSetupAction.PhotoPicked("content://media/picker/2"))
            advanceUntilIdle()
            val failed = awaitItem() as ProfileSetupEvent.ShowError
            assertEquals(context.getString(R.string.auth_profile_photo_failed), failed.error.message)
            assertFalse(failed.retry)

            vm.onAction(ProfileSetupAction.CameraDenied)
            val denied = awaitItem() as ProfileSetupEvent.ShowError
            assertEquals(context.getString(R.string.auth_profile_photo_camera_denied), denied.error.message)
        }
        assertEquals(ProfileSetupStep.Photo, vm.state.value.step)
        assertNull(vm.state.value.photo)
        assertFalse(vm.state.value.preparingPhoto)
    }

    @Test
    fun `sin app de camara o de galeria en el movil deja un Toast y se queda en la foto`() = runTest {
        val vm = atStep(ProfileSetupStep.Photo)
        vm.events.test {
            vm.onAction(ProfileSetupAction.PhotoAppMissing(camera = true))
            assertEquals(
                context.getString(R.string.auth_profile_photo_no_camera),
                (awaitItem() as ProfileSetupEvent.ShowError).error.message,
            )
            vm.onAction(ProfileSetupAction.PhotoAppMissing(camera = false))
            assertEquals(
                context.getString(R.string.auth_profile_photo_no_gallery),
                (awaitItem() as ProfileSetupEvent.ShowError).error.message,
            )
        }
        assertEquals(ProfileSetupStep.Photo, vm.state.value.step)
    }

    // LOG-06.6–06.8 País

    @Test
    fun `al llegar al pais se preselecciona la region del movil y la lista va en el idioma de la app`() = runTest {
        val vm = atStep(ProfileSetupStep.Photo)
        vm.onAction(ProfileSetupAction.SkipPhoto)
        // Mientras se carga la lista (fuera del hilo principal), ni país ni «Continuar».
        assertNull(vm.state.value.countryCode)
        assertFalse(vm.state.value.canContinue)
        advanceUntilIdle()

        assertEquals("FR", vm.state.value.countryCode)
        assertTrue(vm.state.value.canContinue)
        assertTrue(vm.state.value.countries.any { it.code == "ES" && it.name == "España" })
        assertFalse(vm.state.value.countryChosen)
    }

    @Test
    fun `lo escrito en el buscador mientras carga la lista se busca al acabar`() = runTest {
        val vm = atStep(ProfileSetupStep.Photo)
        vm.onAction(ProfileSetupAction.SkipPhoto)
        vm.onAction(ProfileSetupAction.CountryQueryChanged("fra"))
        advanceUntilIdle()

        assertEquals("FR", vm.state.value.countryResults.first().code)
    }

    @Test
    fun `tras la muerte del proceso en el pais sigue el elegido con la lista cargada`() = runTest {
        val saved = SavedStateHandle()
        atStep(ProfileSetupStep.Country, saved).onAction(ProfileSetupAction.CountrySelected("IT", fromSearch = false))

        val restored = viewModel(saved)
        advanceUntilIdle()

        assertEquals(ProfileSetupStep.Country, restored.state.value.step)
        assertEquals("IT", restored.state.value.countryCode)
        assertTrue(restored.state.value.countries.isNotEmpty())
    }

    @Test
    fun `sin SIM sirve la red y si ninguna region vale se preselecciona Espana`() = runTest {
        val telephony = shadowOf(context.getSystemService(TelephonyManager::class.java))
        val original = Locale.getDefault()
        telephony.setSimCountryIso("")
        telephony.setNetworkCountryIso("it")
        assertEquals("IT", atStep(ProfileSetupStep.Country).state.value.countryCode)

        telephony.setNetworkCountryIso("zz")
        Locale.setDefault(Locale.forLanguageTag("es"))
        try {
            assertEquals("ES", atStep(ProfileSetupStep.Country).state.value.countryCode)
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun `el buscador filtra al instante y elegir vacia el buscador y compacta la tarjeta`() = runTest {
        val vm = atStep(ProfileSetupStep.Country)

        vm.onAction(ProfileSetupAction.CountryQueryChanged("fra"))
        assertTrue(vm.state.value.searchingCountry)
        assertEquals("FR", vm.state.value.countryResults.first().code)

        vm.onAction(ProfileSetupAction.CountrySelected("FR", fromSearch = true))
        assertEquals("FR", vm.state.value.countryCode)
        assertEquals("", vm.state.value.countryQuery)
        assertTrue(vm.state.value.countryResults.isEmpty())
        assertTrue(vm.state.value.countryChosen)

        // La rueda elige sin compactar más ni tocar el buscador.
        vm.onAction(ProfileSetupAction.CountrySelected("IT", fromSearch = false))
        assertEquals("IT", vm.state.value.countryCode)
    }

    @Test
    fun `atras con algo escrito vacia el buscador y sin nada vuelve a la foto`() = runTest {
        val vm = atStep(ProfileSetupStep.Country)
        vm.onAction(ProfileSetupAction.CountryQueryChanged("ital"))

        vm.onAction(ProfileSetupAction.Back)
        assertEquals(ProfileSetupStep.Country, vm.state.value.step)
        assertFalse(vm.state.value.searchingCountry)

        vm.onAction(ProfileSetupAction.Back)
        assertEquals(ProfileSetupStep.Photo, vm.state.value.step)
    }

    // LOG-06.9 Género

    @Test
    fun `elegir genero avanza solo tras 220 ms y volver deja el elegido`() = runTest {
        val vm = atStep(ProfileSetupStep.Gender)
        assertFalse(vm.state.value.canContinue)

        vm.onAction(ProfileSetupAction.GenderSelected(Gender.Female))
        assertEquals(Gender.Female, vm.state.value.gender)
        advanceTimeBy(ProfileSetupViewModel.GENDER_ADVANCE_MILLIS - 1)
        assertEquals(ProfileSetupStep.Gender, vm.state.value.step)
        advanceTimeBy(2)
        assertEquals(ProfileSetupStep.BirthDate, vm.state.value.step)

        vm.onAction(ProfileSetupAction.Back)
        assertEquals(ProfileSetupStep.Gender, vm.state.value.step)
        assertEquals(Gender.Female, vm.state.value.gender)
    }

    @Test
    fun `atras antes de que avance el genero no avanza despues`() = runTest {
        val vm = atStep(ProfileSetupStep.Gender)

        vm.onAction(ProfileSetupAction.GenderSelected(Gender.Male))
        vm.onAction(ProfileSetupAction.Back)
        advanceUntilIdle()

        assertEquals(ProfileSetupStep.Country, vm.state.value.step)
    }

    // LOG-06.10 Fecha de nacimiento

    @Test
    fun `la fecha se elige en el selector del sistema y da la edad de la tarjeta`() = runTest {
        val vm = atStep(ProfileSetupStep.BirthDate)
        assertFalse(vm.state.value.canContinue)
        assertNull(vm.state.value.age)

        vm.onAction(ProfileSetupAction.OpenDatePicker)
        assertTrue(vm.state.value.datePicker)
        vm.onAction(ProfileSetupAction.CloseDatePicker)
        assertFalse(vm.state.value.datePicker)
        assertNull(vm.state.value.birthDate)

        val birth = vm.state.value.today.minusYears(30).minusDays(1)
        vm.onAction(ProfileSetupAction.OpenDatePicker)
        vm.onAction(ProfileSetupAction.BirthDateSelected(birth))

        assertFalse(vm.state.value.datePicker)
        assertEquals(birth, vm.state.value.birthDate)
        assertEquals(30, vm.state.value.age)
        assertTrue(vm.state.value.canContinue)
    }

    // LOG-06.11 / 06.12 Altura y peso (B14)

    @Test
    fun `la altura empieza en 170 cm y cambiar de unidad convierte el valor`() = runTest {
        val vm = atStep(ProfileSetupStep.Height)
        assertEquals(Height(170, HeightUnit.Cm), vm.state.value.height)

        vm.onAction(ProfileSetupAction.HeightChanged(183))
        vm.onAction(ProfileSetupAction.HeightUnitChanged(HeightUnit.Ft))
        assertEquals(Height(72, HeightUnit.Ft), vm.state.value.height)
        vm.onAction(ProfileSetupAction.HeightChanged(71))
        vm.onAction(ProfileSetupAction.HeightUnitChanged(HeightUnit.Cm))
        assertEquals(Height(180, HeightUnit.Cm), vm.state.value.height)
    }

    @Test
    fun `el peso empieza en el sistema de la altura y su selector convierte el valor`() = runTest {
        val metric = atStep(ProfileSetupStep.Weight)
        assertEquals(BodyWeight(70, WeightUnit.Kg), metric.state.value.weight)

        val imperial = atStep(ProfileSetupStep.Height)
        imperial.onAction(ProfileSetupAction.HeightUnitChanged(HeightUnit.Ft))
        imperial.onAction(ProfileSetupAction.Continue)
        assertEquals(BodyWeight(154, WeightUnit.Lbs), imperial.state.value.weight)

        imperial.onAction(ProfileSetupAction.WeightChanged(165))
        imperial.onAction(ProfileSetupAction.WeightUnitChanged(WeightUnit.Kg))
        assertEquals(BodyWeight(75, WeightUnit.Kg), imperial.state.value.weight)
    }

    // Guardado (provisional hasta F3.4c)

    @Test
    fun `continuar en el peso guarda la ficha en la unidad declarada y entra en la app`() = runTest {
        val vm = completeProfile(Height(71, HeightUnit.Ft), BodyWeight(165, WeightUnit.Lbs))
        users.gate = CompletableDeferred()

        vm.events.test {
            vm.onAction(ProfileSetupAction.Continue)
            runCurrent()
            assertTrue(vm.state.value.saving)
            // Mientras guarda, ni otro «Continuar» ni atrás.
            vm.onAction(ProfileSetupAction.Continue)
            vm.onAction(ProfileSetupAction.Back)
            assertEquals(ProfileSetupStep.Weight, vm.state.value.step)

            users.gate?.complete(Unit)
            assertEquals(ProfileSetupEvent.Registered, awaitItem())
        }
        assertFalse(vm.state.value.saving)
        val (uid, data) = users.created.single()
        assertEquals(UID, uid)
        assertEquals(
            CreateUserData(
                username = "marcos_82",
                gender = "male",
                countryCode = "FR",
                height = 71.0,
                weight = 165.0,
                birthDate = BIRTH.toEpochDay() * 86_400L,
                unit = "imperial",
            ),
            data,
        )
    }

    @Test
    fun `con el peso en kilos y la altura en pies manda cm y kg con unit metric`() = runTest {
        val vm = completeProfile(Height(71, HeightUnit.Ft), BodyWeight(75, WeightUnit.Kg))

        vm.onAction(ProfileSetupAction.Continue)
        advanceUntilIdle()

        val data = users.created.single().second
        assertEquals(180.34, data.height, 0.0)
        assertEquals(75.0, data.weight, 0.0)
        assertEquals("metric", data.unit)
    }

    @Test
    fun `USERNAME_TAKEN al guardar vuelve al nombre en el estado 06_3`() = runTest {
        users.answer = Result.failure(httpError(409, """{"error":"Username already exists","errorCode":"USERNAME_TAKEN"}"""))
        val vm = completeProfile(Height(183, HeightUnit.Cm), BodyWeight(75, WeightUnit.Kg))

        vm.onAction(ProfileSetupAction.Continue)
        advanceUntilIdle()

        assertEquals(ProfileSetupStep.Username, vm.state.value.step)
        assertEquals(UsernameStatus.Taken, vm.state.value.status)
        assertFalse(vm.state.value.canContinue)
        assertFalse(vm.state.value.saving)
    }

    @Test
    fun `USER_ALREADY_EXISTS al guardar entra en la app`() = runTest {
        users.answer = Result.failure(httpError(409, """{"error":"User already exists","errorCode":"USER_ALREADY_EXISTS"}"""))
        val vm = completeProfile(Height(183, HeightUnit.Cm), BodyWeight(75, WeightUnit.Kg))

        vm.events.test {
            vm.onAction(ProfileSetupAction.Continue)
            assertEquals(ProfileSetupEvent.Registered, awaitItem())
        }
    }

    @Test
    fun `sin conexion al guardar deja un Toast con reintentar y otro error, el suyo sin reintentar`() = runTest {
        users.answer = Result.failure(IOException("sin red"))
        val vm = completeProfile(Height(183, HeightUnit.Cm), BodyWeight(75, WeightUnit.Kg))

        vm.events.test {
            vm.onAction(ProfileSetupAction.Continue)
            val offline = awaitItem() as ProfileSetupEvent.ShowError
            assertTrue(offline.error.offline)
            assertTrue(offline.retry)

            users.answer = Result.failure(httpError(400, """{"error":"Invalid weight","errorCode":"USER_WEIGHT_INVALID"}"""))
            vm.onAction(ProfileSetupAction.Continue)
            val other = awaitItem() as ProfileSetupEvent.ShowError
            assertFalse(other.error.offline)
            assertFalse(other.retry)
        }
        assertEquals(ProfileSetupStep.Weight, vm.state.value.step)
        assertFalse(vm.state.value.saving)
        assertEquals(2, users.created.size)
    }

    // Muerte del proceso

    @Test
    fun `tras la muerte del proceso vuelve con el nombre y lo comprueba otra vez`() = runTest {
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
    }

    @Test
    fun `tras la muerte del proceso sigue en el paso con todo lo elegido`() = runTest {
        val saved = SavedStateHandle()
        completeProfile(Height(71, HeightUnit.Ft), BodyWeight(165, WeightUnit.Lbs), saved)

        val restored = viewModel(saved).state.value

        assertEquals(ProfileSetupStep.Weight, restored.step)
        assertEquals(UsernameStatus.Available, restored.status)
        assertEquals("/cache/profile_setup/photo-1.jpg", restored.photo)
        assertEquals("FR", restored.countryCode)
        assertEquals(Gender.Male, restored.gender)
        assertEquals(BIRTH, restored.birthDate)
        assertEquals(Height(71, HeightUnit.Ft), restored.height)
        assertEquals(BodyWeight(165, WeightUnit.Lbs), restored.weight)
        assertTrue(restored.profile != null)
    }

    /** Un ViewModel con el nombre libre, en [step] (pasando por los anteriores sin foto ni datos salvo los obligatorios). */
    private fun TestScope.atStep(step: ProfileSetupStep, saved: SavedStateHandle = SavedStateHandle()): ProfileSetupViewModel {
        val vm = viewModel(saved)
        vm.onAction(ProfileSetupAction.WelcomeContinue)
        typeAndCheck(vm, "marcos_82")
        while (vm.state.value.step < step) {
            when (vm.state.value.step) {
                ProfileSetupStep.Gender -> {
                    vm.onAction(ProfileSetupAction.GenderSelected(Gender.Male))
                    advanceUntilIdle()
                }
                ProfileSetupStep.Photo -> vm.onAction(ProfileSetupAction.SkipPhoto)
                ProfileSetupStep.BirthDate -> {
                    vm.onAction(ProfileSetupAction.BirthDateSelected(BIRTH))
                    vm.onAction(ProfileSetupAction.Continue)
                }
                else -> vm.onAction(ProfileSetupAction.Continue)
            }
            // La lista de países se carga en el dispatcher inyectado (el de los tests).
            advanceUntilIdle()
        }
        return vm
    }

    /** La ficha entera (foto de la galería, Francia, hombre, [BIRTH]) en el paso del peso. */
    private fun TestScope.completeProfile(
        height: Height,
        weight: BodyWeight,
        saved: SavedStateHandle = SavedStateHandle(),
    ): ProfileSetupViewModel {
        val vm = atStep(ProfileSetupStep.Photo, saved)
        vm.onAction(ProfileSetupAction.PhotoPicked("content://media/picker/1"))
        advanceUntilIdle()
        vm.onAction(ProfileSetupAction.Continue) // país (FR, la SIM)
        vm.onAction(ProfileSetupAction.GenderSelected(Gender.Male))
        advanceUntilIdle()
        vm.onAction(ProfileSetupAction.BirthDateSelected(BIRTH))
        vm.onAction(ProfileSetupAction.Continue)
        vm.onAction(ProfileSetupAction.HeightUnitChanged(height.unit))
        vm.onAction(ProfileSetupAction.HeightChanged(height.value))
        vm.onAction(ProfileSetupAction.Continue)
        vm.onAction(ProfileSetupAction.WeightUnitChanged(weight.unit))
        vm.onAction(ProfileSetupAction.WeightChanged(weight.value))
        assertEquals(ProfileSetupStep.Weight, vm.state.value.step)
        return vm
    }

    private companion object {
        const val UID = "uid-ficha"
        const val CAMERA_TARGET = "content://com.hitbosss.fileprovider/profile_setup/camera.jpg"
        val BIRTH: LocalDate = LocalDate.of(1995, 12, 22)
    }
}
