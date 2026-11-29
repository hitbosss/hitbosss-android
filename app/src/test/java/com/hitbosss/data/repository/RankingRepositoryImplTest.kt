package com.hitbosss.data.repository

import com.hitbosss.core.network.MaintenanceInterceptor
import com.hitbosss.core.network.MaintenanceMonitor
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.MeasureSystemStore
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.SessionEvents
import com.hitbosss.core.di.NetworkModule
import com.hitbosss.core.network.AuthInterceptor
import com.hitbosss.core.network.TokenAuthenticator
import com.hitbosss.core.network.TokenRefresh
import com.hitbosss.core.network.toApiError
import com.hitbosss.domain.model.AgeGroup
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Place
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingSummaryItem
import com.hitbosss.domain.model.Sport
import com.hitbosss.testing.MutableClock
import com.hitbosss.testing.OpenApiFixtures
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.HttpException
import java.io.IOException

/**
 * `GET /v2/ranking/{sport}/{exercise}` y `GET /v2/ranking/{sport}/summary` con la v2 montada como en la app, contra
 * MockWebServer y los ejemplos del OpenAPI: ruta y query exactas por combinación de filtros, y errores con su código.
 * Robolectric solo para `toApiError()` (usa `android.util.Log`).
 */
@RunWith(AndroidJUnit4::class)
class RankingRepositoryImplTest {

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private fun repository(
        refresh: RefreshCoordinator = RefreshCoordinator(),
        measureSystems: MeasureSystemStore = MeasureSystemStore(refresh),
        clock: MutableClock = MutableClock(),
    ): RankingRepositoryImpl {
        val json = NetworkModule.provideJson()
        val client = NetworkModule.provideOkHttpClient(
            AuthInterceptor { "token-falso" },
            TokenAuthenticator(refreshToken = { TokenRefresh.NoSession }, sessionEvents = SessionEvents()),
            MaintenanceInterceptor(MaintenanceMonitor()),
        )
        val baseUrl = server.url("/api/").toString()
        return RankingRepositoryImpl(
            apiV2 = NetworkModule.hitbosssApiV2(apiBaseUrl = baseUrl, json = json, client = client),
            measureSystems = measureSystems,
            refreshCoordinator = refresh,
            clock = clock,
        )
    }

    private fun enqueue(fixture: String, code: Int = 200) {
        server.enqueue(
            MockResponse().setResponseCode(code)
                .setHeader("Content-Type", "application/json")
                .setBody(OpenApiFixtures.read(fixture)),
        )
    }

    private val squat = RankingQuery(sport = Sport.Powerlifting, exercise = ExerciseId.Squat)

    /** Pide una página con [query] y devuelve la ruta con la query que llegó al servidor. */
    private fun pathOf(query: RankingQuery, offset: Int = 0, unit: MeasureSystem? = null): String = runBlocking {
        enqueue("getRanking.200.squat.json")
        repository().getRankingPage(query, offset = offset, unit = unit).getOrThrow()
        server.takeRequest().path!!
    }

    private fun summaryPathOf(query: RankingQuery): String = runBlocking {
        enqueue("getRankingSummary.200.json")
        repository().getRankingSummary(query).getOrThrow()
        server.takeRequest().path!!
    }

    @Test
    fun `sin filtros pide el orden y la primera página de 50`() = runBlocking {
        enqueue("getRanking.200.squat.json")

        val page = repository().getRankingPage(squat).getOrThrow()

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/v2/ranking/powerlifting/squat?order=kg&offset=0&limit=50", request.path)
        assertEquals("Bearer token-falso", request.getHeader("Authorization"))
        assertEquals(listOf("barbender", "chalkdust", "platecrusher"), page.rows.items.map { it.user.username })
        assertEquals(37, page.rows.total)
        assertEquals(16, page.me?.position)
        assertEquals(812, page.me?.hitId)
    }

    @Test
    fun `la unidad se manda solo si se pide`() {
        assertEquals(
            "/api/v2/ranking/powerlifting/squat?order=kg&offset=0&limit=50&unit=metric",
            pathOf(squat, unit = MeasureSystem.Metric),
        )
        assertEquals(
            "/api/v2/ranking/powerlifting/squat?order=kg&offset=0&limit=50&unit=imperial",
            pathOf(squat, unit = MeasureSystem.Imperial),
        )
    }

