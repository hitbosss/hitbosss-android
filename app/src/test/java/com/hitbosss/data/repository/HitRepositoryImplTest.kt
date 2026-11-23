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
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.ReportReason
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
 * `GET /v2/hits/{id}` y `POST /v2/hits/{id}/report` con la v2 montada como en la app, contra MockWebServer y los ejemplos
 * del OpenAPI: método, ruta, query y cuerpo exactos, y errores con su código. Robolectric solo para `toApiError()`.
 */
@RunWith(AndroidJUnit4::class)
class HitRepositoryImplTest {

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private fun repository(): HitRepositoryImpl {
        val json = NetworkModule.provideJson()
        val client = NetworkModule.provideOkHttpClient(
            AuthInterceptor { "token-falso" },
            TokenAuthenticator(refreshToken = { TokenRefresh.NoSession }, sessionEvents = SessionEvents()),
        )
        val baseUrl = server.url("/api/").toString()
        val v1 = Retrofit.Builder().baseUrl(baseUrl).client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(HitbosssApi::class.java)
        return HitRepositoryImpl(api = v1, apiV2 = NetworkModule.hitbosssApiV2(apiBaseUrl = baseUrl, json = json, client = client))
    }

    private fun enqueue(fixture: String, code: Int = 200) {
        server.enqueue(
            MockResponse().setResponseCode(code)
                .setHeader("Content-Type", "application/json")
                .setBody(OpenApiFixtures.read(fixture)),
        )
    }

    @Test
    fun `getHit pide el HIT sin unit (el del usuario) o con la unidad pedida`() = runBlocking {
        enqueue("getHit.200.published.json")
        enqueue("getHit.200.published.json")

        val hit = repository().getHit(812).getOrThrow()
        repository().getHit(812, MeasureSystem.Imperial).getOrThrow()

        val first = server.takeRequest()
        assertEquals("GET", first.method)
        assertEquals("/api/v2/hits/812", first.path)
        assertEquals("Bearer token-falso", first.getHeader("Authorization"))
        assertEquals("/api/v2/hits/812?unit=imperial", server.takeRequest().path)
        assertEquals(Weight(152.5, WeightUnit.Kg), hit.total)
    }

    @Test
    fun `getHit con un HIT que no existe es un fallo con HIT_NOT_FOUND`() = runBlocking {
        enqueue("getHit.404.HIT_NOT_FOUND.json", code = 404)
        enqueue("getHit.429.RATE_LIMITED.json", code = 429)

        assertEquals("HIT_NOT_FOUND", repository().getHit(9).exceptionOrNull()?.toApiError()?.errorCode)
        assertEquals("RATE_LIMITED", repository().getHit(9).exceptionOrNull()?.toApiError()?.errorCode)
    }

    @Test
    fun `reportHit manda el motivo y omite el comentario si no hay`() = runBlocking {
        enqueue("reportHit.201.json", code = 201)
        enqueue("reportHit.201.json", code = 201)
        enqueue("reportHit.201.json", code = 201)

        repository().reportHit(812, ReportReason.InappropriateContent).getOrThrow()
        repository().reportHit(812, ReportReason.Other, "  ").getOrThrow()
        repository().reportHit(812, ReportReason.Spam, "Mismo vídeo con otro peso").getOrThrow()

        val first = server.takeRequest()
        assertEquals("POST", first.method)
        assertEquals("/api/v2/hits/812/report", first.path)
        assertEquals("""{"reason":"inappropriate_content"}""", first.body.readUtf8())
        assertEquals("""{"reason":"other"}""", server.takeRequest().body.readUtf8())
        assertEquals("""{"reason":"spam","comment":"Mismo vídeo con otro peso"}""", server.takeRequest().body.readUtf8())
    }

    @Test
    fun `reportHit con errores del API llega como fallo con su errorCode`() = runBlocking {
        val errors = listOf(
            "reportHit.400.RANK_SELF_REPORT.json" to 400,
            "reportHit.400.RANK_REPORT_REASON_INVALID.json" to 400,
            "reportHit.400.RANK_COMMENT_INVALID.json" to 400,
            "reportHit.404.HIT_NOT_FOUND.json" to 404,
        )
        errors.forEach { (fixture, code) -> enqueue(fixture, code) }

        val codes = errors.map { repository().reportHit(812, ReportReason.Spam).exceptionOrNull()?.toApiError()?.errorCode }

        assertEquals(listOf("RANK_SELF_REPORT", "RANK_REPORT_REASON_INVALID", "RANK_COMMENT_INVALID", "HIT_NOT_FOUND"), codes)
    }

    // GET /v2/me/last-load/{exercise} (getLastLoad)

    @Test
    fun `getLastLoad pide el ejercicio con la unidad y devuelve el desglose`() = runBlocking {
        enqueue("getLastLoad.200.lastLoad.json")

        val load = repository().getLastLoad(ExerciseId.SumoDeadlift, MeasureSystem.Metric).getOrThrow()

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/v2/me/last-load/sumoDeadlift?unit=metric", request.path)
        assertEquals("Bearer token-falso", request.getHeader("Authorization"))
        assertEquals(
            listOf(LoadPart(LoadType.Bar, Weight(20.0, WeightUnit.Kg)), LoadPart(LoadType.Plates, Weight(132.5, WeightUnit.Kg))),
            load,
        )
    }

    @Test
    fun `getLastLoad sin HITs en el ejercicio es null y sin unit no manda la query`() = runBlocking {
        enqueue("getLastLoad.200.noHits.json")

        assertNull(repository().getLastLoad(ExerciseId.Squat).getOrThrow())
        assertEquals("/api/v2/me/last-load/squat", server.takeRequest().path)
    }

    @Test
    fun `getLastLoad con errores del API llega como fallo con su errorCode`() = runBlocking {
        val errors = listOf(
            "getLastLoad.400.RANK_EXERCISE_NOT_ALLOWED.json" to 400,
            "getLastLoad.400.UNIT_INVALID.json" to 400,
            "getLastLoad.429.RATE_LIMITED.json" to 429,
        )
        errors.forEach { (fixture, code) -> enqueue(fixture, code) }

        val codes = errors.map { repository().getLastLoad(ExerciseId.Squat).exceptionOrNull()?.toApiError()?.errorCode }

        assertEquals(listOf("RANK_EXERCISE_NOT_ALLOWED", "UNIT_INVALID", "RATE_LIMITED"), codes)
    }
}
