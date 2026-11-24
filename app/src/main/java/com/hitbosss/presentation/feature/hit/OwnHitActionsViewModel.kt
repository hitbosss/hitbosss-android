package com.hitbosss.presentation.feature.hit

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toApiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.repository.ProfileRepository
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

/** Un HIT propio y si ahora está oculto (decide «Ocultar» o «Mostrar»). */
data class OwnHitTarget(val hitId: Int, val hidden: Boolean)

/**
 * @param menu el menú ⋯ abierto sobre ese HIT.
 * @param confirmDelete el Dialog Destructive «¿Eliminar este Hit?» abierto.
 * @param busy una acción en camino: no se lanza otra.
 */
data class OwnHitActionsUiState(
    val menu: OwnHitTarget? = null,
    val confirmDelete: OwnHitTarget? = null,
    val busy: Boolean = false,
)

sealed interface OwnHitAction {
    data class OpenMenu(val hitId: Int, val hidden: Boolean) : OwnHitAction
    data object CloseMenu : OwnHitAction

    /** «Ocultar Hit» o «Mostrar Hit», según [OwnHitTarget.hidden]. */
    data object ToggleVisibility : OwnHitAction

    /** «Editar inicio»: la revisión sobre el vídeo publicado (la abre quien la aloja). */
    data object EditStart : OwnHitAction

    /** «Eliminar Hit»: primero el Dialog Destructive. */
    data object AskDelete : OwnHitAction
    data object ConfirmDelete : OwnHitAction
    data object DismissDelete : OwnHitAction
}

sealed interface OwnHitEvent {
    /** Toast de éxito: «Hit oculto» ([hidden]) o «Hit visible de nuevo». */
    data class VisibilityChanged(val hitId: Int, val hidden: Boolean) : OwnHitEvent

    /** Toast «Hit eliminado»; Ver Hit se cierra. */
    data class Deleted(val hitId: Int) : OwnHitEvent

    /** Abrir «Editar inicio» de [hitId]. */
    data class OpenEditStart(val hitId: Int) : OwnHitEvent

    /** Toast de error; el HIT sigue como estaba. */
    data class ShowError(val error: UiError) : OwnHitEvent

    /**
     * `HIT_NOT_FOUND`: ya no existe (borrado desde otro dispositivo). Toast «Este Hit ya no existe» en el perfil; Ver Hit
     * enseña su Dialog «no existe» al recargar.
     */
    data object NotFound : OwnHitEvent
}

/**
 * Gestionar un HIT propio (profile.md «Gestionar Hits propios», B5, provisional: no hay diseño): el menú ⋯ de Ver Hit y
 * de la miniatura del perfil con «Ocultar»/«Mostrar» (`PATCH /v2/hits/{id}/visibility`), «Editar inicio» (lo abre quien
 * aloja el menú: [OwnHitEvent.OpenEditStart]) y «Eliminar» (Dialog Destructive y `DELETE /v2/hits/{id}`, D24). «Cambiar
 * el vídeo» no está (el Figma no lo trae).
 *
 * Tras cada acción, [RefreshCoordinator]: ocultar o mostrar → [RefreshCoordinator.onHitChanged] (Ver Hit, ranking y
 * perfil recargan); borrar → [RefreshCoordinator.onHitDeleted]. `HIT_NOT_FOUND` también recarga ese HIT (Ver Hit pasa a
 * «no existe» y el perfil lo quita). Lo comparten Ver Hit y el perfil: cada uno tiene el suyo.
 */
@HiltViewModel
class OwnHitActionsViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val refreshCoordinator: RefreshCoordinator,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(OwnHitActionsUiState())
    val state: StateFlow<OwnHitActionsUiState> = _state.asStateFlow()

    private val _events = Channel<OwnHitEvent>(Channel.BUFFERED)
    val events: Flow<OwnHitEvent> = _events.receiveAsFlow()

    fun onAction(action: OwnHitAction) {
        when (action) {
            is OwnHitAction.OpenMenu -> if (!_state.value.busy) {
                _state.update { it.copy(menu = OwnHitTarget(action.hitId, action.hidden), confirmDelete = null) }
            }
            OwnHitAction.CloseMenu -> _state.update { it.copy(menu = null) }
            OwnHitAction.ToggleVisibility -> toggleVisibility()
            OwnHitAction.EditStart -> {
                val target = _state.value.menu ?: return
                _state.update { it.copy(menu = null) }
                _events.trySend(OwnHitEvent.OpenEditStart(target.hitId))
            }
            OwnHitAction.AskDelete -> {
                val target = _state.value.menu ?: return
                _state.update { it.copy(menu = null, confirmDelete = target) }
            }
            OwnHitAction.ConfirmDelete -> delete()
            OwnHitAction.DismissDelete -> _state.update { it.copy(confirmDelete = null) }
        }
    }

    private fun toggleVisibility() {
        val target = _state.value.menu ?: return
        if (_state.value.busy) return
        val hide = !target.hidden
        _state.update { it.copy(menu = null, busy = true) }
        viewModelScope.launch {
            profileRepository.setHitVisibility(target.hitId, hide).fold(
                onSuccess = { hidden ->
                    _state.update { it.copy(busy = false) }
                    refreshCoordinator.onHitChanged(target.hitId)
                    _events.trySend(OwnHitEvent.VisibilityChanged(target.hitId, hidden))
                },
                onFailure = { failure -> fail(target.hitId, failure) },
            )
        }
    }

    private fun delete() {
        val target = _state.value.confirmDelete ?: return
        if (_state.value.busy) return
        _state.update { it.copy(confirmDelete = null, busy = true) }
        viewModelScope.launch {
            profileRepository.deleteHit(target.hitId).fold(
                onSuccess = {
                    _state.update { it.copy(busy = false) }
                    refreshCoordinator.onHitDeleted()
                    _events.trySend(OwnHitEvent.Deleted(target.hitId))
                },
                onFailure = { failure -> fail(target.hitId, failure) },
            )
        }
    }

    /** El fallo leído una sola vez (`errorBody`): `HIT_NOT_FOUND` recarga ese HIT; el resto, Toast de error. */
    private fun fail(hitId: Int, failure: Throwable) {
        _state.update { it.copy(busy = false) }
        val apiError = failure.toApiError()
        if (apiError?.errorCode == HIT_NOT_FOUND) {
            refreshCoordinator.onHitChanged(hitId)
            _events.trySend(OwnHitEvent.NotFound)
        } else {
            _events.trySend(OwnHitEvent.ShowError(failure.toUiError(context, apiError)))
        }
    }

    internal companion object {
        const val HIT_NOT_FOUND = "HIT_NOT_FOUND"
    }
}
