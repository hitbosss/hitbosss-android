package com.hitbosss.presentation.feature.auth

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.TermsRepository
import com.hitbosss.domain.usecase.PostLoginDestination
import com.hitbosss.domain.usecase.ResolvePostLoginUseCase
import com.hitbosss.presentation.feature.legal.LegalSheet
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** El error bajo el correo de Crear cuenta. */
enum class SignUpEmailError {
    /** Sin forma de correo, al salir del campo: «El correo no es válido». */
    Invalid,

    /** LOG-05.3: Firebase no lo acepta (ya tiene cuenta o formato): «No hemos podido usar este correo. Prueba con otro.». */
    Rejected,
}

/**
 * Lo que pinta Crear cuenta (login.md LOG-05.2–05.5 y la hoja de LOG-07.3/07.4).
 *
 * @param emailChecked / [passwordChecked] / [confirmationChecked] el usuario ya salió de ese campo con algo escrito (o
 *   intentó enviar): desde entonces sus errores se enseñan y siguen cada tecla (validación en vivo).
 * @param emailRejected / [passwordRejected] Firebase rechazó el correo (LOG-05.3) o la contraseña (débil): hay que
 *   cambiarlos para volver a enviar; se quitan al editarlos.
 * @param submitting creando la cuenta (Firebase y `GET /login`) o con el selector de Google abierto: el botón gira y lo
 *   demás no responde.
 * @param termsSheet la hoja «Términos y condiciones» tras entrar con Google con una cuenta sin ficha. Sus casillas son
 *   las del formulario ([consent]).
 * @param legalSheet el texto legal abierto desde un enlace de las casillas; `null` = ninguno.
 */
data class SignUpUiState(
    val email: String = "",
    val password: String = "",
    val confirmation: String = "",
    val consent: TermsConsent = TermsConsent(),
    val emailChecked: Boolean = false,
    val passwordChecked: Boolean = false,
    val confirmationChecked: Boolean = false,
    val emailRejected: Boolean = false,
    val passwordRejected: Boolean = false,
    val submitting: Boolean = false,
    val termsSheet: Boolean = false,
    val legalSheet: LegalSheet? = null,
) {
    val emailError: SignUpEmailError?
        get() = when {
            emailRejected -> SignUpEmailError.Rejected
            showsInvalidEmail(email, emailChecked) -> SignUpEmailError.Invalid
            else -> null
        }

    /** La ayuda, o el error y la lista de requisitos (LOG-05.4). */
    val passwordFeedback: PasswordFeedback get() = passwordFeedback(password, passwordChecked, passwordRejected)

    /** «Las contraseñas no coinciden» bajo la confirmación. */
    val mismatch: Boolean get() = showsMismatch(password, confirmation, confirmationChecked)

    /**
     * B45: el botón solo se activa con el formulario válido: correo con forma de correo (y no rechazado), contraseña con
     * las reglas de LOG-05.4 (y no rechazada), la confirmación igual y las dos casillas marcadas.
     */
    val canSubmit: Boolean
        get() = !submitting && email.isPlausibleEmail() && !emailRejected && isValidPassword(password) &&
            !passwordRejected && confirmation == password && consent.accepted
}

/** Los campos de texto de Crear cuenta (para «salir del campo»). */
enum class SignUpField { Email, Password, Confirmation }

/** Lo que hace el usuario en Crear cuenta. */
sealed interface SignUpAction {
    data class EmailChanged(val value: String) : SignUpAction
    data class PasswordChanged(val value: String) : SignUpAction
    data class ConfirmationChanged(val value: String) : SignUpAction

    /** El campo pierde el foco (validación en vivo a partir de entonces). */
    data class FieldLeft(val field: SignUpField) : SignUpAction

    /** Las casillas (en el formulario o en la hoja de términos: son las mismas). */
    data class PrivacyChanged(val accepted: Boolean) : SignUpAction
    data class TermsChanged(val accepted: Boolean) : SignUpAction

    /** Un enlace a un texto legal de las casillas. */
    data class OpenLegal(val sheet: LegalSheet) : SignUpAction
    data object CloseLegal : SignUpAction

