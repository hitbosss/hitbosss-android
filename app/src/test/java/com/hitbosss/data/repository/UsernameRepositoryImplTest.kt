package com.hitbosss.data.repository

import com.hitbosss.core.network.MaintenanceInterceptor
import com.hitbosss.core.network.MaintenanceMonitor
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.SessionEvents
import com.hitbosss.core.di.NetworkModule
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * `GET /v2/usernames/{u}/availability` con la v2 montada como en la app, contra MockWebServer y los ejemplos del OpenAPI.
 * Robolectric solo para `toApiError()` (usa `android.util.Log`).
 */
@RunWith(AndroidJUnit4::class)
class UsernameRepositoryImplTest {

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private fun repository() = UsernameRepositoryImpl(
        NetworkModule.hitbosssApiV2(
            apiBaseUrl = server.url("/api/").toString(),
            json = NetworkModule.provideJson(),
            client = NetworkModule.provideOkHttpClient(
                AuthInterceptor { "token-falso" },
                TokenAuthenticator(refreshToken = { TokenRefresh.NoSession }, sessionEvents = SessionEvents()),
                MaintenanceInterceptor(MaintenanceMonitor()),
            ),
        ),
    )

    private fun enqueue(fixture: String, code: Int = 200) {
        server.enqueue(
            MockResponse().setResponseCode(code)
                .setHeader("Content-Type", "application/json")
                .setBody(OpenApiFixtures.read(fixture)),
        )
    }

    @Test
    fun `libre devuelve true y pide el nombre tal cual se escribio`() = runBlocking {
        enqueue("checkUsernameAvailability.200.available.json")

        assertTrue(repository().isAvailable("Marcos_82").getOrThrow())
        assertEquals("/api/v2/usernames/Marcos_82/availability", server.takeRequest().path)
    }

    @Test
    fun `cogido devuelve false`() = runBlocking {
        enqueue("checkUsernameAvailability.200.taken.json")

        assertFalse(repository().isAvailable("marcos_82").getOrThrow())
    }

    @Test
    fun `formato no valido llega como fallo con USERNAME_INVALID`() = runBlocking {
        enqueue("checkUsernameAvailability.400.USERNAME_INVALID.json", code = 400)

        val error = repository().isAvailable("a").exceptionOrNull()

        assertEquals("USERNAME_INVALID", error?.toApiError()?.errorCode)
    }

    @Test
    fun `demasiadas peticiones llega como fallo con RATE_LIMITED`() = runBlocking {
        enqueue("checkUsernameAvailability.429.RATE_LIMITED.json", code = 429)

        val error = repository().isAvailable("marcos_82").exceptionOrNull()

        assertEquals("RATE_LIMITED", error?.toApiError()?.errorCode)
    }
}
