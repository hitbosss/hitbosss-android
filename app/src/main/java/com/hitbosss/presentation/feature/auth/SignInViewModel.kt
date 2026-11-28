package com.hitbosss.presentation.feature.auth

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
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

/**
 * Lo que pinta Iniciar sesión (login.md LOG-02, LOG-03.A).
 *
 * @param credentialsError LOG-03.A: «El correo o la contraseña no son correctos.» bajo la contraseña. Se quita al editar
 *   cualquiera de los dos campos.
 * @param submitting LOG-02.A: entrando (Firebase y `GET /login`, o el selector de Google abierto): el botón pasa a
 *   «Entrando…» deshabilitado y lo demás no hace nada hasta que acabe.
 * @param passwordChanged LOG-08.10: el aviso «Contraseña cambiada» encima del formulario, al llegar de cambiarla (con el
 *   correo de la cuenta ya escrito, propuesta de login.md).
 * @param termsSheet la hoja «Términos y condiciones» (LOG-07.3) tras entrar con Google con una cuenta sin ficha
 *   (propuesta de LOG-04), con sus casillas ([consent]).
 * @param legalSheet el texto legal abierto desde un enlace de la hoja; `null` = ninguno.
 * @param sessionExpired Login/Flujo 10.4: el aviso en línea «Tu sesión ha caducado» encima del formulario (llega con la
 *   sesión caducada, con el correo ya escrito); `null` = sin aviso.
 */
data class SignInUiState(
    val email: String = "",
    val password: String = "",
    val credentialsError: Boolean = false,
    val submitting: Boolean = false,
    val passwordChanged: Boolean = false,
    val termsSheet: Boolean = false,
    val consent: TermsConsent = TermsConsent(),
    val legalSheet: LegalSheet? = null,
    val sessionExpired: SessionExpiredNotice? = null,
) {
    /**
     * B45: el botón solo se activa con el formulario válido, que al iniciar sesión es tener correo y contraseña escritos.
     * Ni el formato del correo (Firebase lo rechaza con el mensaje de LOG-03.A) ni las reglas de la contraseña (hueco 8:
     * las cuentas antiguas tienen contraseñas más débiles y tienen que poder entrar).
     */
    val canSubmit: Boolean get() = !submitting && email.isNotBlank() && password.isNotEmpty()
}

/** La variante del aviso de sesión caducada (10.4): la cuenta entraba con correo o con Google. */
enum class SessionExpiredNotice { Email, Google }

/** Lo que hace el usuario en Iniciar sesión. */
sealed interface SignInAction {
    data class EmailChanged(val value: String) : SignInAction
    data class PasswordChanged(val value: String) : SignInAction

    /** «Iniciar sesión» (o «Hecho» en el teclado de la contraseña). */
    data object Submit : SignInAction

    /** «Continuar con Google» (LOG-04). */
    data object Google : SignInAction

    /** Lo que devolvió el selector de cuentas de Google: el ID token, o el fallo (cancelado incluido). */
    data class GoogleToken(val result: Result<String>) : SignInAction

    data object ForgotPassword : SignInAction
    data object CreateAccount : SignInAction

    /** «Aceptar» del aviso «Contraseña cambiada» (LOG-08.10), o cerrarlo con atrás o tocando fuera. */
    data object DismissPasswordChanged : SignInAction

    /** «Reintentar» del Toast de error. */
    data class Retry(val what: SignInRetry) : SignInAction

    /** Las casillas de la hoja de términos (LOG-07.3). */
    data class PrivacyChanged(val accepted: Boolean) : SignInAction
    data class TermsChanged(val accepted: Boolean) : SignInAction

    /** «Continuar» de la hoja de términos: a la ficha (solo con las dos casillas, B45). */
    data object TermsContinue : SignInAction

    /** «Cerrar» la hoja de términos (o atrás, tocar fuera, deslizar): sin aceptar no se sigue. */
    data object TermsClose : SignInAction

    /** Un enlace a un texto legal (casillas de la hoja de términos). */
    data class OpenLegal(val sheet: LegalSheet) : SignInAction
    data object CloseLegal : SignInAction