    @Test
    fun `todos los filtros a la vez`() {
        val query = squat.copy(
            order = RankingOrder.HitPoints,
            gender = Gender.Female,
            levels = setOf(Level.Advanced, Level.Elite),
            ages = setOf(AgeGroup.Masters, AgeGroup.Open),
            place = Place.National,
            q = "las",
        )

        assertEquals(
            "/api/v2/ranking/powerlifting/squat?order=hitpoints&gender=female&levels=elite,advanced&ages=open,masters" +
                "&place=national&q=las&offset=50&limit=50&unit=imperial",
            pathOf(query, offset = 50, unit = MeasureSystem.Imperial),
        )
    }

    @Test
    fun `cada filtro por separado`() {
        val base = "/api/v2/ranking/powerlifting/squat?order=kg"
        val page = "&offset=0&limit=50"
        val cases = listOf(
            squat.copy(order = RankingOrder.HitPoints) to "/api/v2/ranking/powerlifting/squat?order=hitpoints$page",
            squat.copy(gender = Gender.Male) to "$base&gender=male$page",
            squat.copy(gender = Gender.Female) to "$base&gender=female$page",
            squat.copy(levels = setOf(Level.Noob)) to "$base&levels=noob$page",
            squat.copy(levels = Level.entries.toSet()) to "$base&levels=elite,advanced,intermediate,noob,beginner$page",
            squat.copy(ages = setOf(AgeGroup.Junior)) to "$base&ages=junior$page",
            squat.copy(ages = AgeGroup.entries.reversed().toSet()) to "$base&ages=subjunior,junior,open,masters$page",
            squat.copy(place = Place.World) to "$base$page",
            squat.copy(place = Place.National) to "$base&place=national$page",
            squat.copy(place = Place.Near) to "$base&place=near$page",
            squat.copy(q = "las") to "$base&q=las$page",
        )
        for ((query, expected) in cases) assertEquals("$query", expected, pathOf(query))
    }

    @Test
    fun `sin género, niveles, edades ni lugar no se mandan`() {
        val query = squat.copy(gender = null, levels = emptySet(), ages = emptySet(), place = Place.World, q = null)

        assertEquals("/api/v2/ranking/powerlifting/squat?order=kg&offset=0&limit=50", pathOf(query))
    }

    @Test
    fun `la búsqueda va recortada y codificada, y en blanco no se manda`() {
        val page = "&offset=0&limit=50"
        assertEquals("/api/v2/ranking/powerlifting/squat?order=kg&q=Marcos_82$page", pathOf(squat.copy(q = "  Marcos_82 ")))
        assertEquals("/api/v2/ranking/powerlifting/squat?order=kg&q=a%26b%3Dc%20d%2Be$page", pathOf(squat.copy(q = "a&b=c d+e")))
        assertEquals("/api/v2/ranking/powerlifting/squat?order=kg&q=%C3%B1u$page", pathOf(squat.copy(q = "ñu")))
        assertEquals("/api/v2/ranking/powerlifting/squat?order=kg$page", pathOf(squat.copy(q = "   ")))
        assertEquals("/api/v2/ranking/powerlifting/squat?order=kg$page", pathOf(squat.copy(q = "")))
    }

    @Test
    fun `cada deporte y ejercicio va en la ruta con su nombre del API`() {
        val page = "?order=kg&offset=0&limit=50"
        val cases = listOf(
            RankingQuery(Sport.Powerlifting, ExerciseId.BenchPress) to "/api/v2/ranking/powerlifting/benchpress$page",
            RankingQuery(Sport.Powerlifting, ExerciseId.Deadlift) to "/api/v2/ranking/powerlifting/deadlift$page",
            RankingQuery(Sport.Powerlifting, ExerciseId.SumoDeadlift) to "/api/v2/ranking/powerlifting/sumoDeadlift$page",
            RankingQuery(Sport.Powerlifting, ExerciseId.Official) to "/api/v2/ranking/powerlifting/official$page",
            RankingQuery(Sport.Crossfit, ExerciseId.Snatch) to "/api/v2/ranking/crossfit/snatch$page",
            RankingQuery(Sport.Crossfit, ExerciseId.Clean) to "/api/v2/ranking/crossfit/clean$page",
            RankingQuery(Sport.Crossfit, ExerciseId.CleanAndJerk) to "/api/v2/ranking/crossfit/cleanAndJerk$page",
            RankingQuery(Sport.Crossfit, ExerciseId.Official) to "/api/v2/ranking/crossfit/official$page",
        )
        for ((query, expected) in cases) assertEquals("$query", expected, pathOf(query))
    }

