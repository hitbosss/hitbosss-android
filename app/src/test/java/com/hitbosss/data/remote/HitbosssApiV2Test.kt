package com.hitbosss.data.remote

import com.hitbosss.core.network.MaintenanceInterceptor
import com.hitbosss.core.network.MaintenanceMonitor
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.BuildConfig
import com.hitbosss.core.di.NetworkModule
import com.hitbosss.core.SessionEvents
import com.hitbosss.core.network.AuthInterceptor
import com.hitbosss.core.network.TokenAuthenticator
import com.hitbosss.core.network.TokenRefresh
import com.hitbosss.core.network.toApiError
import com.hitbosss.testing.OpenApiFixtures
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.HttpException

/**
 * La v2 montada como en la app (mismo OkHttp con [AuthInterceptor], mismo `Json`) contra MockWebServer.
 * Robolectric solo para `toApiError()` (usa `android.util.Log`).
 */
@RunWith(AndroidJUnit4::class)
class HitbosssApiV2Test {

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private fun api(token: String?, refreshed: TokenRefresh = TokenRefresh.NoSession): HitbosssApiV2 =
        NetworkModule.hitbosssApiV2(
            apiBaseUrl = server.url("/api/").toString(),
            json = NetworkModule.provideJson(),
            client = NetworkModule.provideOkHttpClient(
                AuthInterceptor { token },
                TokenAuthenticator(refreshToken = { refreshed }, sessionEvents = SessionEvents()),
                MaintenanceInterceptor(MaintenanceMonitor()),
            ),
        )

    private fun enqueueFixture(name: String, code: Int = 200) {
        server.enqueue(
            MockResponse().setResponseCode(code)
                .setHeader("Content-Type", "application/json")
                .setBody(OpenApiFixtures.read(name)),
        )
    }

    @Test
    fun `checkUsernameAvailability pide la ruta v2 con el token y el User-Agent de OkHttp`() = runBlocking {
        enqueueFixture("checkUsernameAvailability.200.available.json")

        val result = api(token = "token-falso").checkUsernameAvailability("laser")

        assertTrue(result.available)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/v2/usernames/laser/availability", request.path)
        assertEquals("Bearer token-falso", request.getHeader("Authorization"))
        assertEquals("2", request.getHeader("X-App-Version"))
        assertEquals(BuildConfig.VERSION_NAME, request.getHeader("X-Client-Version"))
        val userAgent = request.getHeader("User-Agent").orEmpty()
        assertTrue("User-Agent = $userAgent (A18: el de OkHttp, sin tocar)", userAgent.startsWith("okhttp/"))
    }

    @Test
    fun `sin sesión no manda Authorization`() = runBlocking {
        enqueueFixture("checkUsernameAvailability.200.taken.json")

        val result = api(token = null).checkUsernameAvailability("marcos_82")

        assertFalse(result.available)
        val request = server.takeRequest()
        assertEquals("/api/v2/usernames/marcos_82/availability", request.path)
        assertNull(request.getHeader("Authorization"))
    }

    @Test
    fun `USERNAME_INVALID llega como HttpException con su ApiError`() = runBlocking {
        enqueueFixture("checkUsernameAvailability.400.USERNAME_INVALID.json", code = 400)

        val failure = runCatching { api(token = "token-falso").checkUsernameAvailability("a") }.exceptionOrNull()

        assertTrue("$failure", failure is HttpException)
        val error = failure!!.toApiError()!!
        assertEquals("USERNAME_INVALID", error.errorCode)
        assertEquals(400, error.httpStatus)
        assertEquals(7015, error.code)
    }

    @Test
    fun `AUTH_INVALID renueva el token y la llamada v2 sale bien`() = runBlocking {
        enqueueFixture("checkUsernameAvailability.401.AUTH_INVALID.json", code = 401)
        enqueueFixture("checkUsernameAvailability.200.available.json")

        val result = api(token = "token-viejo", refreshed = TokenRefresh.Token("token-nuevo"))
            .checkUsernameAvailability("laser")

        assertTrue(result.available)
        assertEquals("Bearer token-viejo", server.takeRequest().getHeader("Authorization"))
        assertEquals("Bearer token-nuevo", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `sin sesión que renovar el 401 llega como HttpException con AUTH_REQUIRED`() = runBlocking {
        enqueueFixture("checkUsernameAvailability.401.AUTH_REQUIRED.json", code = 401)

        val error = runCatching { api(token = null).checkUsernameAvailability("laser") }
            .exceptionOrNull()!!.toApiError()!!

        assertEquals("AUTH_REQUIRED", error.errorCode)
        assertEquals(401, error.httpStatus)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `RATE_LIMITED llega con su errorCode`() = runBlocking {
        enqueueFixture("checkUsernameAvailability.429.RATE_LIMITED.json", code = 429)

        val error = runCatching { api(token = "token-falso").checkUsernameAvailability("laser") }
            .exceptionOrNull()!!.toApiError()!!

        assertEquals("RATE_LIMITED", error.errorCode)
        assertEquals(429, error.httpStatus)
    }
}
