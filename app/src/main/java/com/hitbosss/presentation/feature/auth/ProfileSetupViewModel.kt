package com.hitbosss.presentation.feature.auth

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.R
import com.hitbosss.core.network.toApiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.model.isValidUsername
import com.hitbosss.domain.model.usernameInput
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.TermsRepository
import com.hitbosss.domain.repository.UsernameRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Lo que dice la línea bajo el nombre (login.md LOG-06.2–06.4 y los estados sin dibujo). */
enum class UsernameStatus {
    /** Vacío o escribiendo (aún no ha pasado la espera): la ayuda. */
    Editing,

    /** Preguntando al API si está libre: la ayuda (sin dibujo; propuesta de login.md). */
    Checking,

    /** No cumple D14 (o el API dijo `USERNAME_INVALID`): el copy del contrato como error. */
    Invalid,

    /** LOG-06.4: libre. «Continuar» se activa. */
    Available,

    /** LOG-06.3: ya lo tiene alguien. */
    Taken,

    /** No se pudo comprobar (sin conexión, demasiadas peticiones, otro fallo): el mensaje, como error. */
    Failed,
}

/**
 * Dónde está la ficha. Mientras F3.4b/F3.4c no rehacen el resto, tras el nombre siguen los pasos de la 3.x
 * ([Legacy]: género, país, altura, peso, nacimiento y el guardado) con el nombre elegido aquí.
 */
enum class ProfileSetupPhase { Username, Legacy }

/**
 * Lo que pinta la ficha de competición (login.md LOG-06.1–06.4 y la hoja LOG-07.3 sobre 06.2).
 *
 * @param username tal cual se escribió (solo `[A-Za-z0-9._]`, como mucho 16); el estilo lo pinta en mayúsculas (B11).
 * @param failureMessage el texto de [UsernameStatus.Failed].
 * @param welcome el modal de bienvenida (LOG-06.1) encima del paso del nombre.
 * @param termsSheet la hoja «Términos y condiciones» (LOG-07.3) encima del paso del nombre, sin el modal: la cuenta no los
 *   aceptó en este móvil (arranque en frío con la hoja a medias, cuenta de otro móvil…).
 * @param legalSheet el texto legal abierto desde un enlace de la hoja; `null` = ninguno.
 */
data class ProfileSetupUiState(
    val username: String = "",
    val status: UsernameStatus = UsernameStatus.Editing,
    val failureMessage: String? = null,
    val welcome: Boolean = false,
    val termsSheet: Boolean = false,
    val consent: TermsConsent = TermsConsent(),
    val legalSheet: LegalSheet? = null,
    val phase: ProfileSetupPhase = ProfileSetupPhase.Username,
) {
    /** B45: «Continuar» solo con un nombre comprobado y libre (LOG-06.4). */
    val canContinue: Boolean get() = status == UsernameStatus.Available

    /** El nombre es el problema (06.3 y formato): el texto y el subrayado van en color de error. */
    val nameError: Boolean get() = status == UsernameStatus.Taken || status == UsernameStatus.Invalid
}

/** Lo que hace el usuario en la ficha. */
sealed interface ProfileSetupAction {
    data class UsernameChanged(val value: String) : ProfileSetupAction

    /** «Continuar» (o «Hecho» del teclado) con el nombre libre. */
    data object Continue : ProfileSetupAction

    /** El botón del modal de bienvenida: lo cierra y deja el foco en el nombre. */
    data object WelcomeContinue : ProfileSetupAction

    /** Las casillas de la hoja de términos (LOG-07.3). */
    data class PrivacyChanged(val accepted: Boolean) : ProfileSetupAction
    data class TermsChanged(val accepted: Boolean) : ProfileSetupAction

    /** Un enlace a un texto legal de la hoja. */
    data class OpenLegal(val sheet: LegalSheet) : ProfileSetupAction
    data object CloseLegal : ProfileSetupAction

    /** «Continuar» de la hoja: guarda la aceptación y sigue en el modal de bienvenida (nota de LOG-07.4). */
    data object TermsContinue : ProfileSetupAction

