package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.deeplink.AppLink
import com.hitbosss.core.media.ImageExporter
import com.hitbosss.core.media.PngImage
import com.hitbosss.core.media.ShareApp
import com.hitbosss.core.media.ShareApps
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
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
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

/**
 * Formatos de la hoja, en el orden del carrusel de su pestaña (SHR-15); [video], el vídeo que genera cada uno, o
 * [image], la imagen.
 */
enum class ShareHitFormat(val tab: ShareHitTab, val video: ShareHitVideoFormat? = null, val image: ShareHitImageFormat? = null) {
    Epic(ShareHitTab.Video, video = ShareHitVideoFormat.Epic),
    CleanA(ShareHitTab.Video, video = ShareHitVideoFormat.CleanA),
    CleanB(ShareHitTab.Video, video = ShareHitVideoFormat.CleanB),
    DarkCard(ShareHitTab.Image, image = ShareHitImageFormat.DarkCard),
    LightCard(ShareHitTab.Image, image = ShareHitImageFormat.LightCard),
    Minimal(ShareHitTab.Image, image = ShareHitImageFormat.Minimal),
    ;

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
 * @param rankingTotal competidores «de N» del ejercicio para la tarjeta de Épico (vista previa y vídeo); `null` mientras
 *   se lee, si falla o si el Hit no está en el ranking.
 * @param videoPage formato elegido en Vídeo; [imagePage], en Imagen: cada pestaña recuerda el suyo.
 * @param pendingImage la imagen que se está dibujando y preparando para compartir: los destinos esperan.
 */
data class ShareHitSheet(
    val hitId: Int,
    val hit: HitDetail? = null,
    val rankingTotal: Int? = null,
    val tab: ShareHitTab = ShareHitTab.Video,
    val videoPage: Int = 0,
    val imagePage: Int = 0,
    val pendingImage: ShareHitImageFormat? = null,
) {
    val formats: List<ShareHitFormat> get() = ShareHitFormat.of(tab)
    val page: Int get() = if (tab == ShareHitTab.Video) videoPage else imagePage
    val format: ShareHitFormat get() = formats[page]

    /** Los destinos hacen algo: el Hit ya leído y ninguna imagen a medias. */
    val canShare: Boolean get() = hit != null && pendingImage == null

    /** El enlace de «Copiar enlace»: el del API (`<api>/deeplink/hit/<hitId>`, F15.18). */
    val link: String get() = AppLink.hitUrl(hitId)
}

/**
 * @param sheet la hoja «Compartir Hit»; `null` = cerrada.
 * @param preparing mientras se genera el vídeo (16.2): el diálogo «Preparando tu vídeo» con el avance, sobre Ver Hit; la
 *   hoja sigue en [sheet] (oculta) y vuelve al acabar, al cancelar o con el error (16.6). `null` = nada en marcha.
 */
data class ShareHitUiState(val sheet: ShareHitSheet? = null, val preparing: Float? = null)

sealed interface ShareHitAction {
    data class SelectTab(val tab: ShareHitTab) : ShareHitAction

    /** El carrusel se paró en [page] de la pestaña abierta. */
    data class SelectPage(val page: Int) : ShareHitAction
    data class ShareTo(val destination: ShareHitDestination) : ShareHitAction

    /** «Reintentar» del aviso de error (16.6): el mismo vídeo al mismo destino. */
    data object Retry : ShareHitAction

    /** Android 8–9: el permiso de escribir en la galería, denegado (como el cromo, PRF-03.4). */
    data object SavePermissionDenied : ShareHitAction

    /** «Copiar enlace» (SHR-17): la hoja sigue abierta. */
    data object CopyLink : ShareHitAction
    data object Close : ShareHitAction
}

/** Lo que se manda a otra app: el MP4 de un formato de vídeo o el PNG de una imagen (`content://` del FileProvider). */
sealed interface ShareHitMedia {
    val mimeType: String

    data class Video(val file: File) : ShareHitMedia {
        override val mimeType: String get() = MIME_MP4
    }

    data class Image(val uri: Uri, val format: ShareHitImageFormat) : ShareHitMedia {
        override val mimeType: String get() = MIME_PNG
    }
}

/** Adónde va: la hoja del sistema, una app directa ([packageName]) o el editor de Stories de Instagram (con App ID). */
sealed interface ShareHitTarget {
    data object System : ShareHitTarget
    data class App(val packageName: String) : ShareHitTarget

