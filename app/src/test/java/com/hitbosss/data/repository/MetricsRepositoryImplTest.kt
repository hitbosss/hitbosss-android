package com.hitbosss.data.repository

import com.hitbosss.core.network.MaintenanceInterceptor
import com.hitbosss.core.network.MaintenanceMonitor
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
            MaintenanceInterceptor(MaintenanceMonitor()),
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
    fun `getStrengthTrainings lee el id y el desglose del ejemplo del OpenAPI v1`() = runBlocking {
        // Ejemplo de `TrainingEntry` (openapi.yaml del API, F6.7) y un registro con una entrada que la app no entiende.
        enqueue(
            """[{"id":42,"weight":{"value":117.5,"unit":"kg"},"load":[{"type":"bar","weight":{"value":20,"unit":"kg"}},""" +
                """{"type":"plates","weight":{"value":97.5,"unit":"kg"}}],"performedAt":1782000000},""" +
                """{"id":43,"weight":{"value":60,"unit":"kg"},"load":[{"type":"bar","weight":{"value":60,"unit":"st"}}],"performedAt":1782000100},""" +
                """{"weight":{"value":50,"unit":"kg"},"performedAt":1782000200}]""",
            code = 200,
        )

        val trainings = repository().getStrengthTrainings("squat", "all", "metric").getOrThrow()

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/metrics/strength/squat/trainings?range=all&unit=metric", request.path)
        assertEquals(2, trainings.size)
        val first = trainings[0]
        assertEquals(42L, first.trainingId)
        assertEquals(117.5, first.weightKg, 0.0)
        assertEquals(1_782_000_000L, first.performedAt)
        assertEquals(false, first.isHit)
        assertEquals(load(20.0, 97.5, WeightUnit.Kg), first.load)
        // Unidad desconocida: la entrada se descarta, el registro no.
        assertEquals(emptyList<LoadPart>(), trainings[1].load)
    }

    @Test
    fun `getStrengthTrainings en libras y sin load del API antiguo deja el desglose sin saber`() = runBlocking {
        enqueue("""[{"id":7,"weight":{"value":275,"unit":"lbs"},"performedAt":1782000000}]""", code = 200)

        val trainings = repository().getStrengthTrainings("benchpress", "all", "imperial").getOrThrow()

        assertEquals("/api/metrics/strength/benchpress/trainings?range=all&unit=imperial", server.takeRequest().path)
        assertNull(trainings.single().load)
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

    // Objetivos y registros de fuerza (F7.7)

    @Test
    fun `createStrengthGoal manda el objetivo con su unidad y la zona y lee el objetivo`() = runBlocking {
        enqueue("""{"target":{"value":140,"unit":"kg"},"createdAt":1782000000}""")

        val goal = repository().createStrengthGoal("benchPress", 140.0, "metric").getOrThrow()

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/metrics/strength/benchPress/goal", request.path?.substringBefore('?'))
        assertEquals(true, request.path?.contains("tzOffset="))
        assertEquals("""{"target":140.0,"unit":"metric"}""", request.body.readUtf8())
        assertEquals(140.0, goal.targetValue, 0.0)
    }

    @Test
    fun `historial y borrado de objetivos de fuerza`() = runBlocking {
        enqueue(
            """[{"id":2,"target":{"value":135,"unit":"kg"},"createdAt":1777593600,"archivedAt":null,"reached":null},
               {"id":1,"target":{"value":125,"unit":"kg"},"createdAt":1767225600,"archivedAt":1776643200,"reached":true}]""",
            code = 200,
        )
        server.enqueue(MockResponse().setResponseCode(204))
        enqueue("""{"error":"Goal not found","code":6011,"errorCode":"MET_GOAL_NOT_FOUND"}""", code = 404)

        val history = repository().getStrengthGoalHistory("benchPress", "metric").getOrThrow()
        repository().deleteStrengthGoal(2).getOrThrow()
        val gone = repository().deleteStrengthGoal(2).exceptionOrNull()

        assertEquals(listOf(2L, 1L), history.map { it.id })
        assertNull(history[0].archivedAt)
        assertEquals(true, history[1].reached)
        assertEquals("/api/metrics/strength/benchPress/goal/history?unit=metric", server.takeRequest().path)
        val delete = server.takeRequest()
        assertEquals("DELETE", delete.method)
        assertEquals("/api/metrics/strength/goals/2", delete.path)
        server.takeRequest()
        assertEquals("MET_GOAL_NOT_FOUND", gone?.toApiError()?.errorCode)
    }

    @Test
    fun `deleteTraining borra por id y un registro que no existe llega con MET_TRAINING_NOT_FOUND`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))
        enqueue("""{"error":"Training not found","code":6018,"errorCode":"MET_TRAINING_NOT_FOUND"}""", code = 404)

        repository().deleteTraining(42).getOrThrow()
        val gone = repository().deleteTraining(42).exceptionOrNull()

        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/metrics/strength/trainings/42", request.path)
        assertEquals("MET_TRAINING_NOT_FOUND", gone?.toApiError()?.errorCode)
    }

    // Fotos de progreso (F7.5)

    @Test
    fun `getProgressPhotos pide la unidad del usuario y desenvuelve el snapshot`() = runBlocking {
        enqueue(
            """[{"id":2,"photoUrl":"https://s3/p2.jpg?firma","photoUrlExpiresAt":1782003600,"takenAt":1782000000,
               "weight":{"value":81.2,"unit":"kg"},"fat":{"value":14.45,"unit":"kg"},"muscle":{"value":38.9,"unit":"kg"}},
               {"id":1,"photoUrl":"https://s3/p1.jpg?firma","takenAt":1781000000,"weight":null,"fat":null,"muscle":null}]""",
            code = 200,
        )

        val photos = repository().getProgressPhotos("metric").getOrThrow()

        assertEquals("/api/metrics/progress-photos?unit=metric", server.takeRequest().path)
        assertEquals(listOf(2L, 1L), photos.map { it.id })
        assertEquals(81.2, photos[0].weightKg!!, 0.0)
        assertEquals(17.8, photos[0].fatPercent!!, 0.05)
        assertNull(photos[1].weightKg)
    }

    @Test
    fun `uploadProgressPhoto manda la foto en multipart con la zona y la unidad y lee la foto creada`() = runBlocking {
        enqueue(
            """{"id":7,"photoUrl":"https://s3/p7.jpg?firma","takenAt":1782000000,
               "weight":{"value":179,"unit":"lbs"},"fat":{"value":31.9,"unit":"lbs"},"muscle":{"value":85.8,"unit":"lbs"}}""",
        )
        val file = java.io.File.createTempFile("progress", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }

        val photo = repository().uploadProgressPhoto(file, "imperial").getOrThrow()

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        val url = request.requestUrl!!
        assertEquals("/api/metrics/progress-photos", url.encodedPath)
        assertEquals("imperial", url.queryParameter("unit"))
        assertEquals(true, url.queryParameter("tzOffset")?.toIntOrNull() != null)
        assertEquals(true, request.getHeader("Content-Type")?.startsWith("multipart/form-data"))
        val body = request.body.readUtf8()
        assertEquals(true, body.contains("""name="photo"""") && body.contains("Content-Type: image/jpeg"))
        assertEquals(7L, photo?.id)
        assertEquals(179.0, photo!!.weightKg!!, 0.0)
    }

    @Test
    fun `uploadProgressPhoto sin medida de hoy o con el limite falla con su errorCode`() = runBlocking {
        enqueue("""{"error":"Update your body metrics before uploading photos","code":6020,"errorCode":"MET_METRICS_REQUIRED","message":"Update your body metrics before uploading photos"}""", code = 409)
        enqueue("""{"error":"Maximum 10 photos per day","code":6021,"errorCode":"MET_PHOTO_LIMIT_REACHED","message":"Maximum 10 photos per day"}""", code = 409)
        val file = java.io.File.createTempFile("progress", ".jpg").apply { writeBytes(byteArrayOf(1)) }

        val required = repository().uploadProgressPhoto(file, "metric").exceptionOrNull()?.toApiError()
        val limit = repository().uploadProgressPhoto(file, "metric").exceptionOrNull()?.toApiError()

        assertEquals("MET_METRICS_REQUIRED", required?.errorCode)
        assertEquals(409, required?.httpStatus)
        assertEquals("MET_PHOTO_LIMIT_REACHED", limit?.errorCode)
    }

    @Test
    fun `replaceProgressPhoto manda la imagen nueva con PATCH en multipart y la unidad y lee la foto`() = runBlocking {
        enqueue(
            """{"id":7,"photoUrl":"https://s3/p7-nueva.jpg?firma","photoUrlExpiresAt":1782003600,"takenAt":1782000000,
               "weight":{"value":81.2,"unit":"kg"},"fat":{"value":14.45,"unit":"kg"},"muscle":{"value":38.9,"unit":"kg"}}""",
            code = 200,
        )
        val file = java.io.File.createTempFile("progress", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }

        val photo = repository().replaceProgressPhoto(7, file, "metric").getOrThrow()

        val request = server.takeRequest()
        assertEquals("PATCH", request.method)
        val url = request.requestUrl!!
        assertEquals("/api/metrics/progress-photos/7", url.encodedPath)
        assertEquals("metric", url.queryParameter("unit"))
        assertEquals(true, request.getHeader("Content-Type")?.startsWith("multipart/form-data"))
        val body = request.body.readUtf8()
        assertEquals(true, body.contains("""name="photo"""") && body.contains("Content-Type: image/jpeg"))
        assertEquals(7L, photo?.id)
        assertEquals("https://s3/p7-nueva.jpg?firma", photo?.photoUrl)
        assertEquals(1_782_000_000L, photo?.takenAt)
    }

    @Test
    fun `deleteProgressPhoto borra por id y una foto que no existe llega con MET_PHOTO_NOT_FOUND`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(204))
        enqueue("""{"error":"Photo not found","code":6013,"errorCode":"MET_PHOTO_NOT_FOUND"}""", code = 404)

        repository().deleteProgressPhoto(7).getOrThrow()
        val gone = repository().deleteProgressPhoto(7).exceptionOrNull()

        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/metrics/progress-photos/7", request.path)
        assertEquals("MET_PHOTO_NOT_FOUND", gone?.toApiError()?.errorCode)
        assertEquals(404, gone?.toApiError()?.httpStatus)
    }
}
