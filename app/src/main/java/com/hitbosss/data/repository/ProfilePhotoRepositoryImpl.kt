// El ExifInterface del sistema (no el de androidx, que sería una dependencia nueva): con minSdk 26 lee el EXIF de un
// InputStream sin los fallos antiguos que motivan el aviso de lint.
@file:Suppress("ExifInterface")

package com.hitbosss.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.hitbosss.domain.repository.ProfilePhotoRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import kotlin.math.min

/**
 * En la caché de la app (`cache/profile_setup/`, expuesta a la cámara por el `FileProvider`): la cámara escribe en
 * `camera.jpg` y cada foto preparada es un `photo-<hora>.jpg` nuevo (así Coil no pinta la anterior desde su caché).
 * Si el sistema vacía la caché antes de guardar la ficha, la foto se pierde y la ficha se guarda sin ella ([exists]).
 * Se borra todo ([clear]) al subirla con la ficha o al salir de la ficha.
 */
class ProfilePhotoRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : ProfilePhotoRepository {

    private val dir get() = File(context.cacheDir, DIR).apply { mkdirs() }

    override fun cameraTarget(): String =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(dir, CAMERA_FILE)).toString()

    override suspend fun prepare(source: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val uri = source.toUri()
            val square = decodeSquare(uri)
            val file = File(dir, "photo-${System.currentTimeMillis()}.jpg")
            file.outputStream().use { check(square.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it)) }
            square.recycle()
            // Solo queda la foto nueva (la de la cámara ya está leída; si venía de la galería, la de la cámara sobraba).
            dir.listFiles()?.filter { it != file }?.forEach { it.delete() }
            file.absolutePath
        }
    }

    override suspend fun exists(path: String): Boolean = withContext(Dispatchers.IO) { File(path).isFile }

    // NonCancellable: al salir de la ficha su ViewModel se destruye enseguida y el borrado tiene que acabar igual.
    override suspend fun clear() = withContext(Dispatchers.IO + NonCancellable) {
        File(context.cacheDir, DIR).listFiles()?.forEach { it.delete() }
        Unit
    }

    /** El cuadrado centrado, derecho y de [MAX_SIDE] como mucho (leyendo la imagen ya reducida a lo que hace falta). */
    private fun decodeSquare(uri: Uri): Bitmap {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri).use { BitmapFactory.decodeStream(requireNotNull(it), null, bounds) }
        val shortSide = min(bounds.outWidth, bounds.outHeight)
        require(shortSide > 0) { "no es una imagen" }
        var sample = 1
        while (shortSide / (sample * 2) >= MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri).use { BitmapFactory.decodeStream(requireNotNull(it), null, options) }
            ?: error("no se pudo leer la imagen")
        val orientation = runCatching {
            resolver.openInputStream(uri).use {
                ExifInterface(requireNotNull(it)).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        // Un cuadrado centrado no cambia al girarlo sobre su centro: primero se recorta y después se gira y se escala.
        val side = min(decoded.width, decoded.height)
        val matrix = orientationMatrix(orientation).apply {
            val scale = min(side, MAX_SIDE).toFloat() / side
            postScale(scale, scale)
        }
        val square = Bitmap.createBitmap(
            decoded,
            (decoded.width - side) / 2,
            (decoded.height - side) / 2,
            side,
            side,
            matrix,
            true,
        )
        if (square !== decoded) decoded.recycle()
        return square
    }

    /** Lo que pide la etiqueta EXIF para ver la foto derecha (las cámaras guardan el sensor y apuntan el giro). */
    private fun orientationMatrix(orientation: Int) = Matrix().apply {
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

    private companion object {
        const val DIR = "profile_setup"
        const val CAMERA_FILE = "camera.jpg"

        /** Lado de la foto preparada: de sobra para el avatar y el visor a pantalla completa, muy lejos de los 5 MB del API. */
        const val MAX_SIDE = 1080
        const val JPEG_QUALITY = 85
    }
}
