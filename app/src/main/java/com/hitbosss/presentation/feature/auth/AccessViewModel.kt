package com.hitbosss.presentation.feature.auth

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.BuildConfig
import com.hitbosss.domain.usecase.CheckMinimumVersionUseCase
import com.hitbosss.domain.usecase.VersionCheck
import com.hitbosss.presentation.feature.legal.LegalSheet
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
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
 * Lo que pinta Acceso.
 *
 * @param offline LOG-01.A: el splash arrancó sin sesión y sin respuesta del API; en vez de los botones, «Sin conexión»
 *   con «Reintentar».
 * @param legalSheet el texto legal abierto desde la nota (hoja inferior); `null` = ninguno.
 */
data class AccessUiState(
    val offline: Boolean = false,
    val legalSheet: LegalSheet? = null,
)

/** Lo que hace el usuario en Acceso. */
sealed interface AccessAction {
    data object CreateAccount : AccessAction
    data object SignIn : AccessAction
    data class OpenLegal(val sheet: LegalSheet) : AccessAction
    data object CloseLegal : AccessAction
    data object Retry : AccessAction
}

/** Navegación que pide Acceso (un solo uso). */
sealed interface AccessEvent {
    data object OpenSignUp : AccessEvent
    data object OpenSignIn : AccessEvent

    /** «Reintentar» consiguió respuesta y la versión instalada es menor que la mínima. */
    data object ForceUpdate : AccessEvent
}

/**
 * Acceso (login.md LOG-01.2) y su estado sin conexión (LOG-01.A). El estado sin conexión llega del splash con la ruta
 * (`Routes.Access.offline`); «Reintentar» repite la decisión del splash para quien no tiene sesión, sin volver a animar:
 * la versión mínima ([CheckMinimumVersionUseCase]). Con respuesta, a los botones (o a actualizar si toca); sin ella, se
 * queda. Un toque mientras espera no vuelve a preguntar. No recarga sola al volver la red (LOG-01.A: «se pide conexión
 * con un único botón»).
 */
@HiltViewModel
class AccessViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val checkMinimumVersion: CheckMinimumVersionUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(AccessUiState(offline = savedStateHandle[OFFLINE_ARG] ?: false))
    val state: StateFlow<AccessUiState> = _state.asStateFlow()

    private val _events = Channel<AccessEvent>(Channel.BUFFERED)
    val events: Flow<AccessEvent> = _events.receiveAsFlow()

    private var retry: Job? = null

    fun onAction(action: AccessAction) {
        when (action) {
            AccessAction.CreateAccount -> _events.trySend(AccessEvent.OpenSignUp)
            AccessAction.SignIn -> _events.trySend(AccessEvent.OpenSignIn)
            is AccessAction.OpenLegal -> _state.update { it.copy(legalSheet = action.sheet) }
            AccessAction.CloseLegal -> _state.update { it.copy(legalSheet = null) }
            AccessAction.Retry -> retry()
        }
    }

    private fun retry() {
        if (retry?.isActive == true) return
        retry = viewModelScope.launch {
            when (checkMinimumVersion(BuildConfig.VERSION_NAME)) {
                VersionCheck.OK -> {
                    // Si el proceso muere y se restaura, que no vuelva a «Sin conexión».
                    savedStateHandle[OFFLINE_ARG] = false
                    _state.update { it.copy(offline = false) }
                }
                VersionCheck.FORCE_UPDATE -> _events.send(AccessEvent.ForceUpdate)
                VersionCheck.OFFLINE -> Unit
            }
        }
    }

    companion object {
        /** El argumento `offline` de `Routes.Access` (las rutas tipadas lo guardan con el nombre de la propiedad). */
        internal const val OFFLINE_ARG = "offline"
    }
}
