package com.hitbosss.core.upload

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * [VideoExporter] con Media3 Transformer (recorte) + `MediaMuxer` (remux compatible con iOS), como la 3.x
 * (`EditVideoViewModel.trimVideo`/`ensureIosCompatible`, que se borran con F5.5). A diferencia de la 3.x, un fallo no
 * cae al original sin recortar: lanza (los segmentos se refieren al vídeo recortado).
 */
class Media3VideoExporter @Inject constructor(
    @ApplicationContext private val context: Context,
) : VideoExporter {

    override suspend fun export(source: File, trim: PendingTrim?, output: File): ExportedVideo {
        if (!source.exists()) throw IOException("No existe el vídeo de origen")
        val trimmed = File(output.parentFile, TRIM_TMP)
        try {
            val toRemux = if (trim != null) {
                trimmed.delete()
                trim(source, trim, trimmed)
                trimmed
            } else {
                source
            }
            return withContext(Dispatchers.IO) {
                remuxForIos(toRemux, output)
                ExportedVideo(durationSeconds(output))
            }
        } catch (e: IOException) {
            output.delete()
            throw e
        } finally {
            trimmed.delete()
        }
    }

    /** Transformer exige un hilo con `Looper`: se crea y arranca en el principal; los callbacks llegan ahí. */
    @OptIn(UnstableApi::class)
    private suspend fun trim(source: File, trim: PendingTrim, out: File) = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
            val item = MediaItem.Builder()
                .setUri(Uri.fromFile(source))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs((trim.start * 1000).toLong().coerceAtLeast(0))
                        .setEndPositionMs((trim.end * 1000).toLong())
                        .build(),
                )
                .build()
            val transformer = Transformer.Builder(context)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (cont.isActive) cont.resume(Unit)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        if (cont.isActive) cont.resumeWithException(IOException("Fallo al recortar", exportException))
                    }
                })
                .build()
            // `cancel()` exige el hilo de la app (el principal) y la cancelación llega desde otro: se le manda allí.
            val appThread = Handler(Looper.getMainLooper())
            cont.invokeOnCancellation { appThread.post { runCatching { transformer.cancel() } } }
            try {
                transformer.start(EditedMediaItem.Builder(item).build(), out.absolutePath)
            } catch (e: Exception) {
                if (cont.isActive) cont.resumeWithException(IOException("Fallo al recortar", e))
            }
        }
    }

    /** Copia la pista de vídeo y las de audio AAC (descarta AMR-NB y otros que iOS no reproduce) y la rotación. */
    private fun remuxForIos(src: File, out: File) {
        out.delete()
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var started = false
        try {
            extractor.setDataSource(src.absolutePath)
            val keep = (0 until extractor.trackCount).filter { i ->
                val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
                mime.startsWith("video/") || mime == MediaFormat.MIMETYPE_AUDIO_AAC
            }
            if (keep.none { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("video/") }) {
                throw IOException("El vídeo no tiene pista de vídeo")
            }
            muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            rotationOf(src).takeIf { it != 0 }?.let { muxer.setOrientationHint(it) }
            val indexMap = keep.associateWith { i ->
                extractor.selectTrack(i)
                muxer.addTrack(extractor.getTrackFormat(i))
            }
            muxer.start()
            started = true
            // Buffer al mayor max-input-size de las pistas (suelo de 1 MB): una muestra mayor que el buffer haría
            // fallar `readSampleData`.
            val maxSample = keep.maxOf { i ->
                runCatching { extractor.getTrackFormat(i).getInteger(MediaFormat.KEY_MAX_INPUT_SIZE) }.getOrDefault(0)
            }
            val buffer = ByteBuffer.allocate(maxSample.coerceAtLeast(1 shl 20))
            val info = MediaCodec.BufferInfo()
            while (true) {
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) break
                info.offset = 0
                info.size = size
                info.presentationTimeUs = extractor.sampleTime
                info.flags = extractor.sampleFlags
                indexMap[extractor.sampleTrackIndex]?.let { muxer.writeSampleData(it, buffer, info) }
                extractor.advance()
            }
            muxer.stop()
            started = false
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            throw IOException("Fallo al remuxar", e)
        } finally {
            if (started) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun rotationOf(file: File): Int = MediaMetadataRetriever().run {
        try {
            setDataSource(file.absolutePath)
            extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        } catch (e: Exception) {
            0
        } finally {
            runCatching { release() }
        }
    }

    private fun durationSeconds(file: File): Double = MediaMetadataRetriever().run {
        try {
            setDataSource(file.absolutePath)
            val ms = extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                ?: throw IOException("Sin duración")
            ms / 1000.0
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            throw IOException("No se pudo leer la duración", e)
        } finally {
            runCatching { release() }
        }
    }

    private companion object {
        const val TRIM_TMP = "export_trim.tmp.mp4"
    }
}
