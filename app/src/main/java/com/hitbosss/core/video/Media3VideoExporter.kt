package com.hitbosss.core.video

import com.hitbosss.core.upload.ExportedVideo
import com.hitbosss.core.upload.PendingTrim
import com.hitbosss.core.upload.VideoExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject

/**
 * [VideoExporter] de la subida (paso 1, A11): recorta con [VideoTrimmer] (Media3 Transformer) si hay recorte y pasa
 * el resultado por [IosCompatibleRemux]. Un fallo no cae al original sin recortar: lanza (los segmentos se refieren al
 * vídeo recortado).
 */
class Media3VideoExporter @Inject constructor(
    private val trimmer: VideoTrimmer,
    private val inspector: VideoInspector,
) : VideoExporter {

    override suspend fun export(source: File, trim: PendingTrim?, output: File): ExportedVideo {
        if (!source.exists()) throw IOException("No existe el vídeo de origen")
        val trimmed = File(output.parentFile, TRIM_TMP)
        try {
            val toRemux = if (trim != null) {
                trimmer.trim(source, trim.start, trim.end, trimmed)
                trimmed
            } else {
                source
            }
            return withContext(Dispatchers.IO) {
                IosCompatibleRemux.remux(toRemux, output)
                ExportedVideo(inspector.requireDuration(output))
            }
        } catch (e: IOException) {
            output.delete()
            throw e
        } finally {
            trimmed.delete()
        }
    }

    private companion object {
        const val TRIM_TMP = "export_trim.tmp.mp4"
    }
}