    /** «Cerrar» la hoja (o atrás, tocar fuera, deslizar): sin aceptar no se sigue; se cierra la sesión. */
    data object TermsClose : ProfileSetupAction

    /** La flecha o atrás del sistema en el paso del nombre (también con el modal abierto). */
    data object Back : ProfileSetupAction

    /** Atrás en el primer paso de la 3.x: vuelve al nombre. */
    data object LegacyBack : ProfileSetupAction

    /** Al guardar en la 3.x, `USERNAME_TAKEN`: vuelve al nombre en el estado 06.3. */
    data object UsernameTakenOnSave : ProfileSetupAction
}

/** Lo de un solo uso que pide la ficha. */
sealed interface ProfileSetupEvent {
    /** Salir de la ficha a Acceso (atrás en el primer paso, como la 3.x; o tras no aceptar los términos). */
    data object Leave : ProfileSetupEvent
}

/**
 * Ficha de competición, por ahora el principio (login.md LOG-06.1–06.4): el modal de bienvenida, el nombre de usuario con
 * su comprobación en vivo y, si la cuenta no ha aceptado los términos en este móvil, antes la hoja LOG-07.3.
 *
 * Nombre: lo que se escribe se filtra ([usernameInput]); 400 ms después de la última tecla (A21) se valida en local con D14
 * ([isValidUsername]): si no cumple, error de formato sin llamar al API; si cumple, `GET /v2/usernames/{u}/availability`.
 * Cada tecla cancela la espera y la petición anterior, y una respuesta que no es del texto actual no se pinta. Sin conexión,
 * demasiadas peticiones u otro fallo: el mensaje en la línea de ayuda; se reintenta al volver a escribir.
 *
 * Términos: la aceptación se recuerda por cuenta ([TermsRepository], al «Crear cuenta» con correo y al «Continuar» de la
 * hoja de Crear cuenta e Iniciar sesión). Sin ella, la hoja sale aquí; «Continuar» la guarda y abre la bienvenida;
 * «Cerrar» cierra la sesión y sale a Acceso (sin aceptar no se sigue ni queda una sesión a medias).
 */
