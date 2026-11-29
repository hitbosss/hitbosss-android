package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.deeplink.AppLink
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

/** Pestañas de la hoja «Compartir Hit» (SHR-15). */
enum class ShareHitTab { Video, Image }

/** Formatos de la hoja, en el orden del carrusel de su pestaña (SHR-15). */
enum class ShareHitFormat(val tab: ShareHitTab) {
    Epic(ShareHitTab.Video),
    CleanA(ShareHitTab.Video),
    CleanB(ShareHitTab.Video),
    DarkCard(ShareHitTab.Image),
    LightCard(ShareHitTab.Image),
    Minimal(ShareHitTab.Image),
    ;

    /** ¿Ya se genera? Solo Épico (ANI-SH); Limpio A/B llegan con F15.13b y las imágenes con F15.13c. */
    val generated: Boolean get() = this == Epic

    companion object {
        fun of(tab: ShareHitTab): List<ShareHitFormat> = entries.filter { it.tab == tab }
    }
}

/** La fila de destinos de la hoja (SHR-15). */
enum class ShareHitDestination { Stories, TikTok, WhatsApp, More, Save }

/**
 * La hoja «Compartir Hit» abierta.
 *
 * @param hit `null` mientras se lee (abierta desde el modal «Hit publicado», que solo tiene el id).
 * @param videoPage formato elegido en Vídeo; [imagePage], en Imagen: cada pestaña recuerda el suyo.
 */
data class ShareHitSheet(
    val hitId: Int,
    val hit: HitDetail? = null,
    val tab: ShareHitTab = ShareHitTab.Video,
    val videoPage: Int = 0,
    val imagePage: Int = 0,
) {
    val formats: List<ShareHitFormat> get() = ShareHitFormat.of(tab)
    val page: Int get() = if (tab == ShareHitTab.Video) videoPage else imagePage
    val format: ShareHitFormat get() = formats[page]

    /** Los destinos hacen algo: el Hit ya leído y el formato ya se genera (provisional hasta F15.13b–c). */
    val canShare: Boolean get() = hit != null && format.generated

    /** El enlace de «Copiar enlace», como hoy (D7). */
    val link: String get() = AppLink.hitUrl(hitId)
}

/**
 * @param sheet la hoja «Compartir Hit»; `null` = cerrada.
 * @param preparing mientras se genera el vídeo (B6, Q38): la hoja con el avance; `null` = nada en marcha.
 */
data class ShareHitUiState(val sheet: ShareHitSheet? = null, val preparing: Float? = null)

sealed interface ShareHitAction {
    data class SelectTab(val tab: ShareHitTab) : ShareHitAction

    /** El carrusel se paró en [page] de la pestaña abierta. */
    data class SelectPage(val page: Int) : ShareHitAction
    data class ShareTo(val destination: ShareHitDestination) : ShareHitAction

    /** «Copiar enlace» (SHR-17): la hoja sigue abierta. */
    data object CopyLink : ShareHitAction
    data object Close : ShareHitAction
}

sealed interface ShareHitEvent {
    /** Abrir la hoja de compartir del sistema con el vídeo. */
    data class Share(val file: File) : ShareHitEvent

    /** Toast de error: no se pudo leer el Hit o bajar su vídeo. */
    data class Failed(val error: UiError) : ShareHitEvent

    /** Copiar [url] al portapapeles con háptica de éxito (y el Toast hasta Android 12, Q20). */
    data class CopyLink(val url: String) : ShareHitEvent
}

/**
 * Compartir Hit desde Ver Hit y desde el modal «Hit publicado»: abre la hoja «Compartir Hit» (SHR-15, F15.13a) con sus
 * pestañas, formatos, destinos y «Copiar enlace». Con Épico, cualquier destino cierra la hoja y genera el vídeo de
 * ANI-SH (provisional hasta F15.13d): lee el total «de N» del ejercicio (`GET /v2/ranking/{sport}/summary` sin filtros,
 * H10; si falla, el puesto va sin «de N»), genera el vídeo y lo manda a la hoja del sistema. Si el vídeo da 403 (URL firmada caducada), relee el Hit y lo intenta una vez más. Un vídeo a la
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

    private var loadJob: Job? = null

    /** Desde Ver Hit: abre la hoja con el Hit ya cargado. Mientras se genera un vídeo, nada. */
    fun share(hit: HitDetail) {
        if (job?.isActive == true) return
        loadJob?.cancel()
        _state.update { it.copy(sheet = ShareHitSheet(hit.hitId, hit)) }
    }

    /** Desde el modal «Hit publicado»: abre la hoja al momento y lee el Hit (con su `videoUrl` vigente). */
    fun share(hitId: Int) {
        if (job?.isActive == true) return
        loadJob?.cancel()
        _state.update { it.copy(sheet = ShareHitSheet(hitId)) }
        loadJob = viewModelScope.launch {
            val result = hits.getHit(hitId)
            ensureActive()
            result
                .onSuccess { hit -> updateSheet(hitId) { it.copy(hit = hit) } }
                .onFailure { e ->
                    updateSheet(hitId) { null }
                    _events.send(ShareHitEvent.Failed(e.toUiError(context)))
                }
        }
    }

    fun onAction(action: ShareHitAction) {
        val sheet = _state.value.sheet ?: return
        when (action) {
            is ShareHitAction.SelectTab -> updateSheet(sheet.hitId) { it.copy(tab = action.tab) }
            is ShareHitAction.SelectPage -> updateSheet(sheet.hitId) {
                val page = action.page.coerceIn(0, it.formats.lastIndex)
                if (it.tab == ShareHitTab.Video) it.copy(videoPage = page) else it.copy(imagePage = page)
            }
            is ShareHitAction.ShareTo -> {
                val hit = sheet.hit?.takeIf { sheet.canShare } ?: return
                // Provisional hasta F15.13d: los cinco destinos van a la hoja del sistema.
                _state.update { it.copy(sheet = null) }
                start { hit }
            }
            ShareHitAction.CopyLink -> _events.trySend(ShareHitEvent.CopyLink(sheet.link))
            ShareHitAction.Close -> {
                loadJob?.cancel()
                loadJob = null
                _state.update { it.copy(sheet = null) }
            }
        }
    }

    /** Cancela el vídeo que se está generando (la hoja «Preparando»). */
    fun cancel() {
        job?.cancel()
        job = null
        _state.update { it.copy(preparing = null) }
    }

    /** Cambia la hoja si sigue abierta con [hitId]; `null` la cierra. */
    private fun updateSheet(hitId: Int, change: (ShareHitSheet) -> ShareHitSheet?) {
        _state.update { state -> state.sheet?.takeIf { it.hitId == hitId }?.let { state.copy(sheet = change(it)) } ?: state }
    }

    private fun start(load: suspend () -> HitDetail) {
        if (job?.isActive == true) return
        _state.update { it.copy(preparing = 0f) }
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
                if (job === self) _state.update { it.copy(preparing = null) }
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
