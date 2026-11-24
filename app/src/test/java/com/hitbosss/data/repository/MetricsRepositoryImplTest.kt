package com.hitbosss.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.SessionEvents
import com.hitbosss.core.di.NetworkModule
import com.hitbosss.core.network.AuthInterceptor
import com.hitbosss.core.network.TokenAuthenticator
import com.hitbosss.core.network.TokenRefresh
import com.hitbosss.core.network.toApiError
import com.hitbosss.data.remote.HitbosssApi
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.testing.OpenApiFixtures
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.Retrofit

/**
 * Registros de fuerza de la 4.0 (F5.8) contra MockWebServer: «Guardar como registro» (`POST
 * /metrics/strength/{exercise}/trainings` con `load` en la unidad del usuario, API·P14) y editar el total con la fecha
 * (`PATCH /metrics/strength/trainings/{id}`, B20). Robolectric solo para `toApiError()`.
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
        val api = Retrofit.Builder().baseUrl(server.url("/api/").toString()).client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(HitbosssApi::class.java)
        return MetricsRepositoryImpl(api)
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
}
