package com.hitbosss.data.repository

import com.hitbosss.core.di.NetworkModule
import com.hitbosss.core.network.MaintenanceMonitor
import com.hitbosss.data.remote.HitbosssApi
import com.hitbosss.domain.model.AppConfig
import com.hitbosss.domain.model.Maintenance
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit

/**
 * `GET /config` (v1, sin sesión) contra MockWebServer con el `Json` de la app: versión mínima y `maintenance` (API
 * F6.16, OpenAPI v1: `null` o `{ until: Unix s | null }`). Cada respuesta enciende o apaga el mantenimiento; un fallo no
 * lo toca.
 */
class ConfigRepositoryImplTest {

    private val server = MockWebServer()
    private val monitor = MaintenanceMonitor()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private fun repository(): ConfigRepositoryImpl {
        val api = Retrofit.Builder()
            .baseUrl(server.url("/api/"))
            .client(OkHttpClient())
            .addConverterFactory(NetworkModule.provideJson().asConverterFactory("application/json".toMediaType()))
            .build()
            .create(HitbosssApi::class.java)
        return ConfigRepositoryImpl(api, monitor)
    }

    private fun respond(body: String, code: Int = 200) {
        server.enqueue(MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body))
    }

    @Test
    fun `sin mantenimiento (el ejemplo del OpenAPI) lee la version minima y no hay mantenimiento`() = runBlocking {
        respond("""{"minimumVersion":"1.0.0","maintenance":null}""")

        assertEquals(AppConfig(minimumVersion = "1.0.0", maintenance = null), repository().getConfig().getOrThrow())
        assertEquals("/api/config", server.takeRequest().path)
        assertNull(monitor.state.value)
    }

    @Test
    fun `con mantenimiento y hora de vuelta lo enciende`() = runBlocking {
        respond("""{"minimumVersion":"4.0.0","maintenance":{"until":1900000000}}""")

        val config = repository().getConfig().getOrThrow()

        assertEquals(Maintenance(until = 1900000000), config.maintenance)
        assertEquals(Maintenance(until = 1900000000), monitor.state.value)
    }

    @Test
    fun `con mantenimiento sin hora lo enciende sin until`() = runBlocking {
        respond("""{"minimumVersion":"4.0.0","maintenance":{"until":null}}""")

        assertEquals(Maintenance(until = null), repository().getConfig().getOrThrow().maintenance)
        assertEquals(Maintenance(until = null), monitor.state.value)
    }

    @Test
    fun `un API anterior sin la clave es sin mantenimiento y lo apaga`() = runBlocking {
        monitor.enter(until = null)
        respond("""{"minimumVersion":"1.0.0"}""")

        assertNull(repository().getConfig().getOrThrow().maintenance)
        assertNull(monitor.state.value)
    }

    @Test
    fun `un fallo no cambia el mantenimiento`() = runBlocking {
        monitor.enter(until = 1900000000)
        respond("""{"error":"Internal","errorCode":"INTERNAL"}""", code = 500)

        assertTrue(repository().getConfig().isFailure)
        assertEquals(Maintenance(until = 1900000000), monitor.state.value)
    }
}
