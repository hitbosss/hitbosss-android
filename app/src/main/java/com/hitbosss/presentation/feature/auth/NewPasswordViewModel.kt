package com.hitbosss.presentation.feature.auth

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuthException
import com.hitbosss.core.network.UiError
import com.hitbosss.domain.repository.AuthRepository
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
 * Lo que pinta «Crea una nueva contraseña» (login.md LOG-08.8/08.9).
 *
 * @param checkingLink se está comprobando el enlace al abrir la pantalla: el botón gira (Button del DS en carga); se
 *   puede ir escribiendo.
 * @param accountEmail el correo de la cuenta del enlace, una vez comprobado: se enseña bajo el texto (sin dibujo,
 *   provisional: GA-DESIGN). `null` mientras no se sepa.
 * @param weakPassword Firebase rechaza la contraseña por débil: el error va bajo «Nueva contraseña».
 * @param mismatch las dos no coinciden (se mira al enviar): el error va bajo «Confirmar nueva contraseña».
 * @param submitting se está cambiando: el botón gira y lo demás no responde.
 * @param linkExpired el enlace ha caducado o ya se usó: aviso para pedir otro.
 * @param changedKeepingSession cambiada la contraseña de otra cuenta que la de la sesión del móvil, que sigue: el aviso
 *   «Contraseña cambiada» sale aquí, con su texto propio (la sesión no cambia), y «Aceptar» vuelve a la app.
 */
data class NewPasswordUiState(
    val password: String = "",
    val confirmation: String = "",
    val checkingLink: Boolean = false,
    val accountEmail: String? = null,
    val weakPassword: Boolean = false,
    val mismatch: Boolean = false,
    val submitting: Boolean = false,
    val linkExpired: Boolean = false,
    /** El enlace ya se rechazó alguna vez: cerrar el aviso no vuelve a reservar la línea de la cuenta. */
    val linkRejected: Boolean = false,
    val changedKeepingSession: Boolean = false,
) {
    /** B45: activo con las dos escritas; que coincidan se comprueba al enviar. */
    val canSubmit: Boolean
        get() = !submitting && !checkingLink && password.isNotEmpty() && confirmation.isNotEmpty()

    /** El botón gira: comprobando el enlace o cambiando la contraseña. */
    val busy: Boolean get() = checkingLink || submitting

    /**
     * Aún puede llegar el correo de la cuenta (comprobando, o falló por la red y se reintentará): la pantalla le guarda
     * el hueco para que los campos no salten al aparecer.
     */
    val reservesAccountLine: Boolean get() = accountEmail == null && !linkRejected
}

/** Lo que hace el usuario en «Crea una nueva contraseña». */
sealed interface NewPasswordAction {
    data class PasswordChanged(val value: String) : NewPasswordAction
    data class ConfirmationChanged(val value: String) : NewPasswordAction

    /** «Restaurar contraseña» (o «Hecho» en el teclado de la confirmación). */
    data object Submit : NewPasswordAction

    /** «Reintentar» del Toast sin conexión: repite lo que falló (comprobar el enlace o cambiar la contraseña). */
    data object Retry : NewPasswordAction

    /** «Pedir otro enlace» del aviso de enlace caducado. */
    data object RequestNewLink : NewPasswordAction

    /** Cerrar el aviso de enlace caducado (atrás o tocando fuera). */
    data object DismissLinkExpired : NewPasswordAction

    /** «Aceptar» (o cerrar) el aviso «Contraseña cambiada» de esta pantalla ([NewPasswordUiState.changedKeepingSession]). */
    data object DismissPasswordChanged : NewPasswordAction

    /** Flecha de la cabecera: la resuelve la `Route`. */
    data object Back : NewPasswordAction
}

/** Lo de un solo uso que pide «Crea una nueva contraseña». */
sealed interface NewPasswordEvent {
    /**
     * Cambiada, sin sesión en el móvil (o cerrada, si era la de esa cuenta): a Iniciar sesión con «Contraseña cambiada»
     * (LOG-08.10) y [email], el de la cuenta, ya escrito.
     */
    data class PasswordChanged(val email: String) : NewPasswordEvent

    /** Visto el aviso con la sesión de otra cuenta abierta: vuelve a donde estaba. */
    data object Close : NewPasswordEvent

    /** A «Confirma tu correo» para pedir otro enlace. */
    data object OpenRecoverPassword : NewPasswordEvent

    /** Toast de error; con [retry], «Reintentar» (sin conexión). */
    data class ShowError(val error: UiError, val retry: Boolean) : NewPasswordEvent
}

/**
 * «Crea una nueva contraseña» (login.md LOG-08.8/08.9, B13): se abre con el enlace del correo de Firebase (App Link,
 * GA-LINKS). Al abrirse comprueba el enlace (`verifyPasswordResetCode`, como la página de Firebase de la 3.x): si ha
 * caducado o ya se usó, lo avisa al momento; si va bien, sabe de qué cuenta es. Después cambia la contraseña con
 * `confirmPasswordReset(oobCode, nueva)`.
 *
 * Al cambiarla, si la sesión del móvil es de esa cuenta (Firebase invalida sus sesiones) o no hay sesión, la cierra y
 * va a Iniciar sesión con «Contraseña cambiada» (LOG-08.10) y el correo de la cuenta escrito; si la sesión es de otra
 * cuenta, no la toca: el aviso sale aquí y se vuelve a la app. Las reglas de la contraseña son las de Firebase
 * (`ERROR_WEAK_PASSWORD`, bajo el campo); las de LOG-05.4 llegan con Crear cuenta (F3.3). Enlace caducado o ya usado →
 * aviso con «Pedir otro enlace»; sin conexión → Toast con «Reintentar»; el resto → Toast ([toAuthToastError]).
 */