    /** Flecha de la cabecera: la resuelve la `Route` (vuelve atrás), no el ViewModel. */
    data object Back : SignInAction
}

/** Lo que repite el «Reintentar» de un Toast de error. */
enum class SignInRetry {
    /** Vuelve a enviar (LOG-02.B): el formulario con lo escrito, o el mismo inicio con Google. */
    SignIn,

    /** Repite solo `GET /login`: Firebase ya dio la sesión y falló la segunda capa (tabla de LOG-03.A). */
    Verify,
}

/** Lo de un solo uso que pide Iniciar sesión. */
sealed interface SignInEvent {
    /** Dentro (LOG-02.5): el usuario existe en el API. */
    data object OpenApp : SignInEvent

    /**
     * Dentro con la misma cuenta cuya sesión caducó en mitad del uso (10.3/10.4): de vuelta a la pantalla donde estaba,
     * que sigue debajo.
     */
    data object ReturnToApp : SignInEvent

    /**
     * Cuenta Firebase sin ficha (`/login` con `isUserInApi = false`): con correo, directamente; con Google, tras aceptar
     * los términos en la hoja.
     */
    data object OpenCompleteProfile : SignInEvent

    /** «Confirma tu correo» (LOG-08.2) con el correo escrito (propuesta de login.md). */
    data class OpenRecoverPassword(val email: String) : SignInEvent
    data object OpenSignUp : SignInEvent

    /** Abrir el selector de cuentas de Google (Credential Manager, en la `Route`: necesita la actividad). */
    data object RequestGoogleToken : SignInEvent

    /** Toast de error (LOG-02.B y la tabla de LOG-03.A); con [retry], «Reintentar». */
    data class ShowError(val error: UiError, val retry: SignInRetry?) : SignInEvent
}

/**
 * Iniciar sesión con correo y contraseña o con Google (login.md LOG-02 a LOG-04) y la decisión de después, la doble
 * capa de la auth (flujo crítico, ADR 002): Firebase y luego `GET /login` con [ResolvePostLoginUseCase]: dentro, a la
 * ficha (solo con un «no registrado» explícito) o, si `/login` falla, se queda con un Toast que repite solo `/login`;
 * nunca se asume «no registrado».
 *
 * Errores de Firebase con la tabla de LOG-03.A ([toSignInFailure]): credenciales (también formato del correo) en línea
 * bajo la contraseña; sin conexión, Toast con «Reintentar» que vuelve a enviar (lo escrito se conserva); demasiados
 * intentos y el resto, Toast sin acción. Google cancelado: nada.
 *
 * Google con una cuenta sin ficha (propuesta de LOG-04, como al crear la cuenta con Google, LOG-07): antes de la ficha,
 * la hoja de términos; «Continuar» con las dos casillas lleva a la ficha y «Cerrar» cierra la sesión de Firebase (sin
 * aceptar no se sigue ni queda una sesión a medias). La hoja abierta sobrevive a la muerte del proceso. «Continuar» recuerda
 * la aceptación de esa cuenta ([TermsRepository]): si falta, la ficha vuelve a pedirla.
 *
 * Sesión caducada (Login/Flujo 10.4): con los argumentos de la ruta, el aviso en línea (correo o Google) y el correo ya
 * escrito; si se abrió encima de la app y se vuelve a entrar con la misma cuenta, [SignInEvent.ReturnToApp].
 */
