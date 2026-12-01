package com.hitbosss.presentation.feature.ranking

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.RefreshReason
import com.hitbosss.domain.model.AgeGroup
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.CreateUserData
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.OfficialHit
import com.hitbosss.domain.model.Page
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.model.Place
import com.hitbosss.domain.model.RankingPage
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.RankingSummaryItem
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.RankingPageRepository
import com.hitbosss.domain.repository.RankingRepository
import com.hitbosss.domain.repository.UserRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
import java.io.File
import java.io.IOException

/**
 * Ranking (RNK-01, RNK-04, RNK-05.5, RNK-06): primera carga, estados, «Ver» (fila cargada o página de tu puesto), recarga
 * sin perder los filtros, páginas por scroll, errores, filtros, Localización (permiso, ubicación, Nacional sin país) y
 * búsqueda con *debounce*. Repositorio falso con una tabla de 130 competidores (o vacía) que responde por `offset` (y
 * filtra por `q` como el servidor); cada llamada puede quedarse esperando para probar cancelaciones.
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

        /** Fallo solo para algunas queries (p. ej. `place=near` sin ubicación guardada). */
        var failureFor: (RankingQuery) -> Throwable? = { null }

        /** Una espera por cada `q` (búsquedas en camino). */
        val searchGates = mutableMapOf<String, CompletableDeferred<Unit>>()

        /** Con [cachePages], como el repositorio real: la misma página no vuelve a [calls] hasta [forgetCachedPages]. */
        var cachePages = false
        private val cached = mutableMapOf<Pair<RankingQuery, Int>, RankingPage>()

        override fun forgetCachedPages() = cached.clear()

        override suspend fun getRankingPage(
            query: RankingQuery,
            offset: Int,
            limit: Int,
            unit: MeasureSystem?,
        ): Result<RankingPage> {
            if (cachePages) cached[query to offset]?.let { return Result.success(it) }
            calls += Call(query, offset)
            // Como el repositorio real: runCatching también atrapa la cancelación.
            return runCatching {
                gate?.await()
                query.q?.let { searchGates[it]?.await() }
                failure?.let { throw it }
                failureFor(query)?.let { throw it }
                // Con `q`, solo las filas cuyo nombre lo contiene; conservan su puesto y `me` no cambia (P6).
                val matching = (1..total).filter { query.q == null || "user_$it".contains(query.q!!.lowercase()) }
                val items = matching.drop(offset).take(limit).map(::row)
                RankingPage(Page(items, matching.size, offset, limit), me?.let(::row))
            }.onSuccess { if (cachePages) cached[query to offset] = it }
        }

        val summaryCalls = mutableListOf<RankingQuery>()
        var summaryFailure: Throwable? = null

        /** Competidores por ejercicio (los del Figma); Sentadilla = [total], como el servidor sin filtros. */
        override suspend fun getRankingSummary(query: RankingQuery): Result<List<RankingSummaryItem>> {
            summaryCalls += query
            return runCatching {
                summaryFailure?.let { throw it }
                // Nacional (España en el Figma): 2.104 en Sentadilla.
                if (query.place == Place.National) return@runCatching listOf(RankingSummaryItem(ExerciseId.Squat, 2104))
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

    private class FakeAuth : AuthRepository {
        var user: AuthUser? = AuthUser(uid = "me", email = null, displayName = null, photoUrl = null)
        override fun currentUser(): AuthUser? = user
        override fun signOut() = Unit
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun sendPasswordReset(email: String) = error("no usado")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no usado")
    }

    /** Perfil propio (país) y el PATCH de personal-info con la ubicación. */
    private class FakeUsers : UserRepository {
        var country: String? = "ES"
        var profileCalls = 0
        val updates = mutableListOf<Pair<String, Map<String, String>>>()
        var updateAnswer: Result<Unit> = Result.success(Unit)

        override suspend fun getUser(userId: String, unit: MeasureSystem?): Result<UserSummary> {
            profileCalls++
            return Result.success(
                UserSummary(
                    ref = UserRef(userId, "MARCOS_VIDAL", null, country),
                    gender = null,
                    weight = null,
                    age = null,
                    bests = emptyList(),
                    isOwn = true,
                ),
            )
        }

        override suspend fun updateProfile(
            userId: String,
            fields: Map<String, String>,
            profilePic: File?,
            coverPic: File?,
        ): Result<Unit> {
            check(profilePic == null && coverPic == null) { "La ubicación no sube fotos" }
            updates += userId to fields
            return updateAnswer
        }

        override suspend fun getPersonalInfo(userId: String): Result<PersonalInfo> = error("no usado")
        override suspend fun getUserGender(userId: String): Result<Gender?> = error("no usado")
        override suspend fun createUser(userId: String, data: CreateUserData): Result<Unit> = error("no usado")
        override suspend fun deleteAccount(userId: String): Result<Unit> = error("no usado")
    }

    /** Ubicación del dispositivo ([location] `null` = no se pudo leer). */
    private inner class FakeLocation : RankingLocationService(context) {
        var location: GeoPoint? = GeoPoint(40.4168, -3.7038)
        var reads = 0
        var delayMs = 0L
        override suspend fun currentLocation(): GeoPoint? {
            reads++
            kotlinx.coroutines.delay(delayMs)
            return location
        }
    }

    /** Última página guardada; por defecto Sentadilla (el resto de tests abren en ella, como quien ya la vio). */
    private class FakeRankingPages : RankingPageRepository {
        var saved: Pair<Sport, ExerciseId>? = Sport.Powerlifting to ExerciseId.Squat
        val saves = mutableListOf<Pair<Sport, ExerciseId>>()
        override fun lastPage(): Pair<Sport, ExerciseId>? = saved
        override fun saveLastPage(sport: Sport, exercise: ExerciseId) {
            saves += sport to exercise
            saved = sport to exercise
        }
    }

    private val ranking = FakeRanking()
    private val refresh = RefreshCoordinator()
    private val auth = FakeAuth()
    private val users = FakeUsers()
    private val location = FakeLocation()
    private val pages = FakeRankingPages()

    private fun viewModel() = RankingViewModel(ranking, refresh, context, users, auth, location, pages)

    private val squat = RankingExercise(Sport.Powerlifting, ExerciseId.Squat)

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

    // Página al abrir (F15.43, F15.44)

    @Test
    fun `la primera vez abre en el sumatorio de powerhit`() = runTest(dispatcher) {
        pages.saved = null
        val vm = viewModel()
        assertEquals(RankingExercise(Sport.Powerlifting, ExerciseId.Official), vm.state.value.exercise)

        advanceUntilIdle()

        assertEquals(RankingQuery(Sport.Powerlifting, ExerciseId.Official), ranking.calls.single().query)
        assertTrue(pages.saves.isEmpty())
    }

    @Test
    fun `abre en la ultima pagina guardada`() = runTest(dispatcher) {
        pages.saved = Sport.Powerlifting to ExerciseId.Deadlift
        val vm = viewModel()
        assertEquals(RankingExercise(Sport.Powerlifting, ExerciseId.Deadlift), vm.state.value.exercise)

        advanceUntilIdle()

        assertEquals(RankingQuery(Sport.Powerlifting, ExerciseId.Deadlift), ranking.calls.single().query)
    }

    @Test
    fun `una pagina guardada que no esta en el carrusel abre en el sumatorio de powerhit`() = runTest(dispatcher) {
        pages.saved = Sport.Powerlifting to ExerciseId.Snatch
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(RankingQuery(Sport.Powerlifting, ExerciseId.Official), ranking.calls.single().query)
    }

    @Test
    fun `la pagina asentada del carrusel o elegida en la hoja se guarda`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.SelectExercise(RankingExercise(Sport.Crossfit, ExerciseId.Clean), swiped = true))
        assertEquals(Sport.Crossfit to ExerciseId.Clean, pages.saved)
        vm.onAction(RankingAction.SelectExercise(RankingExercise(Sport.Powerlifting, ExerciseId.Official)))
        advanceUntilIdle()

        assertEquals(
            listOf(Sport.Crossfit to ExerciseId.Clean, Sport.Powerlifting to ExerciseId.Official),
            pages.saves,
        )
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
    fun `un hit nuevo vuelve a pedir los competidores y la unidad o la ficha no`() = runTest(dispatcher) {
        viewModel()
        advanceUntilIdle()
        assertEquals(2, ranking.summaryCalls.size)

        refresh.onUnitsChanged()
        advanceUntilIdle()
        assertEquals(2, ranking.calls.size)
        assertEquals(2, ranking.summaryCalls.size)

        refresh.invalidateRanking(RefreshReason.Info)
        advanceUntilIdle()
        assertEquals(3, ranking.calls.size)
        assertEquals(2, ranking.summaryCalls.size)

        refresh.onHitUploaded()
        advanceUntilIdle()
        assertEquals(4, ranking.calls.size)
        assertEquals(4, ranking.summaryCalls.size)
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
    fun `pasar rapido por el carrusel pide solo el ultimo ejercicio`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(1, ranking.calls.size)

        // Las otras ocho páginas asentadas seguidas, cada una antes de que acabe la espera de la anterior.
        val pages = RankingCarousel.pages.filter { it != squat }
        pages.forEach { exercise ->
            vm.onAction(RankingAction.SelectExercise(exercise, swiped = true))
            assertEquals(exercise, vm.state.value.exercise)
            assertEquals(RankingContent.Loading, vm.state.value.content)
            advanceTimeBy(CAROUSEL_SETTLE_MS - 1)
            runCurrent()
        }
        assertEquals(1, ranking.calls.size)
        advanceUntilIdle()

        assertEquals(2, ranking.calls.size)
        assertEquals(RankingQuery(pages.last().sport, pages.last().exercise), ranking.calls.last().query)
        assertTrue(vm.state.value.content is RankingContent.Rows)
    }

    @Test
    fun `una pagina del carrusel pide su ranking tras la espera`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.SelectExercise(RankingExercise(Sport.Powerlifting, ExerciseId.BenchPress), swiped = true))
        advanceTimeBy(CAROUSEL_SETTLE_MS - 1)
        runCurrent()
        assertEquals(1, ranking.calls.size)
        advanceTimeBy(2)
        runCurrent()
        assertEquals(2, ranking.calls.size)
        assertEquals(ExerciseId.BenchPress, ranking.calls.last().query.exercise)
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
        vm.onAction(RankingAction.SelectExercise(squat))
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
    fun `cada chip abre su hoja sin pedir otro ranking`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val sheets = listOf(
            RankingFilterChip.Order to RankingSheet.Order,
            RankingFilterChip.Gender to RankingSheet.Gender,
            RankingFilterChip.Level to RankingSheet.Level,
            RankingFilterChip.Age to RankingSheet.Age,
            RankingFilterChip.Place to RankingSheet.Place,
        )
        sheets.forEach { (chip, sheet) ->
            vm.onAction(RankingAction.OpenFilter(chip))
            assertEquals(sheet, vm.state.value.sheet)
            vm.onAction(RankingAction.DismissSheet)
            assertNull(vm.state.value.sheet)
        }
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
        assertFalse(vm.state.value.filters.filtering)

        vm.onAction(RankingAction.ChangeFilters(RankingFilters(order = RankingOrder.HitPoints, ages = setOf(AgeGroup.Masters))))
        advanceUntilIdle()
        assertEquals(RankingContent.Empty, vm.state.value.content)
        assertTrue(vm.state.value.filters.filtering)
    }

    // Localización (RNK-04.10, RNK-04.11)

    @Test
    fun `la hoja de lugar trae los competidores de global y nacional con el resto de filtros y el pais`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(RankingAction.ChangeFilters(RankingFilters(gender = Gender.Female)))
        advanceUntilIdle()
        val before = ranking.summaryCalls.size

        vm.onAction(RankingAction.OpenFilter(RankingFilterChip.Place))
        advanceUntilIdle()

        assertEquals(RankingSheet.Place, vm.state.value.sheet)
        val placeCalls = ranking.summaryCalls.drop(before)
        assertEquals(listOf(Place.World, Place.National), placeCalls.map { it.place })
        assertTrue(placeCalls.all { it.gender == Gender.Female && it.q == null })
        assertEquals(mapOf(Place.World to 130, Place.National to 2104), vm.state.value.placeCounts)
        assertEquals("ES", vm.state.value.countryCode)
        assertTrue(vm.state.value.nationalAvailable)

        // Reabrir con los mismos filtros no vuelve a pedir nada.
        vm.onAction(RankingAction.DismissSheet)
        vm.onAction(RankingAction.OpenFilter(RankingFilterChip.Place))
        advanceUntilIdle()
        assertEquals(before + 2, ranking.summaryCalls.size)
        assertEquals(1, users.profileCalls)
    }

    @Test
    fun `nacional sin pais en el perfil queda deshabilitado`() = runTest(dispatcher) {
        users.country = null
        ranking.me = null
        val vm = viewModel()
        advanceUntilIdle()
        // Mientras no se sabe, se puede elegir.
        assertTrue(vm.state.value.nationalAvailable)

        vm.onAction(RankingAction.OpenFilter(RankingFilterChip.Place))
        advanceUntilIdle()

        assertTrue(vm.state.value.myCountryLoaded)
        assertNull(vm.state.value.countryCode)
        assertFalse(vm.state.value.nationalAvailable)
    }

    @Test
    fun `elegir nacional cierra la hoja y pide place national desde el puesto 1`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(RankingAction.OpenFilter(RankingFilterChip.Place))

        vm.onAction(RankingAction.ChangeFilters(RankingFilters(place = Place.National)))
        advanceUntilIdle()

        assertNull(vm.state.value.sheet)
        assertEquals(Place.National, ranking.calls.last().query.place)
        assertEquals(0, ranking.calls.last().offset)
        assertTrue(vm.state.value.isActive(RankingFilterChip.Place))
    }

    @Test
    fun `actual pide permiso y con permiso guarda la ubicacion y pide near`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(RankingAction.OpenFilter(RankingFilterChip.Place))

        vm.events.test {
            vm.onAction(RankingAction.SelectNear)
            assertEquals(RankingEvent.RequestLocationPermission, awaitItem())
        }
        assertNull(vm.state.value.sheet)
        assertEquals(Place.World, vm.state.value.query.place)

        vm.onAction(RankingAction.LocationPermissionResult(granted = true))
        advanceUntilIdle()

        assertEquals(listOf("me" to mapOf("latitude" to "40.4168", "longitude" to "-3.7038")), users.updates)
        assertEquals(Place.Near, ranking.calls.last().query.place)
        assertEquals(Place.Near, vm.state.value.query.place)
        assertTrue(vm.state.value.content is RankingContent.Rows)
    }

    @Test
    fun `cambiar de filtro mientras se lee la ubicacion cancela actual`() = runTest(dispatcher) {
        location.delayMs = 1_000
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.LocationPermissionResult(granted = true))
        vm.onAction(RankingAction.ChangeFilters(RankingFilters(gender = Gender.Female)))
        advanceUntilIdle()

        assertTrue(users.updates.isEmpty())
        assertFalse(vm.state.value.locatingNear)
        assertEquals(Place.World, vm.state.value.query.place)
        assertEquals(Gender.Female, vm.state.value.query.gender)
    }

    @Test
    fun `mientras se lee la ubicacion la lista va en carga y al acabar pinta near`() = runTest(dispatcher) {
        location.delayMs = 1_000
        val vm = viewModel()
        advanceUntilIdle()
        assertFalse(vm.state.value.locatingNear)

        vm.onAction(RankingAction.LocationPermissionResult(granted = true))
        runCurrent()
        assertTrue(vm.state.value.locatingNear)
        assertTrue(vm.state.value.content is RankingContent.Rows) // La lista de antes se queda debajo.

        advanceUntilIdle()
        assertFalse(vm.state.value.locatingNear)
        assertEquals(Place.Near, vm.state.value.query.place)
    }

    @Test
    fun `si la ubicacion no llega a tiempo pide near con la guardada sin guardar nada`() = runTest(dispatcher) {
        location.delayMs = 60_000
        val vm = viewModel()
        advanceUntilIdle()
        val calls = ranking.calls.size

        vm.onAction(RankingAction.LocationPermissionResult(granted = true))
        advanceTimeBy(LOCATION_TIMEOUT_MS - 1)
        assertTrue(vm.state.value.locatingNear)
        assertEquals(calls, ranking.calls.size)

        advanceTimeBy(2)
        runCurrent()
        assertTrue(users.updates.isEmpty())
        assertEquals(Place.Near, ranking.calls.last().query.place)
        assertFalse(vm.state.value.locatingNear)
    }

    @Test
    fun `permiso denegado avisa y se queda el lugar anterior`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(RankingAction.ChangeFilters(RankingFilters(place = Place.National)))
        advanceUntilIdle()
        val calls = ranking.calls.size

        vm.onAction(RankingAction.SelectNear)
        vm.onAction(RankingAction.LocationPermissionResult(granted = false))
        advanceUntilIdle()

        assertEquals(RankingDialog.LocationPermissionDenied, vm.state.value.dialog)
        assertEquals(Place.National, vm.state.value.query.place)
        assertEquals(0, location.reads)
        assertTrue(users.updates.isEmpty())
        assertEquals(calls, ranking.calls.size)

        vm.onAction(RankingAction.DismissDialog)
        assertNull(vm.state.value.dialog)
    }

    @Test
    fun `sin poder leer la ubicacion no guarda nada y pide near con la guardada`() = runTest(dispatcher) {
        location.location = null
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.LocationPermissionResult(granted = true))
        advanceUntilIdle()

        assertEquals(1, location.reads)
        assertTrue(users.updates.isEmpty())
        assertEquals(Place.Near, ranking.calls.last().query.place)
        assertNull(vm.state.value.dialog)
    }

    @Test
    fun `near sin ubicacion guardada avisa y vuelve al lugar anterior`() = runTest(dispatcher) {
        location.location = null
        ranking.failureFor = { query ->
            if (query.place == Place.Near) httpError(409, "RANK_NEAR_NO_LOCATION") else null
        }
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(RankingAction.ChangeFilters(RankingFilters(place = Place.National, gender = Gender.Male)))
        advanceUntilIdle()

        vm.onAction(RankingAction.LocationPermissionResult(granted = true))
        advanceUntilIdle()

        assertEquals(RankingDialog.NearNoLocation, vm.state.value.dialog)
        assertEquals(RankingFilters(place = Place.National, gender = Gender.Male), vm.state.value.filters)
        assertEquals(Place.National, ranking.calls.last().query.place)
        assertTrue(vm.state.value.content is RankingContent.Rows)
    }

    @Test
    fun `si falla guardar la ubicacion avisa con reintentar y no cambia el lugar`() = runTest(dispatcher) {
        users.updateAnswer = Result.failure(IOException("sin red"))
        val vm = viewModel()
        advanceUntilIdle()
        val calls = ranking.calls.size

        vm.events.test {
            vm.onAction(RankingAction.LocationPermissionResult(granted = true))
            advanceUntilIdle()
            val event = awaitItem() as RankingEvent.ShowError
            assertTrue(event.error.offline)
            assertEquals(RankingAction.LocationPermissionResult(granted = true), event.retry)
        }
        assertEquals(Place.World, vm.state.value.query.place)
        assertEquals(calls, ranking.calls.size)
        assertFalse(vm.state.value.locatingNear)
    }

    @Test
    fun `elegir actual otra vez guarda la ubicacion nueva y recarga`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(RankingAction.LocationPermissionResult(granted = true))
        advanceUntilIdle()
        val calls = ranking.calls.size

        location.location = GeoPoint(41.3874, 2.1686)
        vm.onAction(RankingAction.LocationPermissionResult(granted = true))
        advanceUntilIdle()

        assertEquals(2, users.updates.size)
        assertEquals("41.3874", users.updates.last().second["latitude"])
        assertEquals(calls + 1, ranking.calls.size)
        assertEquals(Place.Near, ranking.calls.last().query.place)
    }

    @Test
    fun `actual dos veces con la pagina de cerca en cache la vuelve a pedir con la ubicacion nueva`() =
        runTest(dispatcher) {
            ranking.cachePages = true
            val vm = viewModel()
            advanceUntilIdle()
            vm.onAction(RankingAction.LocationPermissionResult(granted = true))
            advanceUntilIdle()

            location.location = GeoPoint(41.3874, 2.1686)
            vm.onAction(RankingAction.LocationPermissionResult(granted = true))
            advanceUntilIdle()

            assertEquals(2, users.updates.size)
            assertEquals(2, ranking.calls.count { it.query.place == Place.Near })
        }

    // Búsqueda (RNK-05.5)

    @Test
    fun `buscar espera 400 ms sin escribir y pide desde el puesto 1 con q`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val calls = ranking.calls.size

        vm.onAction(RankingAction.OpenSearch)
        assertTrue(vm.state.value.searchOpen)
        vm.onAction(RankingAction.SearchChanged("us"))
        advanceTimeBy(200)
        vm.onAction(RankingAction.SearchChanged("user_1 "))
        assertEquals("user_1 ", vm.state.value.searchText)
        advanceTimeBy(SEARCH_DEBOUNCE_MS - 1)
        runCurrent()
        assertEquals(calls, ranking.calls.size)

        advanceTimeBy(1)
        runCurrent()
        assertEquals(calls + 1, ranking.calls.size)
        assertEquals("user_1", ranking.calls.last().query.q)
        assertEquals(0, ranking.calls.last().offset)
        advanceUntilIdle()
        // user_1, user_10…user_19, user_100…user_130: conservan su puesto.
        assertEquals(42, vm.state.value.window?.total)
        assertEquals(1, vm.state.value.window?.rows?.first()?.position)
        assertEquals(10, vm.state.value.window?.rows?.get(1)?.position)
    }

    @Test
    fun `una busqueda nueva cancela la anterior y no pinta su resultado`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val slow = CompletableDeferred<Unit>()
        ranking.searchGates["user_1"] = slow

        vm.onAction(RankingAction.OpenSearch)
        vm.onAction(RankingAction.SearchChanged("user_1"))
        advanceTimeBy(SEARCH_DEBOUNCE_MS + 1)
        runCurrent()
        assertEquals("user_1", ranking.calls.last().query.q)

        vm.onAction(RankingAction.SearchChanged("user_12"))
        advanceTimeBy(SEARCH_DEBOUNCE_MS + 1)
        runCurrent()
        slow.complete(Unit)
        advanceUntilIdle()

        assertEquals("user_12", vm.state.value.query.q)
        // user_12 y user_120…user_129.
        assertEquals(11, vm.state.value.window?.total)
    }

    @Test
    fun `borrar el texto quita q sin esperar y cerrar la busqueda la quita y recarga`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(RankingAction.OpenSearch)
        vm.onAction(RankingAction.SearchChanged("user_2"))
        advanceUntilIdle()
        assertEquals("user_2", vm.state.value.query.q)

        vm.onAction(RankingAction.SearchChanged(""))
        runCurrent()
        assertNull(vm.state.value.query.q)
        assertNull(ranking.calls.last().query.q)
        assertTrue(vm.state.value.searchOpen)

        vm.onAction(RankingAction.SearchChanged("user_3"))
        advanceUntilIdle()
        vm.onAction(RankingAction.OpenSearch)
        advanceUntilIdle()
        assertFalse(vm.state.value.searchOpen)
        assertEquals("", vm.state.value.searchText)
        assertNull(vm.state.value.query.q)
        assertNull(ranking.calls.last().query.q)
        assertEquals(130, vm.state.value.window?.total)
    }

    @Test
    fun `cerrar la busqueda antes del debounce no busca`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val calls = ranking.calls.size

        vm.onAction(RankingAction.OpenSearch)
        vm.onAction(RankingAction.SearchChanged("user_4"))
        vm.onAction(RankingAction.CloseSearch)
        advanceUntilIdle()

        assertEquals(calls, ranking.calls.size)
        assertFalse(vm.state.value.searchOpen)
    }

    @Test
    fun `sin coincidencias es sin resultados de la busqueda`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.OpenSearch)
        vm.onAction(RankingAction.SearchChanged("zzz"))
        advanceUntilIdle()

        assertEquals(RankingContent.Empty, vm.state.value.content)
        assertTrue(vm.state.value.searching)
        assertFalse(vm.state.value.filters.filtering)
    }

    @Test
    fun `cambiar de ejercicio o de filtros conserva la busqueda`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(RankingAction.OpenSearch)
        vm.onAction(RankingAction.SearchChanged("user_5"))
        advanceUntilIdle()

        vm.onAction(RankingAction.SelectExercise(RankingExercise(Sport.Powerlifting, ExerciseId.Deadlift)))
        vm.onAction(RankingAction.ChangeFilters(RankingFilters(gender = Gender.Female)))
        advanceUntilIdle()

        val last = ranking.calls.last().query
        assertEquals("user_5", last.q)
        assertEquals(ExerciseId.Deadlift, last.exercise)
        assertEquals(Gender.Female, last.gender)
        assertTrue(vm.state.value.searchOpen)
    }

    @Test
    fun `ver con tu fila fuera de los resultados quita la busqueda y va a tu pagina`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(RankingAction.OpenSearch)
        vm.onAction(RankingAction.SearchChanged("user_12"))
        advanceUntilIdle()
        assertEquals(16, vm.state.value.me?.position)

        vm.onAction(RankingAction.SeeMyPosition)
        advanceUntilIdle()

        assertNull(ranking.calls.last().query.q)
        assertEquals(0, ranking.calls.last().offset)
        assertFalse(vm.state.value.searchOpen)
        assertEquals("", vm.state.value.searchText)
        assertEquals(RankingScrollRequest(index = 15, animate = false), vm.state.value.scrollRequest)
    }

    @Test
    fun `tocar una fila abre su Hit, en official el primero de los que suman y sin Hit nada`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(RankingAction.OpenHit(row(3)))
            assertEquals(RankingEvent.OpenHit(3), awaitItem())

            val official = row(1).copy(
                hitId = null,
                hits = listOf(OfficialHit(ExerciseId.Squat, 701), OfficialHit(ExerciseId.BenchPress, 702)),
            )
            vm.onAction(RankingAction.OpenHit(official))
            assertEquals(RankingEvent.OpenHit(701), awaitItem())

            vm.onAction(RankingAction.OpenHit(row(2).copy(hitId = null)))
            expectNoEvents()
        }
    }

    @Test
    fun `tocar la foto abre el visor con su fila y cerrarlo lo quita`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val withPhoto = row(1).copy(user = row(1).user.copy(profilePic = "https://cdn.example/u1.jpg"))

        vm.onAction(RankingAction.OpenPhoto(withPhoto))
        assertEquals(withPhoto, vm.state.value.photo)

        vm.onAction(RankingAction.ClosePhoto)
        assertNull(vm.state.value.photo)
    }

    @Test
    fun `sin foto el visor no se abre`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(RankingAction.OpenPhoto(row(2)))
        assertNull(vm.state.value.photo)

        vm.onAction(RankingAction.OpenPhoto(row(2).copy(user = row(2).user.copy(profilePic = "  "))))
        assertNull(vm.state.value.photo)
    }

    @Test
    fun `ver perfil desde el visor lo cierra y abre la ficha del competidor con lo que da su fila`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val withPhoto = row(4).copy(user = row(4).user.copy(profilePic = "https://cdn.example/u4.jpg"))
        vm.onAction(RankingAction.OpenPhoto(withPhoto))

        vm.events.test {
            vm.onAction(RankingAction.ViewProfile)
            assertEquals(RankingEvent.OpenProfile(withPhoto.user), awaitItem())
            // Sin visor abierto no hay a quién abrir.
            vm.onAction(RankingAction.ViewProfile)
            expectNoEvents()
        }
        assertNull(vm.state.value.photo)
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