    @Test
    fun `otra página y otro limit`() = runBlocking {
        enqueue("getRanking.200.squat.json")

        repository().getRankingPage(squat, offset = 100, limit = 20).getOrThrow()

        assertEquals("/api/v2/ranking/powerlifting/squat?order=kg&offset=100&limit=20", server.takeRequest().path)
    }

    @Test
    fun `official llega con los hits de cada fila`() = runBlocking {
        enqueue("getRanking.200.official.json")

        val page = repository().getRankingPage(RankingQuery(Sport.Powerlifting, ExerciseId.Official)).getOrThrow()

        assertEquals(listOf(731, 733, 735), page.rows.items[0].hits.map { it.hitId })
        assertNull(page.rows.items[0].hitId)
        assertEquals(7, page.me?.position)
    }

    @Test
    fun `Cerca sin ubicación guardada llega como fallo con RANK_NEAR_NO_LOCATION`() = runBlocking {
        enqueue("getRanking.409.RANK_NEAR_NO_LOCATION.json", code = 409)

        val error = repository().getRankingPage(squat.copy(place = Place.Near)).exceptionOrNull()!!.toApiError()!!

        assertEquals("RANK_NEAR_NO_LOCATION", error.errorCode)
        assertEquals(409, error.httpStatus)
        assertEquals(3024, error.code)
        assertTrue(server.takeRequest().path!!.contains("&place=near&"))
    }

    @Test
    fun `un filtro que el servidor no acepta llega como fallo con RANK_FILTER_INVALID y su parámetro`() = runBlocking {
        enqueue("getRanking.400.RANK_FILTER_INVALID.json", code = 400)

        val error = repository().getRankingPage(squat).exceptionOrNull()!!.toApiError()!!

        assertEquals("RANK_FILTER_INVALID", error.errorCode)
        assertEquals(400, error.httpStatus)
        assertEquals("order", error.details?.param)
    }

    @Test
    fun `demasiadas peticiones llega como fallo con RATE_LIMITED`() = runBlocking {
        enqueue("getRanking.429.RATE_LIMITED.json", code = 429)

        val error = repository().getRankingPage(squat).exceptionOrNull()

        assertTrue("$error", error is HttpException)
        assertEquals("RATE_LIMITED", error?.toApiError()?.errorCode)
    }

