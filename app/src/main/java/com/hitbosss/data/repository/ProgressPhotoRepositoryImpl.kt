package com.hitbosss.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.hitbosss.domain.repository.ProgressPhotoRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

/**
 * En la caché de la app (`cache/progress/`, expuesta a la cámara por el `FileProvider`): la cámara escribe en
 * `camera.jpg` y cada foto preparada es un `photo-<hora>.jpg` nuevo, que se borra al subirla ([delete]) o al preparar la
 * siguiente.
 */
class ProgressPhotoRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : ProgressPhotoRepository {

    private val dir get() = File(context.cacheDir, DIR).apply { mkdirs() }

    override fun cameraTarget(): String =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(dir, CAMERA_FILE)).toString()

    override suspend fun prepare(source: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeUpright(source.toUri())
            val bytes = try {
                jpegWithin(bitmap, MAX_BYTES)
            } finally {
                bitmap.recycle()
            }
            val file = File(dir, "$PREFIX${System.currentTimeMillis()}.jpg")
            file.writeBytes(bytes)
            dir.listFiles()?.filter { it != file && it.name.startsWith(PREFIX) }?.forEach { it.delete() }
            file.absolutePath
        }
    }

    override suspend fun exists(path: String): Boolean = withContext(Dispatchers.IO) { File(path).isFile }

    override suspend fun delete(path: String) = withContext(Dispatchers.IO) {
        File(path).delete()
        Unit
    }

    /** La foto derecha y con [MAX_SIDE] de lado largo como mucho (leyendo la imagen ya reducida a lo que hace falta). */
    private fun decodeUpright(uri: Uri): Bitmap {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri).use { BitmapFactory.decodeStream(requireNotNull(it), null, bounds) }
        val longSide = max(bounds.outWidth, bounds.outHeight)
        require(min(bounds.outWidth, bounds.outHeight) > 0) { "no es una imagen" }
        var sample = 1
        while (longSide / (sample * 2) >= MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri).use { BitmapFactory.decodeStream(requireNotNull(it), null, options) }
            ?: error("no se pudo leer la imagen")
        val side = max(decoded.width, decoded.height)
        val matrix = ImageOrientation.matrix(ImageOrientation.read(resolver, uri)).apply {
            val scale = min(side, MAX_SIDE).toFloat() / side
            postScale(scale, scale)
        }
        val upright = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (upright !== decoded) decoded.recycle()
        return upright
    }

    internal companion object {
        const val DIR = "progress"
        const val CAMERA_FILE = "camera.jpg"
        const val PREFIX = "photo-"

        /** Lado largo de la foto preparada: más que de sobra para la tarjeta (322 dp a xxhdpi ≈ 966 px). */
        const val MAX_SIDE = 2048

        /** Límite del API (`multerImageUpload`: 5 MiB), con margen: 5 MB. */
        const val MAX_BYTES = 5_000_000
    }
}
