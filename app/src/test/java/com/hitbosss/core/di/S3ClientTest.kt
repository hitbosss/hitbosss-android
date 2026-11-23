package com.hitbosss.core.di

import com.hitbosss.BuildConfig
import com.hitbosss.core.dev.FakeS3Interceptor
import okhttp3.Authenticator
import okhttp3.Call
import okhttp3.EventListener
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.BufferedSink
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress
import java.net.Proxy

/**
 * El cliente del PUT a S3 (`@Named("s3")`) no lleva las cabeceras de la app ni interceptores propios (02-api-client
 * §1); con `DEV_HOOKS` lleva solo el S3 falso (A25), que no deja salir ninguna petición.
 */
class S3ClientTest {

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `el PUT a S3 no envía Authorization, X-App-Version ni X-Client-Version`() {
        server.enqueue(MockResponse().setResponseCode(200))
        val client = NetworkModule.s3OkHttpClient()
        val body = ByteArray(1024).toRequestBody("video/mp4".toMediaType())

        client.newCall(
            Request.Builder().url(server.url("/hitbosss-media/videos/clip.mp4?X-Amz-Signature=firma")).put(body).build(),
        ).execute().use { assertEquals(200, it.code) }

        val request = server.takeRequest()
        assertEquals("PUT", request.method)
        assertNull(request.getHeader("Authorization"))
        assertNull(request.getHeader("X-App-Version"))
        assertNull(request.getHeader("X-Client-Version"))
        assertEquals("video/mp4", request.getHeader("Content-Type"))
        assertEquals("1024", request.getHeader("Content-Length"))
        assertTrue(request.getHeader("User-Agent").orEmpty().startsWith("okhttp/"))
    }

    @Test
    fun `el cliente real no tiene interceptores (ni auth ni logging) y escribe hasta 5 minutos`() {
        val client = NetworkModule.s3OkHttpClient()

        assertTrue(client.interceptors.isEmpty())
        assertTrue(client.networkInterceptors.isEmpty())
        assertSame(Authenticator.NONE, client.authenticator)
        assertEquals(5 * 60 * 1000, client.writeTimeoutMillis)
    }

    @Test
    fun `con DEV_HOOKS el cliente inyectado solo lleva el S3 falso y los mismos tiempos`() {
        assertTrue("los tests de JVM corren en debug, con DEV_HOOKS", BuildConfig.DEV_HOOKS)
        val client = NetworkModule.provideS3OkHttpClient()

        assertEquals(listOf(FakeS3Interceptor::class), client.interceptors.map { it::class })
        assertTrue(client.networkInterceptors.isEmpty())
        assertSame(Authenticator.NONE, client.authenticator)
        assertEquals(5 * 60 * 1000, client.writeTimeoutMillis)
    }

    @Test
    fun `con DEV_HOOKS ningun PUT sale a la red, tampoco a amazonaws, y el cuerpo se lee entero`() {
        val network = mutableListOf<String>()
        val client = NetworkModule.provideS3OkHttpClient().newBuilder()
            .eventListener(object : EventListener() {
                override fun dnsStart(call: Call, domainName: String) {
                    network += "dns $domainName"
                }

                override fun connectStart(call: Call, inetSocketAddress: InetSocketAddress, proxy: Proxy) {
                    network += "connect $inetSocketAddress"
                }
            })
            .build()
        var written = 0L
        val size = 300_000
        val body = object : RequestBody() {
            override fun contentType() = "video/mp4".toMediaType()
            override fun contentLength() = size.toLong()
            override fun writeTo(sink: BufferedSink) {
                repeat(size / 1000) {
                    sink.write(ByteArray(1000))
                    written += 1000
                }
            }
        }

        val urls = listOf(
            server.url("/hitbosss-media/videos/clip.mp4?X-Amz-Signature=firma").toString(),
            // Sin el falso, esto intentaría resolver el bucket real (los tests no tienen red: fallaría).
            "https://hitbosss-media.s3.eu-west-1.amazonaws.com/videos/clip.mp4?X-Amz-Signature=firma",
        )
        for (url in urls) {
            written = 0
            client.newCall(Request.Builder().url(url).put(body).build()).execute().use { assertEquals(200, it.code) }
            assertEquals(size.toLong(), written)
        }

        assertEquals(emptyList<String>(), network)
        assertEquals(0, server.requestCount)
    }
}
