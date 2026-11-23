package com.hitbosss.core.video

import android.content.Context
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
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Recorta un vídeo con Media3 Transformer (A11): de [start] a [end] segundos de [source] en [output]. Lo usan la
 * exportación de la subida ([Media3VideoExporter]) y editar un HIT de la 3.x. No toca [source]; si falla lanza
 * [IOException].
 */
class VideoTrimmer @Inject constructor(@ApplicationContext private val context: Context) {

    /** Transformer exige un hilo con `Looper`: se crea y arranca en el principal; los callbacks llegan ahí. */
    @OptIn(UnstableApi::class)
    suspend fun trim(source: File, start: Double, end: Double, output: File) = withContext(Dispatchers.Main) {
        output.delete()
        suspendCancellableCoroutine { cont ->
            val item = MediaItem.Builder()
                .setUri(Uri.fromFile(source))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs((start * MS_PER_SECOND).toLong().coerceAtLeast(0))
                        .setEndPositionMs((end * MS_PER_SECOND).toLong())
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
                transformer.start(EditedMediaItem.Builder(item).build(), output.absolutePath)
            } catch (e: Exception) {
                if (cont.isActive) cont.resumeWithException(IOException("Fallo al recortar", e))
            }
        }
    }

    private companion object {
        const val MS_PER_SECOND = 1000
    }
}
