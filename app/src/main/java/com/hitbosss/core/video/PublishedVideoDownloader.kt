package com.hitbosss.core.video

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import kotlin.coroutines.coroutineContext

/** Baja el vídeo publicado de un HIT a un fichero local (Editar inicio, Compartir Hit). */
interface PublishedVideoDownloader {
    /**
     * Escribe el vídeo de [url] en [target] (lo reemplaza). Fallo de red (conexión, timeout, cuerpo cortado):
     * [IOException]; respuesta fuera de 2xx, pasa del tope o no se puede guardar: [VideoUnavailableException]. Si se
     * cancela la corrutina, para en el siguiente bloque. En todos los casos, sin fichero a medias.
     */
    @Throws(IOException::class, VideoUnavailableException::class)
    suspend fun download(url: String, target: File)
}

/**
 * [PublishedVideoDownloader] con `HttpURLConnection`: un GET sin cabeceras propias (la URL del vídeo ya viene firmada o
 * es pública; sin `Authorization`). Escribe en un temporal y lo renombra al acabar. Tope de [maxBytes] (por
 * `Content-Length` y mientras copia: un vídeo de competición no llega ni de lejos). La URL no se registra en ningún log.
 */
class HttpPublishedVideoDownloader internal constructor(private val maxBytes: Long) : PublishedVideoDownloader {

    @Inject constructor() : this(MAX_BYTES)

    override suspend fun download(url: String, target: File) = withContext(Dispatchers.IO) {
        target.parentFile?.mkdirs()
        val partial = File(target.parentFile, "${target.name}.part")
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            val code = connection.responseCode
            if (code !in 200..299) throw VideoUnavailableException(code, "HTTP $code")
            val expected = connection.contentLengthLong
            if (expected > maxBytes) throw VideoUnavailableException(message = "Vídeo demasiado grande")
            connection.inputStream.use { input ->
                partial.outputStream().use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var copied = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        copied += read
                        if (copied > maxBytes) throw VideoUnavailableException(message = "Vídeo demasiado grande")
                        output.write(buffer, 0, read)
                    }
                    // Una conexión cortada puede acabar el flujo sin error: con `Content-Length`, tiene que estar entero.
                    if (expected >= 0 && copied != expected) throw IOException("Vídeo incompleto")
                }
            }
            coroutineContext.ensureActive()
            if (!partial.renameTo(target)) {
                target.delete()
                if (!partial.renameTo(target)) throw VideoUnavailableException(message = "No se pudo guardar el vídeo")
            }
        } catch (e: Throwable) {
            // También al cancelar (CancellationException).
            partial.delete()
            throw e
        } finally {
            connection.disconnect()
        }
    }

    internal companion object {
        const val TIMEOUT_MS = 30_000
        const val BUFFER_SIZE = 64 * 1024

        /** ~210 MB: muy por encima de un vídeo de la app (minutos a 1080p), por debajo de llenar la caché. */
        const val MAX_BYTES = 210L * 1024 * 1024
    }
}
