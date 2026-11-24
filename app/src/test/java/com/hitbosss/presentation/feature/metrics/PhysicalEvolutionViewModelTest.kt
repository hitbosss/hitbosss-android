package com.hitbosss.presentation.feature.metrics

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.domain.model.BodyHistoryPoint
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.MetricGoal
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId

/**
 * «Evolución de {métrica}» (MTF-10.2–10.4): carga del historial entero en la unidad del usuario, objetivo, grasa en %,
 * errores, rangos y flechas de período, y recarga al invalidar métricas.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class PhysicalEvolutionViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val refresh = RefreshCoordinator()
    private val viewModels = mutableListOf<PhysicalEvolutionViewModel>()
    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.now(zone)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    /**
     * Corta los ViewModels (su escucha de [RefreshCoordinator] no acaba sola) y deja que terminen antes de soltar Main.
     * Todo corre en el dispatcher de prueba (sin IO), así que basta con avanzarlo.
     */
    @After
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
        dispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }

    private fun viewModel(metric: String = "weight", metrics: FakeBodyMetrics = FakeBodyMetrics(), info: FakePersonalInfo = FakePersonalInfo()) =
        PhysicalEvolutionViewModel(
            SavedStateHandle(mapOf("metric" to metric)),
            metrics,
            info,
            FakeSession("uid-marcos"),
            refresh,
            context,
        ).also { viewModels += it }

    /** Un registro a mediodía de [date]. */
    private fun point(id: Long, date: LocalDate, value: Double) =
        BodyHistoryPoint(id, value, date.atTime(12, 0).atZone(zone).toEpochSecond())

    private val PhysicalEvolutionViewModel.loaded: EvolutionContent.Loaded
        get() = state.value.content as EvolutionContent.Loaded

    @Test
    fun `abre en Mes con el periodo de hoy y pide todo el historial en la unidad del usuario`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply {
            history = mapOf("weight" to Result.success(listOf(point(1, today, 70.4))))
            goals = mapOf("weight" to Result.success(MetricGoal("weight", 75.0)))
        }
        val vm = viewModel(metrics = metrics, info = FakePersonalInfo(Result.success(ProgressFixtures.info("imperial", 180.0, 70.0))))
        assertEquals(EvolutionContent.Loading, vm.state.value.content)
        assertEquals(EvolutionRange.Month, vm.state.value.range)
        assertEquals(EvolutionPeriod.containing(EvolutionRange.Month, today), vm.state.value.period)
        advanceUntilIdle()
        assertEquals(listOf(Triple("weight", "all", "imperial")), metrics.historyCalls)
        assertEquals(listOf("weight" to "imperial"), metrics.goalCalls)
        // Peso y músculo no necesitan la composición.
        assertTrue(metrics.compositionCalls.isEmpty())
        assertEquals(MeasureSystem.Imperial, vm.loaded.system)
        assertEquals(75.0, vm.loaded.goal!!, 1e-9)
        assertEquals(1, vm.loaded.summary.count)
        assertEquals(GoalMetric.Weight, vm.state.value.metric)
    }

    @Test
    fun `la grasa se pinta en por ciento con el ultimo peso`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics(Result.success(ProgressFixtures.composition(weight = 80.0))).apply {
            history = mapOf("fat" to Result.success(listOf(point(1, today, 16.0))))
            goals = mapOf("fat" to Result.success(MetricGoal("fat", 12.0)))
        }
        val vm = viewModel("fat", metrics)
        advanceUntilIdle()
        assertEquals(listOf("metric"), metrics.compositionCalls)
        // Sin historial de peso, con el último (80).
        assertEquals(20.0, vm.loaded.summary.records.single().reading.value, 1e-9)
        assertEquals(15.0, vm.loaded.goal!!, 1e-9)
        assertEquals(GoalMetric.Fat, vm.state.value.metric)
        assertEquals(setOf(Triple("fat", "all", "metric"), Triple("weight", "all", "metric")), metrics.historyCalls.toSet())
    }

    @Test
    fun `la grasa de cada dia usa el peso de ese dia`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics(Result.success(ProgressFixtures.composition(weight = 70.0))).apply {
            history = mapOf(
                "weight" to Result.success(listOf(point(1, today.minusDays(3), 80.0))),
                "fat" to Result.success(listOf(point(2, today.minusDays(2), 16.0))),
            )
        }
        val vm = viewModel("fat", metrics)
        advanceUntilIdle()
        assertEquals(20.0, vm.loaded.readings.single().value, 1e-9)
    }

    @Test
    fun `si falla el historial de peso la grasa usa el ultimo peso sin caer`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics(Result.success(ProgressFixtures.composition(weight = 80.0))).apply {
            history = mapOf(
                "weight" to Result.failure(IOException()),
                "fat" to Result.success(listOf(point(1, today, 16.0))),
            )
        }
        val vm = viewModel("fat", metrics)
        advanceUntilIdle()
        assertEquals(20.0, vm.loaded.readings.single().value, 1e-9)
    }

    @Test
    fun `si falla el historial es un error y reintentar lo vuelve a pedir`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply { history = mapOf("weight" to Result.failure(IOException("sin red"))) }
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        assertTrue((vm.state.value.content as EvolutionContent.Error).error.offline)

        metrics.history = emptyMap()
        vm.onAction(PhysicalEvolutionAction.Retry)
        assertEquals(EvolutionContent.Loading, vm.state.value.content)
        advanceUntilIdle()
        assertEquals(0, vm.loaded.summary.count)
        assertEquals(2, metrics.historyCalls.size)
    }

    @Test
    fun `si falla la composicion en grasa es un error`() = runTest(dispatcher) {
        val vm = viewModel("fat", FakeBodyMetrics(Result.failure(IOException())))
        advanceUntilIdle()
        assertTrue(vm.state.value.content is EvolutionContent.Error)
    }

    @Test
    fun `si falla el objetivo se pinta sin linea de objetivo`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply { goals = mapOf("weight" to Result.failure(IOException())) }
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        assertNull(vm.loaded.goal)
    }

    @Test
    fun `cambiar de rango muestra el periodo de hoy de ese rango`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(PhysicalEvolutionAction.SelectRange(EvolutionRange.Year))
        assertEquals(EvolutionRange.Year, vm.state.value.range)
        assertEquals(EvolutionPeriod.containing(EvolutionRange.Year, today), vm.state.value.period)
        assertEquals(vm.state.value.period, vm.loaded.summary.period)
    }

    @Test
    fun `las flechas van a periodos con registros y nunca al futuro`() = runTest(dispatcher) {
        val month = EvolutionPeriod.containing(EvolutionRange.Month, today)
        val metrics = FakeBodyMetrics().apply {
            history = mapOf(
                "weight" to Result.success(
                    listOf(point(1, month.shift(-2).start, 72.0), point(2, month.start, 70.0)),
                ),
            )
        }
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        assertTrue(vm.loaded.canGoBack)
        assertFalse(vm.loaded.canGoForward)
        vm.onAction(PhysicalEvolutionAction.NextPeriod)
        assertEquals(month, vm.state.value.period)

        vm.onAction(PhysicalEvolutionAction.PreviousPeriod)
        assertEquals(month.shift(-1), vm.state.value.period)
        assertEquals(0, vm.loaded.summary.count)
        assertTrue(vm.loaded.canGoForward)
        vm.onAction(PhysicalEvolutionAction.PreviousPeriod)
        assertEquals(1, vm.loaded.summary.count)
        // No hay nada más antiguo.
        assertFalse(vm.loaded.canGoBack)
        vm.onAction(PhysicalEvolutionAction.PreviousPeriod)
        assertEquals(month.shift(-2), vm.state.value.period)

        vm.onAction(PhysicalEvolutionAction.NextPeriod)
        assertEquals(month.shift(-1), vm.state.value.period)
    }

    @Test
    fun `al invalidar metricas recarga en silencio y conserva el periodo`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply { history = mapOf("weight" to Result.success(listOf(point(1, today, 70.0)))) }
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        vm.onAction(PhysicalEvolutionAction.SelectRange(EvolutionRange.Year))
        metrics.history = mapOf("weight" to Result.success(listOf(point(1, today, 70.0), point(2, today, 69.8))))
        refresh.invalidateMetrics()
        advanceUntilIdle()
        assertEquals(2, vm.loaded.summary.count)
        assertEquals(EvolutionRange.Year, vm.state.value.range)

        // Si falla en silencio, se queda lo que se veía.
        metrics.history = mapOf("weight" to Result.failure(IOException()))
        refresh.invalidateMetrics()
        advanceUntilIdle()
        assertEquals(2, vm.loaded.summary.count)
    }
}
