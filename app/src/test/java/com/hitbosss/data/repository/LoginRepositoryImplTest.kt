package com.hitbosss.data.repository

import com.hitbosss.core.MeasureSystemStore
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.di.NetworkModule
import com.hitbosss.data.remote.HitbosssApi
import com.hitbosss.domain.model.MeasureSystem
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit

/**
 * `GET /login` (v1) contra MockWebServer con el `Json` de la app. Flujo crítico (ADR 002): solo `isUserInApi: false`
 * explícito es «no registrado»; una respuesta sin el campo, con él a `null` o un error son fallos (el arranque entra
 * en la app y nunca manda a la ficha).
 */
class LoginRepositoryImplTest {

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private fun repository(
        refresh: RefreshCoordinator = RefreshCoordinator(),
        measureSystems: MeasureSystemStore = MeasureSystemStore(refresh),
    ): LoginRepositoryImpl {
        val api = Retrofit.Builder()
            .baseUrl(server.url("/api/"))
            .client(OkHttpClient())
            .addConverterFactory(NetworkModule.provideJson().asConverterFactory("application/json".toMediaType()))
            .build()
            .create(HitbosssApi::class.java)
        return LoginRepositoryImpl(api, refresh, measureSystems)
    }

    private fun respond(body: String, code: Int = 200) {
        server.enqueue(MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body))
    }

    @Test
    fun `registrado devuelve true con su sistema de medida`() = runBlocking {
        respond("""{"isUserInApi": true, "measurementSystem": "imperial"}""")

        val result = repository().checkUserExists().getOrThrow()

        assertTrue(result.isUserInApi)
        assertEquals("imperial", result.measurementSystem)
        assertEquals("/api/login", server.takeRequest().path)
    }

    @Test
    fun `solo un false explicito es no registrado`() = runBlocking {
        respond("""{"isUserInApi": false}""")

        assertFalse(repository().checkUserExists().getOrThrow().isUserInApi)
    }

    @Test
    fun `un 200 sin isUserInApi es un fallo, no un no registrado`() = runBlocking {
        respond("""{"measurementSystem": "metric"}""")

        assertTrue(repository().checkUserExists().isFailure)
    }

    @Test
    fun `isUserInApi a null es un fallo`() = runBlocking {
        respond("""{"isUserInApi": null}""")

        assertTrue(repository().checkUserExists().isFailure)
    }

    @Test
    fun `un error del servidor es un fallo`() = runBlocking {
        respond("""{"error": "boom"}""", code = 500)

        assertTrue(repository().checkUserExists().isFailure)
    }

    @Test
    fun `login deja el sistema de medida en la sesion tras vaciar lo de la anterior`() = runBlocking {
        respond("""{"isUserInApi": true, "measurementSystem": "imperial"}""")
        val refresh = RefreshCoordinator()
        val measureSystems = MeasureSystemStore(refresh).apply { update(MeasureSystem.Metric) }
        var cleared = 0
        refresh.clearWithRanking { cleared++ }

        repository(refresh, measureSystems).checkUserExists().getOrThrow()

        assertEquals(1, cleared)
        assertEquals(MeasureSystem.Imperial, measureSystems.current)
    }

    @Test
    fun `si login falla la sesion queda sin sistema de medida`() = runBlocking {
        respond("""{"errorCode": 5001}""", code = 500)
        val refresh = RefreshCoordinator()
        val measureSystems = MeasureSystemStore(refresh).apply { update(MeasureSystem.Imperial) }

        assertTrue(repository(refresh, measureSystems).checkUserExists().isFailure)

        assertEquals(null, measureSystems.current)
    }
}