    /** Vídeo o tarjeta como fondo de la Story; Minimal como sticker (16.3, 16.5). */
    data class InstagramStory(val packageName: String, val appId: String) : ShareHitTarget
}

sealed interface ShareHitEvent {
    /** Mandar [media] a [target]; si la app no lo abre, a la hoja del sistema. */
    data class Send(val media: ShareHitMedia, val target: ShareHitTarget) : ShareHitEvent

    /** Dibujar [format] a su tamaño de PNG y devolverlo con [ShareHitViewModel.onImageRendered]. */
    data class RenderImage(val format: ShareHitImageFormat) : ShareHitEvent

    /** Toast de error: no se pudo leer el Hit (fuera de la hoja) o preparar la imagen (dentro). */
    data class Failed(val error: UiError) : ShareHitEvent

    /** No se pudo preparar el vídeo (16.6): la hoja vuelve con el aviso y «Reintentar». */
    data class PrepareFailed(val error: UiError) : ShareHitEvent

    /** Guardado en la galería (16.7): háptica y el aviso del vídeo o de la imagen, con «Ver» si hay [uri]. */
    data class Saved(val video: Boolean, val uri: Uri?) : ShareHitEvent

    /** No se pudo guardar; con el permiso denegado, el aviso lleva «Ajustes» (como el cromo). */
    data class SaveFailed(val permissionDenied: Boolean) : ShareHitEvent

    /** Copiar [url] al portapapeles con háptica de éxito (y el Toast hasta Android 12, Q20). */
    data class CopyLink(val url: String) : ShareHitEvent
}

/**
 * Compartir Hit desde Ver Hit y desde el modal «Hit publicado»: abre la hoja «Compartir Hit» (SHR-15) con sus
 * pestañas, formatos, destinos y «Copiar enlace». Al abrirla con un Hit que está en el ranking lee el total «de N» del
 * ejercicio (`GET /v2/ranking/{sport}/summary` sin filtros, H10; si falla, el puesto va sin «de N») para la tarjeta de
 * Épico (vista previa y vídeo).
 *
 * Destinos (SHR-15/16, B26): **Stories** a Instagram (con App ID, su editor de Stories con el vídeo o la tarjeta de
 * fondo y Minimal como sticker; sin él, el archivo a Instagram como el cromo), **TikTok** y **WhatsApp** el archivo
 * directo a la app; si no está, la hoja del sistema, como **Más**. **Guardar**, a la galería (16.7). Con un formato de
 * vídeo, el diálogo «Preparando tu vídeo» (16.2) mientras se genera y, si falla, la hoja vuelve con «Reintentar» (16.6).
 * Con una imagen, la hoja sigue abierta: la pantalla la dibuja ([ShareHitEvent.RenderImage]) y aquí se deja en
 * `files/shared/` o en la galería. Si el vídeo da 403 (URL firmada caducada), relee el Hit y lo intenta una vez más. Un
 * vídeo a la vez; cancelar para la descarga o el montaje y no manda nada.
 */
@HiltViewModel
class ShareHitViewModel @Inject constructor(
    private val hits: HitRepository,
    private val ranking: RankingRepository,
    private val generator: ShareHitVideoGenerator,
    private val images: ImageExporter,
    private val apps: ShareApps,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(ShareHitUiState())
    val state: StateFlow<ShareHitUiState> = _state.asStateFlow()

    private val _events = Channel<ShareHitEvent>(Channel.BUFFERED)
    val events: Flow<ShareHitEvent> = _events.receiveAsFlow()

    private var job: Job? = null

    private var loadJob: Job? = null

    private var imageJob: Job? = null

    /** Adónde va la imagen que se está dibujando ([ShareHitSheet.pendingImage]). */
    private var imageDestination: ShareHitDestination? = null

    /** El vídeo que falló, para «Reintentar». */
    private var failed: Pair<ShareHitVideoFormat, ShareHitDestination>? = null

    /** El total «de N» del Hit de la hoja abierta: se lee una vez y lo usan la vista previa y el vídeo. */
    private var total: Pair<Int, Deferred<Int?>>? = null

    /** Desde Ver Hit: abre la hoja con el Hit ya cargado. Mientras se genera un vídeo, nada. */
    fun share(hit: HitDetail) {
        if (job?.isActive == true) return
        loadJob?.cancel()
        failed = null
        _state.update { it.copy(sheet = ShareHitSheet(hit.hitId, hit)) }
        pruneShared()
        loadTotal(hit)
    }

    /** Desde el modal «Hit publicado»: abre la hoja al momento y lee el Hit (con su `videoUrl` vigente). */
    fun share(hitId: Int) {
        if (job?.isActive == true) return
        loadJob?.cancel()
        failed = null
        _state.update { it.copy(sheet = ShareHitSheet(hitId)) }
        pruneShared()
        loadJob = viewModelScope.launch {
            val result = hits.getHit(hitId)
            ensureActive()
            result
                .onSuccess { hit ->
                    updateSheet(hitId) { it.copy(hit = hit) }
                    loadTotal(hit)
                }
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
                val hit = sheet.hit?.takeIf { sheet.canShare && _state.value.preparing == null } ?: return
                sheet.format.image?.let { image ->
                    imageDestination = action.destination
                    updateSheet(sheet.hitId) { it.copy(pendingImage = image) }
                    _events.trySend(ShareHitEvent.RenderImage(image))
                    return
                }
                val format = sheet.format.video ?: return
                start(format, action.destination) { hit }
            }
            ShareHitAction.Retry -> {
                val (format, destination) = failed ?: return
                val hit = sheet.hit ?: return
                start(format, destination) { hit }
            }
            ShareHitAction.SavePermissionDenied -> _events.trySend(ShareHitEvent.SaveFailed(permissionDenied = true))
            ShareHitAction.CopyLink -> _events.trySend(ShareHitEvent.CopyLink(sheet.link))
            ShareHitAction.Close -> {
                loadJob?.cancel()
                loadJob = null
                imageJob?.cancel()
                imageJob = null
                imageDestination = null
                failed = null
                total?.second?.cancel()
                total = null
                _state.update { it.copy(sheet = null) }
            }
        }
    }

