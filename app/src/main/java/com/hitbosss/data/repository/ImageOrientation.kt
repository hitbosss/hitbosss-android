// El ExifInterface del sistema (no el de androidx, que sería una dependencia nueva): con minSdk 26 lee el EXIF de un
// InputStream sin los fallos antiguos que motivan el aviso de lint.
@file:Suppress("ExifInterface")

package com.hitbosss.data.repository

import android.content.ContentResolver
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri

/** Giro de una foto según su EXIF: las cámaras guardan la imagen del sensor y apuntan cómo hay que girarla. */
internal object ImageOrientation {

    /** La etiqueta de orientación de [uri]; sin EXIF legible, la normal. */
    fun read(resolver: ContentResolver, uri: Uri): Int = runCatching {
        resolver.openInputStream(uri).use {
            ExifInterface(requireNotNull(it)).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    /** Lo que pide [orientation] para ver la foto derecha. */
    fun matrix(orientation: Int) = Matrix().apply {
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                postRotate(90f)
                postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                postRotate(-90f)
                postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(-90f)
        }
    }
}
