package com.hitbosss.presentation.feature.settings

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toApiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.repository.ProfileRepository
import com.hitbosss.presentation.feature.hit.OwnHitActionsViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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

/** Confirmación abierta sobre un Hit oculto. */
sealed interface HiddenHitsDialog {
    val hitId: Int

    /** «Mostrar»: Dialog Default. */
    data class Restore(override val hitId: Int) : HiddenHitsDialog

    /** Papelera: Dialog Destructive. */
    data class Delete(override val hitId: Int) : HiddenHitsDialog
}

/**
 * @param loading primera carga (o «Reintentar» tras un error) sin nada que enseñar.
 * @param error la primera carga falló: Empty State de error con «Reintentar».
 * @param hits los Hits ocultos cargados, más reciente primero.
 * @param total los que hay en el servidor (para saber si quedan páginas).
 * @param loadingMore pidiendo la página siguiente.
 * @param busy mostrando o borrando uno: no se lanza otra acción.
 */
data class HiddenHitsUiState(
    val loading: Boolean = true,
    val error: UiError? = null,
    val hits: List<HitSummary> = emptyList(),
    val total: Int = 0,
    val loadingMore: Boolean = false,
    val busy: Boolean = false,
    val dialog: HiddenHitsDialog? = null,
) {
    val canLoadMore: Boolean get() = error == null && !loading && hits.size < total
}

sealed interface HiddenHitsAction {
    data object Back : HiddenHitsAction
    data class OpenHit(val hitId: Int) : HiddenHitsAction

    /** «Reintentar» del Empty State de error. */
    data object Retry : HiddenHitsAction

    /** La pantalla vuelve a verse (p. ej. desde Ver Hit, donde se pudo mostrar o borrar): recarga sin borrar la lista. */
    data object Resumed : HiddenHitsAction

    /** La lista llega cerca del final: la página siguiente, si queda. */
    data object LoadMore : HiddenHitsAction

    data class AskRestore(val hitId: Int) : HiddenHitsAction
    data class AskDelete(val hitId: Int) : HiddenHitsAction
    data object Confirm : HiddenHitsAction
    data object Dismiss : HiddenHitsAction
}

sealed interface HiddenHitsEvent {
    /** Toast «Hit visible de nuevo». */
    data object Restored : HiddenHitsEvent

    /** Toast «Hit eliminado». */
    data object Deleted : HiddenHitsEvent

    /** `HIT_NOT_FOUND`: ya no existe (se quita de la lista). */
    data object NotFound : HiddenHitsEvent

    /** Toast de error (una acción o la página siguiente); la lista sigue como estaba. */
    data class ShowError(val error: UiError) : HiddenHitsEvent
}

/**
 * Hits ocultos (settings.md SET-14.1, propuesta sin Figma, B5): `GET /v2/hits/hidden` de 50 en 50 (A21, más reciente
 * primero), «Mostrar» (`PATCH /v2/hits/{id}/visibility` con `hidden=false`) y borrar (`DELETE /v2/hits/{id}`), los dos
 * tras su Dialog. Usa las mismas llamadas de `ProfileRepository` que el menú de un Hit propio (F6.4,
 * [OwnHitActionsViewModel]) y avisa igual al [RefreshCoordinator]: mostrar → `onHitChanged` (Ver Hit, ranking y perfil
 * recargan); borrar → `onHitDeleted`. Tras cada acción el Hit sale de la lista sin recargarla.
 */
