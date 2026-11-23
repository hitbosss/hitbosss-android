package com.hitbosss.data.mapper

import com.hitbosss.core.di.NetworkModule
import com.hitbosss.core.network.parseApiError
import com.hitbosss.data.remote.dto.v2.CreateHitRequestDto
import com.hitbosss.data.remote.dto.v2.HitDetailDto
import com.hitbosss.data.remote.dto.v2.LoadInputDto
import com.hitbosss.data.remote.dto.v2.SegmentsDto
import com.hitbosss.data.remote.dto.v2.UnitBodyDto
import com.hitbosss.data.remote.dto.v2.UploadUrlResponseDto
import com.hitbosss.data.remote.dto.v2.VideoInputDto
import com.hitbosss.domain.model.HitStatus
import com.hitbosss.testing.OpenApiFixtures
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** `createHit` (200 `oneOf`), `renewUploadUrl`, `completeHit` y `deleteHit` contra los ejemplos del OpenAPI. */
class HitUploadContractTest {

    private val json = NetworkModule.provideJson()

    private fun obj(name: String): JsonObject = json.parseToJsonElement(OpenApiFixtures.read(name)).jsonObject

    @Test
    fun `createHit 201 y 200 pendiente dan hitId y la URL con sus cabeceras firmadas`() {
        for (name in listOf("createHit.201.json", "createHit.200.stillPending.json")) {
            val outcome = obj(name).toCreateHitOutcome(json) as CreateHitOutcome.Pending
            assertEquals(812, outcome.hitId)
            assertEquals("PUT", outcome.upload.method)
            assertTrue(outcome.upload.url.startsWith("https://hitbosss-media.s3."))
            assertEquals(mapOf("Content-Type" to "video/mp4", "Content-Length" to "48000000"), outcome.upload.headers)
        }
        assertEquals(1700003700L, (obj("createHit.200.stillPending.json").toCreateHitOutcome(json) as CreateHitOutcome.Pending).upload.expiresAt)
    }

    @Test
    fun `createHit 200 ya publicado es el HitDetail`() {
        val outcome = obj("createHit.200.alreadyPublished.json").toCreateHitOutcome(json) as CreateHitOutcome.Published
        val detail = outcome.detail.toDomain()
        assertEquals(812, detail.hitId)
        assertEquals(HitStatus.Published, detail.status)
        assertEquals(16, detail.position)
        assertEquals(21, detail.previousPosition)
    }

    @Test(expected = SerializationException::class)
    fun `createHit con un status desconocido falla`() {
        json.parseToJsonElement("""{"hitId":1,"status":"processing"}""").jsonObject.toCreateHitOutcome(json)
    }

    @Test
    fun `la URL firmada no sale en el toString`() {
        val upload = (obj("createHit.201.json").toCreateHitOutcome(json) as CreateHitOutcome.Pending).upload
        assertFalse(upload.toString().contains("X-Amz-Signature"))
        assertFalse(upload.toString().contains("https://"))
    }

    @Test
    fun `renewUploadUrl 200 trae la URL nueva`() {
        val upload = json.decodeFromString<UploadUrlResponseDto>(OpenApiFixtures.read("renewUploadUrl.200.json")).upload
        assertEquals(1700003880L, upload.expiresAt)
        assertEquals("48000000", upload.headers["Content-Length"])
    }

    @Test
    fun `completeHit 200 es el HitDetail publicado`() {
        val detail = json.decodeFromString<HitDetailDto>(OpenApiFixtures.read("completeHit.200.published.json")).toDomain()
        assertEquals(HitStatus.Published, detail.status)
        assertEquals(812, detail.hitId)
    }

    @Test
    fun `los errores de la subida llegan con su errorCode y details`() {
        val expected = mapOf(
            "createHit.409.USER_BODYWEIGHT_REQUIRED.json" to "USER_BODYWEIGHT_REQUIRED",
            "createHit.413.PAYLOAD_TOO_LARGE.json" to "PAYLOAD_TOO_LARGE",
            "createHit.400.RANK_LOAD_INVALID.json" to "RANK_LOAD_INVALID",
            "createHit.404.HIT_NOT_FOUND.json" to "HIT_NOT_FOUND",
            "renewUploadUrl.409.RANK_HIT_NOT_PENDING.json" to "RANK_HIT_NOT_PENDING",
            "renewUploadUrl.410.RANK_HIT_EXPIRED.json" to "RANK_HIT_EXPIRED",
            "completeHit.409.RANK_VIDEO_NOT_RECEIVED.json" to "RANK_VIDEO_NOT_RECEIVED",
            "completeHit.410.RANK_HIT_EXPIRED.json" to "RANK_HIT_EXPIRED",
            "deleteHit.409.RANK_HIT_NOT_PENDING.json" to "RANK_HIT_NOT_PENDING",
            "deleteHit.404.HIT_NOT_FOUND.json" to "HIT_NOT_FOUND",
        )
        for ((name, code) in expected) {
            val status = name.split('.')[1].toInt()
            assertEquals(name, code, parseApiError(status, OpenApiFixtures.read(name)).errorCode)
        }
        assertEquals(
            "type_not_allowed",
            parseApiError(400, OpenApiFixtures.read("createHit.400.RANK_LOAD_INVALID.json")).details?.reason,
        )
    }

    @Test
    fun `todos los ejemplos de error de las cuatro operaciones se leen`() {
        val ops = listOf("createHit", "renewUploadUrl", "completeHit", "deleteHit")
        val errors = OpenApiFixtures.names().filter { n -> ops.any { n.startsWith("$it.") } && n.split('.')[1].toInt() >= 400 }
        assertTrue(errors.size >= 30)
        for (name in errors) {
            val (_, status, example) = name.split('.')
            val code = parseApiError(status.toInt(), OpenApiFixtures.read(name)).errorCode
            // El ejemplo se llama como su errorCode o con un sufijo (`VALIDATION_ERROR_CONTENT_TYPE`).
            assertTrue(name, code != null && example.startsWith(code))
        }
    }

    @Test
    fun `el cuerpo de createHit lleva los nombres del contrato y omite trainingId nulo`() {
        val body = json.encodeToString(
            CreateHitRequestDto.serializer(),
            CreateHitRequestDto(
                clientHitId = "6F1C2B9E-4D7A-4C21-9E3B-7A0D5C8F1E42",
                sport = "powerlifting",
                exercise = "squat",
                unit = "metric",
                load = listOf(LoadInputDto("bar", 20.0), LoadInputDto("plates", 132.5)),
                performedAt = 1700000000,
                segments = SegmentsDto(2.0, 8.0, 11.0),
                video = VideoInputDto("video/mp4", 48000000, 24.0),
            ),
        )
        assertEquals(
            """{"clientHitId":"6F1C2B9E-4D7A-4C21-9E3B-7A0D5C8F1E42","sport":"powerlifting","exercise":"squat",""" +
                """"unit":"metric","load":[{"type":"bar","weight":20.0},{"type":"plates","weight":132.5}],""" +
                """"performedAt":1700000000,"segments":{"weighInStart":2.0,"weighInEnd":8.0,"liftStart":11.0},""" +
                """"video":{"contentType":"video/mp4","sizeBytes":48000000,"durationSeconds":24.0}}""",
            body,
        )
        assertEquals("""{"unit":"metric"}""", json.encodeToString(UnitBodyDto.serializer(), UnitBodyDto("metric")))
    }
}
