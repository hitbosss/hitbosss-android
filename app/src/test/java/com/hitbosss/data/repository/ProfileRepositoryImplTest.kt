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
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitStatusFilter
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Sport
import com.hitbosss.testing.OpenApiFixtures
import com.hitbosss.testing.MutableClock
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * [ProfileRepositoryImpl] con la v2 montada como en la app, contra MockWebServer y los ejemplos del OpenAPI: método,
 * ruta, query y cuerpo exactos de cada llamada, y errores con su `errorCode`. Ocultar, editar y borrar un Hit publicado
 * solo se prueban aquí (contra el API local borrarían en el bucket real, 00-decisions §3.2). Robolectric solo para
 * `toApiError()` (usa `android.util.Log`).
 */
@RunWith(AndroidJUnit4::class)
class ProfileRepositoryImplTest {

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private fun repository(
        refresh: RefreshCoordinator = RefreshCoordinator(),
        clock: MutableClock = MutableClock(),
    ): ProfileRepositoryImpl {
        val json = NetworkModule.provideJson()
        val client = NetworkModule.provideOkHttpClient(
            AuthInterceptor { "token-falso" },
            TokenAuthenticator(refreshToken = { TokenRefresh.NoSession }, sessionEvents = SessionEvents()),
            MaintenanceInterceptor(MaintenanceMonitor()),
        )
        val baseUrl = server.url("/api/").toString()
        val apiV2 = NetworkModule.hitbosssApiV2(apiBaseUrl = baseUrl, json = json, client = client)
        return ProfileRepositoryImpl(apiV2, UserCache(apiV2, MeasureSystemStore(refresh), refresh, clock))
    }

    private fun enqueue(fixture: String, code: Int = 200) {
        server.enqueue(
            MockResponse().setResponseCode(code)
                .setHeader("Content-Type", "application/json")
                .setBody(OpenApiFixtures.read(fixture)),
        )
    }

    private fun enqueueNoContent() = server.enqueue(MockResponse().setResponseCode(204))

    private fun RecordedRequest.assertCall(method: String, path: String) {
        assertEquals(method, this.method)
        assertEquals(path, this.path)
        assertEquals("Bearer token-falso", getHeader("Authorization"))
    }

    private fun RecordedRequest.jsonBody(): JsonObject = Json.parseToJsonElement(body.readUtf8()).jsonObject

    /** El código de error con que llega cada ejemplo de error de [fixtures], en orden. */
    private fun codes(fixtures: List<Pair<String, Int>>, call: suspend ProfileRepositoryImpl.() -> Result<*>): List<String?> {
        fixtures.forEach { (name, code) -> enqueue(name, code) }
        return fixtures.map { runBlocking { repository().call().exceptionOrNull()?.toApiError()?.errorCode } }
    }

    // GET users/{id} y by-username

    @Test
    fun `getUser y getUserByUsername piden su ruta con la unidad y el nombre tal cual`() = runBlocking {
        enqueue("getUser.200.laser.json")
        enqueue("getUserByUsername.200.laser.json")
        enqueue("getUserByUsername.200.laser.json")

        val byId = repository().getUser("p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A").getOrThrow()
        repository().getUserByUsername("Laser_82", MeasureSystem.Imperial).getOrThrow()
        repository().getUserByUsername("marcos vidal").getOrThrow()

        server.takeRequest().assertCall("GET", "/api/v2/users/p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A")
        // Sensible a mayúsculas (H16): no se pasa a minúsculas.
        server.takeRequest().assertCall("GET", "/api/v2/users/by-username/Laser_82?unit=imperial")
        server.takeRequest().assertCall("GET", "/api/v2/users/by-username/marcos%20vidal")
        assertEquals(3, byId.bests.size)
    }

    @Test
    fun `getUser y getUserByUsername con errores llegan con su errorCode`() {
        val user = listOf(
            "getUser.404.USER_NOT_FOUND.json" to 404,
            "getUser.400.UNIT_INVALID.json" to 400,
            "getUser.429.RATE_LIMITED.json" to 429,
        )
        assertEquals(listOf("USER_NOT_FOUND", "UNIT_INVALID", "RATE_LIMITED"), codes(user) { getUser("x") })
        val byName = listOf(
            "getUserByUsername.404.USER_NOT_FOUND.json" to 404,
            "getUserByUsername.400.UNIT_INVALID.json" to 400,
        )
        assertEquals(listOf("USER_NOT_FOUND", "UNIT_INVALID"), codes(byName) { getUserByUsername("nadie") })
    }