@HiltViewModel
class SignInViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val resolvePostLogin: ResolvePostLoginUseCase,
    private val termsRepository: TermsRepository,
    private val refreshCoordinator: RefreshCoordinator,
    @ApplicationContext private val context: Context,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(
        SignInUiState(
            email = savedStateHandle[EMAIL_ARG] ?: "",
            passwordChanged = savedStateHandle[PASSWORD_CHANGED_ARG] ?: false,
            termsSheet = savedStateHandle[TERMS_SHEET_KEY] ?: false,
            sessionExpired = when {
                savedStateHandle.get<Boolean>(SESSION_EXPIRED_ARG) != true -> null
                savedStateHandle.get<Boolean>(EXPIRED_WITH_GOOGLE_ARG) == true -> SessionExpiredNotice.Google
                else -> SessionExpiredNotice.Email
            },
        ),
    )
    val state: StateFlow<SignInUiState> = _state.asStateFlow()

    private val _events = Channel<SignInEvent>(Channel.BUFFERED)
    val events: Flow<SignInEvent> = _events.receiveAsFlow()

    /** Cómo fue el último intento con Firebase, para que «Reintentar» lo repita igual. */
    private sealed interface Attempt {
        data object Email : Attempt

        /** El token ya elegido: reintentar no vuelve a abrir el selector. */
        class Google(val idToken: String) : Attempt
    }

    private var lastAttempt: Attempt? = null

    /** El selector de Google está abierto (se pidió y aún no ha contestado). */
    private var awaitingGoogle = false

    /** La sesión de Firebase abierta en esta pantalla es de Google (decide si hace falta la hoja de términos). */
    private var googleSession = false

    /** La cuenta de esa sesión (para recordar que aceptó los términos). */
    private var sessionUid: String? = null

    /** La cuenta cuya sesión caducó encima de la app: si se vuelve a entrar con ella, se vuelve donde estaba. */
    private val returnUid: String? = savedStateHandle.get<String>(RETURN_UID_ARG)?.takeIf { it.isNotEmpty() }

    fun onAction(action: SignInAction) {
        val busy = _state.value.submitting
        when (action) {
            is SignInAction.EmailChanged ->
                if (!busy) _state.update { it.copy(email = action.value, credentialsError = false) }
            is SignInAction.PasswordChanged ->
                if (!busy) _state.update { it.copy(password = action.value, credentialsError = false) }
            SignInAction.Submit -> if (_state.value.canSubmit) signIn(Attempt.Email)
            SignInAction.Google -> if (!busy) requestGoogle()
            is SignInAction.GoogleToken -> onGoogleToken(action.result)
            SignInAction.ForgotPassword ->
                if (!busy) _events.trySend(SignInEvent.OpenRecoverPassword(_state.value.email.trim()))
            SignInAction.CreateAccount -> if (!busy) _events.trySend(SignInEvent.OpenSignUp)
            is SignInAction.Retry -> if (!busy) retry(action.what)
            is SignInAction.PrivacyChanged -> _state.update { it.copy(consent = it.consent.copy(privacy = action.accepted)) }
            is SignInAction.TermsChanged -> _state.update { it.copy(consent = it.consent.copy(terms = action.accepted)) }
            SignInAction.TermsContinue -> if (_state.value.termsSheet && _state.value.consent.accepted) {
                // Tras la muerte del proceso (hoja restaurada) la cuenta es la de la sesión abierta.
                (sessionUid ?: authRepository.currentUser()?.uid)?.let(termsRepository::accept)
                closeTermsSheet()
                _events.trySend(SignInEvent.OpenCompleteProfile)
            }
            SignInAction.TermsClose -> if (_state.value.termsSheet) {
                authRepository.signOut()
                googleSession = false
                sessionUid = null
                closeTermsSheet()
            }
            is SignInAction.OpenLegal -> _state.update { it.copy(legalSheet = action.sheet) }
            SignInAction.CloseLegal -> _state.update { it.copy(legalSheet = null) }
            SignInAction.DismissPasswordChanged -> {
                // Para que no vuelva a salir al recrear la pantalla.
                savedStateHandle[PASSWORD_CHANGED_ARG] = false
                _state.update { it.copy(passwordChanged = false) }
            }
            SignInAction.Back -> Unit
        }
    }

    private fun requestGoogle() {
        awaitingGoogle = true
        _state.update { it.copy(submitting = true, credentialsError = false) }
        _events.trySend(SignInEvent.RequestGoogleToken)
    }

    private fun onGoogleToken(result: Result<String>) {
        if (!awaitingGoogle) return
        awaitingGoogle = false
        result.fold(
            onSuccess = { signIn(Attempt.Google(it)) },
            onFailure = { e ->
                if (e.isSignInCancelled()) {
                    _state.update { it.copy(submitting = false) }
                } else {
                    fail(genericError(), retry = null)
                }
            },
        )
    }

    private fun retry(what: SignInRetry) {
        when (what) {
            SignInRetry.SignIn -> when (val attempt = lastAttempt) {
                is Attempt.Google -> signIn(attempt)
                Attempt.Email, null -> if (_state.value.canSubmit) signIn(Attempt.Email)
            }
            SignInRetry.Verify -> {
                _state.update { it.copy(submitting = true) }
                viewModelScope.launch { resolveDestination() }
            }
        }
    }

    private fun signIn(attempt: Attempt) {
        lastAttempt = attempt
        val form = _state.value
        _state.update { it.copy(submitting = true, credentialsError = false) }
        viewModelScope.launch {
            val result = when (attempt) {
                Attempt.Email -> authRepository.signInWithEmailPassword(form.email, form.password)
                is Attempt.Google -> authRepository.signInWithGoogle(attempt.idToken)
            }
            result.fold(
                onSuccess = { user ->
                    googleSession = attempt is Attempt.Google
                    sessionUid = user.uid
                    resolveDestination()
                },
                onFailure = { onSignInFailed(it, attempt) },
            )
        }
    }

    private fun onSignInFailed(error: Throwable, attempt: Attempt) {
        when (error.toSignInFailure()) {
            // Con Google no hay contraseña donde ponerlo: un token rechazado es un fallo más.
            SignInFailure.Credentials ->
                if (attempt == Attempt.Email) {
                    _state.update { it.copy(submitting = false, credentialsError = true) }
                } else {
                    fail(genericError(), retry = null)
                }
            SignInFailure.Offline -> fail(error.toAuthToastError(context), retry = SignInRetry.SignIn)
            SignInFailure.TooManyRequests, SignInFailure.Other -> fail(error.toAuthToastError(context), retry = null)
        }
    }

    /** La segunda capa: `GET /login`. Al navegar se queda «entrando» (la pantalla se va). */
    private suspend fun resolveDestination() {
        when (val destination = resolvePostLogin()) {
            PostLoginDestination.Main -> {
                // Tras la muerte del proceso la cuenta es la de la sesión abierta (como en «Continuar» de la hoja).
                val uid = sessionUid ?: authRepository.currentUser()?.uid
                if (returnUid != null && uid == returnUid) {
                    // Lo de debajo puede haberse quedado con el error de la llamada que caducó: que recargue.
                    refreshCoordinator.onSessionRestored()
                    _events.send(SignInEvent.ReturnToApp)
                } else {
                    _events.send(SignInEvent.OpenApp)
                }
            }
            PostLoginDestination.CompleteProfile ->
                if (googleSession) openTermsSheet() else _events.send(SignInEvent.OpenCompleteProfile)
            is PostLoginDestination.Stay -> fail(
                destination.error.toUiError(context, fallbackMessage = R.string.err_verify_account),
                retry = SignInRetry.Verify,
            )
        }
    }

    private fun fail(error: UiError, retry: SignInRetry?) {
        // El token de Google solo se guarda mientras un «Reintentar» pueda volver a usarlo.
        if (retry != SignInRetry.SignIn) lastAttempt = null
        _state.update { it.copy(submitting = false) }
        _events.trySend(SignInEvent.ShowError(error, retry))
    }

    private fun genericError() = authGenericError(context)

    private fun openTermsSheet() {
        savedStateHandle[TERMS_SHEET_KEY] = true
        _state.update { it.copy(submitting = false, termsSheet = true, consent = TermsConsent()) }
    }

    private fun closeTermsSheet() {
        savedStateHandle[TERMS_SHEET_KEY] = false
        _state.update { it.copy(termsSheet = false, legalSheet = null) }
    }

    companion object {
        /** Nombres de las propiedades de [com.hitbosss.presentation.navigation.Routes.SignIn] (test en AppNavGraphTest). */
        internal const val PASSWORD_CHANGED_ARG = "passwordChanged"
        internal const val EMAIL_ARG = "email"
        internal const val SESSION_EXPIRED_ARG = "sessionExpired"
        internal const val EXPIRED_WITH_GOOGLE_ARG = "expiredWithGoogle"
        internal const val RETURN_UID_ARG = "returnUid"

        /** La hoja de términos abierta (estado guardado: la sesión de Google sigue en Firebase si el proceso muere). */
        private const val TERMS_SHEET_KEY = "termsSheet"
    }
}
