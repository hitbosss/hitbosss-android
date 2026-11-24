package com.hitbosss.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.SessionEvents
import com.hitbosss.core.di.NetworkModule
import com.hitbosss.core.network.AuthInterceptor
import com.hitbosss.core.network.TokenAuthenticator
import com.hitbosss.core.network.TokenRefresh
import com.hitbosss.core.network.toApiError
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.MetricGoal
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.testing.OpenApiFixtures
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Registros de fuerza de la 4.0 (F5.8) contra MockWebServer: «Guardar como registro» (`POST
 * /metrics/strength/{exercise}/trainings` con `load` en la unidad del usuario, API·P14) y editar el total con la fecha
 * (`PATCH /metrics/strength/trainings/{id}`, B20); objetivo activo (`GET /metrics/goals`, y el de fuerza), que sin
 * objetivo responde `200 null`. Robolectric solo para `toApiError()`.
 */
@RunWith(AndroidJUnit4::class)
class MetricsRepositoryImplTest {

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private fun repository(): MetricsRepositoryImpl {
        val json = NetworkModule.provideJson()
        val client = NetworkModule.provideOkHttpClient(
            AuthInterceptor { "token-falso" },
            TokenAuthenticator(refreshToken = { TokenRefresh.NoSession }, sessionEvents = SessionEvents()),
        )
        return MetricsRepositoryImpl(NetworkModule.hitbosssApi(server.url("/api/").toString(), json, client))
    }

    private fun enqueue(body: String, code: Int = 201) {
        server.enqueue(MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body))
    }

    private fun load(bar: Double, plates: Double, unit: WeightUnit) =
        listOf(LoadPart(LoadType.Bar, Weight(bar, unit)), LoadPart(LoadType.Plates, Weight(plates, unit)))

    @Test
    fun `createTraining manda el desglose en kilos con unit metric y la fecha`() = runBlocking {
        enqueue("""{"success":true}""")

        val id = repository().createTraining(ExerciseId.SumoDeadlift, load(20.0, 160.0, WeightUnit.Kg), 1_782_000_000).getOrThrow()

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/metrics/strength/sumoDeadlift/trainings", request.path)
        assertEquals("Bearer token-falso", request.getHeader("Authorization"))
        assertEquals(
            """{"load":[{"type":"bar","weight":20.0},{"type":"plates","weight":160.0}],"unit":"metric","performedAt":1782000000}""",
            request.body.readUtf8(),
        )
        // El API de hoy responde sin id (B19).
        assertNull(id)
    }

    @Test
    fun `createTraining en libras manda unit imperial y lee el id si el API lo devuelve`() = runBlocking {
        enqueue("""{"success":true,"id":42,"weight":{"value":275,"unit":"lbs"},"performedAt":1782000000}""")

        val id = repository().createTraining(ExerciseId.Squat, load(45.0, 230.0, WeightUnit.Lbs), 1_782_000_000).getOrThrow()

        assertEquals(
            """{"load":[{"type":"bar","weight":45.0},{"type":"plates","weight":230.0}],"unit":"imperial","performedAt":1782000000}""",
            server.takeRequest().body.readUtf8(),
        )
        assertEquals(42L, id)
    }

    @Test
    fun `createTraining con un desglose no valido llega como fallo con RANK_LOAD_INVALID`() = runBlocking {
        enqueue(OpenApiFixtures.read("createHit.400.RANK_LOAD_INVALID.json"), code = 400)

        val error = repository().createTraining(ExerciseId.Squat, load(20.0, 160.0, WeightUnit.Kg), 1).exceptionOrNull()

        assertEquals("RANK_LOAD_INVALID", error?.toApiError()?.errorCode)
    }

    @Test
    fun `updateTraining manda el desglose ademas del total si se conoce`() = runBlocking {
        enqueue("""{"id":42,"weight":{"value":182.5,"unit":"kg"},"performedAt":1782000000}""", code = 200)

        repository().updateTraining(42, 182.5, "metric", load = load(20.0, 162.5, WeightUnit.Kg)).getOrThrow()

        assertEquals(
            """{"weight":182.5,"unit":"metric","load":[{"type":"bar","weight":20.0},{"type":"plates","weight":162.5}]}""",
            server.takeRequest().body.readUtf8(),
        )
    }

    @Test
    fun `updateTraining manda solo el total con su unidad y la fecha si se da`() = runBlocking {
        enqueue("""{"id":42,"weight":{"value":182.5,"unit":"kg"},"performedAt":1782000000}""", code = 200)
        enqueue("""{"id":42,"weight":{"value":182.5,"unit":"kg"},"performedAt":1782000000}""", code = 200)

        repository().updateTraining(42, 182.5, "metric", performedAt = 1_782_000_000).getOrThrow()
        repository().updateTraining(42, 182.5, "metric").getOrThrow()

        val first = server.takeRequest()
        assertEquals("PATCH", first.method)
        assertEquals("/api/metrics/strength/trainings/42", first.path)
        assertEquals("""{"weight":182.5,"unit":"metric","performedAt":1782000000}""", first.body.readUtf8())
        assertEquals("""{"weight":182.5,"unit":"metric"}""", server.takeRequest().body.readUtf8())
    }

    @Test
    fun `getGoal sin objetivo activo responde 200 null y es exito sin objetivo`() = runBlocking {
        // Lo que devuelve el API (`res.status(200).json(null)`) cuando la métrica no tiene objetivo.
        enqueue("null", code = 200)

        val goal = repository().getGoal("weight", "metric")

        assertEquals(Result.success(null), goal)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/metrics/goals?metric=weight&unit=metric", request.path)
    }

    @Test
    fun `getGoal con 204 o cuerpo vacio tambien es exito sin objetivo`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))
        enqueue("", code = 200)

        assertEquals(Result.success(null), repository().getGoal("fat", "metric"))
        assertEquals(Result.success(null), repository().getGoal("fat", "metric"))
    }

    @Test
    fun `getGoal con objetivo activo lo lee en la unidad pedida`() = runBlocking {
        enqueue("""{"metric":"weight","target":{"value":165.3,"unit":"lbs"},"reached":false,"createdAt":1782000000}""", code = 200)

        val goal = repository().getGoal("weight", "imperial").getOrThrow()

        assertEquals(MetricGoal("weight", 165.3, reached = false), goal)
    }

    @Test
    fun `getGoal con un error del API sigue siendo fallo con su errorCode`() = runBlocking {
        enqueue("""{"error":"metric must be weight|fat|muscle","code":6008,"errorCode":"MET_GOAL_METRIC_INVALID"}""", code = 400)

        val error = repository().getGoal("height", "metric").exceptionOrNull()

        assertEquals("MET_GOAL_METRIC_INVALID", error?.toApiError()?.errorCode)
    }

    @Test
    fun `getStrengthGoal sin objetivo responde 200 null y es exito sin objetivo`() = runBlocking {
        enqueue("null", code = 200)

        assertEquals(Result.success(null), repository().getStrengthGoal("squat", "metric"))
        assertEquals("/api/metrics/strength/squat/goal?unit=metric", server.takeRequest().path)
    }
}
