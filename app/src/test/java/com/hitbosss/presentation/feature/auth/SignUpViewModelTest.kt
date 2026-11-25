package com.hitbosss.presentation.feature.auth

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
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
 * Crear cuenta (LOG-05.2–05.5) y con Google (LOG-07.2–07.4) con un [AuthRepository] falso: el botón solo con el
 * formulario válido (B45), la validación en vivo (correo, reglas de LOG-05.4, que coincidan), cada error de Firebase
 * (correo que no se puede usar sin decir si existe, hueco 7; contraseña débil; sin conexión; demasiados intentos), la
 * doble capa de la auth (`GET /login` falla → nunca a la ficha; no se vuelve a crear la cuenta) y la hoja de términos
 * de Google. Robolectric: las excepciones de Firebase y los textos necesitan Android.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class SignUpViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val user = AuthUser(uid = "uid", email = EMAIL, displayName = null, photoUrl = null)

    private class FakeAuth(var result: Result<AuthUser>) : AuthRepository {
        val created = mutableListOf<Pair<String, String>>()
        val googleTokens = mutableListOf<String>()
        var signOuts = 0
        var gate: CompletableDeferred<Unit>? = null

        /** La sesión abierta en Firebase (solo la miran tras la muerte del proceso). */
        var current: AuthUser? = null

        override fun currentUser(): AuthUser? = current
        override suspend fun createUserWithEmailPassword(email: String, password: String): Result<AuthUser> {
            created += email to password
            gate?.await()
            return result
        }
        override suspend fun signInWithGoogle(googleIdToken: String): Result<AuthUser> {
            googleTokens += googleIdToken
            gate?.await()
            return result
        }
        override fun signOut() {
            signOuts++
        }
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun sendPasswordReset(email: String) = error("no usado")
        override suspend fun confirmPasswordReset(code: String, newPassword: String) = error("no usado")
        override suspend fun verifyPasswordResetCode(code: String) = error("no usado")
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

    private val terms = FakeTerms()

    private val auth = FakeAuth(Result.success(user))

    /** Una cuenta recién creada: `/login` dice que no está en el API. */
    private val login = FakeLogin(listOf(inApi(false)))

    private fun viewModel(savedState: SavedStateHandle = SavedStateHandle()) =
        SignUpViewModel(auth, ResolvePostLoginUseCase(login), terms, context, savedState)

    private fun SignUpViewModel.fill(
        email: String = EMAIL,
        password: String = PASSWORD,
        confirmation: String = password,
        accept: Boolean = true,
    ) {
        onAction(SignUpAction.EmailChanged(email))
        onAction(SignUpAction.PasswordChanged(password))
        onAction(SignUpAction.ConfirmationChanged(confirmation))
        onAction(SignUpAction.PrivacyChanged(accept))
        onAction(SignUpAction.TermsChanged(accept))
    }

    // Formulario (B45) y validación en vivo

    @Test
    fun `el boton solo se activa con correo, contrasena valida, que coincidan y las dos casillas`() {
        val vm = viewModel()
        assertFalse(vm.state.value.canSubmit)

        vm.fill()
        assertTrue(vm.state.value.canSubmit)

        vm.onAction(SignUpAction.EmailChanged("correodeprueba@gmail"))
        assertFalse("correo sin formato", vm.state.value.canSubmit)
        vm.onAction(SignUpAction.EmailChanged(EMAIL))

        vm.onAction(SignUpAction.PasswordChanged("Contraseña12"))
        vm.onAction(SignUpAction.ConfirmationChanged("Contraseña12"))
        assertFalse("sin carácter especial", vm.state.value.canSubmit)
        vm.onAction(SignUpAction.PasswordChanged(PASSWORD))
        assertFalse("no coinciden", vm.state.value.canSubmit)
        vm.onAction(SignUpAction.ConfirmationChanged(PASSWORD))
        assertTrue(vm.state.value.canSubmit)

        vm.onAction(SignUpAction.PrivacyChanged(false))
        assertFalse("sin la política", vm.state.value.canSubmit)
        vm.onAction(SignUpAction.PrivacyChanged(true))
        vm.onAction(SignUpAction.TermsChanged(false))
        assertFalse("sin los términos", vm.state.value.canSubmit)
    }

    @Test
    fun `mientras se escribe no hay errores, solo la ayuda`() {
        val vm = viewModel()
        vm.fill(email = "laser", password = "abc", confirmation = "x")

        assertNull(vm.state.value.emailError)
        assertEquals(PasswordFeedback.Hint, vm.state.value.passwordFeedback)
        assertFalse(vm.state.value.mismatch)
    }

    @Test
    fun `al salir del correo con algo que no es un correo sale el error y se quita al corregirlo`() {
        val vm = viewModel()
        vm.onAction(SignUpAction.FieldLeft(SignUpField.Email))
        assertNull("vacío no es un error", vm.state.value.emailError)

        vm.onAction(SignUpAction.EmailChanged("correodeprueba@gmail"))
        vm.onAction(SignUpAction.FieldLeft(SignUpField.Email))
        assertEquals(SignUpEmailError.Invalid, vm.state.value.emailError)

        vm.onAction(SignUpAction.EmailChanged(EMAIL))
        assertNull(vm.state.value.emailError)
    }

    /** LOG-05.4: la lista sale al salir del campo y desde entonces sigue cada tecla; cuando cumple todo, vuelve la ayuda. */
    @Test
    fun `al salir de la contrasena sin cumplir sale la lista, que se actualiza en vivo`() {
        val vm = viewModel()
        vm.onAction(SignUpAction.PasswordChanged("Contraseña12"))
        vm.onAction(SignUpAction.FieldLeft(SignUpField.Password))

        assertEquals(
            PasswordFeedback.Requirements(
                setOf(PasswordRequirement.Length, PasswordRequirement.Case, PasswordRequirement.Number),
            ),
            vm.state.value.passwordFeedback,
        )

        vm.onAction(SignUpAction.PasswordChanged("contraseña"))
        assertEquals(
            PasswordFeedback.Requirements(setOf(PasswordRequirement.Length)),
            vm.state.value.passwordFeedback,
        )

        vm.onAction(SignUpAction.PasswordChanged(PASSWORD))
        assertEquals(PasswordFeedback.Hint, vm.state.value.passwordFeedback)
    }

    @Test
    fun `no coinciden al salir de la confirmacion o al escribir tanto como la contrasena`() {
        val vm = viewModel()
        vm.onAction(SignUpAction.PasswordChanged(PASSWORD))
        vm.onAction(SignUpAction.ConfirmationChanged("Contra"))
        assertFalse(vm.state.value.mismatch)

        vm.onAction(SignUpAction.FieldLeft(SignUpField.Confirmation))
        assertTrue(vm.state.value.mismatch)

        vm.onAction(SignUpAction.ConfirmationChanged(PASSWORD))
        assertFalse(vm.state.value.mismatch)

        val other = viewModel()
        other.onAction(SignUpAction.PasswordChanged(PASSWORD))
        other.onAction(SignUpAction.ConfirmationChanged("Contraseña12?"))
        assertTrue(other.state.value.mismatch)
    }

    /** «Hecho» en el teclado con el formulario a medias: enseña lo que falla y no llama a Firebase. */
    @Test
    fun `enviar con el formulario invalido ensena los errores sin llamar a firebase`() = runTest {
        val vm = viewModel()
        vm.fill(email = "laser", password = "Contraseña12", confirmation = "Contra")

        vm.events.test {
            vm.onAction(SignUpAction.Submit)
            advanceUntilIdle()
            expectNoEvents()
        }
        assertEquals(SignUpEmailError.Invalid, vm.state.value.emailError)
        assertTrue(vm.state.value.passwordFeedback is PasswordFeedback.Requirements)
        assertTrue(vm.state.value.mismatch)
        assertTrue(auth.created.isEmpty())
    }

    // Crear la cuenta y la doble capa

    /** LOG-05.5: al crear la cuenta se pasa a Configurar perfil. */
    @Test
    fun `crear la cuenta lleva a la ficha con el correo sin espacios`() = runTest {
        val vm = viewModel()
        vm.fill(email = "  $EMAIL ")

        vm.events.test {
            vm.onAction(SignUpAction.Submit)
            advanceUntilIdle()

            assertEquals(SignUpEvent.OpenCompleteProfile, awaitItem())
        }
        assertEquals(listOf(EMAIL to PASSWORD), auth.created)
        // ResolvePostLoginUseCase pregunta otra vez a 1 s antes de mandar a la ficha.
        assertEquals(2, login.calls)
        assertEquals(0, auth.signOuts)
        // Las dos casillas estaban marcadas: la ficha no vuelve a pedir los términos a esta cuenta.
        assertTrue(terms.isAccepted("uid"))
    }

    @Test
    fun `si la cuenta ya tenia ficha entra en la app`() = runTest {
        login.answers = listOf(inApi(true))
        val vm = viewModel()
        vm.fill()

        vm.events.test {
            vm.onAction(SignUpAction.Submit)
            advanceUntilIdle()

            assertEquals(SignUpEvent.OpenApp, awaitItem())
        }
    }

    @Test
    fun `creando bloquea un segundo envio y las ediciones y el boton gira`() = runTest {
        auth.gate = CompletableDeferred()
        val vm = viewModel()
        vm.fill()

        vm.events.test {
            vm.onAction(SignUpAction.Submit)
            runCurrent()
            assertTrue(vm.state.value.submitting)
            assertFalse(vm.state.value.canSubmit)

            vm.onAction(SignUpAction.Submit)
            vm.onAction(SignUpAction.EmailChanged("otro@email.com"))
            vm.onAction(SignUpAction.PrivacyChanged(false))
            vm.onAction(SignUpAction.Google)
            vm.onAction(SignUpAction.SignIn)
            runCurrent()
            assertEquals(EMAIL, vm.state.value.email)
            assertTrue(vm.state.value.consent.privacy)

            auth.gate!!.complete(Unit)
            advanceUntilIdle()

            assertEquals(SignUpEvent.OpenCompleteProfile, awaitItem())
            expectNoEvents()
        }
        assertEquals(1, auth.created.size)
        assertTrue(auth.googleTokens.isEmpty())
    }

    /** Flujo crítico (ADR 002): si `/login` falla no se asume «no registrado», y la cuenta ya creada no se vuelve a crear. */
    @Test
    fun `si login falla no va a la ficha, reintentar repite solo login y enviar otra vez no crea otra cuenta`() = runTest {
        login.answers = listOf(Result.failure(IllegalStateException("GET /login sin isUserInApi")))
        val vm = viewModel()
        vm.fill()

        vm.events.test {
            vm.onAction(SignUpAction.Submit)
            advanceUntilIdle()

            val error = awaitItem() as SignUpEvent.ShowError
            assertEquals("No se pudo verificar tu cuenta. Inténtalo de nuevo.", error.error.message)
            assertEquals(SignUpRetry.Verify, error.retry)
            assertFalse(vm.state.value.submitting)
            expectNoEvents()

            // El Toast ya se fue: «Crear cuenta» otra vez solo vuelve a preguntar a /login.
            vm.onAction(SignUpAction.Submit)
            advanceUntilIdle()
            assertEquals(SignUpRetry.Verify, (awaitItem() as SignUpEvent.ShowError).retry)

            login.answers = listOf(inApi(false))
            vm.onAction(SignUpAction.Retry(SignUpRetry.Verify))
            runCurrent()
            assertTrue(vm.state.value.submitting)
            advanceUntilIdle()

            assertEquals(SignUpEvent.OpenCompleteProfile, awaitItem())
        }
        assertEquals(1, auth.created.size)
    }

    @Test
    fun `si login falla sin conexion el toast es el de sin conexion`() = runTest {
        login.answers = listOf(Result.failure(IOException("sin red")))
        val vm = viewModel()
        vm.fill()

        vm.events.test {
            vm.onAction(SignUpAction.Submit)
            advanceUntilIdle()

            val error = awaitItem() as SignUpEvent.ShowError
            assertTrue(error.error.offline)
            assertEquals(SignUpRetry.Verify, error.retry)
        }
    }

    // Errores de Firebase

    /** Hueco 7 (LOG-05.3): el mismo aviso si el correo ya tiene cuenta o Firebase no lo acepta, sin decir cuál. */
    @Test
    fun `un correo ya usado o no valido para firebase sale bajo el correo sin decir si existe`() = runTest {
        listOf(
            FirebaseAuthUserCollisionException("ERROR_EMAIL_ALREADY_IN_USE", "en uso"),
            FirebaseAuthInvalidCredentialsException("ERROR_INVALID_EMAIL", "formato"),
        ).forEach { failure ->
            auth.result = Result.failure(failure)
            val vm = viewModel()
            vm.fill()

            vm.events.test {
                vm.onAction(SignUpAction.Submit)
                advanceUntilIdle()
                expectNoEvents()
            }
            assertEquals(failure.errorCode, SignUpEmailError.Rejected, vm.state.value.emailError)
            assertFalse(vm.state.value.submitting)
            assertFalse("hay que corregirlo o probar con otro", vm.state.value.canSubmit)
            assertEquals(PASSWORD, vm.state.value.password)

            vm.onAction(SignUpAction.EmailChanged("correonuevo@gmail.com"))
            assertNull(vm.state.value.emailError)
            assertTrue(vm.state.value.canSubmit)
        }
        assertEquals(0, login.calls)
    }

    @Test
    fun `una contrasena que firebase rechaza por debil sale bajo la contrasena y se quita al cambiarla`() = runTest {
        auth.result = Result.failure(FirebaseAuthWeakPasswordException("ERROR_WEAK_PASSWORD", "débil", "política"))
        val vm = viewModel()
        vm.fill()

        vm.onAction(SignUpAction.Submit)
        advanceUntilIdle()

        assertEquals(PasswordFeedback.Rejected, vm.state.value.passwordFeedback)
        assertFalse(vm.state.value.canSubmit)
        vm.onAction(SignUpAction.PasswordChanged("Contraseña12!!"))
        assertEquals(PasswordFeedback.Hint, vm.state.value.passwordFeedback)
    }

    /** Como LOG-02.B: Toast «Sin conexión…» con «Reintentar», que vuelve a enviar lo escrito. */
    @Test
    fun `sin conexion sale el toast con reintentar que vuelve a enviar`() = runTest {
        auth.result = Result.failure(FirebaseNetworkException("sin red"))
        val vm = viewModel()
        vm.fill()

        vm.events.test {
            vm.onAction(SignUpAction.Submit)
            advanceUntilIdle()

            val error = awaitItem() as SignUpEvent.ShowError
            assertTrue(error.error.offline)
            assertEquals(SignUpRetry.SignUp, error.retry)
            assertNull(vm.state.value.emailError)

            auth.result = Result.success(user)
            vm.onAction(SignUpAction.Retry(SignUpRetry.SignUp))
            advanceUntilIdle()

            assertEquals(SignUpEvent.OpenCompleteProfile, awaitItem())
        }
        assertEquals(2, auth.created.size)
    }

    @Test
    fun `demasiados intentos y el resto de errores salen en un toast sin reintentar`() = runTest {
        listOf(
            FirebaseTooManyRequestsException("demasiados") to "Demasiados intentos. Espera unos minutos e inténtalo de nuevo.",
            IllegalStateException("Firebase no devolvió usuario") to
                "Ha ocurrido un problema al procesar tu solicitud. Por favor, vuelve a intentarlo más tarde.",
        ).forEach { (failure, message) ->
            auth.result = Result.failure(failure)
            val vm = viewModel()
            vm.fill()

            vm.events.test {
                vm.onAction(SignUpAction.Submit)
                advanceUntilIdle()

                val error = awaitItem() as SignUpEvent.ShowError
                assertEquals(message, error.error.message)
                assertNull(error.retry)
                assertNull(vm.state.value.emailError)
            }
        }
    }

    // Google y la hoja de términos (LOG-07)

    @Test
    fun `google con una cuenta que ya tiene ficha entra en la app sin hoja`() = runTest {
        login.answers = listOf(inApi(true))
        val vm = viewModel()

        vm.events.test {
            vm.onAction(SignUpAction.Google)
            assertEquals(SignUpEvent.RequestGoogleToken, awaitItem())
            assertTrue(vm.state.value.submitting)

            vm.onAction(SignUpAction.GoogleToken(Result.success("google-id-token")))
            advanceUntilIdle()

            assertEquals(SignUpEvent.OpenApp, awaitItem())
        }
        assertFalse(vm.state.value.termsSheet)
        assertEquals(listOf("google-id-token"), auth.googleTokens)
    }

    /** LOG-07.3/07.4: sin ficha, la hoja; «Continuar» solo con las dos casillas (B45) y sigue en la ficha. */
    @Test
    fun `google sin ficha abre la hoja y continuar con las dos casillas va a la ficha`() = runTest {
        val vm = viewModel()

        vm.events.test {
            vm.onAction(SignUpAction.Google)
            awaitItem()
            vm.onAction(SignUpAction.GoogleToken(Result.success("google-id-token")))
            advanceUntilIdle()

            assertTrue(vm.state.value.termsSheet)
            assertFalse(vm.state.value.submitting)
            expectNoEvents()

            vm.onAction(SignUpAction.TermsContinue)
            vm.onAction(SignUpAction.PrivacyChanged(true))
            vm.onAction(SignUpAction.TermsContinue)
            runCurrent()
            expectNoEvents()

            assertFalse(terms.isAccepted("uid"))
            vm.onAction(SignUpAction.TermsChanged(true))
            vm.onAction(SignUpAction.TermsContinue)

            assertEquals(SignUpEvent.OpenCompleteProfile, awaitItem())
        }
        assertFalse(vm.state.value.termsSheet)
        assertEquals(0, auth.signOuts)
        assertTrue(terms.isAccepted("uid"))
    }

    /** Las casillas del formulario y las de la hoja son las mismas: si ya estaban marcadas, la hoja sale marcada. */
    @Test
    fun `si las casillas del formulario ya estaban marcadas la hoja sale con ellas marcadas`() = runTest {
        val vm = viewModel()
        vm.onAction(SignUpAction.PrivacyChanged(true))
        vm.onAction(SignUpAction.TermsChanged(true))

        vm.onAction(SignUpAction.Google)
        vm.onAction(SignUpAction.GoogleToken(Result.success("google-id-token")))
        advanceUntilIdle()

        assertTrue(vm.state.value.termsSheet)
        assertTrue(vm.state.value.consent.accepted)
    }

    /** «Cerrar» (o atrás, o deslizar): sin aceptar no se sigue; se cierra la sesión de Google para no dejarla a medias. */
    @Test
    fun `cerrar la hoja cierra la sesion de google y deja la pantalla como estaba`() = runTest {
        val vm = viewModel()
        vm.onAction(SignUpAction.EmailChanged(EMAIL))

        vm.events.test {
            vm.onAction(SignUpAction.Google)
            awaitItem()
            vm.onAction(SignUpAction.GoogleToken(Result.success("google-id-token")))
            advanceUntilIdle()

            vm.onAction(SignUpAction.TermsClose)
            runCurrent()
            expectNoEvents()
        }
        assertFalse(vm.state.value.termsSheet)
        assertEquals(1, auth.signOuts)
        assertEquals(EMAIL, vm.state.value.email)
        assertTrue(auth.created.isEmpty())
        assertFalse(terms.isAccepted("uid"))
    }

    /** Si el proceso muere con la hoja abierta (la sesión de Google sigue en Firebase), la hoja vuelve. */
    @Test
    fun `la hoja abierta se conserva al recrear la pantalla`() = runTest {
        val savedState = SavedStateHandle()
        val vm = viewModel(savedState)
        vm.onAction(SignUpAction.Google)
        vm.onAction(SignUpAction.GoogleToken(Result.success("google-id-token")))
        advanceUntilIdle()
        assertTrue(vm.state.value.termsSheet)

        assertTrue(viewModel(savedState).state.value.termsSheet)

        vm.onAction(SignUpAction.TermsClose)
        assertFalse(viewModel(savedState).state.value.termsSheet)
    }

    /** Con la hoja restaurada tras la muerte del proceso, la aceptación es de la cuenta de la sesión abierta. */
    @Test
    fun `continuar en la hoja restaurada recuerda la aceptacion de la sesion abierta`() = runTest {
        val savedState = SavedStateHandle()
        val vm = viewModel(savedState)
        vm.onAction(SignUpAction.Google)
        vm.onAction(SignUpAction.GoogleToken(Result.success("google-id-token")))
        advanceUntilIdle()
        auth.current = user

        val restored = viewModel(savedState)
        restored.onAction(SignUpAction.PrivacyChanged(true))
        restored.onAction(SignUpAction.TermsChanged(true))
        restored.onAction(SignUpAction.TermsContinue)

        assertTrue(terms.isAccepted("uid"))
    }

    @Test
    fun `google cancelado vuelve al formulario sin error`() = runTest {
        val vm = viewModel()
        vm.fill()

        vm.events.test {
            vm.onAction(SignUpAction.Google)
            awaitItem()
            vm.onAction(SignUpAction.GoogleToken(Result.failure(GetCredentialCancellationException())))
            advanceUntilIdle()

            assertFalse(vm.state.value.submitting)
            assertTrue(vm.state.value.canSubmit)
            expectNoEvents()
        }
        assertTrue(auth.googleTokens.isEmpty())
    }

    /** Con Google no hay correo ni contraseña donde ponerlo: un error de Firebase es un Toast. */
    @Test
    fun `google con un error de firebase sale en un toast y no marca el formulario`() = runTest {
        auth.result = Result.failure(FirebaseAuthInvalidCredentialsException("ERROR_INVALID_CREDENTIAL", "token"))
        val vm = viewModel()

        vm.events.test {
            vm.onAction(SignUpAction.Google)
            awaitItem()
            vm.onAction(SignUpAction.GoogleToken(Result.success("google-id-token")))
            advanceUntilIdle()

            assertNull((awaitItem() as SignUpEvent.ShowError).retry)
        }
        assertNull(vm.state.value.emailError)
        assertFalse(vm.state.value.termsSheet)
    }

    @Test
    fun `google sin conexion reintenta con el mismo token`() = runTest {
        auth.result = Result.failure(FirebaseNetworkException("sin red"))
        val vm = viewModel()

        vm.events.test {
            vm.onAction(SignUpAction.Google)
            awaitItem()
            vm.onAction(SignUpAction.GoogleToken(Result.success("google-id-token")))
            advanceUntilIdle()
            assertEquals(SignUpRetry.SignUp, (awaitItem() as SignUpEvent.ShowError).retry)

            auth.result = Result.success(user)
            vm.onAction(SignUpAction.Retry(SignUpRetry.SignUp))
            advanceUntilIdle()

            assertTrue(vm.state.value.termsSheet)
        }
        assertEquals(listOf("google-id-token", "google-id-token"), auth.googleTokens)
        assertTrue(auth.created.isEmpty())
    }

    // Enlaces

    @Test
    fun `iniciar sesion y los textos legales`() = runTest {
        val vm = viewModel()

        vm.events.test {
            vm.onAction(SignUpAction.SignIn)
            assertEquals(SignUpEvent.OpenSignIn, awaitItem())
        }
        vm.onAction(SignUpAction.OpenLegal(LegalSheet.Privacy))
        assertEquals(LegalSheet.Privacy, vm.state.value.legalSheet)
        vm.onAction(SignUpAction.CloseLegal)
        assertNull(vm.state.value.legalSheet)
    }

    private companion object {
        const val EMAIL = "correonuevo@gmail.com"

        /** «Contraseña12» (LOG-05.4) con el carácter especial que le falta. */
        const val PASSWORD = "Contraseña12!"
    }
}