    @Test
    fun `sin respuesta del servidor llega como fallo de red sin ApiError`() = runBlocking {
        // Varias: OkHttp puede reintentar por otra dirección de localhost.
        repeat(3) { server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START)) }

        val error = repository().getRankingPage(squat).exceptionOrNull()

        assertTrue("$error", error is IOException)
        assertNull(error?.toApiError())
    }

    @Test
    fun `summary sin filtros pide solo el orden`() = runBlocking {
        enqueue("getRankingSummary.200.json")

        val summary = repository().getRankingSummary(squat).getOrThrow()

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/v2/ranking/powerlifting/summary?order=kg", request.path)
        assertEquals(5, summary.size)
        assertEquals(RankingSummaryItem(ExerciseId.Official, 12), summary.last())
    }

    @Test
    fun `summary manda los filtros y nunca el ejercicio, la búsqueda, la página ni la unidad`() {
        val query = RankingQuery(
            sport = Sport.Crossfit,
            exercise = ExerciseId.Clean,
            order = RankingOrder.HitPoints,
            gender = Gender.Male,
            levels = setOf(Level.Intermediate, Level.Elite),
            ages = setOf(AgeGroup.Subjunior, AgeGroup.Masters),
            place = Place.Near,
            q = "las",
        )

        assertEquals(
            "/api/v2/ranking/crossfit/summary?order=hitpoints&gender=male&levels=elite,intermediate" +
                "&ages=subjunior,masters&place=near",
            summaryPathOf(query),
        )
        assertEquals("/api/v2/ranking/powerlifting/summary?order=kg&place=national", summaryPathOf(squat.copy(place = Place.National)))
        assertEquals("/api/v2/ranking/powerlifting/summary?order=kg", summaryPathOf(squat.copy(place = Place.World)))
    }

    @Test
    fun `summary con Cerca sin ubicación llega como fallo con RANK_NEAR_NO_LOCATION`() = runBlocking {
        enqueue("getRankingSummary.409.RANK_NEAR_NO_LOCATION.json", code = 409)

        val error = repository().getRankingSummary(squat.copy(place = Place.Near)).exceptionOrNull()!!.toApiError()!!

        assertEquals("RANK_NEAR_NO_LOCATION", error.errorCode)
        assertEquals(409, error.httpStatus)
    }

    @Test
    fun `summary con un filtro no válido llega como fallo con RANK_FILTER_INVALID`() = runBlocking {
        enqueue("getRankingSummary.400.RANK_FILTER_INVALID.json", code = 400)

        val error = repository().getRankingSummary(squat).exceptionOrNull()!!.toApiError()!!

        assertEquals("RANK_FILTER_INVALID", error.errorCode)
        assertEquals("order", error.details?.param)
    }

    // Caché de páginas (F12.2)

    /** Encola [n] respuestas iguales de Sentadilla. */
    private fun enqueuePages(n: Int) = repeat(n) { enqueue("getRanking.200.squat.json") }

    @Test
    fun `dos peticiones iguales hacen una llamada`() = runBlocking {
        enqueuePages(2)
        val repo = repository()

        val first = repo.getRankingPage(squat).getOrThrow()
        val second = repo.getRankingPage(squat).getOrThrow()

        assertEquals(1, server.requestCount)
        assertEquals(first, second)
    }

    @Test
    fun `la misma peticion en camino se espera`() = runBlocking {
        enqueuePages(2)
        val repo = repository()

        val pages = coroutineScope { List(3) { async { repo.getRankingPage(squat).getOrThrow() } }.awaitAll() }

        assertEquals(1, server.requestCount)
        assertEquals(1, pages.toSet().size)
    }

    @Test
    fun `otra consulta, otra pagina u otra unidad son otra llamada`() = runBlocking {
        enqueuePages(4)
        val repo = repository()

        repo.getRankingPage(squat)
        repo.getRankingPage(squat.copy(gender = Gender.Female))
        repo.getRankingPage(squat, offset = 50)
        repo.getRankingPage(squat, unit = MeasureSystem.Imperial)

        assertEquals(4, server.requestCount)
    }

    @Test
    fun `sin unidad cuenta como la de la sesion`() = runBlocking {
        enqueuePages(2)
        val refresh = RefreshCoordinator()
        val measureSystems = MeasureSystemStore(refresh).apply { update(MeasureSystem.Metric) }
        val repo = repository(refresh, measureSystems)

        repo.getRankingPage(squat, unit = null)
        repo.getRankingPage(squat, unit = MeasureSystem.Metric)

        assertEquals(1, server.requestCount)
        // Lo que sale es la petición tal cual: sin unidad, el servidor aplica la del usuario.
        assertEquals("/api/v2/ranking/powerlifting/squat?order=kg&offset=0&limit=50", server.takeRequest().path)
    }

    @Test
    fun `tras invalidar el ranking se vuelve a pedir`() = runBlocking {
        enqueuePages(4)
        val refresh = RefreshCoordinator()
        val repo = repository(refresh)

        repo.getRankingPage(squat)
        refresh.onHitUploaded()
        repo.getRankingPage(squat)
        refresh.onUnitsChanged()
        repo.getRankingPage(squat)
        refresh.onHitChanged(812)
        repo.getRankingPage(squat)

        assertEquals(4, server.requestCount)
    }

    @Test
    fun `tras caducar se vuelve a pedir`() = runBlocking {
        enqueuePages(2)
        val clock = MutableClock()
        val repo = repository(clock = clock)

        repo.getRankingPage(squat)
        clock.advance(RankingRepositoryImpl.PAGE_TTL_MS - 1)
        repo.getRankingPage(squat)
        assertEquals(1, server.requestCount)
        clock.advance(1)
        repo.getRankingPage(squat)

        assertEquals(2, server.requestCount)
    }

    @Test
    fun `al cambiar de sesion o al tirar no queda nada`() = runBlocking {
        enqueuePages(3)
        val refresh = RefreshCoordinator()
        val repo = repository(refresh)

        repo.getRankingPage(squat)
        refresh.onSessionChanged()
        repo.getRankingPage(squat)
        repo.forgetCachedPages()
        repo.getRankingPage(squat)

        assertEquals(3, server.requestCount)
    }

    @Test
    fun `un fallo no se guarda`() = runBlocking {
        enqueue("getRanking.429.RATE_LIMITED.json", code = 429)
        enqueuePages(1)
        val repo = repository()

        assertTrue(repo.getRankingPage(squat).isFailure)
        assertTrue(repo.getRankingPage(squat).isSuccess)

        assertEquals(2, server.requestCount)
    }
}