    // GET users/{id}/hits

    @Test
    fun `listUserHits manda deporte, estado, pagina y unidad`() = runBlocking {
        enqueue("listUserHits.200.ownerView.json")
        enqueue("listUserHits.200.ownerView.json")

        val page = repository().listUserHits("u1").getOrThrow()
        repository().listUserHits("u1", Sport.Crossfit, HitStatusFilter.Beaten, offset = 50, limit = 50, unit = MeasureSystem.Metric).getOrThrow()

        server.takeRequest().assertCall("GET", "/api/v2/users/u1/hits?status=all&offset=0&limit=50")
        server.takeRequest().assertCall("GET", "/api/v2/users/u1/hits?sport=crossfit&status=beaten&offset=50&limit=50&unit=metric")
        assertEquals(5, page.total)
        assertEquals(5, page.items.size)
    }

    @Test
    fun `countUserHits lee el total con limit 1`() = runBlocking {
        enqueue("listUserHits.200.ownerView.json")
        enqueue("listUserHits.200.ownerView.json")

        assertEquals(5, repository().countUserHits("u1", Sport.Powerlifting).getOrThrow())
        assertEquals(5, repository().countUserHits("u1", status = HitStatusFilter.Ranked).getOrThrow())

        server.takeRequest().assertCall("GET", "/api/v2/users/u1/hits?sport=powerlifting&status=all&offset=0&limit=1")
        server.takeRequest().assertCall("GET", "/api/v2/users/u1/hits?status=ranked&offset=0&limit=1")
    }

    @Test
    fun `listUserHits con errores llega con su errorCode`() {
        val errors = listOf(
            "listUserHits.400.VALIDATION_ERROR_STATUS.json" to 400,
            "listUserHits.400.VALIDATION_ERROR_LIMIT.json" to 400,
            "listUserHits.400.UNIT_INVALID.json" to 400,
            "listUserHits.404.USER_NOT_FOUND.json" to 404,
            "listUserHits.429.RATE_LIMITED.json" to 429,
        )
        assertEquals(
            listOf("VALIDATION_ERROR", "VALIDATION_ERROR", "UNIT_INVALID", "USER_NOT_FOUND", "RATE_LIMITED"),
            codes(errors) { listUserHits("u1") },
        )
        enqueue("listUserHits.400.VALIDATION_ERROR_STATUS.json", 400)
        val error = runBlocking { repository().listUserHits("u1").exceptionOrNull()?.toApiError() }
        assertEquals("status", error?.details?.field)
    }

    // GET users/{id}/progress

    @Test
    fun `getUserProgress pide su ruta y lee las filas`() = runBlocking {
        enqueue("getUserProgress.200.json")
        enqueue("getUserProgress.200.json")

        val items = repository().getUserProgress("u1").getOrThrow()
        repository().getUserProgress("u1", MeasureSystem.Imperial).getOrThrow()

        server.takeRequest().assertCall("GET", "/api/v2/users/u1/progress")
        server.takeRequest().assertCall("GET", "/api/v2/users/u1/progress?unit=imperial")
        assertEquals(listOf(ExerciseId.Squat, ExerciseId.BenchPress, ExerciseId.Deadlift), items.map { it.exercise })
    }

    @Test
    fun `getUserProgress con errores llega con su errorCode`() {
        val errors = listOf(
            "getUserProgress.404.USER_NOT_FOUND.json" to 404,
            "getUserProgress.400.UNIT_INVALID.json" to 400,
            "getUserProgress.429.RATE_LIMITED.json" to 429,
        )
        assertEquals(listOf("USER_NOT_FOUND", "UNIT_INVALID", "RATE_LIMITED"), codes(errors) { getUserProgress("u1") })
    }

    // POST users/{id}/report

