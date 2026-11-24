package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.toUiError
import com.hitbosss.core.video.VideoUnavailableException
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.repository.HitRepository
import com.hitbosss.domain.repository.RankingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

/** Mientras se genera el vídeo (B6, Q38): la hoja con el avance; `null` = nada en marcha. */
data class ShareHitUiState(val preparing: Float? = null)

sealed interface ShareHitEvent {
    /** Abrir la hoja de compartir del sistema con el vídeo. */
    data class Share(val file: File) : ShareHitEvent

    /** Toast de error: no se pudo leer el Hit o bajar su vídeo. */
    data class Failed(val error: UiError) : ShareHitEvent
}

/**
 * Compartir Hit (profile.md ANI-SH) desde Ver Hit y desde el modal «Hit publicado»: lee el total «de N» del ejercicio
 * (`GET /v2/ranking/{sport}/summary` sin filtros, H10; si falla, el puesto va sin «de N»), genera el vídeo y lo manda a
 * la hoja del sistema. Si el vídeo da 403 (URL firmada caducada), relee el Hit y lo intenta una vez más. Un vídeo a la
 * vez; cancelar para la descarga o el montaje y no comparte nada.
 */
@HiltViewModel
class ShareHitViewModel @Inject constructor(
    private val hits: HitRepository,
    private val ranking: RankingRepository,
    private val generator: ShareHitVideoGenerator,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(ShareHitUiState())
    val state: StateFlow<ShareHitUiState> = _state.asStateFlow()

    private val _events = Channel<ShareHitEvent>(Channel.BUFFERED)
    val events: Flow<ShareHitEvent> = _events.receiveAsFlow()

    private var job: Job? = null

    /** Desde Ver Hit: el Hit ya cargado. */
    fun share(hit: HitDetail) = start { hit }

    /** Desde el modal «Hit publicado»: se lee el Hit (con su `videoUrl` vigente). */
    fun share(hitId: Int) = start { hits.getHit(hitId).getOrThrow() }

    fun cancel() {
        job?.cancel()
        job = null
        _state.update { ShareHitUiState() }
    }

    private fun start(load: suspend () -> HitDetail) {
        if (job?.isActive == true) return
        _state.value = ShareHitUiState(preparing = 0f)
        // Perezosa: `job` ya apunta a ella cuando empieza (el despachador principal la correría al momento).
        val launched = viewModelScope.launch(start = CoroutineStart.LAZY) {
            val self = coroutineContext[Job]
            try {
                val hit = load()
                val total = hit.position?.let { rankingTotal(hit) }
                val onProgress: (Float) -> Unit = { progress ->
                    if (job === self) _state.update { it.copy(preparing = progress.coerceIn(0f, 1f)) }
                }
                val video = try {
                    generator.generate(hit, total, onProgress)
                } catch (e: VideoUnavailableException) {
                    if (!e.isForbidden) throw e
                    // La URL firmada caducó: se relee el Hit (su `videoUrl` vigente) y se reintenta una sola vez.
                    generator.generate(hits.getHit(hit.hitId).getOrThrow(), total, onProgress)
                }
                ensureActive()
                _events.send(ShareHitEvent.Share(video.file))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.send(ShareHitEvent.Failed(e.toUiError(context)))
            } finally {
                // Un vídeo cancelado no borra la hoja de otro que ya haya empezado.
                if (job === self) _state.update { ShareHitUiState() }
            }
        }
        job = launched
        launched.start()
    }

    /** Competidores del ejercicio sin filtros; `null` si no se pudo leer. */
    private suspend fun rankingTotal(hit: HitDetail): Int? =
        ranking.getRankingSummary(RankingQuery(hit.sport, hit.exercise)).getOrNull()
            ?.firstOrNull { it.exercise == hit.exercise }?.total
}
