package com.hitbosss.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

/**
 * Foto de progreso antes de subirla (M5, B23): se gira según su EXIF, no se recorta, se reduce a 2048 px de lado largo y
 * se guarda en JPEG de ≤ 5 MB (también una foto enorme que pesa mucho más); la preparada antes se borra y se puede borrar
 * a mano. Con imágenes de verdad (gráficos nativos de Robolectric), sin red.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProgressPhotoRepositoryImplTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val repository = ProgressPhotoRepositoryImpl(context)

    /**
     * `FileProvider` guarda sus raíces en una caché estática por autoridad, y cada test de Robolectric tiene otra carpeta
     * de datos: sin vaciarla, el segundo test que pide [ProgressPhotoRepositoryImpl.cameraTarget] no encuentra la suya.
     */
    @Before
    fun clearFileProviderCache() {
        val cache = FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }.get(null) as MutableMap<*, *>
        synchronized(cache) { cache.clear() }
    }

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

    /** Ruido aleatorio (lo que peor comprime un JPEG) de [width] × [height]. */
    private fun noise(width: Int, height: Int): Bitmap {
        val random = Random(7)
        val pixels = IntArray(width * height) { random.nextInt() or (0xFF shl 24) }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun Bitmap.isRed(x: Int, y: Int) = getPixel(x, y).let { Color.red(it) > 200 && Color.blue(it) < 60 }
    private fun Bitmap.isBlue(x: Int, y: Int) = getPixel(x, y).let { Color.blue(it) > 200 && Color.red(it) < 60 }

    @Test
    fun `una foto grande que pesa mas de 5 MB sale en JPEG de 5 MB o menos`() = runTest {
        val source = File.createTempFile("big", ".jpg", context.cacheDir)
        val big = noise(3200, 2400)
        source.outputStream().use { big.compress(Bitmap.CompressFormat.JPEG, 100, it) }
        big.recycle()
        assertTrue("la de prueba tiene que pasar de 5 MB (${source.length()})", source.length() > 5_000_000)

        val path = repository.prepare(Uri.fromFile(source).toString()).getOrThrow()

        val result = File(path)
        assertTrue("pesa ${result.length()}", result.length() in 1..5_000_000)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        assertTrue(bounds.outWidth <= 2048 && bounds.outHeight <= 2048)
        assertEquals("image/jpeg", bounds.outMimeType)
    }

    @Test
    fun `si con la calidad mas baja no cabe se reduce hasta caber`() {
        val bitmap = noise(800, 600)

        val bytes = jpegWithin(bitmap, maxBytes = 60_000)

        assertTrue("pesa ${bytes.size}", bytes.size <= 60_000)
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        assertTrue(decoded.width < 800)
        assertEquals(800f / 600f, decoded.width.toFloat() / decoded.height, 0.02f)
        assertFalse("la original no se toca", bitmap.isRecycled)
    }

    @Test
    fun `una foto normal no se recorta ni se agranda`() = runTest {
        val path = repository.prepare(photo(300, 400)).getOrThrow()

        val result = BitmapFactory.decodeFile(path)
        assertEquals(300, result.width)
        assertEquals(400, result.height)
        assertTrue(result.isRed(150, 20))
        assertTrue(result.isBlue(150, 380))
        assertTrue(path.startsWith(File(context.cacheDir, "progress").absolutePath))
    }

    @Test
    fun `reduce el lado largo a 2048 manteniendo la proporcion`() = runTest {
        val path = repository.prepare(photo(3000, 4000)).getOrThrow()

        val result = BitmapFactory.decodeFile(path)
        assertEquals(2048, result.height)
        assertEquals(1536, result.width)
    }

    @Test
    fun `gira la foto como dice su EXIF`() = runTest {
        // Girada 90° a la derecha: lo de arriba (rojo) queda a la derecha y la foto pasa a ser vertical.
        val path = repository.prepare(photo(400, 300, ExifInterface.ORIENTATION_ROTATE_90)).getOrThrow()

        val result = BitmapFactory.decodeFile(path)
        assertEquals(300, result.width)
        assertEquals(400, result.height)
        assertTrue(result.isBlue(20, 200))
        assertTrue(result.isRed(280, 200))
    }

    @Test
    fun `preparar otra borra la anterior y delete borra la preparada`() = runTest {
        val first = repository.prepare(photo(100, 100)).getOrThrow()
        Thread.sleep(2)
        val second = repository.prepare(photo(100, 100)).getOrThrow()

        assertFalse(File(first).exists())
        assertTrue(repository.exists(second))
        repository.delete(second)
        assertFalse(repository.exists(second))
    }

    @Test
    fun `lo que no es una imagen falla`() = runTest {
        val file = File.createTempFile("texto", ".txt", context.cacheDir).apply { writeText("hola") }

        assertTrue(repository.prepare(Uri.fromFile(file).toString()).isFailure)
    }

    @Test
    fun `la camara escribe siempre en el mismo destino del FileProvider`() {
        val target = repository.cameraTarget()

        assertEquals(target, repository.cameraTarget())
        assertTrue(target.startsWith("content://${context.packageName}.fileprovider/"))
        assertTrue(target.endsWith("/camera.jpg"))
    }

    @Test
    fun `una foto enorme de colores lisos se lee reducida y sale de 2048 px y 5 MB como mucho`() = runTest {
        // 8000 × 6000 pesa poco en JPEG (colores lisos) pero obliga a leerla con inSampleSize > 1.
        val source = File.createTempFile("huge", ".jpg", context.cacheDir)
        val huge = Bitmap.createBitmap(8000, 6000, Bitmap.Config.RGB_565)
        Canvas(huge).apply {
            drawColor(Color.RED)
            drawRect(0f, 3000f, 8000f, 6000f, Paint().apply { color = Color.BLUE })
        }
        source.outputStream().use { huge.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        huge.recycle()

        val path = repository.prepare(Uri.fromFile(source).toString()).getOrThrow()

        val result = BitmapFactory.decodeFile(path)
        assertEquals(2048, result.width)
        assertEquals(1536, result.height)
        assertTrue(File(path).length() <= 5_000_000)
        assertTrue(result.isRed(1024, 100))
        assertTrue(result.isBlue(1024, 1400))
    }

    @Test
    fun `la foto de la camara se borra al prepararla, salga bien o mal`() = runTest {
        val camera = File(File(context.cacheDir, "progress").apply { mkdirs() }, "camera.jpg")
        val bitmap = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888)
        camera.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }

        val path = repository.prepare(repository.cameraTarget()).getOrThrow()

        assertTrue(File(path).isFile)
        assertFalse(camera.exists())

        // Una foto de la cámara que no se puede leer tampoco se queda.
        camera.writeText("no es una imagen")
        assertTrue(repository.prepare(repository.cameraTarget()).isFailure)
        assertFalse(camera.exists())
    }
}
