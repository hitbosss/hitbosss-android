package com.hitbosss.domain.repository

/**
 * La foto de la ficha de competición (login.md LOG-06.5) antes de subirla: se queda en el móvil hasta que se guarda la
 * ficha (la sube el `PATCH personal-info`, F3.4c). Las URIs y rutas van como texto para no atar el dominio a Android.
 */
interface ProfilePhotoRepository {

    /** Dónde escribe la cámara del sistema («Hacer una foto»): una URI `content://` de la app, la misma cada vez. */
    fun cameraTarget(): String

    /**
     * Prepara la foto de [source] (una URI `content://` del selector de fotos o de [cameraTarget]): la gira según su EXIF,
     * recorta el cuadrado centrado (el avatar es redondo), la reduce a 1080 px como mucho y la guarda en JPEG en local.
     * Devuelve la ruta del fichero; la foto preparada anterior se borra. Trabajo de fichero: fuera del hilo principal.
     */
    suspend fun prepare(source: String): Result<String>
}
