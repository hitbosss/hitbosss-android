package com.hitbosss.domain.usecase

import com.hitbosss.domain.model.AppConfig
import com.hitbosss.domain.repository.ConfigRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Versión mínima del arranque (login.md ANI-SPL «Datos», paso 1) y del «Reintentar» de LOG-01.A: `GET /config` con un
 * tope de 4 s. Sin respuesta del API (sin red, sin llegar al servidor o pasado el tope) = sin conexión, el mismo
 * criterio que `UiError.offline`; un error con respuesta no bloquea.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CheckMinimumVersionUseCaseTest {

    private class FakeConfig(var result: Result<AppConfig>) : ConfigRepository {
        var gate: CompletableDeferred<Unit>? = null
        override suspend fun getConfig(): Result<AppConfig> {
            gate?.await()
            return result
        }
    }

    private val config = FakeConfig(Result.success(AppConfig(minimumVersion = "4.0.0")))
    private val check = CheckMinimumVersionUseCase(config)

    @Test
    fun `con la version minima o mayor es OK`() = runTest {
        assertEquals(VersionCheck.OK, check("4.0.0"))
        assertEquals(VersionCheck.OK, check("4.1.0"))
    }

    @Test
    fun `con una version menor que la minima obliga a actualizar`() = runTest {
        assertEquals(VersionCheck.FORCE_UPDATE, check("3.9.9"))
    }

    @Test
    fun `sin red es sin conexion`() = runTest {
        config.result = Result.failure(IOException("sin red"))

        assertEquals(VersionCheck.OFFLINE, check("4.0.0"))
    }

    @Test
    fun `un tiempo agotado de OkHttp tambien es sin conexion`() = runTest {
        config.result = Result.failure(SocketTimeoutException("timeout"))

        assertEquals(VersionCheck.OFFLINE, check("4.0.0"))
    }

    @Test
    fun `un error con respuesta del API no bloquea`() = runTest {
        val body = """{"error":"Internal","errorCode":"INTERNAL"}""".toResponseBody()
        config.result = Result.failure(HttpException(Response.error<Any>(500, body)))

        assertEquals(VersionCheck.OK, check("4.0.0"))
    }

    @Test
    fun `si el API no contesta en 4 s es sin conexion y la llamada se cancela`() = runTest {
        config.gate = CompletableDeferred()

        val result = async { check("4.0.0") }
        advanceTimeBy(CheckMinimumVersionUseCase.TIMEOUT.inWholeMilliseconds - 100)
        runCurrent()
        assertFalse(result.isCompleted)
        advanceTimeBy(200)
        runCurrent()

        assertTrue(result.isCompleted)
        assertEquals(VersionCheck.OFFLINE, result.await())
    }

    @Test
    fun `needsForcedUpdate compara por segmentos numericos`() {
        assertTrue(needsForcedUpdate("3.0.2", "4.0.0"))
        assertTrue(needsForcedUpdate("4.0", "4.0.1"))
        assertTrue(needsForcedUpdate("4.0.0", "4.0.0.1"))
        assertTrue(needsForcedUpdate("9.9.9", "10.0.0"))
        assertFalse(needsForcedUpdate("4.0.0", "4.0.0"))
        assertFalse(needsForcedUpdate("4.0.0", "4.0"))
        assertFalse(needsForcedUpdate("4.0.1", "4.0.0"))
        assertFalse(needsForcedUpdate("10.0.0", "9.9.9"))
        // Lo que no es número cuenta como 0; una mínima vacía no obliga a nada.
        assertFalse(needsForcedUpdate("4.0.0", "4.0.0-beta"))
        assertFalse(needsForcedUpdate("4.0.0", ""))
    }
}