@HiltViewModel
class NewPasswordViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    /** El código del enlace. Nunca va a un log. */
    private val oobCode: String = checkNotNull(savedStateHandle[OOB_CODE_ARG]) { "Sin código del enlace" }

    /** Lo que repite «Reintentar»: cambiar la contraseña (si falló eso) o comprobar el enlace. */
    private var retrySubmit = false

    private val _state = MutableStateFlow(NewPasswordUiState(checkingLink = true))
    val state: StateFlow<NewPasswordUiState> = _state.asStateFlow()

    private val _events = Channel<NewPasswordEvent>(Channel.BUFFERED)
    val events: Flow<NewPasswordEvent> = _events.receiveAsFlow()

    init {
        checkLink()
    }

    fun onAction(action: NewPasswordAction) {
        val busy = _state.value.submitting
        when (action) {
            is NewPasswordAction.PasswordChanged -> if (!busy) {
                _state.update { it.copy(password = action.value, weakPassword = false, mismatch = false) }
            }
            is NewPasswordAction.ConfirmationChanged -> if (!busy) {
                _state.update { it.copy(confirmation = action.value, mismatch = false) }
            }
            NewPasswordAction.Submit -> if (_state.value.canSubmit) submit()
            NewPasswordAction.Retry -> if (!_state.value.busy) {
                if (retrySubmit) {
                    if (_state.value.canSubmit) submit()
                } else {
                    checkLink()
                }
            }
            NewPasswordAction.RequestNewLink -> {
                _state.update { it.copy(linkExpired = false) }
                _events.trySend(NewPasswordEvent.OpenRecoverPassword)
            }
            NewPasswordAction.DismissLinkExpired -> _state.update { it.copy(linkExpired = false) }
            NewPasswordAction.DismissPasswordChanged -> _events.trySend(NewPasswordEvent.Close)
            NewPasswordAction.Back -> Unit
        }
    }

    /** Comprueba el enlace al abrir (o al reintentar sin conexión). */
    private fun checkLink() {
        retrySubmit = false
        _state.update { it.copy(checkingLink = true) }
        viewModelScope.launch {
            val verified = authRepository.verifyPasswordResetCode(oobCode)
            _state.update { it.copy(checkingLink = false, accountEmail = verified.getOrNull()) }
            verified.onFailure(::onFailure)
        }
    }

    private fun submit() {
        val form = _state.value
        if (form.password != form.confirmation) {
            _state.update { it.copy(mismatch = true) }
            return
        }
        retrySubmit = true
        _state.update { it.copy(submitting = true, weakPassword = false, mismatch = false) }
        viewModelScope.launch {
            // Si no se pudo comprobar al abrir (sin conexión), se comprueba ahora: hace falta saber de qué cuenta es.
            val email = _state.value.accountEmail ?: authRepository.verifyPasswordResetCode(oobCode).getOrElse {
                onFailure(it)
                return@launch
            }.also { email -> _state.update { it.copy(accountEmail = email) } }
            authRepository.confirmPasswordReset(oobCode, form.password).fold(
                onSuccess = { changed(email) },
                onFailure = ::onFailure,
            )
        }
    }

    /** Cierra la sesión del móvil solo si es de esta cuenta (o no la hay); nunca la de otra cuenta. */
    private suspend fun changed(email: String) {
        val current = authRepository.currentUser()
        if (current == null || current.email.equals(email, ignoreCase = true)) {
            authRepository.signOut()
            _events.send(NewPasswordEvent.PasswordChanged(email))
        } else {
            _state.update { it.copy(submitting = false, changedKeepingSession = true) }
        }
    }

    private fun onFailure(error: Throwable) {
        when ((error as? FirebaseAuthException)?.errorCode) {
            "ERROR_EXPIRED_ACTION_CODE", "ERROR_INVALID_ACTION_CODE" ->
                _state.update { it.copy(submitting = false, linkExpired = true, linkRejected = true) }
            "ERROR_WEAK_PASSWORD", "ERROR_PASSWORD_DOES_NOT_MEET_REQUIREMENTS" ->
                _state.update { it.copy(submitting = false, weakPassword = true) }
            else -> {
                val toast = error.toAuthToastError(context)
                _state.update { it.copy(submitting = false) }
                _events.trySend(NewPasswordEvent.ShowError(toast, retry = toast.offline))
            }
        }
    }

    companion object {
        /** Nombre de la propiedad de [com.hitbosss.presentation.navigation.Routes.NewPassword] (test en AppNavGraphTest). */
        internal const val OOB_CODE_ARG = "oobCode"
    }
}