    /**
     * La imagen [format] ya dibujada ([image], `null` si no se pudo): a la galería con «Guardar»; si no, a
     * `files/shared/` y a su destino. Si falla, el aviso de error. Se ignora si la hoja ya no espera esa imagen (cerrada
     * o es otra).
     */
    fun onImageRendered(format: ShareHitImageFormat, image: PngImage?) {
        val sheet = _state.value.sheet ?: return
        val destination = imageDestination
        if (sheet.pendingImage != format || destination == null || imageJob?.isActive == true) return
        val hitId = sheet.hitId
        imageJob = viewModelScope.launch {
            val fileName = format.fileName(hitId)
            if (destination == ShareHitDestination.Save) {
                val result = image?.let { images.saveToGallery(fileName, it) } ?: Result.failure(IllegalStateException("PNG not rendered"))
                ensureActive()
                updateSheet(hitId) { it.copy(pendingImage = null) }
                result
                    .onSuccess { _events.send(ShareHitEvent.Saved(video = false, uri = it)) }
                    .onFailure { _events.send(ShareHitEvent.SaveFailed(permissionDenied = false)) }
                return@launch
            }
            val result = image?.let { images.shareableUri(fileName, it) } ?: Result.failure(IllegalStateException("PNG not rendered"))
            ensureActive()
            updateSheet(hitId) { it.copy(pendingImage = null) }
            result
                .onSuccess { uri ->
                    val media = ShareHitMedia.Image(uri, format)
                    _events.send(ShareHitEvent.Send(media, target(destination, media)))
                }
                // Un fallo al escribir el fichero no es «sin conexión»: siempre el genérico.
                .onFailure { _events.send(ShareHitEvent.Failed(IllegalStateException(it).toUiError(context))) }
        }
    }

    /** «Cancelar» del diálogo «Preparando tu vídeo»: para el vídeo y vuelve la hoja, sin aviso. */
    fun cancel() {
        job?.cancel()
        job = null
        _state.update { it.copy(preparing = null) }
    }

    /** Al abrir la hoja: fuera de `files/shared/` lo compartido hace más de 24 h. */
    private fun pruneShared() {
        viewModelScope.launch { images.pruneShared() }
    }

