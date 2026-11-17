package com.hitbosss.core.di

import com.hitbosss.BuildConfig
import com.hitbosss.core.SessionEvents
import com.hitbosss.core.network.AuthInterceptor
import com.hitbosss.core.network.TokenAuthenticator
import com.hitbosss.core.network.TokenRefresh
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/** El log de cabeceras del OkHttp del API no deja el token a la vista (00-decisions §3.5). */
class ApiOkHttpClientTest {

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    @Test
    fun `el log de cabeceras oculta el Authorization pero el servidor lo recibe`() {
        assumeTrue("solo en builds que loguean cabeceras", BuildConfig.DEBUG)
        server.enqueue(MockResponse().setResponseCode(200).setBody("{}"))
        val logs = mutableListOf<String>()
        val client = NetworkModule.apiOkHttpClient(
            AuthInterceptor { "token-secreto" },
            TokenAuthenticator(refreshToken = { TokenRefresh.NoSession }, sessionEvents = SessionEvents()),
            logger = { logs += it },
        )

        client.newCall(Request.Builder().url(server.url("/api/config")).build()).execute().use {
            assertEquals(200, it.code)
        }

        assertEquals("Bearer token-secreto", server.takeRequest().getHeader("Authorization"))
        assertTrue(logs.joinToString("\n"), logs.any { it.startsWith("Authorization:") })
        assertFalse(logs.joinToString("\n"), logs.any { "token-secreto" in it })
    }
}
