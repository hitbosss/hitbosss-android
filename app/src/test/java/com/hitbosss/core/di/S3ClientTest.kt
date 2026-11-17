package com.hitbosss.core.di

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** El cliente del PUT a S3 (`@Named("s3")`) no lleva las cabeceras de la app ni interceptores (02-api-client §1). */
class S3ClientTest {

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `el PUT a S3 no envía Authorization, X-App-Version ni X-Client-Version`() {
        server.enqueue(MockResponse().setResponseCode(200))
        val client = NetworkModule.provideS3OkHttpClient()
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
    fun `no tiene interceptores (ni auth ni logging) y escribe hasta 5 minutos`() {
        val client = NetworkModule.provideS3OkHttpClient()

        assertTrue(client.interceptors.isEmpty())
        assertTrue(client.networkInterceptors.isEmpty())
        assertEquals(5 * 60 * 1000, client.writeTimeoutMillis)
    }
}
