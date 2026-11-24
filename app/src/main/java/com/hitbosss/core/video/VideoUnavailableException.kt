package com.hitbosss.core.video

/**
 * El vídeo publicado de un HIT no se puede usar, y no por la red: respuesta fuera de 2xx ([httpCode]; 403 = la URL
 * firmada caducó, se relee el HIT), pasa del tope, el HIT no tiene vídeo o no se pudo guardar el fichero. No hereda de
 * `IOException` a propósito: `toUiError` lo trata como error genérico, no como «Sin conexión».
 */
class VideoUnavailableException(val httpCode: Int? = null, message: String) : Exception(message) {
    /** La URL firmada caducó (o no se puede leer con ella): vale la pena releer el HIT y reintentar una vez. */
    val isForbidden: Boolean get() = httpCode == 403
}
