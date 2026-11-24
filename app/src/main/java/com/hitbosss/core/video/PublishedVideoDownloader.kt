package com.hitbosss.core.video

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject

/** Baja el vídeo publicado de un HIT a un fichero local (para revisarlo otra vez). Bloqueante: desde un hilo de fondo. */
interface PublishedVideoDownloader {
    /** Escribe el vídeo de [url] en [target] (lo reemplaza); si falla, [IOException] y sin fichero a medias. */
    @Throws(IOException::class)
    fun download(url: String, target: File)
}

/**
 * [PublishedVideoDownloader] con `HttpURLConnection`: un GET sin cabeceras propias (la URL del vídeo ya viene firmada o
 * es pública; sin `Authorization`). Escribe en un temporal y lo renombra al acabar. La URL no se registra en ningún log.
 */
class HttpPublishedVideoDownloader @Inject constructor() : PublishedVideoDownloader {

    override fun download(url: String, target: File) {
        target.parentFile?.mkdirs()
        val partial = File(target.parentFile, "${target.name}.part")
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            val code = connection.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            connection.inputStream.use { input -> partial.outputStream().use { input.copyTo(it) } }
            if (!partial.renameTo(target)) {
                target.delete()
                if (!partial.renameTo(target)) throw IOException("No se pudo guardar el vídeo")
            }
        } catch (e: IOException) {
            partial.delete()
            throw e
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 30_000
    }
}
