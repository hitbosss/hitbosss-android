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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException
import java.io.OutputStream
import javax.inject.Inject
import kotlin.coroutines.resume

/** Una imagen ya dibujada que se sabe escribir como PNG (el cromo del perfil, F6.5). */
fun interface PngImage {
    fun writePng(out: OutputStream)
}

/**
 * Imágenes y vídeos que salen de la app: a la galería del teléfono o a un fichero que otra app puede leer (compartir).
 * Los de compartir van a `files/shared/` (la publica el FileProvider): en la caché, el sistema la vacía con el disco
 * casi lleno justo al abrir la hoja de compartir y la otra app no encontraba el fichero.
 */
interface ImageExporter {

    /**
     * Guarda [image] en la galería (Imágenes › `Pictures/HitBosss`) como [fileName] y da su `content://` para abrirlo
     * («Ver»; `null` si el sistema no lo dio). En Android 8–9 hace falta el permiso `WRITE_EXTERNAL_STORAGE` concedido
     * (lo pide la pantalla); sin él, o sin espacio, falla.
     */
    suspend fun saveToGallery(fileName: String, image: PngImage): Result<Uri?>

    /** Copia el vídeo [file] a la galería (Vídeos › `Movies/HitBosss`) como [fileName]; lo demás, como [saveToGallery]. */
    suspend fun saveVideoToGallery(fileName: String, file: File): Result<Uri?>

    /** Escribe [image] en `files/shared/` y da su `content://` del FileProvider para mandarlo a otra app. */
    suspend fun shareableUri(fileName: String, image: PngImage): Result<Uri>

    /**
     * Borra de `files/shared/` lo que lleve más de 24 h (ya se compartió; fuera de la caché nadie más lo borra). Se
     * llama al abrir una hoja de compartir.
     */
    suspend fun pruneShared()
}

class AndroidImageExporter @Inject constructor(
    @ApplicationContext private val context: Context,
) : ImageExporter {

    override suspend fun saveToGallery(fileName: String, image: PngImage): Result<Uri?> = withContext(Dispatchers.IO) {
        resultOf {
            val media = GalleryMedia(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, Environment.DIRECTORY_PICTURES, MIME_PNG)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveScoped(fileName, media) { image.writePng(it) }
            } else {
                saveLegacy(fileName, media) { image.writePng(it) }
            }
        }
    }

    override suspend fun saveVideoToGallery(fileName: String, file: File): Result<Uri?> = withContext(Dispatchers.IO) {
        resultOf {
            val media = GalleryMedia(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, Environment.DIRECTORY_MOVIES, MIME_MP4)
            val write: (OutputStream) -> Unit = { out -> file.inputStream().use { it.copyTo(out) } }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) saveScoped(fileName, media, write) else saveLegacy(fileName, media, write)
        }
    }

    override suspend fun shareableUri(fileName: String, image: PngImage): Result<Uri> = withContext(Dispatchers.IO) {
        resultOf {
            val dir = shareDir(context)
            // Fuera de la caché nadie los borra: solo se queda el último PNG (un fichero por imagen compartida).
            dir.listFiles()?.filter { it.name.endsWith(PNG_EXTENSION) && it.name != fileName }?.forEach { it.delete() }
            val file = File(dir, fileName)
            file.outputStream().use { image.writePng(it) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    override suspend fun pruneShared() {
        withContext(Dispatchers.IO) { runCatching { pruneShareDir(shareDir(context), System.currentTimeMillis()) } }
    }

    /** Dónde va cada tipo en la galería. */
    private class GalleryMedia(val collection: Uri, val directory: String, val mimeType: String)

    /** Android 10+: MediaStore sin permiso; la entrada queda pendiente hasta que el fichero está entero (si falla, se borra). */
    private fun saveScoped(fileName: String, media: GalleryMedia, write: (OutputStream) -> Unit): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, media.mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${media.directory}/$GALLERY_FOLDER")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(media.collection, values) ?: throw IOException("MediaStore insert failed")
        try {
            val out = resolver.openOutputStream(uri) ?: throw IOException("MediaStore stream unavailable")
            out.use(write)
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
        return uri
    }

    /**
     * Android 8–9: el fichero en `<directorio>/HitBosss` (con permiso de escritura) y aviso al escáner para la galería,
     * que da su `content://`.
     */
    @Suppress("DEPRECATION")
    private suspend fun saveLegacy(fileName: String, media: GalleryMedia, write: (OutputStream) -> Unit): Uri? {
        val dir = File(Environment.getExternalStoragePublicDirectory(media.directory), GALLERY_FOLDER)
        if (!dir.exists() && !dir.mkdirs()) throw IOException("Cannot create gallery folder")
        val file = File(dir, fileName)
        try {
            file.outputStream().use(write)
        } catch (e: Exception) {
            runCatching { file.delete() }
            throw e
        }
        // El fichero ya está guardado: si el escáner tarda, se sigue sin su `content://` (sin «Ver»).
        return withTimeoutOrNull(SCAN_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(media.mimeType)) { _, uri ->
                    if (cont.isActive) cont.resume(uri)
                }
            }
        }
    }

    companion object {
        private const val MIME_PNG = "image/png"
        private const val MIME_MP4 = "video/mp4"
        private const val PNG_EXTENSION = ".png"
        private const val GALLERY_FOLDER = "HitBosss"
        private const val SCAN_TIMEOUT_MS = 3_000L

        /** La carpeta que publica el FileProvider (`res/xml/file_paths.xml`, `files-path` «shared»). */
        private const val SHARE_DIR = "shared"

        /** `files/shared/`: lo que se manda a otra app (imágenes y vídeos de compartir). */
        fun shareDir(context: Context): File = File(context.filesDir, SHARE_DIR).apply { mkdirs() }

        /** Lo que se compartió hace más de esto ya no hace falta. */
        const val SHARED_MAX_AGE_MS = 24 * 60 * 60 * 1_000L

        /** Borra de [dir] los ficheros modificados hace más de [maxAgeMs] respecto a [nowMs]. */
        fun pruneShareDir(dir: File, nowMs: Long, maxAgeMs: Long = SHARED_MAX_AGE_MS) {
            dir.listFiles()?.filter { it.isFile && nowMs - it.lastModified() > maxAgeMs }?.forEach { it.delete() }
        }
    }
}

/** Como `runCatching`, pero la cancelación sigue su curso (no se convierte en un fallo). */
private inline fun <T> resultOf(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