    @Test
    fun `reportUser manda el motivo y el comentario solo si hay`() = runBlocking {
        enqueue("reportUser.201.json", 201)
        enqueue("reportUser.201.json", 201)
        enqueue("reportUser.201.json", 201)

        repository().reportUser("u2", ReportReason.OffensiveLanguage).getOrThrow()
        repository().reportUser("u2", ReportReason.Other, "   ").getOrThrow()
        repository().reportUser("u2", ReportReason.Spam, "Publica anuncios").getOrThrow()

        val first = server.takeRequest().apply { assertCall("POST", "/api/v2/users/u2/report") }.jsonBody()
        assertEquals(JsonObject(mapOf("reason" to JsonPrimitive("offensive_language"))), first)
        // En blanco: sin la clave (`comment: null` → RANK_COMMENT_INVALID).
        assertEquals(JsonObject(mapOf("reason" to JsonPrimitive("other"))), server.takeRequest().jsonBody())
        assertEquals(
            JsonObject(mapOf("reason" to JsonPrimitive("spam"), "comment" to JsonPrimitive("Publica anuncios"))),
            server.takeRequest().jsonBody(),
        )
    }

    @Test
    fun `reportUser con errores llega con su errorCode`() {
        val errors = listOf(
            "reportUser.400.USER_SELF_REPORT.json" to 400,
            "reportUser.400.USER_REPORT_REASON_INVALID.json" to 400,
            "reportUser.400.RANK_COMMENT_INVALID.json" to 400,
            "reportUser.404.USER_NOT_FOUND.json" to 404,
            "reportUser.429.RATE_LIMITED.json" to 429,
        )
        assertEquals(
            listOf("USER_SELF_REPORT", "USER_REPORT_REASON_INVALID", "RANK_COMMENT_INVALID", "USER_NOT_FOUND", "RATE_LIMITED"),
            codes(errors) { reportUser("u2", ReportReason.Spam) },
        )
    }

    // PATCH hits/{id}/visibility

    @Test
    fun `setHitVisibility manda hidden y devuelve la visibilidad del servidor`() = runBlocking {
        enqueue("setHitVisibility.200.json")

        assertTrue(repository().setHitVisibility(790, hidden = true).getOrThrow())

        val request = server.takeRequest().apply { assertCall("PATCH", "/api/v2/hits/790/visibility") }
        assertEquals(JsonObject(mapOf("hidden" to JsonPrimitive(true))), request.jsonBody())
    }

    @Test
    fun `setHitVisibility con errores llega con su errorCode`() {
        val errors = listOf(
            "setHitVisibility.400.VALIDATION_ERROR_HIDDEN.json" to 400,
            "setHitVisibility.400.RANK_INVALID_HIT_ID.json" to 400,
            "setHitVisibility.404.HIT_NOT_FOUND.json" to 404,
            "setHitVisibility.429.RATE_LIMITED.json" to 429,
        )
        assertEquals(
            listOf("VALIDATION_ERROR", "RANK_INVALID_HIT_ID", "HIT_NOT_FOUND", "RATE_LIMITED"),
            codes(errors) { setHitVisibility(790, hidden = false) },
        )
    }

    // PATCH hits/{id}

    @Test
    fun `editHit manda solo los segmentos y la unidad si la hay`() = runBlocking {
        enqueue("editHit.200.json")
        enqueue("editHit.200.json")

        val edited = repository().editHit(812, Segments(2.0, 8.0, 12.0)).getOrThrow()
        repository().editHit(812, Segments(0.0, 0.0, 3.5), MeasureSystem.Imperial).getOrThrow()

        val first = server.takeRequest().apply { assertCall("PATCH", "/api/v2/hits/812") }.jsonBody()
        assertEquals(setOf("segments"), first.keys)
        val segments = first.getValue("segments").jsonObject
        assertEquals(2.0, (segments.getValue("weighInStart") as JsonPrimitive).content.toDouble(), 0.0)
        assertEquals(8.0, (segments.getValue("weighInEnd") as JsonPrimitive).content.toDouble(), 0.0)
        assertEquals(12.0, (segments.getValue("liftStart") as JsonPrimitive).content.toDouble(), 0.0)
        val second = server.takeRequest().jsonBody()
        assertEquals(JsonPrimitive("imperial"), second["unit"])
        assertEquals(3.5, (second.getValue("segments").jsonObject.getValue("liftStart") as JsonPrimitive).content.toDouble(), 0.0)
        assertEquals(Segments(2.0, 8.0, 12.0), edited.segments)
    }

