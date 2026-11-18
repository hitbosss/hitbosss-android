package com.hitbosss.presentation.feature.auth

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthActionCodeException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.repository.AuthRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * «Crea una nueva contraseña» (LOG-08.8/08.9 y 08.10, B13) con un [AuthRepository] falso: el enlace comprobado al abrir
 * (`verifyPasswordResetCode`: caducado al momento, sin conexión con reintento), el botón (B45: reglas de LOG-05.4 y que
 * coincidan), la validación en vivo, `confirmPasswordReset`, la sesión cerrada solo si es de esa cuenta (nunca la de
 * otra), el correo para Iniciar sesión, el enlace caducado o ya usado (aviso con «Pedir otro enlace»), la contraseña
 * débil bajo el campo y los Toast.
 * Robolectric: las excepciones de Firebase y los textos necesitan Android.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class NewPasswordViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeAuth(var result: Result<Unit> = Result.success(Unit)) : AuthRepository {
        val resets = mutableListOf<Pair<String, String>>()
        val verified = mutableListOf<String>()
        var verifyResult: Result<String> = Result.success(ACCOUNT)
        var user: AuthUser? = null
        var signOuts = 0
        var gate: CompletableDeferred<Unit>? = null

        override fun currentUser(): AuthUser? = user
        override suspend fun verifyPasswordResetCode(code: String): Result<String> {
            verified += code
            return verifyResult
        }
        override suspend fun confirmPasswordReset(code: String, newPassword: String): Result<Unit> {
            resets += code to newPassword
            gate?.await()
            return result
        }
        override fun signOut() {
            signOuts++
        }
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun sendPasswordReset(email: String) = error("no usado")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no usado")
    }

    private val auth = FakeAuth()

    private fun viewModel() =
        NewPasswordViewModel(auth, context, SavedStateHandle(mapOf(NewPasswordViewModel.OOB_CODE_ARG to CODE)))

    private fun NewPasswordViewModel.fill(password: String = PASSWORD, confirmation: String = password) {
        onAction(NewPasswordAction.PasswordChanged(password))
        onAction(NewPasswordAction.ConfirmationChanged(confirmation))
    }

    private fun actionCode(code: String) = FirebaseAuthActionCodeException(code, "firebase $code")

    private fun user(email: String) = AuthUser(uid = "uid", email = email, displayName = null, photoUrl = null)

    // Al abrir: comprobar el enlace

    @Test
    fun `al abrir comprueba el enlace y mientras tanto el boton gira sin enviar`() = runTest {
        val vm = viewModel()
        assertTrue(vm.state.value.checkingLink)
        assertTrue(vm.state.value.busy)
        assertNull(vm.state.value.accountEmail)
        assertTrue("guarda el hueco de la cuenta", vm.state.value.reservesAccountLine)
        vm.fill()
        assertFalse(vm.state.value.canSubmit)
        vm.onAction(NewPasswordAction.Submit)

        advanceUntilIdle()

        assertEquals(listOf(CODE), auth.verified)
        assertFalse(vm.state.value.checkingLink)
        assertEquals("la cuenta del enlace, para enseñarla", ACCOUNT, vm.state.value.accountEmail)
        assertFalse(vm.state.value.reservesAccountLine)
        assertTrue(vm.state.value.canSubmit)
        assertTrue(auth.resets.isEmpty())
    }

    /** Antes de escribir nada: el aviso sale al momento, no después de escribir las dos contraseñas. */
    @Test
    fun `un enlace caducado se avisa al abrir`() = runTest {
        auth.verifyResult = Result.failure(actionCode("ERROR_EXPIRED_ACTION_CODE"))
        val vm = viewModel()

        advanceUntilIdle()

        assertTrue(vm.state.value.linkExpired)
        assertFalse(vm.state.value.checkingLink)
        assertNull(vm.state.value.accountEmail)
        assertFalse(vm.state.value.reservesAccountLine)
        assertTrue(auth.resets.isEmpty())
    }

    @Test
    fun `cerrar el aviso de un enlace rechazado no vuelve a reservar la linea de la cuenta`() = runTest {
        auth.verifyResult = Result.failure(actionCode("ERROR_EXPIRED_ACTION_CODE"))
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(NewPasswordAction.DismissLinkExpired)

        assertFalse(vm.state.value.linkExpired)
        assertFalse("los campos no bajan al cerrar el aviso", vm.state.value.reservesAccountLine)
    }

    @Test
    fun `sin conexion al comprobar el enlace reintentar lo vuelve a comprobar`() = runTest {
        auth.verifyResult = Result.failure(FirebaseNetworkException("sin red"))
        val vm = viewModel()

        vm.events.test {
            advanceUntilIdle()
            val event = awaitItem() as NewPasswordEvent.ShowError
            assertTrue(event.retry)
            assertFalse(vm.state.value.checkingLink)

            auth.verifyResult = Result.success(ACCOUNT)
            vm.onAction(NewPasswordAction.Retry)
            advanceUntilIdle()
            expectNoEvents()
        }
        assertEquals(listOf(CODE, CODE), auth.verified)
        assertFalse(vm.state.value.linkExpired)
    }

    /** Si el Toast ya se fue, «Restaurar contraseña» comprueba el enlace antes de cambiarla. */
    @Test
    fun `sin enlace comprobado enviar lo comprueba antes de cambiarla`() = runTest {
        auth.verifyResult = Result.failure(FirebaseNetworkException("sin red"))
        val vm = viewModel()

        vm.events.test {
            advanceUntilIdle()
            assertTrue((awaitItem() as NewPasswordEvent.ShowError).retry) // el Toast de al abrir
            auth.verifyResult = Result.success(ACCOUNT)
            vm.fill()

            vm.onAction(NewPasswordAction.Submit)
            advanceUntilIdle()

            assertEquals(NewPasswordEvent.PasswordChanged(ACCOUNT), awaitItem())
        }
        assertEquals(listOf(CODE, CODE), auth.verified)
        assertEquals(listOf(CODE to PASSWORD), auth.resets)
    }

    // El formulario

    /** B45 con las reglas de Crear cuenta (LOG-05.4): una contraseña válida y la confirmación igual. */
    @Test
    fun `el boton solo se activa con una contrasena que cumple las reglas y la confirmacion igual`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        assertFalse(vm.state.value.canSubmit)

        vm.fill(password = "Contraseña12")
        assertFalse("sin carácter especial", vm.state.value.canSubmit)

        vm.onAction(NewPasswordAction.PasswordChanged(PASSWORD))
        assertFalse("no coinciden", vm.state.value.canSubmit)
        vm.onAction(NewPasswordAction.ConfirmationChanged(PASSWORD))
        assertTrue(vm.state.value.canSubmit)
    }

    @Test
    fun `al salir de la nueva contrasena sin cumplir las reglas sale la lista, que sigue en vivo`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(NewPasswordAction.PasswordChanged("Contraseña12"))
        assertEquals(PasswordFeedback.Hint, vm.state.value.passwordFeedback)

        vm.onAction(NewPasswordAction.FieldLeft(NewPasswordField.Password))
        assertEquals(
            PasswordFeedback.Requirements(
                setOf(PasswordRequirement.Length, PasswordRequirement.Case, PasswordRequirement.Number),
            ),
            vm.state.value.passwordFeedback,
        )

        vm.onAction(NewPasswordAction.PasswordChanged(PASSWORD))
        assertEquals(PasswordFeedback.Hint, vm.state.value.passwordFeedback)
    }

    /** «Hecho» con lo escrito a medias: enseña lo que falla bajo cada campo y no llama a Firebase. */
    @Test
    fun `si no coinciden lo dice bajo la confirmacion sin llamar a Firebase y se quita al editar`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.fill(password = PASSWORD, confirmation = "Contra")
        assertFalse(vm.state.value.mismatch)

        vm.onAction(NewPasswordAction.Submit)
        advanceUntilIdle()

        assertTrue(vm.state.value.mismatch)
        assertTrue(auth.resets.isEmpty())

        vm.onAction(NewPasswordAction.ConfirmationChanged(PASSWORD))
        assertFalse(vm.state.value.mismatch)
    }

    @Test
    fun `no coinciden al salir de la confirmacion`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.fill(password = PASSWORD, confirmation = "Contra")

        vm.onAction(NewPasswordAction.FieldLeft(NewPasswordField.Confirmation))

        assertTrue(vm.state.value.mismatch)
    }

    // Cambiarla y la sesión del móvil

    @Test
    fun `sin sesion cambia la contrasena y va a iniciar sesion con el correo de la cuenta`() = runTest {
        auth.gate = CompletableDeferred()
        val vm = viewModel()
        advanceUntilIdle()
        vm.fill()

        vm.events.test {
            vm.onAction(NewPasswordAction.Submit)
            runCurrent()
            assertTrue(vm.state.value.submitting)
            // Mientras se cambia, ni otro envío ni editar.
            vm.onAction(NewPasswordAction.Submit)
            vm.onAction(NewPasswordAction.PasswordChanged("otra"))
            runCurrent()
            assertEquals(PASSWORD, vm.state.value.password)

            auth.gate!!.complete(Unit)
            advanceUntilIdle()

            assertEquals(NewPasswordEvent.PasswordChanged(ACCOUNT), awaitItem())
            expectNoEvents()
        }
        assertEquals(listOf(CODE to PASSWORD), auth.resets)
        assertEquals(1, auth.signOuts)
    }

    @Test
    fun `con la sesion de esa cuenta la cierra y va a iniciar sesion`() = runTest {
        auth.user = user("CorreoDePrueba@gmail.com")
        val vm = viewModel()
        advanceUntilIdle()
        vm.fill()

        vm.events.test {
            vm.onAction(NewPasswordAction.Submit)
            advanceUntilIdle()

            assertEquals(NewPasswordEvent.PasswordChanged(ACCOUNT), awaitItem())
        }
        assertEquals(1, auth.signOuts)
    }

    /** Nunca se cierra la sesión de otra cuenta: el aviso sale en esta pantalla y «Aceptar» vuelve a la app. */
    @Test
    fun `con la sesion de otra cuenta no la cierra y el aviso sale aqui`() = runTest {
        auth.user = user("otra@email.com")
        val vm = viewModel()
        advanceUntilIdle()
        vm.fill()

        vm.events.test {
            vm.onAction(NewPasswordAction.Submit)
            advanceUntilIdle()

            assertTrue(vm.state.value.changedKeepingSession)
            assertEquals("el correo del aviso", ACCOUNT, vm.state.value.accountEmail)
            assertFalse(vm.state.value.submitting)
            expectNoEvents()

            vm.onAction(NewPasswordAction.DismissPasswordChanged)
            assertEquals(NewPasswordEvent.Close, awaitItem())
        }
        assertEquals(listOf(CODE to PASSWORD), auth.resets)
        assertEquals(0, auth.signOuts)
    }

    @Test
    fun `un enlace caducado o ya usado enseña el aviso y pedir otro lleva a confirma tu correo`() = runTest {
        listOf("ERROR_EXPIRED_ACTION_CODE", "ERROR_INVALID_ACTION_CODE").forEach { code ->
            auth.result = Result.failure(actionCode(code))
            val vm = viewModel()
            advanceUntilIdle()
            vm.fill()

            vm.events.test {
                vm.onAction(NewPasswordAction.Submit)
                advanceUntilIdle()

                assertTrue(code, vm.state.value.linkExpired)
                assertFalse(vm.state.value.submitting)
                expectNoEvents()

                vm.onAction(NewPasswordAction.RequestNewLink)
                assertEquals(NewPasswordEvent.OpenRecoverPassword, awaitItem())
                assertFalse(vm.state.value.linkExpired)
            }
        }
        assertEquals(0, auth.signOuts)
    }

    @Test
    fun `cerrar el aviso de enlace caducado deja la pantalla como estaba`() = runTest {
        auth.result = Result.failure(actionCode("ERROR_EXPIRED_ACTION_CODE"))
        val vm = viewModel()
        advanceUntilIdle()
        vm.fill()
        vm.onAction(NewPasswordAction.Submit)
        advanceUntilIdle()

        vm.onAction(NewPasswordAction.DismissLinkExpired)

        assertFalse(vm.state.value.linkExpired)
        assertEquals(PASSWORD, vm.state.value.password)
    }

    /** Si Firebase tuviera una política más estricta que las reglas de la app: el error de las reglas bajo el campo. */
    @Test
    fun `una contrasena que firebase rechaza por debil sale bajo el campo y se quita al editarla`() = runTest {
        auth.result = Result.failure(FirebaseAuthWeakPasswordException("ERROR_WEAK_PASSWORD", "débil", "política"))
        val vm = viewModel()
        advanceUntilIdle()
        vm.fill()

        vm.onAction(NewPasswordAction.Submit)
        advanceUntilIdle()

        assertEquals(PasswordFeedback.Rejected, vm.state.value.passwordFeedback)
        assertFalse(vm.state.value.submitting)
        assertFalse(vm.state.value.canSubmit)

        vm.onAction(NewPasswordAction.PasswordChanged("Contraseña12!!"))
        assertEquals(PasswordFeedback.Hint, vm.state.value.passwordFeedback)
    }

    @Test
    fun `sin conexion sale el Toast con reintentar, que vuelve a enviar`() = runTest {
        auth.result = Result.failure(FirebaseNetworkException("sin red"))
        val vm = viewModel()
        advanceUntilIdle()
        vm.fill()

        vm.events.test {
            vm.onAction(NewPasswordAction.Submit)
            advanceUntilIdle()
            val event = awaitItem() as NewPasswordEvent.ShowError
            assertTrue(event.retry)
            assertTrue(event.error.offline)

            auth.result = Result.success(Unit)
            vm.onAction(NewPasswordAction.Retry)
            advanceUntilIdle()
            assertEquals(NewPasswordEvent.PasswordChanged(ACCOUNT), awaitItem())
        }
        assertEquals(2, auth.resets.size)
    }

    @Test
    fun `una cuenta borrada o desactivada sale en el Toast generico sin reintentar`() = runTest {
        auth.result = Result.failure(FirebaseAuthInvalidUserException("ERROR_USER_DISABLED", "desactivada"))
        val vm = viewModel()
        advanceUntilIdle()
        vm.fill()

        vm.events.test {
            vm.onAction(NewPasswordAction.Submit)
            advanceUntilIdle()

            val event = awaitItem() as NewPasswordEvent.ShowError
            assertFalse(event.retry)
            assertEquals(
                "Ha ocurrido un problema al procesar tu solicitud. Por favor, vuelve a intentarlo más tarde.",
                event.error.message,
            )
        }
        assertEquals(0, auth.signOuts)
    }

    private companion object {
        const val CODE = "oob-code-de-prueba"
        const val ACCOUNT = "correodeprueba@gmail.com"

        /** «Contraseña12» (LOG-05.4) con el carácter especial que le falta. */
        const val PASSWORD = "Contraseña12!"
    }
}
