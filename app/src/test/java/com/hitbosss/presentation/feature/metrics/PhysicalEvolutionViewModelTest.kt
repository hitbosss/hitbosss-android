package com.hitbosss.presentation.feature.metrics

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.RefreshReason
import com.hitbosss.domain.model.BodyHistoryPoint
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.MetricGoal
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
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
    fun `el color de cada delta sigue al objetivo activo`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply {
            history = mapOf("weight" to Result.success(listOf(point(1, today, 70.0), point(2, today, 70.6))))
            goals = mapOf("weight" to Result.success(MetricGoal("weight", 75.0)))
        }
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        // Subir 0,6 con objetivo 75 acerca: verde (sin objetivo, subir peso sería gris).
        assertEquals(listOf(TrendTone.Good, null), vm.loaded.summary.records.map { it.tone })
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

    // Registros (MTF-11.x, 12.x)

    private fun notFound() = HttpException(
        Response.error<Unit>(
            404,
            """{"error":"Point not found","code":6007,"errorCode":"MET_POINT_NOT_FOUND"}"""
                .toResponseBody("application/json".toMediaType()),
        ),
    )

    /** Dos registros de peso: 70,6 (id 1) y, hoy, 70,4 (id 2). */
    private fun recordMetrics() = FakeBodyMetrics().apply {
        history = mapOf("weight" to Result.success(listOf(point(1, today.minusDays(5), 70.6), point(2, today, 70.4))))
    }

    @Test
    fun `el menu de un registro se abre y se cierra`() = runTest(dispatcher) {
        val vm = viewModel(metrics = recordMetrics())
        advanceUntilIdle()
        vm.onAction(PhysicalEvolutionAction.OpenMenu(2))
        assertEquals(2L, vm.state.value.menu)
        vm.onAction(PhysicalEvolutionAction.CloseMenu)
        assertNull(vm.state.value.menu)
        // Un registro que no existe no abre nada.
        vm.onAction(PhysicalEvolutionAction.OpenMenu(99))
        assertNull(vm.state.value.menu)
    }

    @Test
    fun `editar abre la hoja con el valor del registro y cierra el menu`() = runTest(dispatcher) {
        val vm = viewModel(metrics = recordMetrics())
        advanceUntilIdle()
        vm.onAction(PhysicalEvolutionAction.OpenMenu(2))
        vm.onAction(PhysicalEvolutionAction.EditRecord(2))
        assertNull(vm.state.value.menu)
        val edit = vm.state.value.edit!!
        assertEquals(2L, edit.reading.id)
        assertEquals(today, edit.reading.date)
        assertEquals("70,4", edit.value)
        assertTrue(edit.canSave)
        vm.onAction(PhysicalEvolutionAction.ChangeEditValue("300"))
        assertFalse(vm.state.value.edit!!.canSave)
        vm.onAction(PhysicalEvolutionAction.CloseEdit)
        assertNull(vm.state.value.edit)
    }

    @Test
    fun `guardar cambios manda solo el valor, pone la fila al dia, avisa y recarga`() = runTest(dispatcher) {
        val metrics = recordMetrics()
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(PhysicalEvolutionAction.EditRecord(2))
            vm.onAction(PhysicalEvolutionAction.ChangeEditValue("70,2"))
            metrics.pointGate = CompletableDeferred()
            vm.onAction(PhysicalEvolutionAction.SaveEdit)
            runCurrent()
            assertTrue(vm.state.value.edit!!.saving)
            // Mientras guarda no se cierra ni se edita.
            vm.onAction(PhysicalEvolutionAction.CloseEdit)
            vm.onAction(PhysicalEvolutionAction.ChangeEditValue("71"))
            assertEquals("70,2", vm.state.value.edit!!.value)

            metrics.history = mapOf("weight" to Result.success(listOf(point(1, today.minusDays(5), 70.6), point(2, today, 70.2))))
            metrics.pointGate!!.complete(Unit)
            runCurrent()
            assertEquals(PhysicalEvolutionEvent.RecordUpdated, awaitItem())
            assertNull(vm.state.value.edit)
            assertEquals(listOf(FakeBodyMetrics.PointUpdate("weight", 2, 70.2, "metric")), metrics.pointUpdates)
            assertEquals(70.2, vm.loaded.readings.last().value, 1e-9)
            advanceUntilIdle()
            expectNoEvents()
        }
        // Invalida las métricas: este detalle (y Físico) recargan.
        assertEquals(2, metrics.historyCalls.size)
        assertEquals(70.2, vm.loaded.readings.last().value, 1e-9)
    }

    @Test
    fun `editar o borrar un peso avisa a la ficha del perfil y la grasa no`() = runTest(dispatcher) {
        val reasons = mutableListOf<RefreshReason>()
        backgroundScope.launch { refresh.profile.collect { reasons += it } }
        val metrics = recordMetrics()
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        vm.onAction(PhysicalEvolutionAction.EditRecord(2))
        vm.onAction(PhysicalEvolutionAction.ChangeEditValue("70,2"))
        vm.onAction(PhysicalEvolutionAction.SaveEdit)
        advanceUntilIdle()
        assertEquals(listOf(RefreshReason.Body), reasons)

        vm.onAction(PhysicalEvolutionAction.OpenMenu(2))
        vm.onAction(PhysicalEvolutionAction.AskDelete(2))
        vm.onAction(PhysicalEvolutionAction.ConfirmDelete)
        advanceUntilIdle()
        assertEquals(listOf(RefreshReason.Body, RefreshReason.Body), reasons)

        val fatMetrics = FakeBodyMetrics(Result.success(ProgressFixtures.composition(weight = 70.0))).apply {
            history = mapOf(
                "weight" to Result.success(listOf(point(1, today.minusDays(10), 80.0))),
                "fat" to Result.success(listOf(point(2, today.minusDays(5), 16.0))),
            )
        }
        val fat = viewModel("fat", fatMetrics)
        advanceUntilIdle()
        fat.onAction(PhysicalEvolutionAction.EditRecord(2))
        fat.onAction(PhysicalEvolutionAction.ChangeEditValue("17,5"))
        fat.onAction(PhysicalEvolutionAction.SaveEdit)
        advanceUntilIdle()
        assertEquals(1, fatMetrics.pointUpdates.size)
        assertEquals(2, reasons.size)
    }

    @Test
    fun `editar un peso que ya no existe tambien avisa a la ficha del perfil`() = runTest(dispatcher) {
        val reasons = mutableListOf<RefreshReason>()
        backgroundScope.launch { refresh.profile.collect { reasons += it } }
        val metrics = recordMetrics().apply { updatePointResult = Result.failure(notFound()) }
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        vm.onAction(PhysicalEvolutionAction.EditRecord(2))
        vm.onAction(PhysicalEvolutionAction.ChangeEditValue("70,2"))
        vm.onAction(PhysicalEvolutionAction.SaveEdit)
        advanceUntilIdle()

        assertEquals(listOf(RefreshReason.Body), reasons)
    }

    @Test
    fun `sin cambios guardar cierra la hoja sin llamar al API`() = runTest(dispatcher) {
        val metrics = recordMetrics()
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        vm.onAction(PhysicalEvolutionAction.EditRecord(2))
        vm.onAction(PhysicalEvolutionAction.SaveEdit)
        advanceUntilIdle()
        assertNull(vm.state.value.edit)
        assertTrue(metrics.pointUpdates.isEmpty())
    }

    @Test
    fun `editar la grasa se escribe en porcentaje y va en masa con el peso de ese dia`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics(Result.success(ProgressFixtures.composition(weight = 70.0))).apply {
            history = mapOf(
                "weight" to Result.success(listOf(point(1, today.minusDays(10), 80.0), point(3, today, 70.0))),
                "fat" to Result.success(listOf(point(2, today.minusDays(5), 16.0))),
            )
        }
        val vm = viewModel("fat", metrics)
        advanceUntilIdle()
        vm.onAction(PhysicalEvolutionAction.EditRecord(2))
        assertEquals("20", vm.state.value.edit!!.value)
        vm.onAction(PhysicalEvolutionAction.ChangeEditValue("17,5"))
        vm.onAction(PhysicalEvolutionAction.SaveEdit)
        advanceUntilIdle()
        // 17,5 % de 80 (el peso de ese día), no de 70 (el actual).
        val sent = metrics.pointUpdates.single()
        assertEquals("fat", sent.metric)
        assertEquals(2L, sent.pointId)
        assertEquals(14.0, sent.value, 1e-9)
    }

    @Test
    fun `si falla editar se cierra la hoja, la fila sigue igual y se puede reintentar`() = runTest(dispatcher) {
        val metrics = recordMetrics().apply { updatePointResult = Result.failure(IOException()) }
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(PhysicalEvolutionAction.EditRecord(2))
            vm.onAction(PhysicalEvolutionAction.ChangeEditValue("70,2"))
            vm.onAction(PhysicalEvolutionAction.SaveEdit)
            advanceUntilIdle()
            val failed = awaitItem() as PhysicalEvolutionEvent.UpdateFailed
            assertTrue(failed.error.offline)
            assertEquals(RecordUpdate(2, 70.2, 70.2), failed.update)
            assertNull(vm.state.value.edit)
            assertEquals(70.4, vm.loaded.readings.last().value, 1e-9)

            metrics.updatePointResult = Result.success(Unit)
            vm.onAction(PhysicalEvolutionAction.RetryEdit(failed.update!!))
            advanceUntilIdle()
            assertEquals(PhysicalEvolutionEvent.RecordUpdated, awaitItem())
        }
        assertEquals(2, metrics.pointUpdates.size)
        assertEquals(metrics.pointUpdates[0], metrics.pointUpdates[1])
    }

    @Test
    fun `editar un registro que ya no existe avisa sin reintentar y recarga`() = runTest(dispatcher) {
        val metrics = recordMetrics().apply { updatePointResult = Result.failure(notFound()) }
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(PhysicalEvolutionAction.EditRecord(2))
            vm.onAction(PhysicalEvolutionAction.ChangeEditValue("70,2"))
            vm.onAction(PhysicalEvolutionAction.SaveEdit)
            advanceUntilIdle()
            assertNull((awaitItem() as PhysicalEvolutionEvent.UpdateFailed).update)
        }
        assertEquals(2, metrics.historyCalls.size)
    }

    @Test
    fun `eliminar pide confirmacion, quita la fila, avisa y recarga`() = runTest(dispatcher) {
        val metrics = recordMetrics()
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(PhysicalEvolutionAction.OpenMenu(2))
            vm.onAction(PhysicalEvolutionAction.AskDelete(2))
            assertNull(vm.state.value.menu)
            assertEquals(2L, vm.state.value.deletion!!.id)
            assertTrue(metrics.pointDeletes.isEmpty())

            metrics.history = mapOf("weight" to Result.success(listOf(point(1, today.minusDays(5), 70.6))))
            vm.onAction(PhysicalEvolutionAction.ConfirmDelete)
            assertNull(vm.state.value.deletion)
            advanceUntilIdle()
            assertEquals(PhysicalEvolutionEvent.RecordDeleted, awaitItem())
        }
        assertEquals(listOf("weight" to 2L), metrics.pointDeletes)
        assertEquals(listOf(1L), vm.loaded.readings.map { it.id })
        assertTrue(vm.loaded.summary.records.none { it.reading.id == 2L })
        assertEquals(2, metrics.historyCalls.size)
    }

    @Test
    fun `la fila sale al momento aunque la recarga aun no haya llegado`() = runTest(dispatcher) {
        val metrics = recordMetrics()
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        val before = vm.loaded.summary.count
        vm.onAction(PhysicalEvolutionAction.AskDelete(2))
        metrics.historyGate = CompletableDeferred()
        vm.onAction(PhysicalEvolutionAction.ConfirmDelete)
        advanceUntilIdle()
        assertEquals(before - 1, vm.loaded.summary.count)
        metrics.historyGate!!.complete(Unit)
        advanceUntilIdle()
    }

    @Test
    fun `cancelar el dialogo no borra`() = runTest(dispatcher) {
        val metrics = recordMetrics()
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        vm.onAction(PhysicalEvolutionAction.AskDelete(2))
        vm.onAction(PhysicalEvolutionAction.DismissDelete)
        advanceUntilIdle()
        assertNull(vm.state.value.deletion)
        assertTrue(metrics.pointDeletes.isEmpty())
    }

    @Test
    fun `borrar un registro que ya no existe cuenta como borrado`() = runTest(dispatcher) {
        val metrics = recordMetrics().apply { deletePointResult = Result.failure(notFound()) }
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(PhysicalEvolutionAction.AskDelete(2))
            metrics.historyGate = CompletableDeferred()
            vm.onAction(PhysicalEvolutionAction.ConfirmDelete)
            advanceUntilIdle()
            assertEquals(PhysicalEvolutionEvent.RecordDeleted, awaitItem())
            assertEquals(listOf(1L), vm.loaded.readings.map { it.id })
            metrics.historyGate!!.complete(Unit)
            advanceUntilIdle()
        }
    }

    @Test
    fun `si falla borrar todo sigue igual y se puede reintentar`() = runTest(dispatcher) {
        val metrics = recordMetrics().apply { deletePointResult = Result.failure(IOException()) }
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(PhysicalEvolutionAction.AskDelete(2))
            vm.onAction(PhysicalEvolutionAction.ConfirmDelete)
            advanceUntilIdle()
            val failed = awaitItem() as PhysicalEvolutionEvent.DeleteFailed
            assertTrue(failed.error.offline)
            assertEquals(2L, failed.reading.id)
            assertEquals(listOf(1L, 2L), vm.loaded.readings.map { it.id })
            assertEquals(1, metrics.historyCalls.size)

            metrics.deletePointResult = Result.success(Unit)
            vm.onAction(PhysicalEvolutionAction.RetryDelete(failed.reading))
            advanceUntilIdle()
            assertEquals(PhysicalEvolutionEvent.RecordDeleted, awaitItem())
        }
        assertEquals(2, metrics.pointDeletes.size)
    }

    @Test
    fun `un reintentar con el mismo borrado en vuelo no manda otro`() = runTest(dispatcher) {
        val metrics = recordMetrics()
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        vm.onAction(PhysicalEvolutionAction.AskDelete(2))
        val reading = vm.state.value.deletion!!
        metrics.pointGate = CompletableDeferred()
        vm.onAction(PhysicalEvolutionAction.ConfirmDelete)
        runCurrent()
        vm.onAction(PhysicalEvolutionAction.RetryDelete(reading))
        runCurrent()
        metrics.pointGate!!.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, metrics.pointDeletes.size)
    }

    private fun TestScope.runCurrent() = testScheduler.runCurrent()
}
