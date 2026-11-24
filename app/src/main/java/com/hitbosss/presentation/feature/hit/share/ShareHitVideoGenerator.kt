package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.hitbosss.R
import com.hitbosss.core.video.PublishedVideoDownloader
import com.hitbosss.core.video.VideoUnavailableException
import com.hitbosss.domain.model.HitDetail
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToLong

/** El vídeo listo para compartir: con las capas de ANI-SH o, si el montaje falló, el del Hit tal cual. */
data class ShareHitVideo(val file: File, val branded: Boolean)

/** Genera el vídeo de Compartir Hit de un Hit publicado. */
interface ShareHitVideoGenerator {
    /**
     * Baja el vídeo de [hit], lo monta y lo deja en la caché que publica el FileProvider (`shared/`). Si el montaje
     * falla, devuelve el vídeo sin capas (`branded = false`). Sin vídeo, o si el servidor no lo da (403 = URL caducada),
     * [VideoUnavailableException]; sin red, [IOException].
     *
     * @param rankingTotal competidores «de N» del ejercicio (`/summary`, H10), o `null`.
     * @param onProgress de 0 a 1.
     */
    suspend fun generate(hit: HitDetail, rankingTotal: Int?, onProgress: (Float) -> Unit): ShareHitVideo
}

/** El montaje con las capas: de [source] a [output], en [workDir]. Lanza si falla (entonces va el vídeo crudo). */
fun interface ShareHitMontage {
    suspend fun make(
        hit: HitDetail,
        rankingTotal: Int?,
        source: File,
        workDir: File,
        output: File,
        onProgress: (Float) -> Unit,
    )
}

/**
 * [ShareHitVideoGenerator] con Media3 ([ShareHitVideoComposer]). Un vídeo a la vez para toda la app (Ver Hit y el modal
 * «Hit publicado» tienen cada uno su ViewModel): el siguiente espera a que el anterior acabe o termine de deshacerse
 * al cancelarlo (la descarga para en el siguiente bloque; el Transformer se cancela antes de soltar el turno). Cada
 * vídeo trabaja en su carpeta `cache/share_hit/<uuid>/` y, al terminar, se mueve a `cache/shared/hitbosss-hit-<id>.mp4`
 * (lo que publica el FileProvider): ahí nunca hay un MP4 a medias. Antes de cada vídeo se borran los anteriores, las
 * carpetas de trabajo que quedaran (un proceso muerto) y lo que dejaba el export de la 3.x (`Hitbosss-Export-*`,
 * `Hitbosss-Source-*`, `outro_*`, con marca de tiempo y sin límite): la caché no crece.
 */
