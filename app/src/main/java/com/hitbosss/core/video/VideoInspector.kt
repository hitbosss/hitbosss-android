package com.hitbosss.core.video

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build
import java.io.File
import java.io.IOException
import javax.inject.Inject

/** Lo que se lee de un vídeo local sin reproducirlo: duración y miniaturas. Bloqueante: desde un hilo de fondo. */
interface VideoInspector {
    /** Duración en segundos; `null` si no se puede leer. */
    fun durationSeconds(file: File): Double?

    /** [count] fotogramas equiespaciados de [width] × [height] como mucho (la tira de la revisión). */
    fun frames(file: File, count: Int, width: Int, height: Int): List<Bitmap>
}

/** [VideoInspector] con `MediaMetadataRetriever` (el de la 3.x: `generateFrames` de «Divide el vídeo»). */
class AndroidVideoInspector @Inject constructor() : VideoInspector {

    override fun durationSeconds(file: File): Double? = retrieve(file) { r ->
        r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.takeIf { it > 0 }
            ?.let { it / MS_PER_SECOND }
    }

    override fun frames(file: File, count: Int, width: Int, height: Int): List<Bitmap> = retrieve(file) { r ->
        val durationUs = (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) * US_PER_MS
        if (durationUs <= 0) return@retrieve emptyList()
        (0 until count).mapNotNull { i ->
            // El centro de cada tramo: la miniatura representa lo que hay debajo de ella en la tira.
            val timeUs = durationUs * (2 * i + 1) / (2 * count)
            runCatching { r.scaledFrame(timeUs, width, height) }.getOrNull()
        }
    } ?: emptyList()

    /** El fotograma más cercano (sync) a [timeUs], dentro de [width] × [height] sin deformar. */
    private fun MediaMetadataRetriever.scaledFrame(timeUs: Long, width: Int, height: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            return getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, width, height)
        }
        // API 26: no hay getScaledFrameAtTime; se escala el fotograma completo.
        val frame = getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: return null
        val scale = minOf(width.toFloat() / frame.width, height.toFloat() / frame.height)
        if (scale >= 1f) return frame
        val scaled = Bitmap.createScaledBitmap(
            frame,
            (frame.width * scale).toInt().coerceAtLeast(1),
            (frame.height * scale).toInt().coerceAtLeast(1),
            true,
        )
        if (scaled !== frame) frame.recycle()
        return scaled
    }

    private fun <T> retrieve(file: File, block: (MediaMetadataRetriever) -> T?): T? {
        if (!file.exists()) return null
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            block(retriever)
        } catch (e: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private companion object {
        const val MS_PER_SECOND = 1000.0
        const val US_PER_MS = 1000L
    }
}

/** Duración de un fichero que debería ser un vídeo; si no se puede leer, [IOException]. */
@Throws(IOException::class)
internal fun VideoInspector.requireDuration(file: File): Double =
    durationSeconds(file) ?: throw IOException("No se pudo leer la duración")
