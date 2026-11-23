package com.hitbosss.presentation.feature.ranking

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.domain.model.AgeGroup
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Page
import com.hitbosss.domain.model.RankingPage
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.RankingSummaryItem
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.SportRanking
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.RankingRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Ranking (RNK-01, RNK-06): primera carga, estados, «Ver» (fila cargada o página de tu puesto), recarga sin perder los
 * filtros, páginas por scroll y errores. Repositorio falso con una tabla de 130 competidores (o vacía) que responde por
 * `offset`; cada llamada puede quedarse esperando para probar cancelaciones.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class RankingViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class Call(val query: RankingQuery, val offset: Int)

    /** Ranking de [total] filas (puesto = índice + 1); [me] = puesto del usuario de la sesión o `null`. */
    private class FakeRanking(var total: Int = 130, var me: Int? = 16) : RankingRepository {
        val calls = mutableListOf<Call>()
        var failure: Throwable? = null
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun getRanking(sport: String, unit: String?): Result<SportRanking> = error("v1")

        override suspend fun getRankingPage(
            query: RankingQuery,
            offset: Int,
            limit: Int,
            unit: MeasureSystem?,
        ): Result<RankingPage> {
            calls += Call(query, offset)
            // Como el repositorio real: runCatching también atrapa la cancelación.
            return runCatching {
                gate?.await()
                failure?.let { throw it }
                val items = (offset until minOf(offset + limit, total)).map { row(it + 1) }
                RankingPage(Page(items, total, offset, limit), me?.let(::row))
            }
        }

        val summaryCalls = mutableListOf<RankingQuery>()
        var summaryFailure: Throwable? = null

        /** Competidores por ejercicio (los del Figma); Sentadilla = [total], como el servidor sin filtros. */
        override suspend fun getRankingSummary(query: RankingQuery): Result<List<RankingSummaryItem>> {
            summaryCalls += query
            return runCatching {
                summaryFailure?.let { throw it }
                when (query.sport) {
                    Sport.Powerlifting -> listOf(
                        RankingSummaryItem(ExerciseId.Squat, total),
                        RankingSummaryItem(ExerciseId.BenchPress, 1248),
                        RankingSummaryItem(ExerciseId.Deadlift, 1586),
                        RankingSummaryItem(ExerciseId.SumoDeadlift, 982),
                        RankingSummaryItem(ExerciseId.Official, 874),
                    )
                    Sport.Crossfit -> listOf(
                        RankingSummaryItem(ExerciseId.Snatch, 744),
                        RankingSummaryItem(ExerciseId.Clean, 801),
                        RankingSummaryItem(ExerciseId.CleanAndJerk, 769),
                        RankingSummaryItem(ExerciseId.Official, 612),
                    )
                }
            }
        }
    }

    private val ranking = FakeRanking()
    private val refresh = RefreshCoordinator()

    private fun viewModel() = RankingViewModel(ranking, refresh, context)

    private fun httpError(code: Int, errorCode: String) = HttpException(
        Response.error<Any>(
            code,
            """{"error":"x","errorCode":"$errorCode"}""".toResponseBody("application/json".toMediaType()),
        ),
    )

    // Primera carga y estados

    @Test
    fun `al entrar pinta el skeleton y luego la primera pagina de Sentadilla por kilos y sin filtros`() = runTest(dispatcher) {
        val vm = viewModel()
        assertEquals(RankingContent.Loading, vm.state.value.content)

        advanceUntilIdle()

        val call = ranking.calls.single()
        assertEquals(RankingQuery(Sport.Powerlifting, ExerciseId.Squat), call.query)
        assertEquals(0, call.offset)
        val window = vm.state.value.window!!
        assertEquals(50, window.rows.size)
        assertEquals(1, window.rows.first().position)
        assertEquals(130, vm.state.value.competitors)
        assertEquals(16, vm.state.value.me?.position)
    }

    @Test
    fun `sin me no hay tu posicion`() = runTest(dispatcher) {
        ranking.me = null
        val vm = viewModel()
        advanceUntilIdle()

        assertTrue(vm.state.value.content is RankingContent.Rows)
        assertNull(vm.state.value.me)
    }

    @Test
    fun `sin competidores es el estado vacio`() = runTest(dispatcher) {
        ranking.total = 0
        ranking.me = null
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(RankingContent.Empty, vm.state.value.content)
        assertEquals(0, vm.state.value.competitors)
    }

    @Test
    fun `sin red al entrar es sin conexion y reintentar vuelve a cargar`() = runTest(dispatcher) {
        ranking.failure = IOException("sin red")
        val vm = viewModel()
        advanceUntilIdle()

        val error = (vm.state.value.content as RankingContent.Error).error
        assertTrue(error.offline)

        ranking.failure = null
        vm.onAction(RankingAction.Retry)
        assertEquals(RankingContent.Loading, vm.state.value.content)
        advanceUntilIdle()

        assertTrue(vm.state.value.content is RankingContent.Rows)
        assertEquals(2, ranking.calls.size)
    }

    @Test
    fun `un error del servidor al entrar es algo ha fallado`() = runTest(dispatcher) {
        ranking.failure = httpError(429, "RATE_LIMITED")
        val vm = viewModel()
        advanceUntilIdle()

        val error = (vm.state.value.content as RankingContent.Error).error
        assertFalse(error.offline)
        assertEquals(context.getString(R.string.err_too_many_requests), error.message)
    }

    // «Ver»

    @Test
    fun `ver con tu fila cargada la lleva a ella sin pedir nada`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.SeeMyPosition)

        assertEquals(RankingScrollRequest(index = 15, animate = true), vm.state.value.scrollRequest)
        assertEquals(1, ranking.calls.size)

        vm.onAction(RankingAction.ScrollHandled)
        assertNull(vm.state.value.scrollRequest)
    }

    @Test
    fun `ver con tu fila sin cargar pide la pagina de tu puesto y salta a tu fila`() = runTest(dispatcher) {
        ranking.me = 73
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.SeeMyPosition)
        advanceUntilIdle()

        assertEquals(50, ranking.calls.last().offset)
        val window = vm.state.value.window!!
        assertEquals(50, window.start)
        assertEquals(51, window.rows.first().position)
        assertEquals(RankingScrollRequest(index = 22, animate = false), vm.state.value.scrollRequest)
        assertEquals("u73", window.rows[22].user.id)
        // Al subir desde tu fila, la anterior.
        assertEquals(0, window.previousOffset)
    }

    @Test
    fun `ver sin me no hace nada`() = runTest(dispatcher) {
        ranking.me = null
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.SeeMyPosition)
        advanceUntilIdle()

        assertNull(vm.state.value.scrollRequest)
        assertEquals(1, ranking.calls.size)
    }

    @Test
    fun `si falla la pagina de tu puesto la lista se queda y sale el toast con reintentar`() = runTest(dispatcher) {
        ranking.me = 120
        val vm = viewModel()
        advanceUntilIdle()

        vm.events.test {
            ranking.failure = IOException("sin red")
            vm.onAction(RankingAction.SeeMyPosition)
            advanceUntilIdle()

            val event = awaitItem() as RankingEvent.ShowError
            assertTrue(event.error.offline)
            assertEquals(RankingAction.SeeMyPosition, event.retry)
        }
        assertEquals(0, vm.state.value.window!!.start)
    }

    // Recarga

    @Test
    fun `pull to refresh recarga desde el puesto 1 sin perder los filtros`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val filters = RankingFilters(gender = Gender.Female, levels = setOf(Level.Elite, Level.Advanced))
        vm.onAction(RankingAction.ChangeFilters(filters))
        assertEquals(RankingContent.Loading, vm.state.value.content)
        advanceUntilIdle()

        vm.onAction(RankingAction.Refresh)
        assertTrue(vm.state.value.refreshing)
        advanceUntilIdle()

        val call = ranking.calls.last()
        assertEquals(0, call.offset)
        assertEquals(Gender.Female, call.query.gender)
        assertEquals(setOf(Level.Elite, Level.Advanced), call.query.levels)
        assertEquals(filters, vm.state.value.filters)
        assertFalse(vm.state.value.refreshing)
        assertTrue(vm.state.value.isActive(RankingFilterChip.Gender))
        assertFalse(vm.state.value.isActive(RankingFilterChip.Order))
    }

    @Test
    fun `si falla el pull to refresh con la lista en pantalla se queda y sale el toast`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.events.test {
            ranking.failure = IOException("sin red")
            vm.onAction(RankingAction.Refresh)
            advanceUntilIdle()

            val event = awaitItem() as RankingEvent.ShowError
            assertEquals(RankingAction.Refresh, event.retry)
        }
        assertTrue(vm.state.value.content is RankingContent.Rows)
        assertFalse(vm.state.value.refreshing)
    }

    @Test
    fun `al publicar un hit recarga sola sin indicador`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        refresh.onHitUploaded()
        runCurrent()
        assertFalse(vm.state.value.refreshing)
        advanceUntilIdle()

        assertEquals(2, ranking.calls.size)
        assertEquals(0, ranking.calls.last().offset)
    }

    @Test
    fun `cambiar los filtros con una pagina en camino descarta la respuesta vieja`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        ranking.gate = gate
        val vm = viewModel()
        runCurrent()

        vm.onAction(RankingAction.ChangeFilters(RankingFilters(gender = Gender.Male)))
        runCurrent()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(2, ranking.calls.size)
        assertTrue(vm.state.value.content is RankingContent.Rows)
        assertEquals(Gender.Male, vm.state.value.query.gender)
    }

    // Páginas por scroll

    @Test
    fun `cerca del final pide la pagina siguiente una sola vez y la anade`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        val vm = viewModel()
        advanceUntilIdle()

        ranking.gate = gate
        vm.onAction(RankingAction.ListScrolled(firstVisibleIndex = 35, lastVisibleIndex = 40))
        vm.onAction(RankingAction.ListScrolled(firstVisibleIndex = 36, lastVisibleIndex = 41))
        runCurrent()
        assertEquals(RankingPageDirection.Next, vm.state.value.loadingPage)
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf(0, 50), ranking.calls.map { it.offset })
        assertEquals(100, vm.state.value.window!!.rows.size)
        assertNull(vm.state.value.loadingPage)
    }

    @Test
    fun `lejos del final no pide nada`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.ListScrolled(firstVisibleIndex = 0, lastVisibleIndex = 6))
        advanceUntilIdle()

        assertEquals(1, ranking.calls.size)
    }

    @Test
    fun `si falla una pagina no se pide sola otra vez hasta reintentar`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.events.test {
            ranking.failure = IOException("sin red")
            vm.onAction(RankingAction.ListScrolled(35, 45))
            advanceUntilIdle()
            val event = awaitItem() as RankingEvent.ShowError
            assertEquals(RankingAction.RetryPage(RankingPageDirection.Next), event.retry)

            vm.onAction(RankingAction.ListScrolled(36, 46))
            advanceUntilIdle()
            assertEquals(2, ranking.calls.size)

            ranking.failure = null
            vm.onAction(RankingAction.RetryPage(RankingPageDirection.Next))
            advanceUntilIdle()
        }
        assertEquals(3, ranking.calls.size)
        assertEquals(100, vm.state.value.window!!.rows.size)
    }

    @Test
    fun `tras ver al subir pide la pagina anterior y la pone delante`() = runTest(dispatcher) {
        ranking.me = 73
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(RankingAction.SeeMyPosition)
        advanceUntilIdle()
        vm.onAction(RankingAction.ScrollHandled)

        vm.onAction(RankingAction.ListScrolled(firstVisibleIndex = 5, lastVisibleIndex = 12))
        advanceUntilIdle()

        assertEquals(listOf(0, 50, 0), ranking.calls.map { it.offset })
        val window = vm.state.value.window!!
        assertEquals(0, window.start)
        assertEquals(100, window.rows.size)
        assertEquals(1, window.rows.first().position)
    }

    @Test
    fun `con ver a medias el scroll no pide la pagina anterior`() = runTest(dispatcher) {
        ranking.me = 73
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(RankingAction.SeeMyPosition)
        advanceUntilIdle()
        assertEquals(22, vm.state.value.scrollRequest?.index)

        // La ventana nueva llega con la lista aún arriba (Hallazgos F4.2a).
        vm.onAction(RankingAction.ListScrolled(firstVisibleIndex = 0, lastVisibleIndex = 6))
        advanceUntilIdle()
        assertEquals(listOf(0, 50), ranking.calls.map { it.offset })

        vm.onAction(RankingAction.ScrollHandled)
        vm.onAction(RankingAction.ListScrolled(firstVisibleIndex = 0, lastVisibleIndex = 6))
        advanceUntilIdle()
        assertEquals(listOf(0, 50, 0), ranking.calls.map { it.offset })
    }

    // Competidores (Q24)

    @Test
    fun `al entrar pide los competidores sin filtros de los dos deportes`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(
            setOf(RankingQuery(Sport.Powerlifting, ExerciseId.Official), RankingQuery(Sport.Crossfit, ExerciseId.Official)),
            ranking.summaryCalls.toSet(),
        )
        val counts = vm.state.value.competitorCounts
        assertEquals(1248, counts[RankingExercise(Sport.Powerlifting, ExerciseId.BenchPress)])
        assertEquals(612, counts[RankingExercise(Sport.Crossfit, ExerciseId.Official)])
        assertEquals(9, counts.size)
    }

    @Test
    fun `los filtros no cambian la cifra de competidores`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        ranking.total = 40
        vm.onAction(RankingAction.ChangeFilters(RankingFilters(gender = Gender.Female)))
        advanceUntilIdle()

        assertEquals(40, vm.state.value.window!!.total)
        assertEquals(130, vm.state.value.competitors)
        assertEquals(2, ranking.summaryCalls.size)
    }

    @Test
    fun `si falla summary la cifra sale de la pagina sin filtros`() = runTest(dispatcher) {
        ranking.summaryFailure = IOException("sin red")
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(130, vm.state.value.competitors)
        assertNull(vm.state.value.competitorCounts[RankingExercise(Sport.Powerlifting, ExerciseId.BenchPress)])
    }

    @Test
    fun `pull to refresh vuelve a pedir los competidores`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.Refresh)
        advanceUntilIdle()

        assertEquals(4, ranking.summaryCalls.size)
    }

    // Ejercicios (RNK-02, RNK-03)

    @Test
    fun `cambiar de ejercicio pide su ranking desde el puesto 1 con los mismos filtros`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(RankingAction.ChangeFilters(RankingFilters(gender = Gender.Male)))
        advanceUntilIdle()

        val deadlift = RankingExercise(Sport.Powerlifting, ExerciseId.Deadlift)
        vm.onAction(RankingAction.SelectExercise(deadlift))
        assertEquals(RankingContent.Loading, vm.state.value.content)
        advanceUntilIdle()

        val call = ranking.calls.last()
        assertEquals(RankingQuery(Sport.Powerlifting, ExerciseId.Deadlift, gender = Gender.Male), call.query)
        assertEquals(0, call.offset)
        assertEquals(deadlift, vm.state.value.exercise)
        assertEquals(1586, vm.state.value.competitors)
        assertTrue(vm.state.value.content is RankingContent.Rows)
    }

    @Test
    fun `el sumatorio de crosshit pide official de crossfit`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.SelectExercise(RankingExercise(Sport.Crossfit, ExerciseId.Official)))
        advanceUntilIdle()

        assertEquals(RankingQuery(Sport.Crossfit, ExerciseId.Official), ranking.calls.last().query)
    }

    @Test
    fun `ver todos abre la hoja y elegir el mismo ejercicio solo la cierra`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.SeeAllExercises)
        assertEquals(RankingSheet.Exercises, vm.state.value.sheet)
        vm.onAction(RankingAction.SelectExercise(RankingCarousel.default))
        advanceUntilIdle()

        assertNull(vm.state.value.sheet)
        assertEquals(1, ranking.calls.size)
    }

    @Test
    fun `elegir otro ejercicio en la hoja la cierra y cerrar sin elegir no pide nada`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.SeeAllExercises)
        vm.onAction(RankingAction.DismissSheet)
        assertNull(vm.state.value.sheet)
        assertEquals(1, ranking.calls.size)

        vm.onAction(RankingAction.SeeAllExercises)
        vm.onAction(RankingAction.SelectExercise(RankingExercise(Sport.Powerlifting, ExerciseId.SumoDeadlift)))
        advanceUntilIdle()
        assertNull(vm.state.value.sheet)
        assertEquals(ExerciseId.SumoDeadlift, ranking.calls.last().query.exercise)
    }

    // Hojas de filtro (RNK-04, B49)

    @Test
    fun `cada chip abre su hoja y el de lugar todavia no`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val sheets = listOf(
            RankingFilterChip.Order to RankingSheet.Order,
            RankingFilterChip.Gender to RankingSheet.Gender,
            RankingFilterChip.Level to RankingSheet.Level,
            RankingFilterChip.Age to RankingSheet.Age,
        )
        sheets.forEach { (chip, sheet) ->
            vm.onAction(RankingAction.OpenFilter(chip))
            assertEquals(sheet, vm.state.value.sheet)
            vm.onAction(RankingAction.DismissSheet)
            assertNull(vm.state.value.sheet)
        }
        vm.onAction(RankingAction.OpenFilter(RankingFilterChip.Place))
        assertNull(vm.state.value.sheet)
        advanceUntilIdle()
        assertEquals(1, ranking.calls.size)
    }

    @Test
    fun `elegir hitpoints cierra la hoja y pide el ranking por hitpoints desde el puesto 1`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.OpenFilter(RankingFilterChip.Order))
        vm.onAction(RankingAction.ChangeFilters(RankingFilters(order = RankingOrder.HitPoints)))
        assertNull(vm.state.value.sheet)
        advanceUntilIdle()

        val call = ranking.calls.last()
        assertEquals(RankingQuery(Sport.Powerlifting, ExerciseId.Squat, order = RankingOrder.HitPoints), call.query)
        assertEquals(0, call.offset)
        assertTrue(vm.state.value.isActive(RankingFilterChip.Order))
    }

    @Test
    fun `elegir la opcion que ya estaba solo cierra la hoja`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.OpenFilter(RankingFilterChip.Gender))
        vm.onAction(RankingAction.ChangeFilters(RankingFilters()))
        advanceUntilIdle()

        assertNull(vm.state.value.sheet)
        assertEquals(1, ranking.calls.size)
    }

    @Test
    fun `genero mujer y despues ambos vuelve al ranking mixto`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.ChangeFilters(RankingFilters(gender = Gender.Female)))
        advanceUntilIdle()
        assertEquals(Gender.Female, ranking.calls.last().query.gender)
        assertTrue(vm.state.value.isActive(RankingFilterChip.Gender))

        vm.onAction(RankingAction.ChangeFilters(RankingFilters(gender = null)))
        advanceUntilIdle()
        assertEquals(RankingQuery(Sport.Powerlifting, ExerciseId.Squat), ranking.calls.last().query)
        assertFalse(vm.state.value.isActive(RankingFilterChip.Gender))
    }

    @Test
    fun `en la hoja de nivel se marcan varios y se aplican al cerrarla`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.OpenFilter(RankingFilterChip.Level))
        vm.onAction(RankingAction.ToggleLevel(Level.Advanced))
        vm.onAction(RankingAction.ToggleLevel(Level.Elite))
        advanceUntilIdle()
        // La hoja sigue abierta con la selección en borrador; nada pedido todavía.
        assertEquals(RankingSheet.Level, vm.state.value.sheet)
        assertEquals(setOf(Level.Advanced, Level.Elite), vm.state.value.sheetFilters.levels)
        assertEquals(emptySet<Level>(), vm.state.value.query.levels)
        assertEquals(1, ranking.calls.size)

        vm.onAction(RankingAction.DismissSheet)
        advanceUntilIdle()

        assertNull(vm.state.value.sheet)
        assertEquals(setOf(Level.Advanced, Level.Elite), ranking.calls.last().query.levels)
        assertEquals(0, ranking.calls.last().offset)
        assertTrue(vm.state.value.isActive(RankingFilterChip.Level))
    }

    @Test
    fun `desmarcar un nivel lo quita y todos los niveles desmarca el resto`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(RankingAction.ChangeFilters(RankingFilters(levels = setOf(Level.Advanced, Level.Elite))))
        advanceUntilIdle()

        vm.onAction(RankingAction.OpenFilter(RankingFilterChip.Level))
        assertEquals(setOf(Level.Advanced, Level.Elite), vm.state.value.sheetFilters.levels)
        vm.onAction(RankingAction.ToggleLevel(Level.Elite))
        assertEquals(setOf(Level.Advanced), vm.state.value.sheetFilters.levels)
        vm.onAction(RankingAction.ToggleLevel(null))
        assertEquals(emptySet<Level>(), vm.state.value.sheetFilters.levels)
        vm.onAction(RankingAction.DismissSheet)
        advanceUntilIdle()

        assertEquals(emptySet<Level>(), ranking.calls.last().query.levels)
        assertFalse(vm.state.value.isActive(RankingFilterChip.Level))
    }

    @Test
    fun `cerrar la hoja de nivel sin cambios no pide nada`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.OpenFilter(RankingFilterChip.Level))
        vm.onAction(RankingAction.ToggleLevel(Level.Noob))
        vm.onAction(RankingAction.ToggleLevel(Level.Noob))
        vm.onAction(RankingAction.DismissSheet)
        advanceUntilIdle()

        assertEquals(1, ranking.calls.size)
    }

    @Test
    fun `en la hoja de edad se marcan varias categorias y se aplican al cerrarla`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.OpenFilter(RankingFilterChip.Age))
        vm.onAction(RankingAction.ToggleAge(AgeGroup.Masters))
        vm.onAction(RankingAction.ToggleAge(AgeGroup.Junior))
        assertEquals(1, ranking.calls.size)
        vm.onAction(RankingAction.DismissSheet)
        advanceUntilIdle()

        assertEquals(setOf(AgeGroup.Masters, AgeGroup.Junior), ranking.calls.last().query.ages)
    }

    @Test
    fun `los filtros se combinan en la misma peticion y se conservan al cambiar de ejercicio`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.ChangeFilters(RankingFilters(order = RankingOrder.HitPoints)))
        vm.onAction(RankingAction.ChangeFilters(vm.state.value.filters.copy(gender = Gender.Female)))
        vm.onAction(RankingAction.OpenFilter(RankingFilterChip.Level))
        vm.onAction(RankingAction.ToggleLevel(Level.Elite))
        vm.onAction(RankingAction.DismissSheet)
        vm.onAction(RankingAction.OpenFilter(RankingFilterChip.Age))
        vm.onAction(RankingAction.ToggleAge(AgeGroup.Masters))
        vm.onAction(RankingAction.DismissSheet)
        advanceUntilIdle()

        val expected = RankingQuery(
            sport = Sport.Powerlifting,
            exercise = ExerciseId.Squat,
            order = RankingOrder.HitPoints,
            gender = Gender.Female,
            levels = setOf(Level.Elite),
            ages = setOf(AgeGroup.Masters),
        )
        assertEquals(expected, ranking.calls.last().query)

        vm.onAction(RankingAction.SelectExercise(RankingExercise(Sport.Powerlifting, ExerciseId.Deadlift)))
        advanceUntilIdle()
        assertEquals(expected.copy(exercise = ExerciseId.Deadlift), ranking.calls.last().query)
    }

    @Test
    fun `sin filas con un filtro es sin resultados y solo con el orden es todavia no hay hits`() = runTest(dispatcher) {
        ranking.total = 0
        ranking.me = null
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.ChangeFilters(RankingFilters(order = RankingOrder.HitPoints)))
        advanceUntilIdle()
        assertEquals(RankingContent.Empty, vm.state.value.content)
        assertFalse(vm.state.value.hasActiveFilters)

        vm.onAction(RankingAction.ChangeFilters(RankingFilters(order = RankingOrder.HitPoints, ages = setOf(AgeGroup.Masters))))
        advanceUntilIdle()
        assertEquals(RankingContent.Empty, vm.state.value.content)
        assertTrue(vm.state.value.hasActiveFilters)
    }

    private companion object {
        fun row(position: Int) = RankingRow(
            position = position,
            user = UserRef(id = "u$position", username = "USER_$position", profilePic = null, countryCode = "ES"),
            total = Weight(300.0 - position, WeightUnit.Kg),
            hitPoints = 200.0 - position,
            levelWeight = null,
            levelHitPoints = null,
            hitId = position,
            hits = emptyList(),
        )
    }
}
