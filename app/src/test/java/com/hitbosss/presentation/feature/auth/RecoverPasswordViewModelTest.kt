package com.hitbosss.presentation.feature.auth

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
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
import java.io.IOException

/**
 * «Confirma tu correo» (LOG-08.2/08.3, B13) con un [AuthRepository] falso: el correo de Iniciar sesión precargado, el
 * botón (B45), el envío, el aviso «Revisa tu correo» sin dar pistas de si hay cuenta, el correo inválido bajo el campo y
 * los Toast (sin conexión con «Reintentar»). Robolectric: las excepciones de Firebase y los textos necesitan Android.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class RecoverPasswordViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeAuth(var result: Result<Unit> = Result.success(Unit)) : AuthRepository {
        val resetEmails = mutableListOf<String>()
        var gate: CompletableDeferred<Unit>? = null

        override fun currentUser(): AuthUser? = null
        override suspend fun sendPasswordReset(email: String): Result<Unit> {
            resetEmails += email
            gate?.await()
            return result
        }
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun confirmPasswordReset(code: String, newPassword: String) = error("no usado")
        override suspend fun verifyPasswordResetCode(code: String) = error("no usado")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no usado")
        override fun signOut() = error("no usado")
    }

    private val auth = FakeAuth()

    private fun viewModel(email: String? = null) = RecoverPasswordViewModel(
        auth,
        context,
        SavedStateHandle(listOfNotNull(email?.let { RecoverPasswordViewModel.EMAIL_ARG to it }).toMap()),
    )

    private fun firebase(code: String) = FirebaseAuthInvalidCredentialsException(code, "firebase $code")

    @Test
    fun `empieza con el correo escrito en iniciar sesion`() {
        assertEquals("correodeprueba@gmail.com", viewModel("correodeprueba@gmail.com").state.value.email)
        assertEquals("", viewModel().state.value.email)
    }

    @Test
    fun `el boton solo se activa con el correo escrito`() {
        val vm = viewModel()
        assertFalse(vm.state.value.canSubmit)

        vm.onAction(RecoverPasswordAction.EmailChanged("   "))
        assertFalse(vm.state.value.canSubmit)
        vm.onAction(RecoverPasswordAction.EmailChanged("correodeprueba@gmail.com"))
        assertTrue(vm.state.value.canSubmit)
    }

    @Test
    fun `con el correo vacio enviar no hace nada`() = runTest {
        val vm = viewModel()

        vm.onAction(RecoverPasswordAction.Submit)
        advanceUntilIdle()

        assertTrue(auth.resetEmails.isEmpty())
    }

    @Test
    fun `envia el correo sin espacios y enseña el aviso con ese correo`() = runTest {
        auth.gate = CompletableDeferred()
        val vm = viewModel()
        vm.onAction(RecoverPasswordAction.EmailChanged(" correodeprueba@gmail.com "))

        vm.onAction(RecoverPasswordAction.Submit)
        runCurrent()
        assertTrue(vm.state.value.sending)
        assertFalse(vm.state.value.canSubmit)
        // Mientras se envía, ni otro envío ni editar.
        vm.onAction(RecoverPasswordAction.Submit)
        vm.onAction(RecoverPasswordAction.EmailChanged("otro@email.com"))
        runCurrent()
        assertEquals(" correodeprueba@gmail.com ", vm.state.value.email)

        auth.gate!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("correodeprueba@gmail.com"), auth.resetEmails)
        assertFalse(vm.state.value.sending)
        assertEquals("correodeprueba@gmail.com", vm.state.value.sentTo)
    }

    /** Sin pistas (como LOG-03.A y LOG-05.3): si Firebase dijera que no hay cuenta, el aviso es el mismo. */
    @Test
    fun `un correo sin cuenta da el mismo aviso`() = runTest {
        auth.result = Result.failure(FirebaseAuthInvalidUserException("ERROR_USER_NOT_FOUND", "no existe"))
        val vm = viewModel("nadie@example.com")

        vm.events.test {
            vm.onAction(RecoverPasswordAction.Submit)
            advanceUntilIdle()

            assertEquals("nadie@example.com", vm.state.value.sentTo)
            expectNoEvents()
        }
    }

    @Test
    fun `un correo invalido sale bajo el campo y se quita al editarlo`() = runTest {
        auth.result = Result.failure(firebase("ERROR_INVALID_EMAIL"))
        val vm = viewModel("laser")

        vm.events.test {
            vm.onAction(RecoverPasswordAction.Submit)
            advanceUntilIdle()

            assertTrue(vm.state.value.invalidEmail)
            assertFalse(vm.state.value.sending)
            assertNull(vm.state.value.sentTo)
            expectNoEvents()
        }

        vm.onAction(RecoverPasswordAction.EmailChanged("laser@"))
        assertFalse(vm.state.value.invalidEmail)
    }

    @Test
    fun `sin conexion sale el Toast con reintentar, que vuelve a enviar`() = runTest {
        auth.result = Result.failure(FirebaseNetworkException("sin red"))
        val vm = viewModel("correodeprueba@gmail.com")

        vm.events.test {
            vm.onAction(RecoverPasswordAction.Submit)
            advanceUntilIdle()

            val event = awaitItem() as RecoverPasswordEvent.ShowError
            assertTrue(event.retry)
            assertTrue(event.error.offline)
            assertNull(vm.state.value.sentTo)
            assertEquals("correodeprueba@gmail.com", vm.state.value.email)

            auth.result = Result.success(Unit)
            vm.onAction(RecoverPasswordAction.Retry)
            advanceUntilIdle()
        }
        assertEquals(2, auth.resetEmails.size)
        assertEquals("correodeprueba@gmail.com", vm.state.value.sentTo)
    }

    @Test
    fun `una IOException tambien cuenta como sin conexion`() = runTest {
        auth.result = Result.failure(IOException("timeout"))
        val vm = viewModel("correodeprueba@gmail.com")

        vm.events.test {
            vm.onAction(RecoverPasswordAction.Submit)
            advanceUntilIdle()

            assertTrue((awaitItem() as RecoverPasswordEvent.ShowError).retry)
        }
    }

    @Test
    fun `demasiados intentos y el resto salen en un Toast sin reintentar`() = runTest {
        val vm = viewModel("correodeprueba@gmail.com")

        vm.events.test {
            auth.result = Result.failure(FirebaseTooManyRequestsException("demasiados"))
            vm.onAction(RecoverPasswordAction.Submit)
            advanceUntilIdle()
            val tooMany = awaitItem() as RecoverPasswordEvent.ShowError
            assertEquals("Demasiados intentos. Espera unos minutos e inténtalo de nuevo.", tooMany.error.message)
            assertFalse(tooMany.retry)

            auth.result = Result.failure(IllegalStateException("otro"))
            vm.onAction(RecoverPasswordAction.Submit)
            advanceUntilIdle()
            val other = awaitItem() as RecoverPasswordEvent.ShowError
            assertEquals(
                "Ha ocurrido un problema al procesar tu solicitud. Por favor, vuelve a intentarlo más tarde.",
                other.error.message,
            )
            assertFalse(other.retry)
        }
        assertFalse(vm.state.value.sending)
        assertNull(vm.state.value.sentTo)
    }
}