    @Test
    fun `editHit con errores llega con su errorCode`() {
        val errors = listOf(
            "editHit.400.VALIDATION_ERROR_SEGMENTS.json" to 400,
            "editHit.400.RANK_INVALID_HIT_ID.json" to 400,
            "editHit.400.UNIT_INVALID.json" to 400,
            "editHit.404.HIT_NOT_FOUND.json" to 404,
            "editHit.429.RATE_LIMITED.json" to 429,
        )
        assertEquals(
            listOf("VALIDATION_ERROR", "RANK_INVALID_HIT_ID", "UNIT_INVALID", "HIT_NOT_FOUND", "RATE_LIMITED"),
            codes(errors) { editHit(812, Segments(0.0, 0.0, 1.0)) },
        )
    }

    // DELETE hits/{id}

    @Test
    fun `deleteHit borra sin onlyPending y el 204 es exito`() = runBlocking {
        enqueueNoContent()

        assertTrue(repository().deleteHit(812).isSuccess)

        // Sin `onlyPending` en la query: borra también un publicado (D24).
        server.takeRequest().assertCall("DELETE", "/api/v2/hits/812")
    }

    @Test
    fun `deleteHit con errores llega como fallo con su errorCode`() {
        val errors = listOf(
            "deleteHit.404.HIT_NOT_FOUND.json" to 404,
            "deleteHit.400.RANK_INVALID_HIT_ID.json" to 400,
            "deleteHit.429.RATE_LIMITED.json" to 429,
        )
        assertEquals(listOf("HIT_NOT_FOUND", "RANK_INVALID_HIT_ID", "RATE_LIMITED"), codes(errors) { deleteHit(812) })
    }

    // GET hits/hidden

    @Test
    fun `listHiddenHits pide la pagina y la unidad`() = runBlocking {
        enqueue("listHiddenHits.200.json")
        enqueue("listHiddenHits.200.json")

        val page = repository().listHiddenHits().getOrThrow()
        repository().listHiddenHits(offset = 50, limit = 20, unit = MeasureSystem.Imperial).getOrThrow()

        server.takeRequest().assertCall("GET", "/api/v2/hits/hidden?offset=0&limit=50")
        server.takeRequest().assertCall("GET", "/api/v2/hits/hidden?offset=50&limit=20&unit=imperial")
        assertEquals(listOf(790), page.items.map { it.hitId })
        assertTrue(page.items.single().isHidden)
    }

    @Test
    fun `listHiddenHits con errores llega con su errorCode`() {
        val errors = listOf(
            "listHiddenHits.400.VALIDATION_ERROR_LIMIT.json" to 400,
            "listHiddenHits.400.UNIT_INVALID.json" to 400,
            "listHiddenHits.429.RATE_LIMITED.json" to 429,
        )
        assertEquals(listOf("VALIDATION_ERROR", "UNIT_INVALID", "RATE_LIMITED"), codes(errors) { listHiddenHits() })
    }

    // RK propio: GET ranking/{sport}/official

    @Test
    fun `el RK propio es me position del official sin filtros`() = runBlocking {
        enqueue("getRanking.200.official.json")
        val official = OpenApiFixtures.read("getRanking.200.official.json")
        val expected = Json.parseToJsonElement(official).jsonObject.getValue("me").jsonObject
            .getValue("position").let { (it as JsonPrimitive).content.toInt() }

        assertEquals(expected, repository().getOwnOfficialPosition(Sport.Powerlifting).getOrThrow())

        server.takeRequest().assertCall("GET", "/api/v2/ranking/powerlifting/official?order=kg&offset=0&limit=1")
    }

    @Test
    fun `sin me no hay RK y un error llega con su errorCode`() = runBlocking {
        val noMe = OpenApiFixtures.read("getRanking.200.official.json")
            .let { Json.parseToJsonElement(it).jsonObject }
            .let { JsonObject(it + ("me" to kotlinx.serialization.json.JsonNull)) }
        server.enqueue(MockResponse().setHeader("Content-Type", "application/json").setBody(noMe.toString()))
        enqueue("getRanking.429.RATE_LIMITED.json", 429)

        assertNull(repository().getOwnOfficialPosition(Sport.Crossfit).getOrThrow())
        val failure = repository().getOwnOfficialPosition(Sport.Crossfit)
        assertFalse(failure.isSuccess)
        assertEquals("RATE_LIMITED", failure.exceptionOrNull()?.toApiError()?.errorCode)

        server.takeRequest().assertCall("GET", "/api/v2/ranking/crossfit/official?order=kg&offset=0&limit=1")
    }
}
