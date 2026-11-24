package com.hitbosss.core.media

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.OutputStream
import javax.inject.Inject

/** Una imagen ya dibujada que se sabe escribir como PNG (el cromo del perfil, F6.5). */
fun interface PngImage {
    fun writePng(out: OutputStream)
}

/** Imágenes que salen de la app: a la galería del teléfono o a un fichero que otra app puede leer (compartir). */
interface ImageExporter {

    /**
     * Guarda [image] en la galería (Imágenes › `Pictures/HitBosss`) como [fileName]. En Android 8–9 hace falta el permiso
     * `WRITE_EXTERNAL_STORAGE` concedido (lo pide la pantalla); sin él, o sin espacio, falla.
     */
    suspend fun saveToGallery(fileName: String, image: PngImage): Result<Unit>

    /** Escribe [image] en la caché (`shared/`) y da su `content://` del FileProvider para mandarlo a otra app. */
    suspend fun shareableUri(fileName: String, image: PngImage): Result<Uri>
}

class AndroidImageExporter @Inject constructor(
    @ApplicationContext private val context: Context,
) : ImageExporter {

    override suspend fun saveToGallery(fileName: String, image: PngImage): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) saveScoped(fileName, image) else saveLegacy(fileName, image)
        }
    }

    override suspend fun shareableUri(fileName: String, image: PngImage): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, SHARE_DIR).apply { mkdirs() }
            val file = File(dir, fileName)
            file.outputStream().use { image.writePng(it) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    /** Android 10+: MediaStore sin permiso; la entrada queda pendiente hasta que el PNG está entero (si falla, se borra). */
    private fun saveScoped(fileName: String, image: PngImage) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, MIME_PNG)
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$GALLERY_FOLDER")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("MediaStore insert failed")
        try {
            val out = resolver.openOutputStream(uri) ?: throw IOException("MediaStore stream unavailable")
            out.use { image.writePng(it) }
            resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
    }

    /** Android 8–9: el fichero en `Pictures/HitBosss` (con permiso de escritura) y aviso al escáner para la galería. */
    @Suppress("DEPRECATION")
    private fun saveLegacy(fileName: String, image: PngImage) {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), GALLERY_FOLDER)
        if (!dir.exists() && !dir.mkdirs()) throw IOException("Cannot create gallery folder")
        val file = File(dir, fileName)
        try {
            file.outputStream().use { image.writePng(it) }
        } catch (e: Exception) {
            runCatching { file.delete() }
            throw e
        }
        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(MIME_PNG), null)
    }

    private companion object {
        const val MIME_PNG = "image/png"
        const val GALLERY_FOLDER = "HitBosss"

        /** La misma carpeta de la caché que ya publica el FileProvider (`res/xml/file_paths.xml`). */
        const val SHARE_DIR = "shared"
    }
}