@HiltViewModel
class ProfileSetupViewModel @Inject constructor(
    private val usernameRepository: UsernameRepository,
    private val authRepository: AuthRepository,
    private val termsRepository: TermsRepository,
    @ApplicationContext private val context: Context,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val uid: String? = authRepository.currentUser()?.uid

    private val _state: MutableStateFlow<ProfileSetupUiState>
    val state: StateFlow<ProfileSetupUiState>

    private val _events = Channel<ProfileSetupEvent>(Channel.BUFFERED)
    val events: Flow<ProfileSetupEvent> = _events.receiveAsFlow()

    /** La espera y la comprobación del nombre en curso. */
    private var checkJob: Job? = null

    init {
        val username = savedStateHandle[USERNAME_KEY] ?: ""
        val phase = savedStateHandle.get<String>(PHASE_KEY)?.let(ProfileSetupPhase::valueOf)
            ?: ProfileSetupPhase.Username
        val termsSheet = uid != null && !termsRepository.isAccepted(uid)
        _state = MutableStateFlow(
            ProfileSetupUiState(
                username = username,
                // Pasó a la 3.x con el nombre libre.
                status = if (phase == ProfileSetupPhase.Legacy) UsernameStatus.Available else UsernameStatus.Editing,
                welcome = !termsSheet && !welcomeSeen(),
                termsSheet = termsSheet,
                phase = phase,
            ),
        )
        state = _state.asStateFlow()
        if (phase == ProfileSetupPhase.Username && username.isNotEmpty()) check(username)
    }

    fun onAction(action: ProfileSetupAction) {
        when (action) {
            is ProfileSetupAction.UsernameChanged -> onUsernameChanged(action.value)
            ProfileSetupAction.Continue -> if (_state.value.canContinue) setPhase(ProfileSetupPhase.Legacy)
            ProfileSetupAction.WelcomeContinue -> {
                savedStateHandle[WELCOME_SEEN_KEY] = true
                _state.update { it.copy(welcome = false) }
            }
            is ProfileSetupAction.PrivacyChanged ->
                _state.update { it.copy(consent = it.consent.copy(privacy = action.accepted)) }
            is ProfileSetupAction.TermsChanged ->
                _state.update { it.copy(consent = it.consent.copy(terms = action.accepted)) }
            is ProfileSetupAction.OpenLegal -> _state.update { it.copy(legalSheet = action.sheet) }
            ProfileSetupAction.CloseLegal -> _state.update { it.copy(legalSheet = null) }
            ProfileSetupAction.TermsContinue -> {
                val current = _state.value
                if (current.termsSheet && current.consent.accepted) {
                    uid?.let(termsRepository::accept)
                    _state.update { it.copy(termsSheet = false, legalSheet = null, welcome = !welcomeSeen()) }
                }
            }
            ProfileSetupAction.TermsClose -> if (_state.value.termsSheet) leaveWithoutTerms()
            ProfileSetupAction.Back ->
                if (_state.value.termsSheet) leaveWithoutTerms() else _events.trySend(ProfileSetupEvent.Leave)
            ProfileSetupAction.LegacyBack -> setPhase(ProfileSetupPhase.Username)
            ProfileSetupAction.UsernameTakenOnSave -> {
                setPhase(ProfileSetupPhase.Username)
                checkJob?.cancel()
                _state.update { it.copy(status = UsernameStatus.Taken, failureMessage = null) }
            }
        }
    }

    private fun onUsernameChanged(raw: String) {
        val name = usernameInput(raw)
        // Un carácter que no vale no cambia nada (ni reinicia la espera).
        if (name == _state.value.username) return
        savedStateHandle[USERNAME_KEY] = name
        _state.update { it.copy(username = name, status = UsernameStatus.Editing, failureMessage = null) }
        checkJob?.cancel()
        if (name.isNotEmpty()) check(name)
    }

    /** Tras la espera: formato en local y, si vale, disponibilidad en el API. */
    private fun check(name: String) {
        checkJob = viewModelScope.launch {
            delay(DEBOUNCE_MILLIS)
            if (!isValidUsername(name)) {
                _state.update { it.copy(status = UsernameStatus.Invalid) }
                return@launch
            }
            _state.update { it.copy(status = UsernameStatus.Checking) }
            val result = usernameRepository.isAvailable(name)
            // `runCatching` del repositorio también atrapa la cancelación: una petición cancelada no se pinta.
            ensureActive()
            if (_state.value.username != name) return@launch
            result.fold(
                onSuccess = { available ->
                    _state.update {
                        it.copy(status = if (available) UsernameStatus.Available else UsernameStatus.Taken)
                    }
                },
                onFailure = { error ->
                    val apiError = error.toApiError()
                    if (apiError?.errorCode == USERNAME_INVALID) {
                        _state.update { it.copy(status = UsernameStatus.Invalid) }
                    } else {
                        val message = error.toUiError(context, apiError, R.string.auth_profile_username_check_failed).message
                        _state.update { it.copy(status = UsernameStatus.Failed, failureMessage = message) }
                    }
                },
            )
        }
    }

    private fun welcomeSeen(): Boolean = savedStateHandle.get<Boolean>(WELCOME_SEEN_KEY) == true

    private fun setPhase(phase: ProfileSetupPhase) {
        savedStateHandle[PHASE_KEY] = phase.name
        _state.update { it.copy(phase = phase) }
    }

    private fun leaveWithoutTerms() {
        authRepository.signOut()
        _state.update { it.copy(termsSheet = false, legalSheet = null) }
        _events.trySend(ProfileSetupEvent.Leave)
    }

    companion object {
        /** Espera desde la última tecla antes de comprobar el nombre (A21). */
        const val DEBOUNCE_MILLIS = 400L

        private const val USERNAME_INVALID = "USERNAME_INVALID"

        /** Estado guardado (sobrevive a la muerte del proceso). */
        private const val USERNAME_KEY = "username"
        private const val PHASE_KEY = "phase"
        private const val WELCOME_SEEN_KEY = "welcomeSeen"
    }
}
