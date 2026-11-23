package com.hitbosss.core.upload

import java.io.File
import java.io.IOException

/** Duración del fichero final que ha escrito [VideoExporter.export]. */
data class ExportedVideo(val durationSeconds: Double)

/**
 * Paso 1 de la subida (01-architecture §5, A11): recorta [source] con [trim] (segundos de la grabación) y lo remuxa a un
 * MP4 que reproduce iOS (sin audio AMR, con su rotación) en [output]. **Nunca** modifica ni borra [source]. Si no
 * puede, lanza [IOException] (y no deja [output] a medias).
 */
interface VideoExporter {
    @Throws(IOException::class)
    suspend fun export(source: File, trim: PendingTrim?, output: File): ExportedVideo
}
