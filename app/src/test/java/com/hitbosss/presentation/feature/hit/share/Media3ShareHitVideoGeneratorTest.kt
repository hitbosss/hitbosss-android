package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.video.PublishedVideoDownloader
import com.hitbosss.core.video.VideoUnavailableException
import com.hitbosss.presentation.feature.hit.figmaHit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException

/**
 * El generador de Compartir Hit sin Media3 (montaje falso): un vídeo a la vez, carpeta de trabajo propia, el MP4 en
 * `files/shared/` solo al terminar (fuera de la caché, F15.13d), el vídeo crudo si el montaje falla y, sobre todo, «cancelar y volver a compartir
 * enseguida»: el segundo acaba bien aunque el primero tarde en deshacerse, y del primero no queda nada.
 */
@RunWith(AndroidJUnit4::class)
class Media3ShareHitVideoGeneratorTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val shared get() = File(context.filesDir, "shared")
    private val legacyShared get() = File(context.cacheDir, "shared")
    private val work get() = File(context.cacheDir, "share_hit")

    @Before
    fun clean() {
        shared.deleteRecursively()
        legacyShared.deleteRecursively()
        work.deleteRecursively()
    }

    /** Escribe el «vídeo» del Hit (nunca sale a la red). */
    private class Downloader : PublishedVideoDownloader {
        override suspend fun download(url: String, target: File) = withContext(Dispatchers.IO) {
            target.parentFile?.mkdirs()
            target.writeText("crudo $url")
        }
    }

    /**
     * Montaje falso: escribe la salida. Con [hang], se queda montando hasta que lo cancelan y entonces tarda en
     * deshacerse (como el Transformer y la descarga con su `readTimeout`) y aún escribe en su salida.
     */
    private class Montage(private val fail: Boolean = false) : ShareHitMontage {
        var hang: CompletableDeferred<Unit>? = null
        val started = CompletableDeferred<File>()

        override suspend fun make(
            hit: com.hitbosss.domain.model.HitDetail,
            format: ShareHitVideoFormat,
            rankingTotal: Int?,
            source: File,
            workDir: File,
            output: File,
            onProgress: (Float) -> Unit,
        ) {
            started.complete(workDir)
            if (fail) throw IOException("Media3 falló")
            if (hang != null) {
                try {
                    awaitCancellation()
                } finally {
                    withContext(NonCancellable + Dispatchers.IO) {
                        delay(300)
                        output.writeText("tarde")
                    }
                }
            }
            output.writeText("montado ${hit.hitId} $format")
        }
    }

    private fun generator(montage: ShareHitMontage) = Media3ShareHitVideoGenerator(context, Downloader(), montage)

    @Test
    fun `deja el video montado en shared y nada en la carpeta de trabajo`() = runBlocking {
        val video = generator(Montage()).generate(figmaHit(), ShareHitVideoFormat.Epic, 10_482) {}
        assertTrue(video.branded)
        assertEquals(File(shared, "hitbosss-hit-812-epic.mp4"), video.file)
        assertEquals("montado 812 Epic", video.file.readText())
        assertTrue(work.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun `si el montaje falla comparte el video crudo`() = runBlocking {
        val video = generator(Montage(fail = true)).generate(figmaHit(), ShareHitVideoFormat.CleanA, null) {}
        assertFalse(video.branded)
        assertEquals(File(shared, "hitbosss-hit-812-clean-a.mp4"), video.file)
        assertEquals("crudo https://cdn.test/v.mp4", video.file.readText())
    }

    @Test
    fun `sin video no hay nada que compartir`() = runBlocking {
        try {
            generator(Montage()).generate(figmaHit().copy(videoUrl = null), ShareHitVideoFormat.Epic, null) {}
            error("debía fallar")
        } catch (_: VideoUnavailableException) {
            // No es un fallo de red: el ViewModel no lo pinta como «Sin conexión».
        }
    }

    @Test
    fun `borra el video anterior, la carpeta de la cache de antes y lo que dejaba la 3x, pero no el cromo`() = runBlocking {
        shared.mkdirs()
        val old = listOf("hitbosss-hit-7.mp4", "hitbosss-hit-7-epic.mp4", "hitbosss-hit-812-clean-a.mp4", "Hitbosss-Export-1700000000000.mp4", "Hitbosss-Source-1700000000000.mp4", "outro_1700000000000.png")
            .map { File(shared, it).apply { writeText("viejo") } }
        val card = File(shared, "hitbosss-cromo-marcos_vidal.png").apply { writeText("cromo") }
        File(work, "muerto").mkdirs()
        // Lo que se compartía antes en la caché.
        File(legacyShared.apply { mkdirs() }, "hitbosss-hit-5-epic.mp4").writeText("viejo")

        generator(Montage()).generate(figmaHit(), ShareHitVideoFormat.CleanB, null) {}

        assertFalse(legacyShared.exists())
        old.forEach { assertFalse(it.name, it.exists()) }
        assertTrue(card.exists())
        assertEquals(listOf("hitbosss-cromo-marcos_vidal.png", "hitbosss-hit-812-clean-b.mp4"), shared.list()!!.sorted())
        assertTrue(work.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun `cancelar y volver a compartir enseguida - el segundo acaba bien y del primero no queda nada`() = runBlocking {
        val first = Montage().apply { hang = CompletableDeferred() }
        val second = Montage()
        var calls = 0
        // Un solo generador (es @Singleton): el primer vídeo cuelga, el segundo monta normal.
        val generator = generator { hit, format, total, source, workDir, output, progress ->
            (if (calls++ == 0) first else second).make(hit, format, total, source, workDir, output, progress)
        }

        val job1 = async(Dispatchers.Default) { generator.generate(figmaHit().copy(hitId = 1), ShareHitVideoFormat.Epic, null) {} }
        val firstWork = withTimeout(5_000) { first.started.await() }
        job1.cancel()
        // Sin esperar a que el primero se deshaga.
        val video = withTimeout(5_000) { generator.generate(figmaHit().copy(hitId = 2), ShareHitVideoFormat.Epic, null) {} }

        try {
            job1.await()
            error("debía cancelarse")
        } catch (_: CancellationException) {
        }
        assertEquals("montado 2 Epic", video.file.readText())
        assertTrue(video.file.exists())
        assertFalse(File(shared, "hitbosss-hit-1-epic.mp4").exists())
        assertFalse(firstWork.exists())
        assertEquals(listOf("hitbosss-hit-2-epic.mp4"), shared.list()!!.toList())
        assertTrue(work.listFiles().orEmpty().isEmpty())
    }
}
