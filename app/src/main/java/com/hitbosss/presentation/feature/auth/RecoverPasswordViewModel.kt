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
 * Lo que pinta «Confirma tu correo» (login.md LOG-08.2/08.3).
 *
 * @param invalidEmail Firebase rechaza el formato del correo: el error va bajo el campo. Se quita al editarlo.
 * @param sending se está pidiendo el correo: el botón gira (Button del DS en carga) y lo demás no responde.
 * @param sentTo el aviso «Revisa tu correo» (no dibujado) con el correo al que se ha pedido el enlace; `null` sin aviso.
 */
data class RecoverPasswordUiState(
    val email: String = "",
    val invalidEmail: Boolean = false,
    val sending: Boolean = false,
    val sentTo: String? = null,
) {
    /** B45: activo con el correo escrito; el formato lo comprueba Firebase al enviar (como al iniciar sesión). */
    val canSubmit: Boolean get() = !sending && email.isNotBlank()
}

/** Lo que hace el usuario en «Confirma tu correo». */
sealed interface RecoverPasswordAction {
    data class EmailChanged(val value: String) : RecoverPasswordAction

    /** «Restaurar contraseña» (o «Hecho» en el teclado). */
    data object Submit : RecoverPasswordAction

    /** «Reintentar» del Toast sin conexión. */
    data object Retry : RecoverPasswordAction

    /** «Aceptar» del aviso de enlace enviado (o atrás): la `Route` vuelve a Iniciar sesión, como en la 3.x. */
    data object SentAccepted : RecoverPasswordAction

    /** Flecha de la cabecera: la resuelve la `Route`. */
    data object Back : RecoverPasswordAction
}

/** Lo de un solo uso que pide «Confirma tu correo». */
sealed interface RecoverPasswordEvent {
    /** Toast de error; con [retry], «Reintentar» (sin conexión). */
    data class ShowError(val error: UiError, val retry: Boolean) : RecoverPasswordEvent
}

/**
 * «Confirma tu correo» (login.md LOG-08.2/08.3, B13): pide a Firebase el correo con el enlace para cambiar la contraseña
 * (`sendPasswordResetEmail`; el código de 5 dígitos de 08.4–08.7 no se hace) y enseña el aviso «Revisa tu correo».
 * Empieza con el correo escrito en Iniciar sesión (propuesta de login.md).
 *
 * El aviso no dice si el correo tiene cuenta (como LOG-03.A y LOG-05.3: «para no dar pistas»): Firebase, con la protección
 * contra la enumeración de correos, ya contesta igual exista o no; si alguna vez devolviera `ERROR_USER_NOT_FOUND`, se
 * enseña el mismo aviso. Formato del correo mal → error bajo el campo; sin conexión → Toast con «Reintentar»; demasiados
 * intentos y el resto → Toast ([toAuthToastError]).
 */
@HiltViewModel
class RecoverPasswordViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val _state = MutableStateFlow(RecoverPasswordUiState(email = savedStateHandle[EMAIL_ARG] ?: ""))
    val state: StateFlow<RecoverPasswordUiState> = _state.asStateFlow()

    private val _events = Channel<RecoverPasswordEvent>(Channel.BUFFERED)
    val events: Flow<RecoverPasswordEvent> = _events.receiveAsFlow()

    fun onAction(action: RecoverPasswordAction) {
        val busy = _state.value.sending
        when (action) {
            is RecoverPasswordAction.EmailChanged ->
                if (!busy) _state.update { it.copy(email = action.value, invalidEmail = false) }
            RecoverPasswordAction.Submit, RecoverPasswordAction.Retry -> if (_state.value.canSubmit) send()
            RecoverPasswordAction.SentAccepted, RecoverPasswordAction.Back -> Unit
        }
    }

    private fun send() {
        val email = _state.value.email.trim()
        _state.update { it.copy(sending = true, invalidEmail = false) }
        viewModelScope.launch {
            authRepository.sendPasswordReset(email).fold(
                onSuccess = { sent(email) },
                onFailure = { error ->
                    when ((error as? FirebaseAuthException)?.errorCode) {
                        "ERROR_INVALID_EMAIL" -> _state.update { it.copy(sending = false, invalidEmail = true) }
                        "ERROR_USER_NOT_FOUND" -> sent(email)
                        else -> {
                            val toast = error.toAuthToastError(context)
                            _state.update { it.copy(sending = false) }
                            _events.trySend(RecoverPasswordEvent.ShowError(toast, retry = toast.offline))
                        }
                    }
                },
            )
        }
    }

    private fun sent(email: String) = _state.update { it.copy(sending = false, sentTo = email) }

    companion object {
        /** Nombre de la propiedad de [com.hitbosss.presentation.navigation.Routes.RecoverPassword] (test en AppNavGraphTest). */
        internal const val EMAIL_ARG = "email"
    }
}
