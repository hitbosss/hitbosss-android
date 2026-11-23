package com.hitbosss.core.upload

import okhttp3.MediaType
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import java.io.File

/**
 * Cuerpo del `PUT` a S3 (02-api-client §1): [contentLength] = tamaño exacto del fichero (OkHttp manda ese
 * `Content-Length` y nunca *chunked*) y [contentType] el `MediaType` tal cual, **sin** charset. [onProgress] recibe
 * bytes escritos y total cada vez que sale un bloque.
 */
internal class S3PutBody(
    private val file: File,
    private val mediaType: MediaType,
    private val onProgress: (written: Long, total: Long) -> Unit,
) : RequestBody() {

    private val length = file.length()

    override fun contentType(): MediaType = mediaType

    override fun contentLength(): Long = length

    override fun writeTo(sink: BufferedSink) {
        var written = 0L
        file.source().use { source ->
            while (true) {
                val read = source.read(sink.buffer, SEGMENT)
                if (read == -1L) break
                sink.emit()
                written += read
                onProgress(written, length)
            }
        }
    }

    private companion object {
        const val SEGMENT = 64L * 1024
    }
}
