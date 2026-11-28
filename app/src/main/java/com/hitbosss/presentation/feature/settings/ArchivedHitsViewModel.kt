package com.hitbosss.presentation.feature.settings

import android.content.Context
import android.util.Log
import androidx.compose.ui.unit.IntRect
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.network.UiError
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

/**
 * @param loading primera carga (o «Reintentar» tras un error) sin nada que enseñar.
 * @param error la primera carga falló: Empty State de error con «Reintentar».
 * @param hits los Hits archivados cargados, más reciente primero.
 * @param total los que hay en el servidor («6 Hits archivados» y si quedan páginas).
 * @param loadingMore pidiendo la página siguiente.
 */
data class ArchivedHitsUiState(
    val loading: Boolean = true,
    val error: UiError? = null,
    val hits: List<HitSummary> = emptyList(),
    val total: Int = 0,
    val loadingMore: Boolean = false,
) {
    val canLoadMore: Boolean get() = error == null && !loading && hits.size < total
}

sealed interface ArchivedHitsAction {
    data object Back : ArchivedHitsAction
    data class OpenHit(val hitId: Int) : ArchivedHitsAction

    /** Mantener pulsada una miniatura: «Menú · Hit» (contexto Archivados) anclado a [anchor]; lo lleva la `Route`. */
    data class OpenMenu(val hit: HitSummary, val anchor: IntRect?) : ArchivedHitsAction

    /** «Reintentar» del Empty State de error. */
    data object Retry : ArchivedHitsAction

    /** La pantalla vuelve a verse (p. ej. desde Ver Hit, donde se pudo mostrar o borrar): recarga sin borrar la lista. */
    data object Resumed : ArchivedHitsAction

    /** La cuadrícula llega cerca del final: la página siguiente, si queda. */
    data object LoadMore : ArchivedHitsAction

    /** El menú lo ha eliminado: sale de la cuadrícula sin recargarla. */
    data class Deleted(val hitId: Int) : ArchivedHitsAction
}

sealed interface ArchivedHitsEvent {
    /** Toast de error de la página siguiente; la cuadrícula sigue como estaba. */
    data class ShowError(val error: UiError) : ArchivedHitsEvent
}

/**
 * Hits archivados (Ajustes · Flujo 09): `GET /v2/hits/hidden` de 50 en 50 (A21, más reciente primero). Las acciones
 * (Mostrar en el perfil, Eliminar) son las del menú de un Hit propio ([OwnHitActionsViewModel], que la `Route` aloja al
 * lado); aquí solo se refleja su resultado sin recargar la lista: un Hit que el [RefreshCoordinator] da por cambiado
 * (mostrado aquí o en Ver Hit, o que ya no existe) sale de la cuadrícula, y uno eliminado llega con
 * [ArchivedHitsAction.Deleted]. Un archivado no cuenta en el ranking (D1).
 */
@HiltViewModel
class ArchivedHitsViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    refreshCoordinator: RefreshCoordinator,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(ArchivedHitsUiState())
    val state: StateFlow<ArchivedHitsUiState> = _state.asStateFlow()

    private val _events = Channel<ArchivedHitsEvent>(Channel.BUFFERED)
    val events: Flow<ArchivedHitsEvent> = _events.receiveAsFlow()

    private var loadJob: Job? = null
    private var moreJob: Job? = null

    init {
        viewModelScope.launch { refreshCoordinator.hit.collect(::remove) }
        loadFirstPage(silent = false)
    }

    fun onAction(action: ArchivedHitsAction) {
        when (action) {
            ArchivedHitsAction.Retry -> loadFirstPage(silent = false)
            ArchivedHitsAction.Resumed -> if (!_state.value.loading) loadFirstPage(silent = _state.value.error == null)
            ArchivedHitsAction.LoadMore -> loadMore()
            is ArchivedHitsAction.Deleted -> remove(action.hitId)
            // Navegación y menú: los lleva la `Route`.
            ArchivedHitsAction.Back, is ArchivedHitsAction.OpenHit, is ArchivedHitsAction.OpenMenu -> Unit
        }
    }

    /**
     * La primera página. [silent] = con la cuadrícula a la vista (al volver a la pantalla): se sustituye al llegar y,
     * si falla, se queda la que había sin avisar.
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
                    Log.w(TAG, "No se pudieron cargar los Hits archivados: ${failure.javaClass.simpleName}")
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
                    _events.trySend(ArchivedHitsEvent.ShowError(failure.toUiError(context)))
                },
            )
        }
    }

    /** Quita [hitId] de la cuadrícula (si estaba) y lo descuenta del total. */
    private fun remove(hitId: Int) = _state.update { s ->
        if (s.hits.none { it.hitId == hitId }) return@update s
        s.copy(hits = s.hits.filterNot { it.hitId == hitId }, total = (s.total - 1).coerceAtLeast(0))
    }

    private companion object {
        const val TAG = "ArchivedHits"
    }
}
