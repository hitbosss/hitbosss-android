package com.hitbosss.presentation.feature.hit

import android.content.Context
import androidx.compose.ui.unit.IntRect
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitRankStatus
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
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
 * Gestionar un Hit propio (Perfil · Flujos 11–13): menú (con dónde se abrió), archivar y mostrar (`visibility` con el
 * contrario de lo que hay), «Editar inicio» (lo abre quien aloja el menú), borrar solo tras el Dialog, una acción a la
 * vez, `RefreshCoordinator` tras cada una y los errores (`HIT_NOT_FOUND` recarga ese Hit; el resto, Toast con su texto).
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
        vm.onAction(OwnHitAction.OpenMenu(ownTarget(812, hidden = true)))
        assertEquals(ownTarget(812, hidden = true), vm.state.value.menu)

        vm.onAction(OwnHitAction.CloseMenu)
        assertNull(vm.state.value.menu)
    }

    @Test
    fun `el menu recuerda donde se abrio y lo olvida al cerrarse o al elegir`() = runTest(dispatcher) {
        val (vm) = setUpVm()
        val thumbnail = IntRect(414, 1443, 756, 2052)
        vm.onAction(OwnHitAction.OpenMenu(ownTarget(), thumbnail))
        assertEquals(thumbnail, vm.state.value.menuAnchor)

        vm.onAction(OwnHitAction.CloseMenu)
        assertNull(vm.state.value.menuAnchor)

        vm.onAction(OwnHitAction.OpenMenu(ownTarget(), thumbnail))
        vm.onAction(OwnHitAction.AskDelete)
        assertNull(vm.state.value.menuAnchor)
        assertEquals(ownTarget(), vm.state.value.confirmDelete)
    }

    @Test
    fun `la miniatura y Ver Hit dan el ejercicio, el peso y si cuenta en el ranking`() {
        val summary = HitSummary(
            hitId = 5, sport = Sport.Powerlifting, exercise = ExerciseId.Deadlift, total = Weight(250.0, WeightUnit.Kg),
            hitPoints = null, videoUrl = null, performedAt = 0, publishedAt = 0, status = HitRankStatus.Beaten,
            position = null, isHidden = false,
        )
        assertEquals(
            OwnHitTarget(5, hidden = false, exercise = ExerciseId.Deadlift, total = Weight(250.0, WeightUnit.Kg), ranked = false),
            summary.toOwnHitTarget(),
        )
        assertTrue(summary.copy(status = HitRankStatus.Ranked).toOwnHitTarget().ranked)

        val detail = figmaHit(isOwn = true)
        assertEquals(
            OwnHitTarget(812, hidden = false, exercise = ExerciseId.Squat, total = Weight(152.5, WeightUnit.Kg), ranked = true),
            detail.toOwnHitTarget(),
        )
        // Sin puesto (superado): no es el que cuenta.
        assertFalse(detail.copy(position = null).toOwnHitTarget().ranked)
        assertTrue(detail.copy(isHidden = true).toOwnHitTarget().hidden)
    }

    @Test
    fun `ocultar pide hidden true, cierra el menu, avisa y recarga el Hit, el ranking y el perfil`() = runTest(dispatcher) {
        val (vm, repo, log) = setUpVm()
        vm.events.test {
            vm.onAction(OwnHitAction.OpenMenu(ownTarget(812, hidden = false)))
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
    fun `Deshacer del Toast pide hidden false, recarga el Hit, el ranking y el perfil y no avisa`() = runTest(dispatcher) {
        val (vm, repo, log) = setUpVm()
        vm.events.test {
            vm.onAction(OwnHitAction.OpenMenu(ownTarget(812, hidden = false)))
            vm.onAction(OwnHitAction.ToggleVisibility)
            advanceUntilIdle()
            assertEquals(OwnHitEvent.VisibilityChanged(812, hidden = true), awaitItem())

            vm.onAction(OwnHitAction.UndoArchive(812))
            assertTrue(vm.state.value.busy)
            advanceUntilIdle()

            assertEquals(listOf(812 to true, 812 to false), repo.visibilityCalls)
            assertFalse(vm.state.value.busy)
            expectNoEvents()
        }
        assertEquals(listOf(812, 812), log.hits)
        assertEquals(2, log.rankings)
        assertEquals(2, log.profiles)
    }

    @Test
    fun `si Deshacer falla avisa con el error y si ya no existe lo recarga`() = runTest(dispatcher) {
        val (vm, repo, log) = setUpVm()
        vm.events.test {
            repo.visibility = Result.failure(IOException("sin red"))
            vm.onAction(OwnHitAction.UndoArchive(812))
            advanceUntilIdle()
            val event = awaitItem()
            assertTrue(event is OwnHitEvent.ShowError && event.error.offline)
            assertFalse(vm.state.value.busy)
            assertTrue(log.hits.isEmpty())

            repo.visibility = Result.failure(apiFailure(404, "HIT_NOT_FOUND"))
            vm.onAction(OwnHitAction.UndoArchive(812))
            advanceUntilIdle()
            assertEquals(OwnHitEvent.NotFound, awaitItem())
        }
        assertEquals(listOf(812), log.hits)
    }

    @Test
    fun `Deshacer no sale con otra accion en camino`() = runTest(dispatcher) {
        val (vm, repo) = setUpVm()
        repo.gate = CompletableDeferred()
        vm.onAction(OwnHitAction.OpenMenu(ownTarget(812, hidden = false)))
        vm.onAction(OwnHitAction.ToggleVisibility)
        vm.onAction(OwnHitAction.UndoArchive(700))
        repo.gate!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf(812 to true), repo.visibilityCalls)
    }

    @Test
    fun `mostrar un oculto pide hidden false y avisa con lo que devuelve el servidor`() = runTest(dispatcher) {
        val (vm, repo) = setUpVm()
        vm.events.test {
            vm.onAction(OwnHitAction.OpenMenu(ownTarget(77, hidden = true)))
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
            vm.onAction(OwnHitAction.OpenMenu(ownTarget(812, hidden = false)))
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
            vm.onAction(OwnHitAction.OpenMenu(ownTarget(812, hidden = false)))
            vm.onAction(OwnHitAction.AskDelete)
            assertNull(vm.state.value.menu)
            assertEquals(ownTarget(812, hidden = false), vm.state.value.confirmDelete)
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
        vm.onAction(OwnHitAction.OpenMenu(ownTarget(812, hidden = false)))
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
        vm.onAction(OwnHitAction.OpenMenu(ownTarget(812, hidden = false)))
        vm.onAction(OwnHitAction.ToggleVisibility)
        runCurrent()

        vm.onAction(OwnHitAction.OpenMenu(ownTarget(812, hidden = false)))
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
            vm.onAction(OwnHitAction.OpenMenu(ownTarget(812, hidden = false)))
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
            vm.onAction(OwnHitAction.OpenMenu(ownTarget(812, hidden = false)))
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
            vm.onAction(OwnHitAction.OpenMenu(ownTarget(812, hidden = false)))
            vm.onAction(OwnHitAction.ToggleVisibility)
            advanceUntilIdle()
            val offline = awaitItem() as OwnHitEvent.ShowError
            assertTrue(offline.error.offline)

            vm.onAction(OwnHitAction.OpenMenu(ownTarget(812, hidden = false)))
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
