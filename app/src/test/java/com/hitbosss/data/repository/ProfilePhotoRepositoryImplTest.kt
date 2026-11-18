package com.hitbosss.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Foto de la ficha (login.md LOG-06.5): la que llega del selector o de la cámara se gira según su EXIF, se recorta al
 * cuadrado centrado, se reduce a 1080 px como mucho y se guarda en JPEG en la caché; la anterior se borra. Si la caché
 * se vació, ya no existe; tras guardar la ficha o al salir, se borra todo. Con imágenes de verdad (gráficos nativos de
 * Robolectric), sin red.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfilePhotoRepositoryImplTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val repository = ProfilePhotoRepositoryImpl(context)

    /** JPEG de [width] × [height] con la mitad de arriba roja y la de abajo azul; con [orientation] en su EXIF. */
    private fun photo(width: Int, height: Int, orientation: Int = ExifInterface.ORIENTATION_NORMAL): String {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint()
        paint.color = Color.RED
        canvas.drawRect(0f, 0f, width.toFloat(), height / 2f, paint)
        paint.color = Color.BLUE
        canvas.drawRect(0f, height / 2f, width.toFloat(), height.toFloat(), paint)
        val file = File.createTempFile("source", ".jpg", context.cacheDir)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        if (orientation != ExifInterface.ORIENTATION_NORMAL) {
            ExifInterface(file.absolutePath).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
                saveAttributes()
            }
        }
        return Uri.fromFile(file).toString()
    }

    private fun Bitmap.isRed(x: Int, y: Int) = getPixel(x, y).let { Color.red(it) > 200 && Color.blue(it) < 60 }
    private fun Bitmap.isBlue(x: Int, y: Int) = getPixel(x, y).let { Color.blue(it) > 200 && Color.red(it) < 60 }

    @Test
    fun `recorta el cuadrado centrado sin girar si el EXIF no lo pide`() = runTest {
        val path = repository.prepare(photo(300, 200)).getOrThrow()

        val result = BitmapFactory.decodeFile(path)
        assertEquals(200, result.width)
        assertEquals(200, result.height)
        assertTrue(result.isRed(100, 20))
        assertTrue(result.isBlue(100, 180))
        assertTrue(path.endsWith(".jpg"))
        assertTrue(path.startsWith(File(context.cacheDir, "profile_setup").absolutePath))
    }

    @Test
    fun `gira la foto como dice su EXIF`() = runTest {
        // Girada 90° a la derecha: lo de arriba (rojo) queda a la derecha.
        val path = repository.prepare(photo(300, 200, ExifInterface.ORIENTATION_ROTATE_90)).getOrThrow()

        val result = BitmapFactory.decodeFile(path)
        assertTrue(result.isBlue(20, 100))
        assertTrue(result.isRed(180, 100))
    }

    @Test
    fun `una foto grande se reduce a 1080 y queda muy por debajo de los 5 MB del API`() = runTest {
        val path = repository.prepare(photo(2400, 1600)).getOrThrow()

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        assertEquals(1080, bounds.outWidth)
        assertEquals(1080, bounds.outHeight)
        assertTrue(File(path).length() < 1024 * 1024)
    }

    @Test
    fun `la foto nueva borra la anterior`() = runTest {
        val first = repository.prepare(photo(300, 200)).getOrThrow()
        Thread.sleep(2) // otro nombre (lleva la hora)
        val second = repository.prepare(photo(200, 300)).getOrThrow()

        assertFalse(File(first).exists())
        assertTrue(File(second).exists())
    }

    @Test
    fun `la foto preparada existe hasta que se vacia la cache o se borra`() = runTest {
        val path = repository.prepare(photo(300, 200)).getOrThrow()
        assertTrue(repository.exists(path))

        File(path).delete() // el sistema vació la caché
        assertFalse(repository.exists(path))
        assertFalse(repository.exists(File(context.cacheDir, "profile_setup").absolutePath)) // una carpeta no es la foto
    }

    @Test
    fun `borrar quita la foto preparada y la de la camara`() = runTest {
        val path = repository.prepare(photo(300, 200)).getOrThrow()
        val camera = File(context.cacheDir, "profile_setup/camera.jpg").apply { writeText("foto de la cámara") }

        repository.clear()

        assertFalse(File(path).exists())
        assertFalse(camera.exists())
        assertFalse(repository.exists(path))
        // Sin nada que borrar (o sin carpeta), no falla.
        repository.clear()
    }

    @Test
    fun `lo que no es una imagen falla sin dejar fichero`() = runTest {
        val notImage = File.createTempFile("source", ".txt", context.cacheDir).apply { writeText("hola") }

        val result = repository.prepare(Uri.fromFile(notImage).toString())

        assertTrue(result.isFailure)
        assertTrue(File(context.cacheDir, "profile_setup").listFiles().orEmpty().none { it.name.startsWith("photo-") })
    }
}
