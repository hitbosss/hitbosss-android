package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.google.common.collect.ImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToLong

/**
 * Monta el vídeo de Compartir Hit con Media3 Transformer (profile.md ANI-SH «Cómo se genera en Android»): una secuencia
 * con (1) el vídeo del Hit desde el inicio del levantamiento, recortado para llenar 1080 × 1920 y con la capa de la fase 1
 * del formato encima (cabecera en Épico y Limpio B, logo en Limpio A), y (2) el último fotograma congelado durante lo
 * fijo del formato (≈10,13 s en Épico: flash, gris, velo, tarjeta, corte y cierre; 3,45 s en los Limpios: corte y
 * cierre) en un overlay que se redibuja en cada fotograma. H.264 + AAC; el audio es el del levantamiento y silencio
 * después (sin música: B51, X8).
 */
class ShareHitVideoComposer(private val context: Context) {

    /**
     * @param lastFrame el último fotograma del tramo, ya recortado a 1080 × 1920 ([ShareHitFrameRenderer.cover]).
     * @param onProgress de 0 a 1, en el hilo principal.
     * @throws IOException si el export falla (el llamador comparte entonces el vídeo sin capas).
     */
    @OptIn(UnstableApi::class)
    suspend fun compose(
        source: File,
        plan: ShareHitPlan,
        renderer: ShareHitFrameRenderer,
        lastFrame: Bitmap,
        workDir: File,
        output: File,
        onProgress: (Float) -> Unit = {},
    ) {
        workDir.mkdirs()
        val still = File(workDir, STILL_NAME)
        withContext(Dispatchers.IO) {
            still.outputStream().use { lastFrame.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
        }
        // Pintar la cabecera y el gris es trabajo de CPU: fuera del hilo principal (el Transformer sí va en él).
        val (header, gray) = withContext(Dispatchers.Default) {
            val header = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888).also { renderer.drawHeader(Canvas(it)) }
            // Solo Épico pasa el fotograma a gris.
            header to if (plan.format == ShareHitVideoFormat.Epic) ShareHitFrameRenderer.grayscale(lastFrame) else null
        }
        val composition = composition(source, still, plan, renderer, header, gray)
        output.delete()
        try {
            run(composition, output, onProgress)
        } catch (e: Exception) {
            // También al cancelar: ningún MP4 cortado.
            output.delete()
            throw e
        } finally {
            still.delete()
        }
    }

    @OptIn(UnstableApi::class)
    private fun composition(
        source: File,
        still: File,
        plan: ShareHitPlan,
        renderer: ShareHitFrameRenderer,
        header: Bitmap,
        gray: Bitmap?,
    ): Composition {
        val fill = { Presentation.createForWidthAndHeight(WIDTH, HEIGHT, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP) }
        val clip = MediaItem.Builder()
            .setUri(Uri.fromFile(source))
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs((plan.clipStart * MS).roundToLong())
                    .build(),
            )
            .build()
        val video = EditedMediaItem.Builder(clip)
            .setEffects(
                Effects(emptyList(), listOf(fill(), OverlayEffect(ImmutableList.of<TextureOverlay>(BitmapOverlay.createStaticBitmapOverlay(header))))),
            )
            .build()
        val durationMs = (plan.afterLift * MS).roundToLong()
        val card = EditedMediaItem.Builder(
            MediaItem.Builder()
                .setUri(Uri.fromFile(still))
                .setMimeType(MimeTypes.IMAGE_PNG)
                .setImageDurationMs(durationMs)
                .build(),
        )
            .setFrameRate(FRAME_RATE)
            .setEffects(Effects(emptyList(), listOf(fill(), OverlayEffect(ImmutableList.of<TextureOverlay>(CardOverlay(plan, renderer, gray))))))
            .build()
        return Composition.Builder(ImmutableList.of(EditedMediaItemSequence(listOf(video, card))))
            // El fotograma congelado no trae audio: el Transformer pone silencio para que el MP4 tenga una sola pista AAC.
            .experimentalSetForceAudioTrack(true)
            .build()
    }

    /**
     * Transformer exige un hilo con `Looper`: se crea, arranca y cancela en el principal; los callbacks llegan ahí. Al
     * cancelar la corrutina, `cancel()` se llama antes de salir (ya en el principal): cuando vuelve, el Transformer ha
     * soltado la salida y el siguiente vídeo puede usar la caché.
     */
    @OptIn(UnstableApi::class)
    private suspend fun run(composition: Composition, output: File, onProgress: (Float) -> Unit): Unit = withContext(Dispatchers.Main) {
        val main = Handler(Looper.getMainLooper())
        val holder = ProgressHolder()
        var listener: ((Throwable?) -> Unit)? = null
        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    listener?.invoke(null)
                }

                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    listener?.invoke(IOException("Fallo al montar el vídeo", exportException))
                }
            })
            .build()
        lateinit var poll: Runnable
        poll = Runnable {
            if (transformer.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) onProgress(holder.progress / PERCENT)
            main.postDelayed(poll, PROGRESS_POLL_MS)
        }
        try {
            suspendCancellableCoroutine<Unit> { cont ->
                listener = { error ->
                    if (cont.isActive) {
                        if (error == null) cont.resume(Unit) else cont.resumeWithException(error)
                    }
                }
                try {
                    transformer.start(composition, output.absolutePath)
                    main.postDelayed(poll, PROGRESS_POLL_MS)
                } catch (e: Exception) {
                    if (cont.isActive) cont.resumeWithException(IOException("Fallo al montar el vídeo", e))
                }
            }
        } catch (e: CancellationException) {
            runCatching { transformer.cancel() }
            throw e
        } finally {
            main.removeCallbacks(poll)
            listener = null
        }
    }

    /**
     * Las capas desde el fin de la fase 1, redibujadas en cada fotograma según su instante. Dos lienzos alternos: la textura solo
     * se vuelve a subir cuando cambia el bitmap. El primer instante que llega es el del flash (los tiempos de la
     * secuencia pueden venir desplazados).
     */
    @OptIn(UnstableApi::class)
    private class CardOverlay(
        private val plan: ShareHitPlan,
        private val renderer: ShareHitFrameRenderer,
        private val gray: Bitmap?,
    ) : BitmapOverlay() {
        private val buffers = Array(2) { Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888) }
        private var next = 0
        private var firstUs = -1L
        private var lastUs = Long.MIN_VALUE
        private var last: Bitmap = buffers[0]

        override fun getBitmap(presentationTimeUs: Long): Bitmap {
            if (presentationTimeUs == lastUs) return last
            if (firstUs < 0) firstUs = presentationTimeUs
            lastUs = presentationTimeUs
            val time = plan.flashAt + (presentationTimeUs - firstUs) / US
            val bitmap = buffers[next]
            next = 1 - next
            renderer.drawAfterFlash(Canvas(bitmap), time, base = null, gray = gray)
            last = bitmap
            return bitmap
        }
    }

    companion object {
        const val WIDTH = 1080
        const val HEIGHT = 1920
        const val FRAME_RATE = 30
        private const val MS = 1_000.0
        private const val US = 1_000_000.0
        private const val PERCENT = 100f
        private const val PROGRESS_POLL_MS = 250L
        private const val PNG_QUALITY = 100
        private const val STILL_NAME = "still.png"
    }
}