@Singleton
class Media3ShareHitVideoGenerator internal constructor(
    private val context: Context,
    private val downloader: PublishedVideoDownloader,
    montage: ShareHitMontage?,
) : ShareHitVideoGenerator {

    @Inject constructor(@ApplicationContext context: Context, downloader: PublishedVideoDownloader) :
        this(context, downloader, null)

    private val montage: ShareHitMontage = montage ?: ShareHitMontage(::compose)
    private val turn = Mutex()

    override suspend fun generate(hit: HitDetail, rankingTotal: Int?, onProgress: (Float) -> Unit): ShareHitVideo {
        val url = hit.videoUrl?.takeIf { it.isNotBlank() } ?: throw VideoUnavailableException(message = "Hit sin vídeo")
        return turn.withLock {
            val root = File(context.cacheDir, WORK_DIR)
            val sharedDir = File(context.cacheDir, SHARED_DIR)
            withContext(Dispatchers.IO) { clean(root, sharedDir) }
            val workDir = File(root, UUID.randomUUID().toString()).apply { mkdirs() }
            val source = File(workDir, SOURCE_NAME)
            val exported = File(workDir, EXPORT_NAME)
            try {
                downloader.download(url, source)
                onProgress(DOWNLOAD_SHARE)
                val branded = runCatching { montage.make(hit, rankingTotal, source, workDir, exported, onProgress) }
                    .onFailure { if (it is CancellationException) throw it }
                    .isSuccess
                // Sin capas (el montaje falló): el vídeo del Hit tal cual.
                val ready = if (branded) exported else source
                val output = File(sharedDir, "hitbosss-hit-${hit.hitId}.mp4")
                withContext(Dispatchers.IO) {
                    output.delete()
                    if (!ready.renameTo(output)) ready.copyTo(output, overwrite = true)
                }
                ShareHitVideo(output, branded)
            } finally {
                withContext(Dispatchers.IO + NonCancellable) { workDir.deleteRecursively() }
            }
        }
    }

    private suspend fun compose(
        hit: HitDetail,
        rankingTotal: Int?,
        source: File,
        workDir: File,
        output: File,
        onProgress: (Float) -> Unit,
    ) {
        val (duration, lastFrame) = withContext(Dispatchers.IO) { lastFrame(source) }
        val plan = ShareHitStoryboard.plan(hit, duration, rankingTotal)
        val avatar = plan.profilePic?.let { loadAvatar(it) }
        // El idioma de los recursos (es/en), como `hbResourceLocale`.
        val locale = Locale.forLanguageTag(context.getString(R.string.ds_language_tag))
        val renderer = ShareHitFrameRenderer(plan, ShareHitTexts.from(context, plan, locale), ShareHitArt.load(context), avatar)
        ShareHitVideoComposer(context).compose(source, plan, renderer, lastFrame, workDir, output) { progress ->
            onProgress(DOWNLOAD_SHARE + (1f - DOWNLOAD_SHARE) * progress)
        }
    }

    /** La foto del usuario con Coil (su caché); si no llega, el círculo con la inicial. */
    private suspend fun loadAvatar(url: String): Bitmap? = runCatching {
        val request = ImageRequest.Builder(context).data(url).size(AVATAR_PX).allowHardware(false).build()
        (context.imageLoader.execute(request) as? SuccessResult)?.drawable?.toBitmap()
    }.getOrNull()

    private fun clean(root: File, sharedDir: File) {
        root.deleteRecursively()
        root.mkdirs()
        sharedDir.mkdirs()
        sharedDir.listFiles()?.filter { file -> LEFTOVERS.any { it.matches(file.name) } }?.forEach { it.delete() }
    }

    internal companion object {
        const val WORK_DIR = "share_hit"
        const val SHARED_DIR = "shared"
        const val SOURCE_NAME = "source.mp4"
        const val EXPORT_NAME = "export.mp4"
        const val AVATAR_PX = 192

        /** La descarga cuenta como el primer 15 % del progreso. */
        const val DOWNLOAD_SHARE = 0.15f

        /** Vídeos de compartir anteriores y los ficheros del export de la 3.x. El cromo (PNG del perfil) se queda. */
        val LEFTOVERS = listOf(
            Regex("hitbosss-hit-\\d+\\.mp4"),
            Regex("Hitbosss-(Export|Source)-\\d+\\.mp4"),
            Regex("outro_\\d+\\.png"),
        )
    }
}

/** Duración del vídeo (s) y su último fotograma (ya girado) recortado a 1080 × 1920. */
internal fun lastFrame(source: File): Pair<Double, Bitmap> {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(source.absolutePath)
        val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            ?: throw IOException("Sin duración")
        val atUs = ((durationMs - LAST_FRAME_MARGIN_MS).coerceAtLeast(0) * 1_000.0).roundToLong()
        val frame = retriever.getFrameAtTime(atUs, MediaMetadataRetriever.OPTION_CLOSEST)
            ?: retriever.getFrameAtTime(atUs, MediaMetadataRetriever.OPTION_PREVIOUS_SYNC)
            ?: throw IOException("Sin fotograma")
        return durationMs / 1_000.0 to ShareHitFrameRenderer.cover(uprightFrame(retriever, frame))
    } finally {
        retriever.release()
    }
}

/** Algunos decodificadores devuelven el fotograma sin aplicar la rotación del vídeo: se gira aquí. */
private fun uprightFrame(retriever: MediaMetadataRetriever, frame: Bitmap): Bitmap {
    val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
    val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: return frame
    val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: return frame
    val quarterTurn = rotation == 90 || rotation == 270
    val unrotated = quarterTurn && width != height && frame.width == width && frame.height == height
    if (!unrotated) return frame
    return Bitmap.createBitmap(frame, 0, 0, frame.width, frame.height, Matrix().apply { postRotate(rotation.toFloat()) }, true)
}

private const val LAST_FRAME_MARGIN_MS = 50L