    /** «Crear cuenta» (o «Hecho» en el teclado de la confirmación). */
    data object Submit : SignUpAction

    /** «Registrarse con Google» (LOG-07.2). */
    data object Google : SignUpAction

    /** Lo que devolvió el selector de cuentas de Google: el ID token, o el fallo (cancelado incluido). */
    data class GoogleToken(val result: Result<String>) : SignUpAction

    /** «Iniciar sesión» del pie. */
    data object SignIn : SignUpAction

    /** «Reintentar» del Toast de error. */
    data class Retry(val what: SignUpRetry) : SignUpAction

    /** «Continuar» de la hoja de términos: a la ficha (solo con las dos casillas, B45). */
    data object TermsContinue : SignUpAction

    /** «Cerrar» la hoja de términos (o atrás, tocar fuera, deslizar): sin aceptar no se sigue. */
    data object TermsClose : SignUpAction

    /** Flecha de la cabecera: la resuelve la `Route` (vuelve atrás), no el ViewModel. */
    data object Back : SignUpAction
}

/** Lo que repite el «Reintentar» de un Toast de error. */
enum class SignUpRetry {
    /** Vuelve a enviar: crear la cuenta con lo escrito, o el mismo acceso con Google. */
    SignUp,

    /** Repite solo `GET /login`: la cuenta de Firebase ya está hecha y falló la segunda capa. */
    Verify,
}

/** Lo de un solo uso que pide Crear cuenta. */
sealed interface SignUpEvent {
    /** La cuenta ya tenía ficha (Google con una cuenta registrada): a la app. */
    data object OpenApp : SignUpEvent

    /** Cuenta creada (o de Google, tras aceptar los términos): a la ficha (LOG-05.5, LOG-07.4). */
    data object OpenCompleteProfile : SignUpEvent

    /** «Iniciar sesión» (LOG-02.2). */
    data object OpenSignIn : SignUpEvent

    /** Abrir el selector de cuentas de Google (Credential Manager, en la `Route`: necesita la actividad). */
    data object RequestGoogleToken : SignUpEvent

    /** Toast de error (sin conexión, demasiados intentos, el resto, `/login`); con [retry], «Reintentar». */
    data class ShowError(val error: UiError, val retry: SignUpRetry?) : SignUpEvent
}

/**
 * Crear cuenta con correo y contraseña o con Google (login.md LOG-05 y LOG-07) y la decisión de después, la doble capa
 * de la auth (flujo crítico, ADR 002): Firebase (`createUserWithEmailPassword` o Google) y luego `GET /login` con
 * [ResolvePostLoginUseCase]: a la ficha solo con un «no registrado» explícito (con Google, tras la hoja de términos), a
 * la app si ya tenía ficha y, si `/login` falla, se queda con un Toast que repite solo `/login`; nunca se asume «no
 * registrado». Con la cuenta de Firebase ya creada, «Crear cuenta» tampoco la vuelve a crear: solo pregunta a `/login`.
 *
 * Validación en vivo (propuesta de login.md): cada campo enseña su error al salir de él con algo escrito y desde
 * entonces lo sigue con cada tecla; «Hecho» con el formulario a medias los enseña todos. Errores de Firebase
 * ([toSignUpFailure]): el correo ya usado o no aceptado sale bajo el correo sin decir cuál de los dos es (hueco 7); la
 * contraseña débil, bajo la contraseña; sin conexión, Toast con «Reintentar» que vuelve a enviar; demasiados intentos
 * y el resto, Toast sin acción. Google cancelado: nada.
 *
 * Hoja de términos (LOG-07.3): «Continuar» con las dos casillas lleva a la ficha; «Cerrar» cierra la sesión de Google
 * (sin aceptar no se sigue ni queda una sesión a medias). Abierta, sobrevive a la muerte del proceso. La aceptación se
 * recuerda por cuenta ([TermsRepository]) al crear la cuenta con correo (las casillas ya marcadas) y al «Continuar» de la
 * hoja: si falta, la ficha vuelve a pedirla (un arranque en frío con la hoja abierta).
 */