    /** Cambia la hoja si sigue abierta con [hitId]; `null` la cierra. */
    private fun updateSheet(hitId: Int, change: (ShareHitSheet) -> ShareHitSheet?) {
        _state.update { state -> state.sheet?.takeIf { it.hitId == hitId }?.let { state.copy(sheet = change(it)) } ?: state }
    }

    /** Lee el total «de N» de [hit] (solo si está en el ranking) y lo pone en la hoja. */
    private fun loadTotal(hit: HitDetail) {
        total?.second?.cancel()
        total = null
        if (hit.position == null) return
        val deferred = viewModelScope.async {
            rankingTotal(hit).also { value -> updateSheet(hit.hitId) { it.copy(rankingTotal = value) } }
        }
        total = hit.hitId to deferred
    }

    /** El total de la hoja si ya se está leyendo para este Hit; si no, se lee ahora. */
    private suspend fun totalFor(hit: HitDetail): Int? {
        val pending = total?.takeIf { it.first == hit.hitId && !it.second.isCancelled }?.second
        return if (pending != null) pending.await() else rankingTotal(hit)
    }

    /**
     * Adónde va [media] con [destination]: Stories, TikTok y WhatsApp a su app si está (y acepta ese tipo); si no, y
     * con «Más», la hoja del sistema.
     */
    private fun target(destination: ShareHitDestination, media: ShareHitMedia): ShareHitTarget {
        val app = when (destination) {
            ShareHitDestination.Stories -> ShareApp.Instagram
            ShareHitDestination.TikTok -> ShareApp.TikTok
            ShareHitDestination.WhatsApp -> ShareApp.WhatsApp
            ShareHitDestination.More, ShareHitDestination.Save -> return ShareHitTarget.System
        }
        val packageName = apps.packageFor(app, media.mimeType) ?: return ShareHitTarget.System
        if (app == ShareApp.Instagram) apps.instagramAppId?.let { return ShareHitTarget.InstagramStory(packageName, it) }
        return ShareHitTarget.App(packageName)
    }

    /** Genera [format] con el diálogo «Preparando» y lo manda a [destination] (o a la galería). */
    private fun start(format: ShareHitVideoFormat, destination: ShareHitDestination, load: suspend () -> HitDetail) {
        if (job?.isActive == true) return
        failed = null
        _state.update { it.copy(preparing = 0f) }
        // Perezosa: `job` ya apunta a ella cuando empieza (el despachador principal la correría al momento).
        val launched = viewModelScope.launch(start = CoroutineStart.LAZY) {
            val self = coroutineContext[Job]
            try {
                val hit = load()
                // Solo la tarjeta de Épico lleva «de N».
                val total = if (format == ShareHitVideoFormat.Epic) hit.position?.let { totalFor(hit) } else null
                val onProgress: (Float) -> Unit = { progress ->
                    if (job === self) _state.update { it.copy(preparing = progress.coerceIn(0f, 1f)) }
                }
                val video = try {
                    generator.generate(hit, format, total, onProgress)
                } catch (e: VideoUnavailableException) {
                    if (!e.isForbidden) throw e
                    // La URL firmada caducó: se relee el Hit (su `videoUrl` vigente) y se reintenta una sola vez.
                    generator.generate(hits.getHit(hit.hitId).getOrThrow(), format, total, onProgress)
                }
                ensureActive()
                if (destination == ShareHitDestination.Save) {
                    val saved = images.saveVideoToGallery(video.file.name, video.file)
                    ensureActive()
                    saved
                        .onSuccess { _events.send(ShareHitEvent.Saved(video = true, uri = it)) }
                        .onFailure { _events.send(ShareHitEvent.SaveFailed(permissionDenied = false)) }
                } else {
                    val media = ShareHitMedia.Video(video.file)
                    _events.send(ShareHitEvent.Send(media, target(destination, media)))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (job === self) failed = format to destination
                _events.send(ShareHitEvent.PrepareFailed(e.toUiError(context)))
            } finally {
                // Un vídeo cancelado no borra el diálogo de otro que ya haya empezado.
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

private const val MIME_MP4 = "video/mp4"
private const val MIME_PNG = "image/png"