@HiltViewModel
class HiddenHitsViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val refreshCoordinator: RefreshCoordinator,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(HiddenHitsUiState())
    val state: StateFlow<HiddenHitsUiState> = _state.asStateFlow()

    private val _events = Channel<HiddenHitsEvent>(Channel.BUFFERED)
    val events: Flow<HiddenHitsEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null
    private var moreJob: Job? = null

    init {
        loadFirstPage(silent = false)
    }

    fun onAction(action: HiddenHitsAction) {
        when (action) {
            HiddenHitsAction.Retry -> loadFirstPage(silent = false)
            HiddenHitsAction.Resumed -> if (!_state.value.loading) loadFirstPage(silent = _state.value.error == null)
            HiddenHitsAction.LoadMore -> loadMore()
            is HiddenHitsAction.AskRestore -> openDialog(HiddenHitsDialog.Restore(action.hitId))
            is HiddenHitsAction.AskDelete -> openDialog(HiddenHitsDialog.Delete(action.hitId))
            HiddenHitsAction.Dismiss -> _state.update { it.copy(dialog = null) }
            HiddenHitsAction.Confirm -> confirm()
            // Navegación: la hace la `Route`.
            HiddenHitsAction.Back, is HiddenHitsAction.OpenHit -> Unit
        }
    }

    /**
     * La primera página. [silent] = con la lista a la vista (al volver a la pantalla): se sustituye al llegar y, si
     * falla, se queda la que había sin avisar.
     */
    private fun loadFirstPage(silent: Boolean) {
        loadJob?.cancel()
        moreJob?.cancel()
        if (!silent) _state.update { it.copy(loading = true, error = null) }
        _state.update { it.copy(loadingMore = false) }
        loadJob = viewModelScope.launch {
            profileRepository.listHiddenHits(offset = 0).fold(
                onSuccess = { page ->
                    _state.update { it.copy(loading = false, error = null, hits = page.items, total = page.total) }
                },
                onFailure = { failure ->
                    Log.w(TAG, "No se pudieron cargar los Hits ocultos: ${failure.javaClass.simpleName}")
                    if (!silent) _state.update { it.copy(loading = false, error = failure.toUiError(context)) }
                },
            )
        }
    }

    private fun loadMore() {
        val current = _state.value
        if (!current.canLoadMore || current.loadingMore || loadJob?.isActive == true) return
        _state.update { it.copy(loadingMore = true) }
        moreJob = viewModelScope.launch {
            profileRepository.listHiddenHits(offset = current.hits.size).fold(
                onSuccess = { page ->
                    _state.update { s ->
                        val known = s.hits.mapTo(HashSet()) { it.hitId }
                        s.copy(
                            hits = s.hits + page.items.filter { it.hitId !in known },
                            total = page.total,
                            loadingMore = false,
                        )
                    }
                },
                onFailure = { failure ->
                    // Sin reintento automático: se vuelve a pedir al volver a llegar al final.
                    _state.update { it.copy(loadingMore = false) }
                    _events.trySend(HiddenHitsEvent.ShowError(failure.toUiError(context)))
                },
            )
        }
    }

    private fun openDialog(dialog: HiddenHitsDialog) {
        if (_state.value.busy || _state.value.hits.none { it.hitId == dialog.hitId }) return
        _state.update { it.copy(dialog = dialog) }
    }

    private fun confirm() {
        val dialog = _state.value.dialog ?: return
        if (_state.value.busy) return
        _state.update { it.copy(dialog = null, busy = true) }
        viewModelScope.launch {
            val result = when (dialog) {
                is HiddenHitsDialog.Restore -> profileRepository.setHitVisibility(dialog.hitId, hidden = false).map { }
                is HiddenHitsDialog.Delete -> profileRepository.deleteHit(dialog.hitId)
            }
            result.fold(
                onSuccess = {
                    remove(dialog.hitId)
                    when (dialog) {
                        is HiddenHitsDialog.Restore -> {
                            refreshCoordinator.onHitChanged(dialog.hitId)
                            _events.trySend(HiddenHitsEvent.Restored)
                        }
                        is HiddenHitsDialog.Delete -> {
                            refreshCoordinator.onHitDeleted()
                            _events.trySend(HiddenHitsEvent.Deleted)
                        }
                    }
                },
                onFailure = { failure -> fail(dialog.hitId, failure) },
            )
        }
    }

    /** El fallo leído una sola vez (`errorBody`): `HIT_NOT_FOUND` lo quita de la lista; el resto, Toast de error. */
    private fun fail(hitId: Int, failure: Throwable) {
        val apiError = failure.toApiError()
        if (apiError?.errorCode == OwnHitActionsViewModel.HIT_NOT_FOUND) {
            remove(hitId)
            refreshCoordinator.onHitChanged(hitId)
            _events.trySend(HiddenHitsEvent.NotFound)
        } else {
            _state.update { it.copy(busy = false) }
            _events.trySend(HiddenHitsEvent.ShowError(failure.toUiError(context, apiError)))
        }
    }

    private fun remove(hitId: Int) = _state.update { s ->
        val removed = s.hits.any { it.hitId == hitId }
        s.copy(
            hits = s.hits.filterNot { it.hitId == hitId },
            total = if (removed) (s.total - 1).coerceAtLeast(0) else s.total,
            busy = false,
        )
    }

    private companion object {
        const val TAG = "HiddenHits"
    }
}