@HiltViewModel
class SignUpViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val resolvePostLogin: ResolvePostLoginUseCase,
    private val termsRepository: TermsRepository,
    @ApplicationContext private val context: Context,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(SignUpUiState(termsSheet = savedStateHandle[TERMS_SHEET_KEY] ?: false))
    val state: StateFlow<SignUpUiState> = _state.asStateFlow()

    private val _events = Channel<SignUpEvent>(Channel.BUFFERED)
    val events: Flow<SignUpEvent> = _events.receiveAsFlow()

    /** Cómo fue el último intento con Firebase, para que «Reintentar» lo repita igual. */
    private sealed interface Attempt {
        data object Email : Attempt

        /** El token ya elegido: reintentar no vuelve a abrir el selector. */
        class Google(val idToken: String) : Attempt
    }

    private var lastAttempt: Attempt? = null

    /** La sesión de Firebase que abrió esta pantalla (`null` = ninguna): con correo, la cuenta ya está creada. */
    private var session: Attempt? = null

    /** La cuenta de esa sesión (para recordar que aceptó los términos). */
    private var sessionUid: String? = null

    /** El selector de Google está abierto (se pidió y aún no ha contestado). */
    private var awaitingGoogle = false

    fun onAction(action: SignUpAction) {
        val busy = _state.value.submitting
        when (action) {
            is SignUpAction.EmailChanged ->
                if (!busy) _state.update { it.copy(email = action.value, emailRejected = false) }
            is SignUpAction.PasswordChanged ->
                if (!busy) _state.update { it.copy(password = action.value, passwordRejected = false) }
            is SignUpAction.ConfirmationChanged -> if (!busy) _state.update { it.copy(confirmation = action.value) }
            is SignUpAction.FieldLeft -> _state.update { it.checked(action.field) }
            is SignUpAction.PrivacyChanged ->
                if (!busy) _state.update { it.copy(consent = it.consent.copy(privacy = action.accepted)) }
            is SignUpAction.TermsChanged ->
                if (!busy) _state.update { it.copy(consent = it.consent.copy(terms = action.accepted)) }
            is SignUpAction.OpenLegal -> if (!busy) _state.update { it.copy(legalSheet = action.sheet) }
            SignUpAction.CloseLegal -> _state.update { it.copy(legalSheet = null) }
            SignUpAction.Submit -> if (!busy) submit()
            SignUpAction.Google -> if (!busy) requestGoogle()
            is SignUpAction.GoogleToken -> onGoogleToken(action.result)
            SignUpAction.SignIn -> if (!busy) _events.trySend(SignUpEvent.OpenSignIn)
            is SignUpAction.Retry -> if (!busy) retry(action.what)
            SignUpAction.TermsContinue -> if (_state.value.termsSheet && _state.value.consent.accepted) {
                // Tras la muerte del proceso (hoja restaurada) la cuenta es la de la sesión abierta.
                (sessionUid ?: authRepository.currentUser()?.uid)?.let(termsRepository::accept)
                closeTermsSheet()
                _events.trySend(SignUpEvent.OpenCompleteProfile)
            }
            SignUpAction.TermsClose -> if (_state.value.termsSheet) {
                authRepository.signOut()
                session = null
                sessionUid = null
                closeTermsSheet()
            }
            SignUpAction.Back -> Unit
        }
    }

    /** Al salir de un campo con algo escrito, sus errores se enseñan desde entonces. */
    private fun SignUpUiState.checked(field: SignUpField): SignUpUiState = when (field) {
        SignUpField.Email -> if (email.isNotBlank()) copy(emailChecked = true) else this
        SignUpField.Password -> if (password.isNotEmpty()) copy(passwordChecked = true) else this
        SignUpField.Confirmation -> if (confirmation.isNotEmpty()) copy(confirmationChecked = true) else this
    }

    private fun submit() {
        when {
            // La cuenta de Firebase ya existe y falló /login: solo se vuelve a preguntar (crearla otra vez daría «correo
            // ya usado» con la cuenta propia).
            session == Attempt.Email -> verify()
            _state.value.canSubmit -> signUp(Attempt.Email)
            else -> _state.update { it.copy(emailChecked = true, passwordChecked = true, confirmationChecked = true) }
        }
    }

    private fun requestGoogle() {
        awaitingGoogle = true
        _state.update { it.copy(submitting = true) }
        _events.trySend(SignUpEvent.RequestGoogleToken)
    }

    private fun onGoogleToken(result: Result<String>) {
        if (!awaitingGoogle) return
        awaitingGoogle = false
        result.fold(
            onSuccess = { signUp(Attempt.Google(it)) },
            onFailure = { e ->
                if (e.isSignInCancelled()) {
                    _state.update { it.copy(submitting = false) }
                } else {
                    fail(authGenericError(context), retry = null)
                }
            },
        )
    }

    private fun retry(what: SignUpRetry) {
        when (what) {
            SignUpRetry.SignUp -> when (val attempt = lastAttempt) {
                is Attempt.Google -> signUp(attempt)
                Attempt.Email, null -> if (_state.value.canSubmit) signUp(Attempt.Email)
            }
            SignUpRetry.Verify -> verify()
        }
    }

    private fun signUp(attempt: Attempt) {
        lastAttempt = attempt
        val form = _state.value
        _state.update { it.copy(submitting = true) }
        viewModelScope.launch {
            val result = when (attempt) {
                Attempt.Email -> authRepository.createUserWithEmailPassword(form.email.trim(), form.password)
                is Attempt.Google -> authRepository.signInWithGoogle(attempt.idToken)
            }
            result.fold(
                onSuccess = { user ->
                    session = attempt
                    sessionUid = user.uid
                    // Con correo, las dos casillas estaban marcadas para poder crearla.
                    if (attempt == Attempt.Email) termsRepository.accept(user.uid)
                    resolveDestination()
                },
                onFailure = { onFirebaseFailed(it, attempt) },
            )
        }
    }

    private fun onFirebaseFailed(error: Throwable, attempt: Attempt) {
        val failure = error.toSignUpFailure()
        when {
            // Con Google no hay correo ni contraseña donde ponerlo: esos errores son un Toast más.
            attempt != Attempt.Email &&
                (failure == SignUpFailure.EmailRejected || failure == SignUpFailure.WeakPassword) ->
                fail(authGenericError(context), retry = null)
            failure == SignUpFailure.EmailRejected -> _state.update { it.copy(submitting = false, emailRejected = true) }
            failure == SignUpFailure.WeakPassword -> _state.update { it.copy(submitting = false, passwordRejected = true) }
            failure == SignUpFailure.Offline -> fail(error.toAuthToastError(context), retry = SignUpRetry.SignUp)
            else -> fail(error.toAuthToastError(context), retry = null)
        }
    }

    private fun verify() {
        _state.update { it.copy(submitting = true) }
        viewModelScope.launch { resolveDestination() }
    }

    /** La segunda capa: `GET /login`. Al navegar se queda en carga (la pantalla se va). */
    private suspend fun resolveDestination() {
        when (val destination = resolvePostLogin()) {
            PostLoginDestination.Main -> _events.send(SignUpEvent.OpenApp)
            PostLoginDestination.CompleteProfile ->
                if (session is Attempt.Google) openTermsSheet() else _events.send(SignUpEvent.OpenCompleteProfile)
            is PostLoginDestination.Stay -> fail(
                destination.error.toUiError(context, fallbackMessage = R.string.err_verify_account),
                retry = SignUpRetry.Verify,
            )
        }
    }

    private fun fail(error: UiError, retry: SignUpRetry?) {
        // El token de Google solo se guarda mientras un «Reintentar» pueda volver a usarlo.
        if (retry != SignUpRetry.SignUp) lastAttempt = null
        _state.update { it.copy(submitting = false) }
        _events.trySend(SignUpEvent.ShowError(error, retry))
    }

    private fun openTermsSheet() {
        savedStateHandle[TERMS_SHEET_KEY] = true
        _state.update { it.copy(submitting = false, termsSheet = true) }
    }

    private fun closeTermsSheet() {
        savedStateHandle[TERMS_SHEET_KEY] = false
        _state.update { it.copy(termsSheet = false, legalSheet = null) }
    }

    private companion object {
        /** La hoja de términos abierta (estado guardado: la sesión de Google sigue en Firebase si el proceso muere). */
        const val TERMS_SHEET_KEY = "termsSheet"
    }
}
