package com.hitbosss.core.network

import app.cash.turbine.test
import com.hitbosss.core.SessionEvents
import com.hitbosss.core.di.NetworkModule
import com.hitbosss.testing.OpenApiFixtures
import kotlinx.coroutines.test.runTest
import okhttp3.Authenticator
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

/**
 * Sesión (A9): ante un 401 del API se pide un token nuevo y se repite **una** vez; si no se puede, se avisa con
 * [SessionEvents.expired]. El OkHttp es el de la app ([NetworkModule.apiOkHttpClient]) con un proveedor de
 * tokens falso; el servidor es MockWebServer.
 */
class TokenAuthenticatorTest {

    private val server = MockWebServer()
    private val events = SessionEvents()
    private var refreshes = 0

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private fun apiClient(
        logs: MutableList<String> = mutableListOf(),
        refresh: () -> TokenRefresh,
    ): OkHttpClient = NetworkModule.apiOkHttpClient(
        authInterceptor = AuthInterceptor { "token-viejo" },
        tokenAuthenticator = TokenAuthenticator(refreshToken = { refreshes++; refresh() }, sessionEvents = events),
        logger = { logs += it },
    )

    private fun enqueue401() = server.enqueue(
        MockResponse().setResponseCode(401)
            .setHeader("Content-Type", "application/json")
            .setBody(OpenApiFixtures.read("checkUsernameAvailability.401.AUTH_INVALID.json")),
    )

    private fun enqueue200() = server.enqueue(MockResponse().setResponseCode(200).setBody("{}"))

    private fun OkHttpClient.get(path: String = "/api/v2/usernames/laser/availability"): Int =
        newCall(Request.Builder().url(server.url(path)).build()).execute().use { it.code }

    @Test
    fun `un 401 pide un token nuevo y repite una vez con él`() = runTest {
        enqueue401()
        enqueue200()
        val logs = mutableListOf<String>()
        val client = apiClient(logs) { TokenRefresh.Token("token-nuevo") }

        events.expired.test {
            assertEquals(200, client.get())
            expectNoEvents()
        }

        assertEquals(1, refreshes)
        assertEquals(2, server.requestCount)
        val first = server.takeRequest()
        val retry = server.takeRequest()
        assertEquals("Bearer token-viejo", first.getHeader("Authorization"))
        assertEquals("Bearer token-nuevo", retry.getHeader("Authorization"))
        assertEquals(first.path, retry.path)
        // La repetición conserva las cabeceras de la app.
        assertEquals("2", retry.getHeader("X-App-Version"))
        assertEquals(first.getHeader("X-Client-Version"), retry.getHeader("X-Client-Version"))
        // Ni el token viejo ni el nuevo en el log (00-decisions §3.5).
        assertFalse(logs.joinToString("\n"), logs.any { "token-" in it })
    }

    @Test
    fun `si la repetición vuelve a dar 401 avisa de la sesión caducada una vez y no hay bucle`() = runTest {
        enqueue401()
        enqueue401()
        enqueue200() // no se debe llegar a pedir

        val client = apiClient { TokenRefresh.Token("token-nuevo") }

        events.expired.test {
            assertEquals(401, client.get())
            awaitItem()
            expectNoEvents()
        }

        assertEquals(1, refreshes)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `sin sesión que renovar avisa de la sesión caducada sin repetir`() = runTest {
        enqueue401()
        enqueue200() // no se debe llegar a pedir
        val client = apiClient { TokenRefresh.NoSession }

        events.expired.test {
            assertEquals(401, client.get())
            awaitItem()
            expectNoEvents()
        }

        assertEquals(1, refreshes)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `si Firebase no puede renovar por un fallo pasajero no repite ni cierra la sesión`() = runTest {
        enqueue401()
        enqueue200() // no se debe llegar a pedir
        val client = apiClient { TokenRefresh.Unavailable }

        events.expired.test {
            assertEquals(401, client.get())
            expectNoEvents()
        }

        assertEquals(1, refreshes)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `un 403 no pide token nuevo ni repite`() = runTest {
        server.enqueue(MockResponse().setResponseCode(403).setBody("{}"))
        enqueue200() // no se debe llegar a pedir
        val client = apiClient { TokenRefresh.Token("token-nuevo") }

        events.expired.test {
            assertEquals(403, client.get())
            expectNoEvents()
        }

        assertEquals(0, refreshes)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `cada llamada tiene su propio reintento`() = runTest {
        // Dos llamadas seguidas con 401 → 200: cada una renueva y repite una vez (el límite es por llamada).
        repeat(2) { enqueue401(); enqueue200() }
        val client = apiClient { TokenRefresh.Token("token-nuevo") }

        events.expired.test {
            assertEquals(200, client.get())
            assertEquals(200, client.get())
            expectNoEvents()
        }

        assertEquals(2, refreshes)
        assertEquals(4, server.requestCount)
    }

    @Test
    fun `el OkHttp del API lleva el TokenAuthenticator`() {
        val authenticator = TokenAuthenticator(refreshToken = { TokenRefresh.NoSession }, sessionEvents = events)

        val client = NetworkModule.apiOkHttpClient(AuthInterceptor { null }, authenticator)

        assertSame(authenticator, client.authenticator)
    }

    @Test
    fun `el cliente S3 no usa el authenticator`() {
        val client = NetworkModule.provideS3OkHttpClient()
        assertSame(Authenticator.NONE, client.authenticator)

        server.enqueue(MockResponse().setResponseCode(401))
        enqueue200() // no se debe llegar a pedir

        val code = client.newCall(
            Request.Builder().url(server.url("/hitbosss-media/videos/clip.mp4?X-Amz-Signature=firma")).build(),
        ).execute().use { it.code }

        assertEquals(401, code)
        assertEquals(1, server.requestCount)
    }
}
