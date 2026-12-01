package com.hitbosss.presentation.feature.metrics

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.core.RefreshCoordinator
import kotlinx.coroutines.launch
import com.hitbosss.core.RefreshReason
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.StrengthMark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId

/**
 * «Evolución · {ejercicio}» de Fuerza (MTS-17.1, 21.x–23.1): carga en la unidad del usuario, período, ⋯ (en un Hit solo
 * «Ver registro»), editar (PATCH solo con el total) y eliminar con sus errores, y recarga al invalidar métricas.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class StrengthEvolutionViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val refresh = RefreshCoordinator()
    private val viewModels = mutableListOf<StrengthEvolutionViewModel>()
    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.now(zone)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
        dispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }

    private fun at(date: LocalDate, hour: Int = 12) = date.atTime(hour, 0).atZone(zone).toEpochSecond()

    /** Hoy (dentro del período del detalle sea qué día sea): un Hit de 172,5 (hit 9), un registro de 175 (id 5) y otro de 180 (id 6). */
    private fun marks() = listOf(
        StrengthMark(172.5, at(today, 8), true, hitId = 9),
        StrengthMark(175.0, at(today, 10), false, trainingId = 5),
        StrengthMark(180.0, at(today), false, trainingId = 6),
    )

    private fun viewModel(
        metrics: FakeStrengthMetrics = FakeStrengthMetrics().apply { evolution = { Result.success(marks()) } },
        users: FakePersonalInfo = FakePersonalInfo(),
        exercise: String = ExerciseId.BenchPress.apiName,
    ) = StrengthEvolutionViewModel(
        SavedStateHandle(mapOf("exercise" to exercise)),
        metrics,
        users,
        FakeSession("uid-marcos"),
        refresh,
        context,
    ).also { viewModels += it }

    private val StrengthEvolutionViewModel.loaded: StrengthDetailContent.Loaded
        get() = state.value.content as StrengthDetailContent.Loaded

    private fun trainingNotFound() = HttpException(
        Response.error<Unit>(
            404,
            """{"error":"Training not found","code":6018,"errorCode":"MET_TRAINING_NOT_FOUND"}"""
                .toResponseBody("application/json".toMediaType()),
        ),
    )

    @Test
    fun `abre en mes con toda la evolucion y el objetivo en la unidad del usuario`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { evolution = { Result.success(marks()) } }
        val vm = viewModel(metrics, FakePersonalInfo(Result.success(ProgressFixtures.info(system = "imperial"))))
        assertEquals(StrengthDetailContent.Loading, vm.state.value.content)
        advanceUntilIdle()

        assertEquals(ExerciseId.BenchPress, vm.state.value.exercise)
        assertEquals(EvolutionRange.Month, vm.state.value.range)
        assertEquals(listOf(Triple(ExerciseId.BenchPress.apiName, "all", "imperial")), metrics.evolutionCalls)
        assertEquals(listOf(ExerciseId.BenchPress.apiName to "imperial"), metrics.goalCalls)
        assertEquals(135.0, vm.loaded.goal)
        assertTrue(vm.loaded.summary.count >= 1)
        assertEquals(180.0, vm.loaded.summary.best)
    }

    @Test
    fun `el color de cada variacion sigue al objetivo activo`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { evolution = { Result.success(marks()) } }
        val vm = viewModel(metrics, FakePersonalInfo(Result.success(ProgressFixtures.info(system = "imperial"))))
        advanceUntilIdle()
        // 172,5 → 175 → 180 con objetivo 135: subir aleja, gris (sin objetivo serían verdes).
        assertEquals(listOf(180.0, 175.0, 172.5), vm.loaded.summary.records.map { it.mark.weightKg })
        assertEquals(listOf(TrendTone.Neutral, TrendTone.Neutral, null), vm.loaded.summary.records.map { it.tone })
    }

    @Test
    fun `si falla el objetivo no hay linea y si falla la evolucion falla la pantalla`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply {
            evolution = { Result.success(marks()) }
            goal = { Result.failure(IOException()) }
        }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        assertNull(vm.loaded.goal)

        metrics.evolution = { Result.failure(IOException()) }
        vm.onAction(StrengthEvolutionAction.Retry)
        advanceUntilIdle()
        assertTrue(vm.state.value.content is StrengthDetailContent.Error)
    }

    @Test
    fun `en un hit el menu solo deja ver el registro`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(StrengthEvolutionAction.OpenMenu("h9"))
        assertEquals("h9", vm.state.value.menu)
        vm.onAction(StrengthEvolutionAction.EditRecord("h9"))
        vm.onAction(StrengthEvolutionAction.AskDelete("h9"))
        assertNull(vm.state.value.editing)
        assertNull(vm.state.value.deletion)
        vm.onAction(StrengthEvolutionAction.ViewRecord("h9"))
        assertNull(vm.state.value.menu)
        assertEquals(172.5, vm.state.value.viewing?.mark?.weightKg)
        vm.onAction(StrengthEvolutionAction.CloseView)
        assertNull(vm.state.value.viewing)
    }

    @Test
    fun `editar manda solo el total redondeado y pone la fila al dia con su toast`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { evolution = { Result.success(marks()) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.onAction(StrengthEvolutionAction.EditRecord("t6"))
        assertEquals("180", vm.state.value.editing?.edit?.total)
        vm.onAction(StrengthEvolutionAction.ChangeEditTotal("182,4"))
        // La recarga tras invalidar trae ya el total nuevo.
        metrics.evolution = { Result.success(marks().map { if (it.trainingId == 6L) it.copy(weightKg = 182.5) else it }) }
        vm.events.test {
            vm.onAction(StrengthEvolutionAction.SaveEdit)
            assertEquals(true, vm.state.value.editing?.edit?.saving)
            advanceUntilIdle()
            assertEquals(StrengthEvolutionEvent.RecordUpdated, awaitItem())
        }
        val update = metrics.trainingUpdates.single()
        assertEquals(6L, update.id)
        assertEquals(182.5, update.weight, 0.0)
        assertEquals("metric", update.unit)
        assertNull(update.performedAt)
        assertNull(update.load)
        assertNull(vm.state.value.editing)
        assertEquals(182.5, vm.loaded.marks.first { it.trainingId == 6L }.weightKg, 0.0)
    }

    @Test
    fun `editar sin cambios cierra la hoja sin llamar al api`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { evolution = { Result.success(marks()) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.onAction(StrengthEvolutionAction.EditRecord("t6"))
        vm.onAction(StrengthEvolutionAction.SaveEdit)
        advanceUntilIdle()
        assertNull(vm.state.value.editing)
        assertTrue(metrics.trainingUpdates.isEmpty())
    }

    @Test
    fun `cambiar el dia manda la fecha nueva a la misma hora`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { evolution = { Result.success(marks()) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.onAction(StrengthEvolutionAction.EditRecord("t6"))
        vm.onAction(StrengthEvolutionAction.SelectEditDate(today.minusDays(2)))
        vm.onAction(StrengthEvolutionAction.SaveEdit)
        advanceUntilIdle()
        assertEquals(at(today.minusDays(2)), metrics.trainingUpdates.single().performedAt)
    }

    @Test
    fun `si falla editar avisa con reintentar y si ya no existe recarga sin reintentar`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply {
            evolution = { Result.success(marks()) }
            updateTrainingResult = { Result.failure(IOException()) }
        }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.onAction(StrengthEvolutionAction.EditRecord("t6"))
        vm.onAction(StrengthEvolutionAction.ChangeEditTotal("185"))
        vm.events.test {
            vm.onAction(StrengthEvolutionAction.SaveEdit)
            advanceUntilIdle()
            val failed = awaitItem() as StrengthEvolutionEvent.UpdateFailed
            assertEquals(StrengthRecordUpdate(6, 185.0, null), failed.update)
            assertEquals(180.0, vm.loaded.marks.first { it.trainingId == 6L }.weightKg, 0.0)

            metrics.updateTrainingResult = { Result.failure(trainingNotFound()) }
            vm.onAction(StrengthEvolutionAction.RetryEdit(failed.update!!))
            advanceUntilIdle()
            assertNull((awaitItem() as StrengthEvolutionEvent.UpdateFailed).update)
        }
        assertEquals(2, metrics.evolutionCalls.size)
    }

    @Test
    fun `editar uno que ya no existe avisa tambien a la pestana progreso del perfil`() = runTest(dispatcher) {
        val reasons = mutableListOf<RefreshReason>()
        backgroundScope.launch { refresh.profile.collect { reasons += it } }
        val metrics = FakeStrengthMetrics().apply {
            evolution = { Result.success(marks()) }
            updateTrainingResult = { Result.failure(trainingNotFound()) }
        }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.onAction(StrengthEvolutionAction.EditRecord("t6"))
        vm.onAction(StrengthEvolutionAction.ChangeEditTotal("185"))
        vm.onAction(StrengthEvolutionAction.SaveEdit)
        advanceUntilIdle()

        assertEquals(listOf(RefreshReason.Trainings), reasons)
        assertEquals(2, metrics.evolutionCalls.size)
    }

    @Test
    fun `eliminar tras el dialogo quita la fila, avisa e invalida las metricas`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { evolution = { Result.success(marks()) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        val before = vm.loaded.summary.count

        vm.onAction(StrengthEvolutionAction.AskDelete("t6"))
        assertEquals(6L, vm.state.value.deletion?.mark?.trainingId)
        vm.events.test {
            metrics.evolution = { Result.success(marks().filterNot { it.trainingId == 6L }) }
            vm.onAction(StrengthEvolutionAction.ConfirmDelete)
            assertNull(vm.state.value.deletion)
            advanceUntilIdle()
            assertEquals(StrengthEvolutionEvent.RecordDeleted, awaitItem())
        }
        assertEquals(listOf(6L), metrics.trainingDeletes)
        assertEquals(before - 1, vm.loaded.summary.count)
        assertEquals(2, metrics.evolutionCalls.size)
    }

    @Test
    fun `eliminar uno que ya no existe cuenta como borrado y un fallo avisa con reintentar`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply {
            evolution = { Result.success(marks()) }
            deleteTrainingResult = { Result.failure(IOException()) }
        }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(StrengthEvolutionAction.AskDelete("t5"))
            vm.onAction(StrengthEvolutionAction.ConfirmDelete)
            advanceUntilIdle()
            assertEquals(5L, (awaitItem() as StrengthEvolutionEvent.DeleteFailed).trainingId)
            assertTrue(vm.loaded.marks.any { it.trainingId == 5L })

            metrics.deleteTrainingResult = { Result.failure(trainingNotFound()) }
            metrics.evolution = { Result.success(marks().filterNot { it.trainingId == 5L }) }
            vm.onAction(StrengthEvolutionAction.RetryDelete(5))
            advanceUntilIdle()
            assertEquals(StrengthEvolutionEvent.RecordDeleted, awaitItem())
        }
        assertTrue(vm.loaded.marks.none { it.trainingId == 5L })
    }

    @Test
    fun `rangos y flechas sin ir al futuro`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(false, vm.loaded.canGoForward)
        vm.onAction(StrengthEvolutionAction.NextPeriod)
        assertEquals(EvolutionPeriod.containing(EvolutionRange.Month, today), vm.state.value.period)
        vm.onAction(StrengthEvolutionAction.SelectRange(EvolutionRange.Year))
        assertEquals(EvolutionRange.Year, vm.state.value.range)
        assertEquals(EvolutionPeriod.containing(EvolutionRange.Year, today), vm.loaded.summary.period)
    }
}
