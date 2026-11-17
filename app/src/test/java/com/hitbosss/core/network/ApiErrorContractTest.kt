package com.hitbosss.core.network

import com.hitbosss.core.di.NetworkModule
import com.hitbosss.testing.OpenApiFixtures
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Todos los errores 4xx del OpenAPI v2 se leen con el `Json` de la app y dan su `errorCode` y `details`. */
class ApiErrorContractTest {

    private val appJson = NetworkModule.provideJson()

    /** `<operationId>.<4xx>.<ejemplo>.json`; el nombre del ejemplo empieza por el `errorCode`. */
    private val errorFile = Regex("""^[A-Za-z0-9]+\.(4\d\d)\.([A-Za-z0-9_-]+)\.json$""")

    private fun parseBoth(status: Int, raw: String) =
        listOf(parseApiError(status, raw), parseApiError(status, raw, appJson))

    @Test
    fun `cada error 4xx del OpenAPI da su errorCode, status, code, requestId y details`() {
        val files = OpenApiFixtures.names().filter { errorFile.matches(it) }
        assertTrue("faltan los ejemplos de error (${files.size})", files.size > 100)

        for (name in files) {
            val (status, example) = errorFile.matchEntire(name)!!.destructured
            val raw = OpenApiFixtures.read(name)
            val expected = appJson.parseToJsonElement(raw).jsonObject
            val expectedDetails = expected["details"] as? JsonObject

            for (error in parseBoth(status.toInt(), raw)) {
                assertEquals(name, expected["errorCode"]!!.jsonPrimitive.content, error.errorCode)
                assertTrue(name, example.startsWith(error.errorCode!!))
                assertEquals(name, status.toInt(), error.httpStatus)
                assertEquals(name, expected["code"]!!.jsonPrimitive.content.toInt(), error.code)
                assertNotNull(name, error.requestId)
                assertNotNull(name, error.serverMessage)
                if (expectedDetails == null) {
                    assertNull(name, error.details)
                } else {
                    val details = requireNotNull(error.details) { name }
                    assertEquals(name, expectedDetails["field"]?.jsonPrimitive?.content, details.field)
                    assertEquals(name, expectedDetails["reason"]?.jsonPrimitive?.content, details.reason)
                    assertEquals(name, expectedDetails["param"]?.jsonPrimitive?.content, details.param)
                    assertEquals(
                        name,
                        expectedDetails["missing"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
                        details.missing,
                    )
                }
            }
        }
    }

    @Test
    fun `details de cada forma del contrato`() {
        fun error(name: String): ApiError {
            val status = errorFile.matchEntire(name)!!.groupValues[1].toInt()
            return parseApiError(status, OpenApiFixtures.read(name), appJson)
        }

        assertEquals(listOf("clientHitId"), error("createHit.400.MISSING_FIELDS.json").details?.missing)
        assertEquals("order", error("getRanking.400.RANK_FILTER_INVALID.json").details?.param)
        assertEquals("type_not_allowed", error("createHit.400.RANK_LOAD_INVALID.json").details?.reason)
        assertEquals("performedAt", error("createHit.400.VALIDATION_ERROR.json").details?.field)
        assertEquals("video.contentType", error("createHit.400.VALIDATION_ERROR_CONTENT_TYPE.json").details?.field)
        assertEquals("onlyPending", error("deleteHit.400.VALIDATION_ERROR_ONLY_PENDING.json").details?.field)

        val usernameInvalid = error("checkUsernameAvailability.400.USERNAME_INVALID.json")
        assertEquals("USERNAME_INVALID", usernameInvalid.errorCode)
        assertEquals(7015, usernameInvalid.code)
        assertNull(usernameInvalid.details)
    }

    @Test
    fun `un cuerpo vacío, que no es JSON o con details de otra forma no rompe`() {
        val empty = parseApiError(500, null)
        assertNull(empty.errorCode)
        assertEquals(500, empty.httpStatus)

        assertNull(parseApiError(502, "<html>Bad gateway</html>").errorCode)
        assertNull(parseApiError(400, "   ").errorCode)

        val detailsText = parseApiError(400, """{"errorCode":"X_NEW","details":"texto"}""")
        assertEquals("X_NEW", detailsText.errorCode)
        assertNull(detailsText.details)

        val odd = parseApiError(
            400,
            """{"errorCode":"X_NEW","details":{"field":1,"missing":"a","reason":"r","extra":true}}""",
        )
        assertEquals(ApiErrorDetails(field = null, reason = "r", param = null, missing = emptyList()), odd.details)
    }
}
