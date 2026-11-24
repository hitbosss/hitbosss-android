package com.hitbosss.presentation.feature.hit

import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.core.RefreshCoordinator
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

/**
 * Gestionar un Hit propio (B5): menú ⋯, ocultar y mostrar (`visibility` con el contrario de lo que hay), «Editar inicio»
 * (lo abre quien aloja el menú), borrar solo tras el Dialog, una acción a la vez, `RefreshCoordinator` tras cada una y
 * los errores (`HIT_NOT_FOUND` recarga ese Hit; el resto, Toast con su texto).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class OwnHitActionsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val viewModels = mutableListOf<OwnHitActionsViewModel>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        runBlocking { viewModels.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() } }
        Dispatchers.resetMain()
    }

    private fun TestScope.setUpVm(repo: FakeOwnHits = FakeOwnHits()): Triple<OwnHitActionsViewModel, FakeOwnHits, RefreshLog> {
        val refresh = RefreshCoordinator()
        val log = RefreshLog(backgroundScope, refresh)
        runCurrent()
        val vm = OwnHitActionsViewModel(repo, refresh, context).also { viewModels += it }
        return Triple(vm, repo, log)
    }

    @Test
    fun `el menu se abre sobre el Hit con su visibilidad y se cierra`() = runTest(dispatcher) {
        val (vm) = setUpVm()
        vm.onAction(OwnHitAction.OpenMenu(812, hidden = true))
        assertEquals(OwnHitTarget(812, hidden = true), vm.state.value.menu)

        vm.onAction(OwnHitAction.CloseMenu)
        assertNull(vm.state.value.menu)
    }

    @Test
    fun `ocultar pide hidden true, cierra el menu, avisa y recarga el Hit, el ranking y el perfil`() = runTest(dispatcher) {
        val (vm, repo, log) = setUpVm()
        vm.events.test {
            vm.onAction(OwnHitAction.OpenMenu(812, hidden = false))
            vm.onAction(OwnHitAction.ToggleVisibility)
            assertNull(vm.state.value.menu)
            assertTrue(vm.state.value.busy)
            advanceUntilIdle()

            assertEquals(listOf(812 to true), repo.visibilityCalls)
            assertEquals(OwnHitEvent.VisibilityChanged(812, hidden = true), awaitItem())
            assertFalse(vm.state.value.busy)
        }
        assertEquals(listOf(812), log.hits)
        assertEquals(1, log.rankings)
        assertEquals(1, log.profiles)
    }

    @Test
    fun `mostrar un oculto pide hidden false y avisa con lo que devuelve el servidor`() = runTest(dispatcher) {
        val (vm, repo) = setUpVm()
        vm.events.test {
            vm.onAction(OwnHitAction.OpenMenu(77, hidden = true))
            vm.onAction(OwnHitAction.ToggleVisibility)
            advanceUntilIdle()

            assertEquals(listOf(77 to false), repo.visibilityCalls)
            assertEquals(OwnHitEvent.VisibilityChanged(77, hidden = false), awaitItem())
        }
    }

    @Test
    fun `editar inicio cierra el menu y pide abrir la revision de ese Hit sin llamar al API`() = runTest(dispatcher) {
        val (vm, repo) = setUpVm()
        vm.events.test {
            vm.onAction(OwnHitAction.OpenMenu(812, hidden = false))
            vm.onAction(OwnHitAction.EditStart)

            assertEquals(OwnHitEvent.OpenEditStart(812), awaitItem())
            assertNull(vm.state.value.menu)
        }
        assertTrue(repo.editCalls.isEmpty())
    }

    @Test
    fun `eliminar pasa por el Dialog y solo borra al confirmar`() = runTest(dispatcher) {
        val (vm, repo, log) = setUpVm()
        vm.events.test {
            vm.onAction(OwnHitAction.OpenMenu(812, hidden = false))
            vm.onAction(OwnHitAction.AskDelete)
            assertNull(vm.state.value.menu)
            assertEquals(OwnHitTarget(812, hidden = false), vm.state.value.confirmDelete)
            advanceUntilIdle()
            assertTrue(repo.deleteCalls.isEmpty())

            vm.onAction(OwnHitAction.ConfirmDelete)
            assertNull(vm.state.value.confirmDelete)
            advanceUntilIdle()

            assertEquals(listOf(812), repo.deleteCalls)
            assertEquals(OwnHitEvent.Deleted(812), awaitItem())
        }
        // Borrado: ranking y perfil, sin recargar el Hit (Ver Hit se cierra).
        assertTrue(log.hits.isEmpty())
        assertEquals(1, log.rankings)
        assertEquals(1, log.profiles)
    }

    @Test
    fun `cancelar el Dialog no borra`() = runTest(dispatcher) {
        val (vm, repo) = setUpVm()
        vm.onAction(OwnHitAction.OpenMenu(812, hidden = false))
        vm.onAction(OwnHitAction.AskDelete)
        vm.onAction(OwnHitAction.DismissDelete)
        vm.onAction(OwnHitAction.ConfirmDelete)
        advanceUntilIdle()

        assertNull(vm.state.value.confirmDelete)
        assertTrue(repo.deleteCalls.isEmpty())
    }

    @Test
    fun `con una accion en camino no se abre el menu ni se lanza otra`() = runTest(dispatcher) {
        val repo = FakeOwnHits().apply { gate = CompletableDeferred() }
        val (vm) = setUpVm(repo)
        vm.onAction(OwnHitAction.OpenMenu(812, hidden = false))
        vm.onAction(OwnHitAction.ToggleVisibility)
        runCurrent()

        vm.onAction(OwnHitAction.OpenMenu(812, hidden = false))
        assertNull(vm.state.value.menu)

        repo.gate!!.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, repo.visibilityCalls.size)
        assertFalse(vm.state.value.busy)
    }

    @Test
    fun `HIT_NOT_FOUND al ocultar avisa de que ya no existe y recarga ese Hit`() = runTest(dispatcher) {
        val repo = FakeOwnHits().apply { visibility = Result.failure(apiFailure(404, "HIT_NOT_FOUND")) }
        val (vm, _, log) = setUpVm(repo)
        vm.events.test {
            vm.onAction(OwnHitAction.OpenMenu(812, hidden = false))
            vm.onAction(OwnHitAction.ToggleVisibility)
            advanceUntilIdle()

            assertEquals(OwnHitEvent.NotFound, awaitItem())
        }
        assertEquals(listOf(812), log.hits)
        assertEquals(1, log.profiles)
        assertFalse(vm.state.value.busy)
    }

    @Test
    fun `HIT_NOT_FOUND al borrar avisa de que ya no existe y recarga ese Hit`() = runTest(dispatcher) {
        val repo = FakeOwnHits().apply { delete = Result.failure(apiFailure(404, "HIT_NOT_FOUND")) }
        val (vm, _, log) = setUpVm(repo)
        vm.events.test {
            vm.onAction(OwnHitAction.OpenMenu(812, hidden = false))
            vm.onAction(OwnHitAction.AskDelete)
            vm.onAction(OwnHitAction.ConfirmDelete)
            advanceUntilIdle()

            assertEquals(OwnHitEvent.NotFound, awaitItem())
        }
        assertEquals(listOf(812), log.hits)
    }

    @Test
    fun `otro error avisa con su texto y no recarga nada`() = runTest(dispatcher) {
        val repo = FakeOwnHits().apply {
            visibility = Result.failure(IOException("sin red"))
            delete = Result.failure(apiFailure(429, "RATE_LIMITED"))
        }
        val (vm, _, log) = setUpVm(repo)
        vm.events.test {
            vm.onAction(OwnHitAction.OpenMenu(812, hidden = false))
            vm.onAction(OwnHitAction.ToggleVisibility)
            advanceUntilIdle()
            val offline = awaitItem() as OwnHitEvent.ShowError
            assertTrue(offline.error.offline)

            vm.onAction(OwnHitAction.OpenMenu(812, hidden = false))
            vm.onAction(OwnHitAction.AskDelete)
            vm.onAction(OwnHitAction.ConfirmDelete)
            advanceUntilIdle()
            val limited = awaitItem() as OwnHitEvent.ShowError
            assertFalse(limited.error.offline)
            assertEquals(context.getString(com.hitbosss.R.string.err_too_many_requests), limited.error.message)
        }
        assertTrue(log.hits.isEmpty())
        assertEquals(0, log.profiles)
    }
}
