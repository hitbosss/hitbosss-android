package com.hitbosss.core.network

import com.hitbosss.core.SessionEvents
import com.hitbosss.core.di.NetworkModule
import com.hitbosss.domain.model.Maintenance
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * 503 `MAINTENANCE` en cualquier llamada (API F6.16, OpenAPI v2 `components/examples/MAINTENANCE`): pone la app en
 * mantenimiento con `details.until`, y quien llamó sigue leyendo el cuerpo entero. Otros 503 y el resto, nada.
 */
class MaintenanceInterceptorTest {

    private val server = MockWebServer()
    private val monitor = MaintenanceMonitor()

    /** El OkHttp del API de la app (con su interceptor de mantenimiento). */
    private val client: OkHttpClient by lazy {
        NetworkModule.apiOkHttpClient(
            AuthInterceptor { "token-falso" },
            TokenAuthenticator(refreshToken = { TokenRefresh.NoSession }, sessionEvents = SessionEvents()),
            maintenanceInterceptor = MaintenanceInterceptor(monitor),
        )
    }

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private fun call(code: Int, body: String): Pair<Int, String?> {
        server.enqueue(
            MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json")
                .setHeader("Retry-After", "60").setBody(body),
        )
        client.newCall(Request.Builder().url(server.url("/api/v2/ranking/powerlifting/squat")).build()).execute()
            .use { return it.code to it.body?.string() }
    }

    @Test
    fun `un 503 MAINTENANCE pone la app en mantenimiento con la hora de vuelta`() {
        val (code, body) = call(503, MAINTENANCE_EXAMPLE)

        assertEquals(Maintenance(until = 1900000000), monitor.state.value)
        // El cuerpo sigue entero para quien llamó: su error es MAINTENANCE, con `details.until`.
        assertEquals(503, code)
        val error = parseApiError(code, body)
        assertEquals("MAINTENANCE", error.errorCode)
        assertEquals(9001, error.code)
        assertEquals(1900000000L, error.details?.until)
    }

    @Test
    fun `sin hora de vuelta, mantenimiento sin until`() {
        call(503, MAINTENANCE_EXAMPLE.replace("1900000000", "null"))

        assertEquals(Maintenance(until = null), monitor.state.value)
    }

    @Test
    fun `otro 503, un 503 sin cuerpo o un 200 no tocan el mantenimiento`() {
        call(503, """{"error":"Service unavailable","code":9000,"errorCode":"INTERNAL","requestId":"r1"}""")
        call(503, "")
        call(503, "<html>Bad gateway</html>")
        call(200, """{"errorCode":"MAINTENANCE"}""")

        assertNull(monitor.state.value)
    }

    private companion object {
        /** `components/examples/MAINTENANCE` del OpenAPI v2 (hitbosss-api, F6.16). */
        const val MAINTENANCE_EXAMPLE = """{"error":"The service is under maintenance, please try again later.",""" +
            """"code":9001,"errorCode":"MAINTENANCE","requestId":"3e9a0b6c","details":{"until":1900000000}}"""
    }
}
