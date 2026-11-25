package com.hitbosss.presentation.feature.auth

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.hitbosss.domain.model.AppConfig
import com.hitbosss.domain.repository.ConfigRepository
import com.hitbosss.domain.usecase.CheckMinimumVersionUseCase
import com.hitbosss.presentation.feature.legal.LegalSheet
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Acceso (LOG-01.2) y su estado sin conexión (LOG-01.A): el splash lo abre «sin conexión» si arrancó sin sesión y sin
 * respuesta del API; «Reintentar» repite la decisión del splash para quien no tiene sesión (la versión mínima) sin
 * volver a animar: con respuesta, al acceso (o a actualizar); sin ella, se queda.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AccessViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeConfig(var result: Result<AppConfig>) : ConfigRepository {
        var calls = 0
        var gate: CompletableDeferred<Unit>? = null
        override suspend fun getConfig(): Result<AppConfig> {
            calls++
            gate?.await()
            return result
        }
    }

    private val config = FakeConfig(Result.failure(IOException("sin red")))
    private val savedState = SavedStateHandle(mapOf(AccessViewModel.OFFLINE_ARG to true))

    private fun viewModel(state: SavedStateHandle = savedState) =
        AccessViewModel(state, CheckMinimumVersionUseCase(config))

    @Test
    fun `abierto desde el splash sin conexion pinta LOG-01A sin llamar al API`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        assertTrue(vm.state.value.offline)
        assertEquals(0, config.calls)
    }

    @Test
    fun `abierto sin la marca de sin conexion pinta el acceso`() = runTest {
        val vm = viewModel(SavedStateHandle())
        advanceUntilIdle()

        assertFalse(vm.state.value.offline)
        assertNull(vm.state.value.legalSheet)
    }

    @Test
    fun `reintentar sin conexion se queda en LOG-01A`() = runTest {
        val vm = viewModel()

        vm.events.test {
            vm.onAction(AccessAction.Retry)
            advanceUntilIdle()

            assertTrue(vm.state.value.offline)
            assertEquals(1, config.calls)
            expectNoEvents()
        }
    }

    @Test
    fun `reintentar con conexion pasa al acceso y lo recuerda si se recrea el proceso`() = runTest {
        config.result = Result.success(AppConfig(minimumVersion = "1.0.0"))
        val vm = viewModel()

        vm.onAction(AccessAction.Retry)
        advanceUntilIdle()

        assertFalse(vm.state.value.offline)
        assertEquals(false, savedState.get<Boolean>(AccessViewModel.OFFLINE_ARG))
        assertFalse(viewModel().state.value.offline)
    }

    @Test
    fun `reintentar con un error con respuesta del API pasa al acceso (no bloquea, como el splash)`() = runTest {
        val body = """{"error":"Internal","errorCode":"INTERNAL"}""".toResponseBody()
        config.result = Result.failure(HttpException(Response.error<Any>(500, body)))
        val vm = viewModel()

        vm.onAction(AccessAction.Retry)
        advanceUntilIdle()

        assertFalse(vm.state.value.offline)
    }

    @Test
    fun `reintentar con una version minima mayor lleva a actualizar`() = runTest {
        config.result = Result.success(AppConfig(minimumVersion = "999.0.0"))
        val vm = viewModel()

        vm.events.test {
            vm.onAction(AccessAction.Retry)
            advanceUntilIdle()

            assertEquals(AccessEvent.ForceUpdate, awaitItem())
        }
    }

    @Test
    fun `tocar Reintentar varias veces mientras espera pregunta una sola vez`() = runTest {
        config.gate = CompletableDeferred()
        val vm = viewModel()

        vm.onAction(AccessAction.Retry)
        runCurrent()
        vm.onAction(AccessAction.Retry)
        vm.onAction(AccessAction.Retry)
        runCurrent()
        assertEquals(1, config.calls)

        config.gate!!.complete(Unit)
        advanceUntilIdle()
        assertTrue(vm.state.value.offline)
        // Acabado el intento, otro toque vuelve a preguntar.
        vm.onAction(AccessAction.Retry)
        advanceUntilIdle()
        assertEquals(2, config.calls)
    }

    @Test
    fun `crear cuenta e iniciar sesion piden su pantalla`() = runTest {
        val vm = viewModel(SavedStateHandle())

        vm.events.test {
            vm.onAction(AccessAction.CreateAccount)
            assertEquals(AccessEvent.OpenSignUp, awaitItem())
            vm.onAction(AccessAction.SignIn)
            assertEquals(AccessEvent.OpenSignIn, awaitItem())
        }
    }

    @Test
    fun `los textos legales de la nota se abren y se cierran`() = runTest {
        val vm = viewModel(SavedStateHandle())

        vm.onAction(AccessAction.OpenLegal(LegalSheet.Terms))
        assertEquals(LegalSheet.Terms, vm.state.value.legalSheet)
        vm.onAction(AccessAction.OpenLegal(LegalSheet.Privacy))
        assertEquals(LegalSheet.Privacy, vm.state.value.legalSheet)
        vm.onAction(AccessAction.CloseLegal)
        assertNull(vm.state.value.legalSheet)
    }
}
