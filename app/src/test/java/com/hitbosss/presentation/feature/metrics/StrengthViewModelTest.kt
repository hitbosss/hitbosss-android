package com.hitbosss.presentation.feature.metrics

import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.core.MeasureSystemStore
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.RefreshReason
import com.hitbosss.core.di.NetworkModule
import com.hitbosss.data.repository.RankingRepositoryImpl
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.Place
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.Sport
import com.hitbosss.testing.OpenApiFixtures
import com.hitbosss.testing.MutableClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.MetricGoal
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.feature.upload.RecordMark
import com.hitbosss.presentation.feature.upload.WeightField
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.LocalDate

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
    private val measureSystems = MeasureSystemStore(refresh)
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
    ) = StrengthViewModel(metrics, ranking, users, FakeSession(uid), refresh, measureSystems, context)
        .also { viewModels += it }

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
        // La misma página que la pestaña Ranking (F12.2): #23 y su rival, el #22, llegan en ella; una sola petición.
        assertEquals(0 to 50, first.offset to first.limit)
        assertEquals(MeasureSystem.Metric, first.unit)
        assertEquals(1, ranking.calls.size)
        val result = vm.loaded.ranking.ready()
        assertEquals(22, result.rival?.position)
        assertEquals(8, result.topPercent)
    }

    @Test
    fun `con el rival fuera de la primera pagina se pide la suya de 50`() = runTest(dispatcher) {
        // #75: el rival es el #74 (fila 73), en la página que empieza en el offset 50.
        val ranking = FakeStrengthRanking(me = StrengthFixtures.row(75, "MARCOS_VIDAL", 225.0))
        val vm = viewModel(ranking = ranking)
        advanceUntilIdle()

        assertEquals(listOf(0 to 50, 50 to 50), ranking.calls.map { it.offset to it.limit })
        assertEquals(74, vm.loaded.ranking.ready().rival?.position)
    }

    @Test
    fun `con el sistema de medida de la sesion no pide personal-info`() = runTest(dispatcher) {
        measureSystems.update(MeasureSystem.Imperial)
        val users = FakePersonalInfo()
        val metrics = FakeStrengthMetrics()
        val ranking = FakeStrengthRanking()
        val vm = viewModel(metrics = metrics, ranking = ranking, users = users)
        advanceUntilIdle()

        assertTrue(users.calls.isEmpty())
        assertEquals(MeasureSystem.Imperial, vm.loaded.system)
        assertEquals(MeasureSystem.Imperial, ranking.calls.single().unit)
    }

    @Test
    fun `volver a un ejercicio ya visto no recarga nada`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val ranking = FakeStrengthRanking()
        val vm = viewModel(metrics = metrics, ranking = ranking)
        advanceUntilIdle()
        val squat = vm.loaded
        vm.onAction(StrengthAction.SelectExercise(ExerciseId.Deadlift))
        advanceUntilIdle()
        val rankingCalls = ranking.calls.size
        val evolutionCalls = metrics.evolutionCalls.size

        vm.onAction(StrengthAction.SelectExercise(ExerciseId.Squat))
        advanceUntilIdle()

        assertEquals(ExerciseId.Squat, vm.state.value.exercise)
        assertEquals(squat, vm.loaded)
        assertEquals(rankingCalls, ranking.calls.size)
        assertEquals(evolutionCalls, metrics.evolutionCalls.size)
    }

    @Test
    fun `una invalidacion olvida los ejercicios vistos`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()
        vm.onAction(StrengthAction.SelectExercise(ExerciseId.Deadlift))
        advanceUntilIdle()
        refresh.invalidateMetrics()
        advanceUntilIdle()
        val evolutionCalls = metrics.evolutionCalls.size

        vm.onAction(StrengthAction.SelectExercise(ExerciseId.Squat))
        advanceUntilIdle()

        assertEquals(evolutionCalls + 1, metrics.evolutionCalls.size)
        assertEquals(ExerciseId.Squat.apiName, metrics.evolutionCalls.last().first)
    }

    @Test
    fun `con la pagina del ranking ya en cache no sale ninguna peticion de ranking`() = runTest(dispatcher) {
        val server = MockWebServer().apply { start() }
        try {
            server.enqueue(
                MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                    .setBody(OpenApiFixtures.read("getRanking.200.squat.json")),
            )
            val apiV2 = NetworkModule.hitbosssApiV2(
                apiBaseUrl = server.url("/api/").toString(),
                json = NetworkModule.provideJson(),
                client = OkHttpClient(),
            )
            val ranking = RankingRepositoryImpl(apiV2, measureSystems, refresh, MutableClock())
            measureSystems.update(MeasureSystem.Metric)
            // Lo que deja la pestaña Ranking: la primera página de Sentadilla sin filtros y en la unidad de la sesión.
            val squat = RankingQuery(Sport.Powerlifting, ExerciseId.Squat)
            kotlinx.coroutines.runBlocking { ranking.getRankingPage(squat).getOrThrow() }
            assertEquals(1, server.requestCount)

            val metrics = FakeStrengthMetrics()
            val users = FakePersonalInfo()
            val session = FakeSession("uid-marcos")
            val vm = StrengthViewModel(metrics, ranking, users, session, refresh, measureSystems, context)
                .also { viewModels += it }
            advanceUntilIdle()

            assertEquals(1, server.requestCount)
            assertEquals(16, vm.loaded.ranking.ready().me?.position)
        } finally {
            server.shutdown()
        }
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

    // Objetivos (MTS-18.x, 19.x)

    private fun goalNotFound() = HttpException(
        Response.error<Unit>(
            404,
            """{"error":"Goal not found","code":6011,"errorCode":"MET_GOAL_NOT_FOUND"}""".toResponseBody("application/json".toMediaType()),
        ),
    )

    @Test
    fun `guardar un objetivo lo manda en la unidad del usuario y vuelve a pedir el objetivo`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.onAction(StrengthAction.AddGoal)
        val empty = vm.state.value.sheet as StrengthSheet.Goal
        assertEquals("", empty.target)
        assertEquals(false, empty.canSave)
        vm.onAction(StrengthAction.ChangeGoalTarget("0"))
        assertEquals(false, (vm.state.value.sheet as StrengthSheet.Goal).canSave)
        vm.onAction(StrengthAction.ChangeGoalTarget("140"))
        assertTrue((vm.state.value.sheet as StrengthSheet.Goal).canSave)
        metrics.goal = { Result.success(StrengthFixtures.goal.copy(targetValue = 140.0)) }
        vm.onAction(StrengthAction.SaveGoal)
        assertEquals(true, (vm.state.value.sheet as StrengthSheet.Goal).saving)
        advanceUntilIdle()

        assertEquals(listOf(Triple("squat", 140.0, "metric")), metrics.goalCreates)
        assertNull(vm.state.value.sheet)
        assertEquals(140.0, vm.loaded.goal.ready()?.targetValue)
        assertEquals(2, metrics.goalCalls.size)
        assertEquals(1, metrics.evolutionCalls.size)
    }

    @Test
    fun `si falla guardar el objetivo se cierra la hoja y avisa con reintentar`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { createGoalResult = { Result.failure(IOException()) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(StrengthAction.AddGoal)
            vm.onAction(StrengthAction.ChangeGoalTarget("140"))
            vm.onAction(StrengthAction.SaveGoal)
            advanceUntilIdle()
            assertEquals(140.0, (awaitItem() as StrengthEvent.GoalSaveFailed).target, 0.0)
            assertNull(vm.state.value.sheet)

            metrics.createGoalResult = { Result.success(MetricGoal("strength", it)) }
            vm.onAction(StrengthAction.RetryGoalSave(140.0))
            advanceUntilIdle()
        }
        assertEquals(2, metrics.goalCreates.size)
    }

    @Test
    fun `el historial se pide al desplegarlo y se pliega`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.onAction(StrengthAction.ToggleGoalHistory)
        assertEquals(GoalHistoryState.Loading, vm.state.value.goalHistory)
        advanceUntilIdle()
        assertEquals(GoalHistoryState.Loaded(StrengthFixtures.history), vm.state.value.goalHistory)
        assertEquals(listOf("squat" to "metric"), metrics.historyCalls)
        vm.onAction(StrengthAction.ToggleGoalHistory)
        assertNull(vm.state.value.goalHistory)
    }

    @Test
    fun `si falla el historial se pliega y avisa`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { history = { Result.failure(IOException()) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(StrengthAction.ToggleGoalHistory)
            advanceUntilIdle()
            assertTrue(awaitItem() is StrengthEvent.RefreshFailed)
        }
        assertNull(vm.state.value.goalHistory)
    }

    @Test
    fun `borrar el objetivo activo lo quita del historial y deja la tarjeta sin objetivo`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(StrengthAction.ToggleGoalHistory)
        advanceUntilIdle()

        vm.onAction(StrengthAction.AskDeleteGoal(StrengthFixtures.history.first()))
        assertEquals(StrengthGoalDeletion(2, active = true), vm.state.value.goalDeletion)
        metrics.goal = { Result.success(null) }
        metrics.history = { Result.success(StrengthFixtures.history.drop(1)) }
        vm.onAction(StrengthAction.ConfirmDeleteGoal)
        assertNull(vm.state.value.goalDeletion)
        advanceUntilIdle()

        assertEquals(listOf(2L), metrics.goalDeletes)
        assertNull(vm.loaded.goal.ready())
        assertEquals(GoalHistoryState.Loaded(StrengthFixtures.history.drop(1)), vm.state.value.goalHistory)
    }

    @Test
    fun `borrar un objetivo que ya no existe cuenta como borrado y un fallo avisa con reintentar`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { deleteGoalResult = { Result.failure(IOException()) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(StrengthAction.ToggleGoalHistory)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(StrengthAction.AskDeleteGoal(StrengthFixtures.history[1]))
            vm.onAction(StrengthAction.ConfirmDeleteGoal)
            advanceUntilIdle()
            val failed = awaitItem() as StrengthEvent.GoalDeleteFailed
            assertEquals(StrengthGoalDeletion(1, active = false), failed.deletion)
            assertEquals(GoalHistoryState.Loaded(StrengthFixtures.history), vm.state.value.goalHistory)

            metrics.deleteGoalResult = { Result.failure(goalNotFound()) }
            metrics.history = { Result.success(StrengthFixtures.history.take(1)) }
            vm.onAction(StrengthAction.RetryDeleteGoal(failed.deletion))
            advanceUntilIdle()
        }
        assertEquals(GoalHistoryState.Loaded(StrengthFixtures.history.take(1)), vm.state.value.goalHistory)
        assertEquals(StrengthFixtures.goal, vm.loaded.goal.ready())
    }

    // Registros (MTS-20.x)

    @Test
    fun `nuevo registro con el ejercicio de la pantalla, barra por defecto y hoy`() = runTest(dispatcher) {
        val users = FakePersonalInfo(Result.success(ProgressFixtures.info(system = "imperial")))
        val vm = viewModel(users = users)
        advanceUntilIdle()

        vm.onAction(StrengthAction.AddRecord)
        val form = (vm.state.value.sheet as StrengthSheet.NewRecord).form
        assertEquals(ExerciseId.Squat, form.exercise)
        assertEquals(WeightUnit.Lbs, form.unit)
        assertEquals("45", form.bar)
        assertEquals("", form.plates)
        assertEquals(LocalDate.now(), form.date)
        assertNull(form.total)
        assertEquals(false, form.canSave)

        vm.onAction(StrengthAction.ChangeRecordWeight(WeightField.Plates, "160"))
        // Una tecla que no vale (segundo separador) no cambia el campo.
        vm.onAction(StrengthAction.ChangeRecordWeight(WeightField.Bar, "45,5,"))
        val written = (vm.state.value.sheet as StrengthSheet.NewRecord).form
        assertEquals(205.0, written.total)
        assertTrue(written.canSave)
        vm.onAction(StrengthAction.OpenRecordExercises)
        vm.onAction(StrengthAction.SelectRecordExercise(ExerciseId.Deadlift))
        assertEquals(ExerciseId.Deadlift, (vm.state.value.sheet as StrengthSheet.NewRecord).form.exercise)
        vm.onAction(StrengthAction.SelectRecordDate(LocalDate.now().minusDays(3)))
        assertEquals(LocalDate.now().minusDays(3), (vm.state.value.sheet as StrengthSheet.NewRecord).form.date)
    }

    @Test
    fun `un registro de mas de 500 kg no se guarda, como en Subir Hit (F15-17)`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { createTrainingResult = { Result.success(77) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.onAction(StrengthAction.AddRecord)
        vm.onAction(StrengthAction.ChangeRecordWeight(WeightField.Plates, "480"))
        assertTrue((vm.state.value.sheet as StrengthSheet.NewRecord).form.canSave)
        vm.onAction(StrengthAction.ChangeRecordWeight(WeightField.Plates, "5600"))
        val form = (vm.state.value.sheet as StrengthSheet.NewRecord).form
        assertTrue(form.overMax)
        assertEquals(500.0, form.maxTotal.value, 0.0)
        assertEquals(false, form.canSave)
        vm.onAction(StrengthAction.SaveRecord)
        advanceUntilIdle()

        assertTrue(metrics.trainingCreates.isEmpty())
        assertTrue(vm.state.value.sheet is StrengthSheet.NewRecord)
    }

    @Test
    fun `guardar el registro manda el desglose redondeado en la unidad del usuario y abre registro guardado`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { createTrainingResult = { Result.success(77) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.onAction(StrengthAction.AddRecord)
        vm.onAction(StrengthAction.ChangeRecordWeight(WeightField.Plates, "161"))
        vm.onAction(StrengthAction.SaveRecord)
        assertEquals(true, (vm.state.value.sheet as StrengthSheet.NewRecord).form.saving)
        advanceUntilIdle()

        val create = metrics.trainingCreates.single()
        assertEquals(ExerciseId.Squat, create.exercise)
        assertEquals(
            listOf(LoadPart(LoadType.Bar, Weight(20.0, WeightUnit.Kg)), LoadPart(LoadType.Plates, Weight(160.0, WeightUnit.Kg))),
            create.load,
        )
        val saved = (vm.state.value.sheet as StrengthSheet.Saved).record
        assertEquals(Weight(180.0, WeightUnit.Kg), saved.total)
        assertEquals(77L, saved.trainingId)
        // Antes la mejor marca era 125: nueva marca personal de 55.
        assertEquals(RecordMark.NewBest(Weight(55.0, WeightUnit.Kg)), saved.mark)
        // Lectura previa (B19) e invalidación: recarga de Fuerza.
        assertEquals(3, metrics.evolutionCalls.size)
    }

    @Test
    fun `si falla guardar el registro la hoja sigue con lo escrito y avisa`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { createTrainingResult = { Result.failure(IOException()) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.onAction(StrengthAction.AddRecord)
        vm.onAction(StrengthAction.ChangeRecordWeight(WeightField.Plates, "160"))
        vm.events.test {
            vm.onAction(StrengthAction.SaveRecord)
            advanceUntilIdle()
            assertTrue(awaitItem() is StrengthEvent.RecordSaveFailed)
        }
        val form = (vm.state.value.sheet as StrengthSheet.NewRecord).form
        assertEquals(false, form.saving)
        assertEquals("160", form.plates)
    }

    /** Guarda un registro de Peso muerto (160 + 20) y deja abierta «Registro guardado». */
    private fun kotlinx.coroutines.test.TestScope.saveDeadlift(vm: StrengthViewModel) {
        vm.onAction(StrengthAction.AddRecord)
        vm.onAction(StrengthAction.SelectRecordExercise(ExerciseId.Deadlift))
        vm.onAction(StrengthAction.ChangeRecordWeight(WeightField.Plates, "160"))
        vm.onAction(StrengthAction.SaveRecord)
        advanceUntilIdle()
    }

    @Test
    fun `ver en mi progreso cierra y deja fuerza en el ejercicio del registro`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { createTrainingResult = { Result.success(77) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        saveDeadlift(vm)

        vm.onAction(StrengthAction.ViewSavedRecordProgress)
        assertNull(vm.state.value.sheet)
        assertEquals(ExerciseId.Deadlift, vm.state.value.exercise)
        advanceUntilIdle()
        assertEquals("deadlift", metrics.evolutionCalls.last().first)
    }

    @Test
    fun `convertir en hit cierra y pide subir hit con el desglose`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { createTrainingResult = { Result.success(77) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        saveDeadlift(vm)

        vm.events.test {
            vm.onAction(StrengthAction.ConvertSavedRecord)
            val record = (awaitItem() as StrengthEvent.ConvertToHit).record
            assertEquals(ExerciseId.Deadlift, record.exercise)
            assertEquals(Weight(160.0, WeightUnit.Kg), record.plates)
            assertEquals(Weight(20.0, WeightUnit.Kg), record.bar)
        }
        assertNull(vm.state.value.sheet)
    }

    // F15.52 — «Editar» del registro recién guardado con discos y barra (como Evolución, MTS-22.3)

    private fun bar(weight: Double) = LoadPart(LoadType.Bar, Weight(weight, WeightUnit.Kg))
    private fun plates(weight: Double) = LoadPart(LoadType.Plates, Weight(weight, WeightUnit.Kg))

    @Test
    fun `editar el registro guardado abre con discos y barra y manda el desglose y avisa`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { createTrainingResult = { Result.success(77) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        saveDeadlift(vm)

        vm.onAction(StrengthAction.EditSavedRecord)
        val editing = (vm.state.value.sheet as StrengthSheet.Edit).editing
        assertEquals("160", editing.form.plates)
        assertEquals("20", editing.form.bar)
        assertEquals(ExerciseId.Deadlift, editing.form.exercise)
        vm.onAction(StrengthAction.ChangeEditWeight(WeightField.Plates, "162,4"))
        assertEquals(182.4, (vm.state.value.sheet as StrengthSheet.Edit).editing.shownTotal!!, 0.001)
        vm.events.test {
            vm.onAction(StrengthAction.SaveEdit)
            advanceUntilIdle()
            assertEquals(StrengthEvent.RecordUpdated, awaitItem())
            // Editar no enlaza: no se pide Subir Hit con el registro.
            expectNoEvents()
        }
        val update = metrics.trainingUpdates.single()
        assertEquals(77L, update.id)
        assertEquals(182.5, update.weight, 0.0)
        assertEquals("metric", update.unit)
        assertNull(update.performedAt)
        assertEquals(listOf(bar(20.0), plates(162.5)), update.load)
        assertNull(vm.state.value.sheet)
    }

    @Test
    fun `editar solo la barra del registro guardado no redondea los discos`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { createTrainingResult = { Result.success(77) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        saveDeadlift(vm)

        vm.onAction(StrengthAction.EditSavedRecord)
        vm.onAction(StrengthAction.ChangeEditWeight(WeightField.Bar, "16,1"))
        vm.onAction(StrengthAction.SaveEdit)
        advanceUntilIdle()

        val update = metrics.trainingUpdates.single()
        assertEquals(175.0, update.weight, 0.0)
        assertEquals(listOf(bar(15.0), plates(160.0)), update.load)
    }

    @Test
    fun `editar el registro guardado sin cambios cierra sin llamar al API`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply { createTrainingResult = { Result.success(77) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        saveDeadlift(vm)

        vm.onAction(StrengthAction.EditSavedRecord)
        vm.events.test {
            vm.onAction(StrengthAction.SaveEdit)
            advanceUntilIdle()
            expectNoEvents()
        }
        assertTrue(metrics.trainingUpdates.isEmpty())
        assertNull(vm.state.value.sheet)
    }

    @Test
    fun `guardar y editar un registro avisan al perfil por sus entrenamientos`() = runTest(dispatcher) {
        val reasons = mutableListOf<RefreshReason>()
        backgroundScope.launch { refresh.profile.collect { reasons += it } }
        val metrics = FakeStrengthMetrics().apply { createTrainingResult = { Result.success(77) } }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        saveDeadlift(vm)
        assertEquals(listOf(RefreshReason.Trainings), reasons)

        vm.onAction(StrengthAction.EditSavedRecord)
        vm.onAction(StrengthAction.ChangeEditWeight(WeightField.Plates, "162,5"))
        vm.onAction(StrengthAction.SaveEdit)
        advanceUntilIdle()

        assertEquals(listOf(RefreshReason.Trainings, RefreshReason.Trainings), reasons)
    }

    @Test
    fun `si falla editar el registro guardado el error va en la hoja`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics().apply {
            createTrainingResult = { Result.success(77) }
            updateTrainingResult = { Result.failure(IOException()) }
        }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        saveDeadlift(vm)

        vm.onAction(StrengthAction.EditSavedRecord)
        vm.onAction(StrengthAction.ChangeEditWeight(WeightField.Plates, "165"))
        vm.onAction(StrengthAction.SaveEdit)
        advanceUntilIdle()
        val editing = (vm.state.value.sheet as StrengthSheet.Edit).editing
        assertEquals(false, editing.form.saving)
        assertTrue(editing.error != null)
        assertEquals("165", editing.form.plates)
        vm.onAction(StrengthAction.ChangeEditWeight(WeightField.Plates, "167,5"))
        assertNull((vm.state.value.sheet as StrengthSheet.Edit).editing.error)
    }

    @Test
    fun `las senales seguidas de un cambio de sistema de medida dan una sola recarga`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val ranking = FakeStrengthRanking()
        val users = FakePersonalInfo()
        viewModel(metrics, ranking, users)
        advanceUntilIdle()
        val rankingCalls = ranking.calls.size
        // Lo que lanza Ajustes al cambiar el sistema de medida.
        refresh.onUnitsChanged()
        advanceTimeBy(REFRESH_COALESCE_MS - 1)
        runCurrent()
        assertEquals(1, metrics.evolutionCalls.size)
        advanceUntilIdle()
        assertEquals(2, metrics.evolutionCalls.size)
        assertEquals(2, users.calls.size)
        assertEquals(2 * rankingCalls, ranking.calls.size)
    }

    @Test
    fun `subir, cambiar o borrar un hit da una sola recarga cada vez`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        viewModel(metrics)
        advanceUntilIdle()
        refresh.onHitUploaded()
        advanceUntilIdle()
        assertEquals(2, metrics.evolutionCalls.size)
        refresh.onHitChanged(7)
        advanceUntilIdle()
        assertEquals(3, metrics.evolutionCalls.size)
        refresh.onHitDeleted()
        advanceUntilIdle()
        assertEquals(4, metrics.evolutionCalls.size)
    }

    @Test
    fun `el peso o la altura no recargan Fuerza`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val ranking = FakeStrengthRanking()
        val users = FakePersonalInfo()
        viewModel(metrics, ranking, users)
        advanceUntilIdle()
        val rankingCalls = ranking.calls.size
        // Lo que lanza Físico al guardar peso o altura: los HitPoints de cada HIT ya están guardados.
        refresh.invalidateProfile(RefreshReason.Body)
        advanceUntilIdle()
        assertEquals(1, metrics.evolutionCalls.size)
        assertEquals(1, metrics.goalCalls.size)
        assertEquals(1, users.calls.size)
        assertEquals(rankingCalls, ranking.calls.size)
    }

    @Test
    fun `editar la ficha recarga Fuerza una vez por el ranking`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        viewModel(metrics)
        advanceUntilIdle()
        // Lo que lanza Editar perfil (el género cambia el rival).
        refresh.invalidateProfile(RefreshReason.Info)
        refresh.invalidateRanking(RefreshReason.Info)
        advanceUntilIdle()
        assertEquals(2, metrics.evolutionCalls.size)
    }

    @Test
    fun `una invalidacion con una carga en vuelo vuelve a cargar al acabar`() = runTest(dispatcher) {
        val metrics = FakeStrengthMetrics()
        val gate = CompletableDeferred<Unit>()
        metrics.evolutionGate = gate
        val vm = viewModel(metrics)
        advanceUntilIdle()
        assertEquals(1, metrics.evolutionCalls.size)

        refresh.invalidateMetrics()
        advanceUntilIdle()
        metrics.evolutionGate = null
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(2, metrics.evolutionCalls.size)
        assertTrue(vm.state.value.content is StrengthContent.Loaded)
    }
}
