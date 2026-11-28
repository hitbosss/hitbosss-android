package com.hitbosss.presentation.feature.auth

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.RefreshReason
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.LoginResult
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.LoginRepository
import com.hitbosss.domain.repository.TermsRepository
import com.hitbosss.domain.usecase.ResolvePostLoginUseCase
import com.hitbosss.presentation.feature.legal.LegalSheet
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
import kotlin.coroutines.cancellation.CancellationException

/**
 * Iniciar sesión (LOG-02 a LOG-04) con un [AuthRepository] falso: cada error de Firebase con su texto de la tabla de
 * LOG-03.A, «Entrando…» mientras dura, la doble capa de la auth (`GET /login` falla → no va a la ficha), Google
 * cancelado sin error y Google con una cuenta sin ficha (hoja de términos antes de la ficha, propuesta de LOG-04). Robolectric: las excepciones de Firebase y los textos necesitan Android.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class SignInViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val user = AuthUser(uid = "uid", email = "correodeprueba@gmail.com", displayName = null, photoUrl = null)

    private class FakeAuth(var result: Result<AuthUser>) : AuthRepository {
        val emailCalls = mutableListOf<Pair<String, String>>()
        val googleTokens = mutableListOf<String>()
        var signOuts = 0
        var gate: CompletableDeferred<Unit>? = null
        var current: AuthUser? = null

        override fun currentUser(): AuthUser? = current
        override suspend fun signInWithEmailPassword(email: String, password: String): Result<AuthUser> {
            emailCalls += email to password
            gate?.await()
            return result
        }
        override suspend fun signInWithGoogle(googleIdToken: String): Result<AuthUser> {
            googleTokens += googleIdToken
            gate?.await()
            return result
        }
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun sendPasswordReset(email: String) = error("no usado")
        override suspend fun confirmPasswordReset(code: String, newPassword: String) = error("no usado")
        override suspend fun verifyPasswordResetCode(code: String) = error("no usado")
        override fun signOut() {
            signOuts++
        }
    }

    /** `GET /login`: las respuestas en orden (la última se repite). */
    private class FakeLogin(var answers: List<Result<LoginResult>>) : LoginRepository {
        var calls = 0
        override suspend fun checkUserExists(): Result<LoginResult> = answers[minOf(calls++, answers.lastIndex)]
    }

    private fun inApi(value: Boolean) = Result.success(LoginResult(isUserInApi = value, measurementSystem = "metric"))

    /** La aceptación de los términos recordada por cuenta. */
    private class FakeTerms : TermsRepository {
        val accepted = mutableSetOf<String>()
        override fun isAccepted(uid: String) = uid in accepted
        override fun accept(uid: String) {
            accepted += uid
        }
        override fun forget(uid: String) {
            accepted -= uid
        }
    }

    private val auth = FakeAuth(Result.success(user))
    private val login = FakeLogin(listOf(inApi(true)))
    private val terms = FakeTerms()
    private val refresh = RefreshCoordinator()

    private fun viewModel(savedState: SavedStateHandle = SavedStateHandle()) =
        SignInViewModel(auth, ResolvePostLoginUseCase(login), terms, refresh, context, savedState)

    private fun SignInViewModel.fill(email: String = "correodeprueba@gmail.com", password: String = "Contraseña12") {
        onAction(SignInAction.EmailChanged(email))
        onAction(SignInAction.PasswordChanged(password))
    }

    private fun firebase(code: String) = FirebaseAuthInvalidCredentialsException(code, "firebase $code")

    // Formulario (B45)

    @Test
    fun `el boton solo se activa con correo y contrasena escritos`() {
        val vm = viewModel()
        assertFalse(vm.state.value.canSubmit)

        vm.onAction(SignInAction.EmailChanged("correodeprueba@gmail.com"))
        assertFalse(vm.state.value.canSubmit)
        vm.onAction(SignInAction.PasswordChanged("Contraseña12"))
        assertTrue(vm.state.value.canSubmit)

        vm.onAction(SignInAction.EmailChanged("   "))
        assertFalse(vm.state.value.canSubmit)
    }

    /** Hueco 8: las cuentas antiguas tienen contraseñas que no cumplen las reglas nuevas, y el correo lo valida Firebase. */
    @Test
    fun `no valida el formato del correo ni las reglas de la contrasena`() = runTest {
        val vm = viewModel()
        vm.fill(email = "laser", password = "123")

        assertTrue(vm.state.value.canSubmit)
        vm.onAction(SignInAction.Submit)
        advanceUntilIdle()

        assertEquals(listOf("laser" to "123"), auth.emailCalls)
    }

    @Test
    fun `con el formulario vacio enviar no hace nada`() = runTest {
        val vm = viewModel()

        vm.onAction(SignInAction.Submit)
        advanceUntilIdle()

        assertTrue(auth.emailCalls.isEmpty())
    }

    // Entrando y la doble capa

    @Test
    fun `entrando bloquea un segundo envio y las ediciones y al acabar abre la app`() = runTest {
        auth.gate = CompletableDeferred()
        val vm = viewModel()
        vm.fill()

        vm.events.test {
            vm.onAction(SignInAction.Submit)
            runCurrent()
            assertTrue(vm.state.value.submitting)
            assertFalse(vm.state.value.canSubmit)

            vm.onAction(SignInAction.Submit)
            vm.onAction(SignInAction.EmailChanged("otro@email.com"))
            vm.onAction(SignInAction.ForgotPassword)
            vm.onAction(SignInAction.CreateAccount)
            vm.onAction(SignInAction.Google)
            runCurrent()
            assertEquals("correodeprueba@gmail.com", vm.state.value.email)

            auth.gate!!.complete(Unit)
            advanceUntilIdle()

            assertEquals(SignInEvent.OpenApp, awaitItem())
            expectNoEvents()
        }
        assertEquals(1, auth.emailCalls.size)
        assertEquals(1, login.calls)
    }

    @Test
    fun `una cuenta firebase sin ficha va a la ficha`() = runTest {
        login.answers = listOf(inApi(false))
        val vm = viewModel()
        vm.fill()

        vm.events.test {
            vm.onAction(SignInAction.Submit)
            advanceUntilIdle()

            assertEquals(SignInEvent.OpenCompleteProfile, awaitItem())
        }
        assertEquals(2, login.calls)
    }

    /** Flujo crítico (ADR 002): si `/login` falla, no se asume «no registrado». */
    @Test
    fun `si login falla no va a la ficha y reintentar repite solo login`() = runTest {
        login.answers = listOf(Result.failure(IllegalStateException("GET /login sin isUserInApi")))
        val vm = viewModel()
        vm.fill()

        vm.events.test {
            vm.onAction(SignInAction.Submit)
            advanceUntilIdle()

            val error = awaitItem() as SignInEvent.ShowError
            assertEquals("No se pudo verificar tu cuenta. Inténtalo de nuevo.", error.error.message)
            assertFalse(error.error.offline)
            assertEquals(SignInRetry.Verify, error.retry)
            assertFalse(vm.state.value.submitting)
            expectNoEvents()

            login.answers = listOf(inApi(true))
            vm.onAction(SignInAction.Retry(SignInRetry.Verify))
            runCurrent()
            assertTrue(vm.state.value.submitting)
            advanceUntilIdle()

            assertEquals(SignInEvent.OpenApp, awaitItem())
        }
        assertEquals(1, auth.emailCalls.size)
    }

    @Test
    fun `si login falla sin conexion el toast es el de sin conexion`() = runTest {
        login.answers = listOf(Result.failure(IOException("sin red")))
        val vm = viewModel()
        vm.fill()

        vm.events.test {
            vm.onAction(SignInAction.Submit)
            advanceUntilIdle()

            val error = awaitItem() as SignInEvent.ShowError
            assertTrue(error.error.offline)
            assertEquals(SignInRetry.Verify, error.retry)
        }
    }

    // Errores de Firebase (tabla de LOG-03.A)

    @Test
    fun `credenciales incorrectas marcan la contrasena sin toast y conservan lo escrito`() = runTest {
        listOf(
            firebase("ERROR_INVALID_CREDENTIAL"),
            FirebaseAuthInvalidUserException("ERROR_USER_NOT_FOUND", "no existe"),
            firebase("ERROR_WRONG_PASSWORD"),
            firebase("ERROR_INVALID_EMAIL"),
        ).forEach { failure ->
            auth.result = Result.failure(failure)
            val vm = viewModel()
            vm.fill()

            vm.events.test {
                vm.onAction(SignInAction.Submit)
                advanceUntilIdle()

                assertTrue(failure.errorCode, vm.state.value.credentialsError)
                assertFalse(vm.state.value.submitting)
                assertEquals("correodeprueba@gmail.com", vm.state.value.email)
                assertEquals("Contraseña12", vm.state.value.password)
                expectNoEvents()
            }
        }
        assertEquals(0, login.calls)
    }

    @Test
    fun `el error de credenciales se quita al editar cualquiera de los dos campos`() = runTest {
        auth.result = Result.failure(firebase("ERROR_INVALID_CREDENTIAL"))
        val vm = viewModel()
        vm.fill()

        vm.onAction(SignInAction.Submit)
        advanceUntilIdle()
        assertTrue(vm.state.value.credentialsError)
        vm.onAction(SignInAction.EmailChanged("correodeprueba@gmail.co"))
        assertFalse(vm.state.value.credentialsError)

        vm.onAction(SignInAction.Submit)
        advanceUntilIdle()
        assertTrue(vm.state.value.credentialsError)
        vm.onAction(SignInAction.PasswordChanged("Contraseña1"))
        assertFalse(vm.state.value.credentialsError)
    }

    /** LOG-02.B: Toast «Sin conexión…» con «Reintentar», que vuelve a enviar lo escrito. */
    @Test
    fun `sin conexion en firebase sale el toast con reintentar que vuelve a enviar`() = runTest {
        auth.result = Result.failure(FirebaseNetworkException("sin red"))
        val vm = viewModel()
        vm.fill()

        vm.events.test {
            vm.onAction(SignInAction.Submit)
            advanceUntilIdle()

            val error = awaitItem() as SignInEvent.ShowError
            assertTrue(error.error.offline)
            assertEquals(SignInRetry.SignIn, error.retry)
            assertFalse(vm.state.value.submitting)
            assertFalse(vm.state.value.credentialsError)
            assertEquals("Contraseña12", vm.state.value.password)

            auth.result = Result.success(user)
            vm.onAction(SignInAction.Retry(SignInRetry.SignIn))
            advanceUntilIdle()

            assertEquals(SignInEvent.OpenApp, awaitItem())
        }
        assertEquals(2, auth.emailCalls.size)
    }

    @Test
    fun `demasiados intentos sale el toast de demasiados intentos sin reintentar`() = runTest {
        listOf<Exception>(
            FirebaseTooManyRequestsException("demasiados"),
            FirebaseAuthException("ERROR_TOO_MANY_REQUESTS", "demasiados"),
        ).forEach { failure ->
            auth.result = Result.failure(failure)
            val vm = viewModel()
            vm.fill()

            vm.events.test {
                vm.onAction(SignInAction.Submit)
                advanceUntilIdle()

                val error = awaitItem() as SignInEvent.ShowError
                assertEquals("Demasiados intentos. Espera unos minutos e inténtalo de nuevo.", error.error.message)
                assertNull(error.retry)
                assertFalse(vm.state.value.credentialsError)
            }
        }
    }

    @Test
    fun `una cuenta desactivada y el resto de errores sale el toast generico`() = runTest {
        listOf(
            FirebaseAuthInvalidUserException("ERROR_USER_DISABLED", "desactivada"),
            IllegalStateException("Firebase no devolvió usuario"),
        ).forEach { failure ->
            auth.result = Result.failure(failure)
            val vm = viewModel()
            vm.fill()

            vm.events.test {
                vm.onAction(SignInAction.Submit)
                advanceUntilIdle()

                val error = awaitItem() as SignInEvent.ShowError
                assertEquals(
                    "Ha ocurrido un problema al procesar tu solicitud. Por favor, vuelve a intentarlo más tarde.",
                    error.error.message,
                )
                assertFalse(error.error.offline)
                assertNull(error.retry)
            }
        }
    }

    // Google (LOG-04)

    @Test
    fun `google pide el selector, queda entrando y con el token entra`() = runTest {
        val vm = viewModel()

        vm.events.test {
            vm.onAction(SignInAction.Google)
            assertEquals(SignInEvent.RequestGoogleToken, awaitItem())
            assertTrue(vm.state.value.submitting)

            vm.onAction(SignInAction.GoogleToken(Result.success("google-id-token")))
            advanceUntilIdle()

            assertEquals(SignInEvent.OpenApp, awaitItem())
        }
        assertEquals(listOf("google-id-token"), auth.googleTokens)
    }

    @Test
    fun `google cancelado vuelve al formulario sin error`() = runTest {
        listOf(GetCredentialCancellationException(), CancellationException("la pantalla se fue")).forEach { failure ->
            val vm = viewModel()
            vm.fill()

            vm.events.test {
                vm.onAction(SignInAction.Google)
                assertEquals(SignInEvent.RequestGoogleToken, awaitItem())

                vm.onAction(SignInAction.GoogleToken(Result.failure(failure)))
                advanceUntilIdle()

                assertFalse(vm.state.value.submitting)
                assertFalse(vm.state.value.credentialsError)
                assertTrue(vm.state.value.canSubmit)
                expectNoEvents()
            }
        }
        assertTrue(auth.googleTokens.isEmpty())
    }

    @Test
    fun `si el selector de google falla sale el toast generico`() = runTest {
        val vm = viewModel()

        vm.events.test {
            vm.onAction(SignInAction.Google)
            awaitItem()
            vm.onAction(SignInAction.GoogleToken(Result.failure(NoCredentialException())))
            advanceUntilIdle()

            val error = awaitItem() as SignInEvent.ShowError
            assertFalse(error.error.offline)
            assertNull(error.retry)
            assertFalse(vm.state.value.submitting)
        }
    }

    /** Con Google no hay contraseña que marcar: un token rechazado es un error más. */
    @Test
    fun `google con credencial rechazada sale el toast generico y no marca la contrasena`() = runTest {
        auth.result = Result.failure(firebase("ERROR_INVALID_CREDENTIAL"))
        val vm = viewModel()

        vm.events.test {
            vm.onAction(SignInAction.Google)
            awaitItem()
            vm.onAction(SignInAction.GoogleToken(Result.success("google-id-token")))
            advanceUntilIdle()

            assertTrue(awaitItem() is SignInEvent.ShowError)
            assertFalse(vm.state.value.credentialsError)
        }
    }

    /** «Reintentar» tras un fallo de red con Google repite con el mismo token: no vuelve a abrir el selector. */
    @Test
    fun `google sin conexion reintenta con el mismo token`() = runTest {
        auth.result = Result.failure(FirebaseNetworkException("sin red"))
        val vm = viewModel()

        vm.events.test {
            vm.onAction(SignInAction.Google)
            awaitItem()
            vm.onAction(SignInAction.GoogleToken(Result.success("google-id-token")))
            advanceUntilIdle()
            assertEquals(SignInRetry.SignIn, (awaitItem() as SignInEvent.ShowError).retry)

            auth.result = Result.success(user)
            vm.onAction(SignInAction.Retry(SignInRetry.SignIn))
            advanceUntilIdle()

            assertEquals(SignInEvent.OpenApp, awaitItem())
        }
        assertEquals(listOf("google-id-token", "google-id-token"), auth.googleTokens)
        assertTrue(auth.emailCalls.isEmpty())
    }

    /** Propuesta de LOG-04: una cuenta de Google sin ficha pasa por la hoja de términos (LOG-07.3) antes de la ficha. */
    @Test
    fun `google con una cuenta sin ficha abre la hoja y continuar con las dos casillas va a la ficha`() = runTest {
        login.answers = listOf(inApi(false))
        val vm = viewModel()

        vm.events.test {
            vm.onAction(SignInAction.Google)
            awaitItem()
            vm.onAction(SignInAction.GoogleToken(Result.success("google-id-token")))
            advanceUntilIdle()

            assertTrue(vm.state.value.termsSheet)
            assertFalse(vm.state.value.submitting)
            assertFalse(vm.state.value.consent.accepted)
            expectNoEvents()

            vm.onAction(SignInAction.PrivacyChanged(true))
            vm.onAction(SignInAction.TermsContinue)
            runCurrent()
            expectNoEvents()

            assertFalse(terms.isAccepted("uid"))
            vm.onAction(SignInAction.TermsChanged(true))
            vm.onAction(SignInAction.TermsContinue)
            assertEquals(SignInEvent.OpenCompleteProfile, awaitItem())
        }
        assertFalse(vm.state.value.termsSheet)
        assertEquals(0, auth.signOuts)
        // La ficha no vuelve a pedirlos a esta cuenta.
        assertTrue(terms.isAccepted("uid"))
    }

    /** Con correo la cuenta se creó aceptando los términos en Crear cuenta: directa a la ficha, sin hoja. */
    @Test
    fun `con correo una cuenta sin ficha no pasa por la hoja`() = runTest {
        login.answers = listOf(inApi(false))
        val vm = viewModel()
        vm.fill()

        vm.onAction(SignInAction.Submit)
        advanceUntilIdle()

        assertFalse(vm.state.value.termsSheet)
        // Si no los aceptó en este móvil, los pide la ficha.
        assertFalse(terms.isAccepted("uid"))
    }

    @Test
    fun `cerrar la hoja de terminos cierra la sesion de google y no va a la ficha`() = runTest {
        login.answers = listOf(inApi(false))
        val vm = viewModel()

        vm.events.test {
            vm.onAction(SignInAction.Google)
            awaitItem()
            vm.onAction(SignInAction.GoogleToken(Result.success("google-id-token")))
            advanceUntilIdle()

            vm.onAction(SignInAction.TermsClose)
            runCurrent()
            expectNoEvents()
        }
        assertFalse(vm.state.value.termsSheet)
        assertEquals(1, auth.signOuts)
        assertFalse(terms.isAccepted("uid"))
    }

    /** Si `/login` falló con Google, «Reintentar» que dice «sin ficha» también pasa por la hoja. */
    @Test
    fun `google con login fallido y reintentar sin ficha abre la hoja`() = runTest {
        login.answers = listOf(Result.failure(IOException("sin red")))
        val vm = viewModel()

        vm.events.test {
            vm.onAction(SignInAction.Google)
            awaitItem()
            vm.onAction(SignInAction.GoogleToken(Result.success("google-id-token")))
            advanceUntilIdle()
            assertEquals(SignInRetry.Verify, (awaitItem() as SignInEvent.ShowError).retry)

            login.answers = listOf(inApi(false))
            vm.onAction(SignInAction.Retry(SignInRetry.Verify))
            advanceUntilIdle()
            expectNoEvents()
        }
        assertTrue(vm.state.value.termsSheet)
    }

    @Test
    fun `la hoja de terminos abierta se conserva al recrear la pantalla`() = runTest {
        login.answers = listOf(inApi(false))
        val savedState = SavedStateHandle()
        val vm = viewModel(savedState)
        vm.onAction(SignInAction.Google)
        vm.onAction(SignInAction.GoogleToken(Result.success("google-id-token")))
        advanceUntilIdle()

        assertTrue(viewModel(savedState).state.value.termsSheet)
        vm.onAction(SignInAction.TermsClose)
        assertFalse(viewModel(savedState).state.value.termsSheet)
    }

    @Test
    fun `los enlaces de las casillas abren el texto legal`() {
        val vm = viewModel()

        vm.onAction(SignInAction.OpenLegal(LegalSheet.Terms))
        assertEquals(LegalSheet.Terms, vm.state.value.legalSheet)
        vm.onAction(SignInAction.CloseLegal)
        assertNull(vm.state.value.legalSheet)
    }

    @Test
    fun `un token de google que llega sin haberlo pedido se ignora`() = runTest {
        val vm = viewModel()

        vm.onAction(SignInAction.GoogleToken(Result.success("google-id-token")))
        advanceUntilIdle()

        assertTrue(auth.googleTokens.isEmpty())
        assertFalse(vm.state.value.submitting)
    }

    // Enlaces

    @Test
    fun `olvidado y crear cuenta piden su pantalla`() = runTest {
        val vm = viewModel()

        vm.events.test {
            vm.onAction(SignInAction.ForgotPassword)
            vm.onAction(SignInAction.CreateAccount)

            assertEquals(SignInEvent.OpenRecoverPassword(email = ""), awaitItem())
            assertEquals(SignInEvent.OpenSignUp, awaitItem())
        }
    }

    /** LOG-08.2, propuesta de login.md: «Confirma tu correo» empieza con el correo escrito aquí. */
    @Test
    fun `olvidado lleva el correo escrito`() = runTest {
        val vm = viewModel()
        vm.onAction(SignInAction.EmailChanged("  correodeprueba@gmail.com "))

        vm.events.test {
            vm.onAction(SignInAction.ForgotPassword)

            assertEquals(SignInEvent.OpenRecoverPassword("correodeprueba@gmail.com"), awaitItem())
        }
    }

    // Contraseña cambiada (LOG-08.10)

    @Test
    fun `al llegar de cambiar la contrasena sale el aviso y aceptar lo quita para siempre`() {
        val savedState = SavedStateHandle(mapOf(SignInViewModel.PASSWORD_CHANGED_ARG to true))
        val vm = viewModel(savedState)
        assertTrue(vm.state.value.passwordChanged)

        vm.onAction(SignInAction.DismissPasswordChanged)

        assertFalse(vm.state.value.passwordChanged)
        // Al recrear la pantalla (proceso muerto o giro) ya no vuelve a salir.
        assertFalse(viewModel(savedState).state.value.passwordChanged)
    }

    @Test
    fun `sin venir de cambiar la contrasena no hay aviso`() {
        assertFalse(viewModel().state.value.passwordChanged)
        assertEquals("", viewModel().state.value.email)
    }

    /** Propuesta de LOG-08.10 en login.md: tras cambiarla, el correo de la cuenta ya está escrito. */
    @Test
    fun `al llegar de cambiar la contrasena el correo de la cuenta ya esta escrito`() {
        val savedState = SavedStateHandle(
            mapOf(SignInViewModel.PASSWORD_CHANGED_ARG to true, SignInViewModel.EMAIL_ARG to "correodeprueba@gmail.com"),
        )

        val state = viewModel(savedState).state.value

        assertEquals("correodeprueba@gmail.com", state.email)
        assertFalse(state.canSubmit)
    }

    // Sesión caducada (Login/Flujo 10.4)

    private fun expiredState(google: Boolean = false, returnUid: String = "") = SavedStateHandle(
        mapOf(
            SignInViewModel.EMAIL_ARG to "marcos.vidal@email.com",
            SignInViewModel.SESSION_EXPIRED_ARG to true,
            SignInViewModel.EXPIRED_WITH_GOOGLE_ARG to google,
            SignInViewModel.RETURN_UID_ARG to returnUid,
        ),
    )

    @Test
    fun `con la sesion caducada sale el aviso con el correo ya escrito`() {
        val state = viewModel(expiredState()).state.value

        assertEquals(SessionExpiredNotice.Email, state.sessionExpired)
        assertEquals("marcos.vidal@email.com", state.email)
        assertFalse(state.passwordChanged)
    }

    @Test
    fun `con una cuenta de google el aviso es el de google`() {
        assertEquals(SessionExpiredNotice.Google, viewModel(expiredState(google = true)).state.value.sessionExpired)
    }

    @Test
    fun `sin sesion caducada no hay aviso`() {
        assertNull(viewModel().state.value.sessionExpired)
    }

    @Test
    fun `al volver a entrar con la misma cuenta vuelve a donde estaba y lo de debajo recarga`() = runTest {
        val vm = viewModel(expiredState(returnUid = "uid"))
        vm.onAction(SignInAction.PasswordChanged("Contraseña12"))
        val reloads = mutableListOf<RefreshReason>()
        var metrics = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { refresh.ranking.collect { reloads += it } }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { refresh.profile.collect { reloads += it } }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { refresh.metrics.collect { metrics++ } }
        runCurrent()

        vm.events.test {
            vm.onAction(SignInAction.Submit)
            advanceUntilIdle()
            assertEquals(SignInEvent.ReturnToApp, awaitItem())
        }
        advanceUntilIdle()
        assertEquals(listOf(RefreshReason.Units, RefreshReason.Units), reloads)
        assertEquals(1, metrics)
    }

    @Test
    fun `con otra cuenta no recarga nada (la pila se limpia)`() = runTest {
        val vm = viewModel(expiredState(returnUid = "otra"))
        vm.onAction(SignInAction.PasswordChanged("Contraseña12"))
        val reloads = mutableListOf<RefreshReason>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { refresh.ranking.collect { reloads += it } }
        runCurrent()

        vm.onAction(SignInAction.Submit)
        advanceUntilIdle()

        assertTrue(reloads.isEmpty())
    }

    /** Tras la muerte del proceso con el Toast de `/login` fallido: la cuenta es la de la sesión de Firebase abierta. */
    @Test
    fun `tras la muerte del proceso reintentar login con la misma cuenta vuelve a donde estaba`() = runTest {
        auth.current = user
        val vm = viewModel(expiredState(returnUid = "uid"))

        vm.events.test {
            vm.onAction(SignInAction.Retry(SignInRetry.Verify))
            advanceUntilIdle()
            assertEquals(SignInEvent.ReturnToApp, awaitItem())
        }
    }

    @Test
    fun `con otra cuenta entra en la app desde el principio`() = runTest {
        val vm = viewModel(expiredState(returnUid = "otra"))
        vm.onAction(SignInAction.PasswordChanged("Contraseña12"))

        vm.events.test {
            vm.onAction(SignInAction.Submit)
            advanceUntilIdle()
            assertEquals(SignInEvent.OpenApp, awaitItem())
        }
    }

    /** Al abrir la app con la sesión caducada no hay pantalla a la que volver. */
    @Test
    fun `desde el arranque entra en la app como siempre`() = runTest {
        val vm = viewModel(expiredState())
        vm.onAction(SignInAction.PasswordChanged("Contraseña12"))

        vm.events.test {
            vm.onAction(SignInAction.Submit)
            advanceUntilIdle()
            assertEquals(SignInEvent.OpenApp, awaitItem())
        }
    }

    /** Flujo crítico: si `/login` falla al volver, no se asume nada y se queda con el Toast que repite solo `/login`. */
    @Test
    fun `si login falla al volver a entrar se queda y no vuelve a la app`() = runTest {
        login.answers = listOf(Result.failure(IOException("sin red")))
        val vm = viewModel(expiredState(returnUid = "uid"))
        vm.onAction(SignInAction.PasswordChanged("Contraseña12"))

        vm.events.test {
            vm.onAction(SignInAction.Submit)
            advanceUntilIdle()
            val error = awaitItem() as SignInEvent.ShowError
            assertEquals(SignInRetry.Verify, error.retry)

            login.answers = listOf(inApi(true))
            vm.onAction(SignInAction.Retry(SignInRetry.Verify))
            advanceUntilIdle()
            assertEquals(SignInEvent.ReturnToApp, awaitItem())
        }
    }
}
