package com.hitbosss.core.video

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Bajar el vídeo publicado: completo y renombrado, o nada (ni `.part`) si falla, se pasa del tope o se cancela. Fuera de
 * 2xx o pasado el tope, [VideoUnavailableException] (no es «sin conexión»); cuerpo cortado, [IOException].
 */
class HttpPublishedVideoDownloaderTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private val target get() = File(tmp.root, "video/source.mp4")
    private val partial get() = File(tmp.root, "video/source.mp4.part")
    private val url get() = server.url("/v.mp4").toString()

    private fun bytes(size: Int) = ByteArray(size) { (it % 251).toByte() }

    private fun assertNothingLeft() {
        assertFalse("sin vídeo", target.exists())
        assertFalse("sin .part", partial.exists())
    }

    private fun assertFailsWithIo(block: suspend () -> Unit) = runBlocking {
        try {
            block()
            fail("debía fallar")
        } catch (_: IOException) {
        }
    }

    @Test
    fun `200 escribe el video entero y quita el temporal`() = runBlocking {
        val body = bytes(300_000)
        server.enqueue(MockResponse().setBody(Buffer().write(body)))
        HttpPublishedVideoDownloader().download(url, target)
        assertArrayEquals(body, target.readBytes())
        assertFalse(partial.exists())
        // Sin cabeceras propias: ni token ni versión de la app.
        val request = server.takeRequest()
        assertEquals(null, request.getHeader("Authorization"))
    }

    @Test
    fun `reemplaza un video anterior`() = runBlocking {
        target.parentFile!!.mkdirs()
        target.writeText("viejo")
        server.enqueue(MockResponse().setBody("nuevo"))
        HttpPublishedVideoDownloader().download(url, target)
        assertEquals("nuevo", target.readText())
    }

    private fun assertUnavailable(block: suspend () -> Unit): VideoUnavailableException = runBlocking {
        try {
            block()
            fail("debía fallar")
            error("inalcanzable")
        } catch (e: VideoUnavailableException) {
            e
        }
    }

    @Test
    fun `404 no deja ni video ni temporal y no es un fallo de red`() {
        server.enqueue(MockResponse().setResponseCode(404).setBody("no"))
        val e = assertUnavailable { HttpPublishedVideoDownloader().download(url, target) }
        assertEquals(404, e.httpCode)
        assertFalse(e is IOException)
        assertNothingLeft()
    }

    @Test
    fun `403 de una URL caducada da VideoUnavailableException sin temporal`() {
        server.enqueue(MockResponse().setResponseCode(403).setBody("<Error>AccessDenied</Error>"))
        val e = assertUnavailable { HttpPublishedVideoDownloader().download(url, target) }
        assertEquals(403, e.httpCode)
        assertTrue(e.isForbidden)
        assertNothingLeft()
    }

    @Test
    fun `un cuerpo cortado no deja ni video ni temporal`() {
        server.enqueue(
            MockResponse()
                .setBody(Buffer().write(bytes(500_000)))
                .setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY),
        )
        assertFailsWithIo { HttpPublishedVideoDownloader().download(url, target) }
        assertNothingLeft()
    }

    @Test
    fun `un Content-Length por encima del tope falla sin bajar nada`() {
        server.enqueue(MockResponse().setBody(Buffer().write(bytes(2_000))))
        assertUnavailable { HttpPublishedVideoDownloader(maxBytes = 1_000).download(url, target) }
        assertNothingLeft()
    }

    @Test
    fun `sin Content-Length el tope corta durante la copia`() {
        server.enqueue(MockResponse().setChunkedBody(Buffer().write(bytes(300_000)), 8_192))
        assertUnavailable { HttpPublishedVideoDownloader(maxBytes = 100_000).download(url, target) }
        assertNothingLeft()
    }

    @Test
    fun `cancelar para la descarga y borra el temporal`() = runBlocking {
        // 64 KB por segundo: tarda ~8 s; se cancela en cuanto hay algo escrito.
        server.enqueue(MockResponse().setBody(Buffer().write(bytes(512 * 1024))).throttleBody(64 * 1024, 1, TimeUnit.SECONDS))
        val job = async(Dispatchers.Default) { HttpPublishedVideoDownloader().download(url, target) }
        withTimeout(5_000) { while (!partial.exists() || partial.length() == 0L) delay(20) }
        job.cancel()
        try {
            job.await()
            fail("debía cancelarse")
        } catch (_: CancellationException) {
        }
        // `await` vuelve al cancelarse la corrutina; el bloque de lectura en curso acaba poco después.
        withTimeout(5_000) { while (partial.exists()) delay(20) }
        assertNothingLeft()
        assertTrue(job.isCancelled)
    }
}
