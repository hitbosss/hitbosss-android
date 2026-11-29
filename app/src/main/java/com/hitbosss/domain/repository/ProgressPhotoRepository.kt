package com.hitbosss.domain.repository

/**
 * Una foto de progreso (metrics-physical.md M5, MTF-13.x) antes de subirla: la de la cámara o la del selector de fotos
 * se prepara en local para que pase el límite del API (5 MB, B23). Las URIs y rutas van como texto para no atar el
 * dominio a Android.
 */
interface ProgressPhotoRepository {

    /** Dónde escribe la cámara del sistema («Hacer una foto»): una URI `content://` de la app, la misma cada vez. */
    fun cameraTarget(): String

    /**
     * Prepara la foto de [source] (una URI `content://` del selector de fotos o de [cameraTarget]): la gira según su EXIF,
     * la reduce a 2048 px de lado largo como mucho y la guarda en JPEG de **≤ 5 MB** en local (sin recortar: la tarjeta
     * la encaja al pintarla). Devuelve la ruta del fichero; las preparadas antes se borran. Trabajo de fichero: fuera
     * del hilo principal.
     */
    suspend fun prepare(source: String): Result<String>

    /** ¿Sigue en el móvil la foto preparada de [path]? (un reintento tardío puede llegar con la caché ya vaciada). */
    suspend fun exists(path: String): Boolean

    /** Borra la foto preparada de [path] (subida, o rechazada por el API sin remedio). */
    suspend fun delete(path: String)

    /**
     * Olvida la imagen guardada en la caché de imágenes de la foto [photoId] (por [imageCacheKey]): tras reemplazarla o
     * borrarla, la tarjeta no puede enseñar la de antes.
     */
    suspend fun forgetImage(photoId: Long)

    companion object {
        /** Clave de la imagen de una foto en la caché: por `id` (la URL firmada cambia cada hora), no por URL. */
        fun imageCacheKey(photoId: Long): String = "progress-photo-$photoId"
    }
}
