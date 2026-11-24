package com.hitbosss.presentation.feature.metrics

import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.Place
import com.hitbosss.domain.model.Sport
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.IOException

/**
 * Progreso › Fuerza (MTS-15.1–15.4, 16.1): carga del ejercicio con la unidad del usuario, ranking v2 sin filtros (top % y
 * rival, B33), vacío, errores (pantalla y por sección, con «Reintentar»), cambio de ejercicio (Skeleton y sin volver a
 * pedir el sistema de medida), hojas de ejercicio e información, y recarga al tirar.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class StrengthViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val refresh = RefreshCoordinator()
    private val viewModels = mutableListOf<StrengthViewModel>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
        dispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }

    private fun viewModel(
        metrics: FakeStrengthMetrics = FakeStrengthMetrics(),
        ranking: FakeStrengthRanking = FakeStrengthRanking(),
        users: FakePersonalInfo = FakePersonalInfo(),
        uid: String? = "uid-marcos",
    ) = StrengthViewModel(metrics, ranking, users, FakeSession(uid), refresh, context).also { viewModels += it }

    private val StrengthViewModel.loaded: StrengthContent.Loaded
        get() = state.value.content as StrengthContent.Loaded

    private fun <T> PhysicalSection<T>.ready(): T = (this as PhysicalSection.Ready).value

    @Test
    fun `carga el ejercicio por defecto en la unidad del usuario`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val users = FakePersonalInfo(Result.success(ProgressFixtures.info(system = "imperial")))
        val vm = viewModel(metrics, users = users)
        assertEquals(StrengthContent.Loading, vm.state.value.content)
        advanceUntilIdle()

        assertEquals(ExerciseId.Squat, vm.state.value.exercise)
        assertEquals(listOf(Triple("squat", "all", "imperial")), metrics.evolutionCalls)
        assertEquals(listOf("squat" to "imperial"), metrics.goalCalls)
        assertEquals(listOf("squat" to "imperial"), metrics.statsCalls)
        assertEquals(MeasureSystem.Imperial, vm.loaded.system)
        assertEquals(StrengthFixtures.marks, vm.loaded.marks)
        assertEquals(StrengthFixtures.goal, vm.loaded.goal.ready())
        assertEquals(StrengthFixtures.stats, vm.loaded.stats.ready())
    }

    @Test
    fun `ranking sin filtros en la unidad del usuario con me y la fila de encima`() = runTest(dispatcher) {
        val ranking = FakeStrengthRanking()
        val vm = viewModel(ranking = ranking)
        advanceUntilIdle()

        val first = ranking.calls.first()
        assertEquals(Sport.Powerlifting, first.query.sport)
        assertEquals(ExerciseId.Squat, first.query.exercise)
        assertEquals(RankingOrder.Kg, first.query.order)
        assertNull(first.query.gender)
        assertTrue(first.query.levels.isEmpty() && first.query.ages.isEmpty())
        assertEquals(Place.World, first.query.place)
        assertEquals(0 to 1, first.offset to first.limit)
        assertEquals(MeasureSystem.Metric, first.unit)
        // #23: la fila de encima está en el offset 21.
        assertEquals(21 to 1, ranking.calls[1].offset to ranking.calls[1].limit)
        val result = vm.loaded.ranking.ready()
        assertEquals(22, result.rival?.position)
        assertEquals(8, result.topPercent)
    }

    @Test
    fun `siendo el numero 1 no hay rival ni segunda peticion`() = runTest(dispatcher) {
        val ranking = FakeStrengthRanking(me = StrengthFixtures.row(1, "MARCOS_VIDAL", 310.0))
        val vm = viewModel(ranking = ranking)
        advanceUntilIdle()

        assertEquals(1, ranking.calls.size)
        val result = vm.loaded.ranking.ready()
        assertNull(result.rival)
        assertEquals(1, result.topPercent)
    }

    @Test
    fun `siendo el numero 2 el rival llega en la primera pagina`() = runTest(dispatcher) {
        val ranking = FakeStrengthRanking(me = StrengthFixtures.row(2, "MARCOS_VIDAL", 298.0))
        val vm = viewModel(ranking = ranking)
        advanceUntilIdle()

        assertEquals(1, ranking.calls.size)
        assertEquals(1, vm.loaded.ranking.ready().rival?.position)
    }

    @Test
    fun `sin hit en el ejercicio no hay top ni rival`() = runTest(dispatcher) {
        val ranking = FakeStrengthRanking(me = null)
        val vm = viewModel(ranking = ranking)
        advanceUntilIdle()

        assertEquals(1, ranking.calls.size)
        val result = vm.loaded.ranking.ready()
        assertNull(result.me)
        assertNull(result.topPercent)
        assertNull(result.rival)
    }

    @Test
    fun `sin marcas el ejercicio esta vacio`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { evolution = { Result.success(emptyList()) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        assertTrue(vm.loaded.isEmpty)
    }

    @Test
    fun `si falla la evolucion falla la pantalla y reintentar la vuelve a pedir`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { evolution = { Result.failure(IOException("sin red")) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        assertTrue(vm.state.value.content is StrengthContent.Error)

        metrics.evolution = { Result.success(StrengthFixtures.marks) }
        vm.onAction(StrengthAction.Retry)
        assertEquals(StrengthContent.Loading, vm.state.value.content)
        advanceUntilIdle()
        assertEquals(StrengthFixtures.marks, vm.loaded.marks)
    }

    @Test
    fun `si falla el sistema de medida falla la pantalla`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val vm = viewModel(metrics, users = FakePersonalInfo(Result.failure(IOException())))
        advanceUntilIdle()

        assertTrue(vm.state.value.content is StrengthContent.Error)
        assertTrue(metrics.evolutionCalls.isEmpty())
    }

    @Test
    fun `sin sesion error sin peticiones`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val vm = viewModel(metrics, uid = null)
        advanceUntilIdle()

        assertTrue(vm.state.value.content is StrengthContent.Error)
        assertTrue(metrics.evolutionCalls.isEmpty())
    }

    @Test
    fun `cada seccion falla por separado y su reintentar pide solo esa`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply {
            goal = { Result.failure(IOException()) }
            stats = { Result.failure(IOException()) }
        }
        val ranking = FakeStrengthRanking(failure = IOException())
        val vm = viewModel(metrics, ranking)
        advanceUntilIdle()

        assertEquals(StrengthFixtures.marks, vm.loaded.marks)
        assertTrue(vm.loaded.goal is PhysicalSection.Error)
        assertTrue(vm.loaded.stats is PhysicalSection.Error)
        assertTrue(vm.loaded.ranking is PhysicalSection.Error)

        metrics.goal = { Result.success(StrengthFixtures.goal) }
        vm.onAction(StrengthAction.RetryGoal)
        assertEquals(PhysicalSection.Loading, vm.loaded.goal)
        advanceUntilIdle()
        assertEquals(StrengthFixtures.goal, vm.loaded.goal.ready())
        assertEquals(1, metrics.evolutionCalls.size)
        assertEquals(1, metrics.statsCalls.size)

        metrics.stats = { Result.success(StrengthFixtures.stats) }
        vm.onAction(StrengthAction.RetryStats)
        advanceUntilIdle()
        assertEquals(StrengthFixtures.stats, vm.loaded.stats.ready())

        ranking.failure = null
        vm.onAction(StrengthAction.RetryRanking)
        advanceUntilIdle()
        assertEquals(8, vm.loaded.ranking.ready().topPercent)
        assertEquals(2, metrics.goalCalls.size)
    }

    @Test
    fun `cambiar de ejercicio vuelve al skeleton y carga ese sin pedir otra vez el sistema`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val ranking = FakeStrengthRanking()
        val users = FakePersonalInfo()
        val vm = viewModel(metrics, ranking, users)
        advanceUntilIdle()

        vm.onAction(StrengthAction.OpenExercises)
        assertTrue(vm.state.value.exerciseSheet)
        vm.onAction(StrengthAction.SelectExercise(ExerciseId.Snatch))
        assertEquals(false, vm.state.value.exerciseSheet)
        assertEquals(ExerciseId.Snatch, vm.state.value.exercise)
        assertEquals(StrengthContent.Loading, vm.state.value.content)
        advanceUntilIdle()

        assertEquals(1, users.calls.size)
        assertEquals("snatch", metrics.evolutionCalls.last().first)
        assertEquals(Sport.Crossfit, ranking.calls.last().query.sport)
        assertEquals(ExerciseId.Snatch, ranking.calls.last().query.exercise)
        assertTrue(vm.state.value.content is StrengthContent.Loaded)
    }

    @Test
    fun `elegir el mismo ejercicio solo cierra la hoja`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.onAction(StrengthAction.OpenExercises)
        vm.onAction(StrengthAction.SelectExercise(ExerciseId.Squat))
        advanceUntilIdle()
        assertEquals(false, vm.state.value.exerciseSheet)
        assertEquals(1, metrics.evolutionCalls.size)
    }

    @Test
    fun `cambiar de ejercicio con una carga en vuelo la descarta`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val gate = CompletableDeferred<Unit>()
        metrics.evolutionGate = gate
        metrics.evolution = { exercise -> Result.success(if (exercise == "squat") StrengthFixtures.marks else emptyList()) }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.onAction(StrengthAction.SelectExercise(ExerciseId.Clean))
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(ExerciseId.Clean, vm.state.value.exercise)
        assertTrue(vm.loaded.isEmpty)
    }

    @Test
    fun `hojas de informacion y rango de la tarjeta`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(StrengthAction.OpenInfo(StrengthInfo.Ranking))
        assertEquals(StrengthInfo.Ranking, vm.state.value.info)
        vm.onAction(StrengthAction.CloseInfo)
        assertNull(vm.state.value.info)
        vm.onAction(StrengthAction.SelectRange(StrengthRange.Month))
        assertEquals(StrengthRange.Month, vm.state.value.range)
    }

    @Test
    fun `tirar para recargar con fallo conserva los datos y avisa`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()

        metrics.evolution = { Result.failure(IOException()) }
        vm.events.test {
            vm.onAction(StrengthAction.Refresh)
            assertTrue(vm.state.value.refreshing)
            advanceUntilIdle()
            assertTrue(awaitItem() is StrengthEvent.RefreshFailed)
        }
        assertEquals(false, vm.state.value.refreshing)
        assertEquals(StrengthFixtures.marks, vm.loaded.marks)
    }

    @Test
    fun `una recarga en segundo plano conserva la seccion que falla`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()

        metrics.stats = { Result.failure(IOException()) }
        refresh.invalidateMetrics()
        advanceUntilIdle()
        assertEquals(2, metrics.statsCalls.size)
        assertEquals(StrengthFixtures.stats, vm.loaded.stats.ready())
    }
}
