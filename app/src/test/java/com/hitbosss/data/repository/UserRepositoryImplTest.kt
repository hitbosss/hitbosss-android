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
import com.hitbosss.data.remote.HitbosssApi
import com.hitbosss.domain.model.CreateUserData
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.testing.OpenApiFixtures
import com.hitbosss.testing.MutableClock
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartReader
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import retrofit2.Retrofit

/**
 * Guardado de la ficha (login.md «Guardado de la ficha», B14) con el v1 montado como en la app, contra MockWebServer:
 * `POST /api/users/{id}` con los valores en la unidad declarada y `PATCH /api/users/{id}/personal-info` en multipart con
 * `measurementSystem` y la foto (`profilePic`), con las respuestas y errores del API (`openapi.yaml` y `userController`).
 * La subida de la foto solo se prueba aquí: contra el API local escribiría en el bucket real (00-decisions §3.2).
 * Robolectric solo para `toApiError()` (usa `android.util.Log`).
 */
@RunWith(AndroidJUnit4::class)
class UserRepositoryImplTest {

    @get:Rule
    val files = TemporaryFolder()

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.shutdown()

    private fun repository(
        refresh: RefreshCoordinator = RefreshCoordinator(),
        measureSystems: MeasureSystemStore = MeasureSystemStore(refresh),
    ): UserRepositoryImpl {
        val client = NetworkModule.provideOkHttpClient(
            AuthInterceptor { "token-falso" },
            TokenAuthenticator(refreshToken = { TokenRefresh.NoSession }, sessionEvents = SessionEvents()),
            MaintenanceInterceptor(MaintenanceMonitor()),
        )
        val json = NetworkModule.provideJson()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/api/"))
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(HitbosssApi::class.java)
        val apiV2 = NetworkModule.hitbosssApiV2(apiBaseUrl = server.url("/api/").toString(), json = json, client = client)
        return UserRepositoryImpl(api, UserCache(apiV2, measureSystems, refresh, MutableClock()), measureSystems)
    }

    private fun respond(body: String, code: Int = 200) {
        server.enqueue(MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body))
    }

    /** Una parte del multipart: su nombre, el del fichero, su tipo y lo que lleva. */
    private class Part(val name: String, val filename: String?, val contentType: String?, val bytes: ByteArray)

    private fun RecordedRequest.parts(): List<Part> {
        val type = requireNotNull(getHeader("Content-Type"))
        assertTrue(type, type.startsWith("multipart/form-data; boundary="))
        return MultipartReader(body, type.substringAfter("boundary=")).use { reader ->
            generateSequence { reader.nextPart() }.map { part ->
                val disposition = requireNotNull(part.headers["Content-Disposition"])
                Part(
                    name = disposition.substringAfter("name=\"").substringBefore('"'),
                    filename = disposition.takeIf { "filename=" in it }?.substringAfter("filename=\"")?.substringBefore('"'),
                    contentType = part.headers["Content-Type"],
                    bytes = part.body.readByteArray(),
                )
            }.toList()
        }
    }

    // POST /api/users/{id}

    @Test
    fun `el alta manda la ficha en la unidad declarada con el token`() = runBlocking {
        respond("""{"message":"User created successfully","username":"marcos_82"}""", code = 201)
        val data = CreateUserData(
            username = "marcos_82",
            gender = "male",
            countryCode = "FR",
            height = 70.87,
            weight = 165.0,
            birthDate = 819_590_400L,
            unit = "imperial",
        )

        repository().createUser("uid-1", data).getOrThrow()

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/api/users/uid-1", request.path)
        assertEquals("Bearer token-falso", request.getHeader("Authorization"))
        val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
        assertEquals(
            mapOf(
                "username" to JsonPrimitive("marcos_82"),
                "gender" to JsonPrimitive("male"),
                "countryCode" to JsonPrimitive("FR"),
                "height" to JsonPrimitive(70.87),
                "weight" to JsonPrimitive(165.0),
                "birthDate" to JsonPrimitive(819_590_400L),
                "unit" to JsonPrimitive("imperial"),
            ),
            body.toMap(),
        )
    }

    @Test
    fun `USERNAME_TAKEN y USER_ALREADY_EXISTS del alta llegan como fallo con su errorCode`() = runBlocking {
        respond("""{"error":"Username already exists","code":7000,"errorCode":"USERNAME_TAKEN"}""", code = 409)
        respond("""{"error":"User already exists","code":7003,"errorCode":"USER_ALREADY_EXISTS"}""", code = 409)
        val data = CreateUserData("marcos_82", "male", "FR", 183.0, 75.0, 819_590_400L, "metric")

        val taken = repository().createUser("uid-1", data).exceptionOrNull()
        val exists = repository().createUser("uid-1", data).exceptionOrNull()

        assertEquals("USERNAME_TAKEN", taken?.toApiError()?.errorCode)
        assertEquals("USER_ALREADY_EXISTS", exists?.toApiError()?.errorCode)
    }

    // PATCH /api/users/{id}/personal-info

    @Test
    fun `el PATCH de la ficha manda el sistema de medida y la foto en multipart`() = runBlocking {
        respond(PATCH_OK)
        val photo = files.newFile("photo-1.jpg").apply { writeBytes(JPEG) }

        repository().updateProfile("uid-1", mapOf("measurementSystem" to "imperial"), photo, null).getOrThrow()

        val request = server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/api/users/uid-1/personal-info", request.path)
        assertEquals("Bearer token-falso", request.getHeader("Authorization"))
        val parts = request.parts()
        assertEquals(listOf("measurementSystem", "profilePic"), parts.map { it.name })
        assertEquals("imperial", parts[0].bytes.decodeToString())
        // multer solo acepta `image/*` (UPLOAD_NOT_IMAGE) y el servidor la guarda como profilePic.jpg.
        assertEquals("uid-1-profile.jpg", parts[1].filename)
        assertEquals("image/jpeg", parts[1].contentType)
        assertArrayEquals(JPEG, parts[1].bytes)
    }

    @Test
    fun `sin foto el PATCH solo lleva el sistema de medida`() = runBlocking {
        respond(PATCH_OK.replace("\"profilePic\":\"https://cdn.hitbosss.app/users/uid-1/photos/profilePic.jpg\"", "\"profilePic\":null"))

        repository().updateProfile("uid-1", mapOf("measurementSystem" to "metric"), null, null).getOrThrow()

        val parts = server.takeRequest().parts()
        assertEquals(listOf("measurementSystem"), parts.map { it.name })
        assertEquals("metric", parts.single().bytes.decodeToString())
        assertEquals(null, parts.single().filename)
    }

    @Test
    fun `quitar la foto manda removeProfilePic como texto y sin fichero`() = runBlocking {
        // API F6.15: `removeProfilePic=true` pone la foto a NULL; con fichero a la vez sería un 400 VALIDATION_ERROR.
        respond(PATCH_OK.replace("\"profilePic\":\"https://cdn.hitbosss.app/users/uid-1/photos/profilePic.jpg\"", "\"profilePic\":null"))

        repository().updateProfile("uid-1", mapOf("removeProfilePic" to "true"), null, null).getOrThrow()

        val parts = server.takeRequest().parts()
        assertEquals(listOf("removeProfilePic"), parts.map { it.name })
        assertEquals("true", parts.single().bytes.decodeToString())
        assertEquals(null, parts.single().filename)
    }

    @Test
    fun `un error del PATCH llega como fallo con su errorCode`() = runBlocking {
        respond("""{"error":"Internal server error","code":9000,"errorCode":"INTERNAL","requestId":"2b5e8c1f"}""", code = 500)
        respond("""{"error":"Payload too large","code":1005,"errorCode":"PAYLOAD_TOO_LARGE"}""", code = 413)
        val photo = files.newFile("photo-1.jpg").apply { writeBytes(JPEG) }

        val internal = repository().updateProfile("uid-1", mapOf("measurementSystem" to "metric"), photo, null)
        val tooLarge = repository().updateProfile("uid-1", mapOf("measurementSystem" to "metric"), photo, null)

        assertEquals("INTERNAL", internal.exceptionOrNull()?.toApiError()?.errorCode)
        assertEquals("PAYLOAD_TOO_LARGE", tooLarge.exceptionOrNull()?.toApiError()?.errorCode)
    }

    // DELETE /api/users/delete/{id} (Eliminar cuenta, SET-13.1). Solo aquí: contra el API local borraría la cuenta.

    @Test
    fun `eliminar la cuenta manda el DELETE con el token y acaba bien con success true`() = runBlocking {
        respond("""{"success":true}""")

        repository().deleteAccount("uid-1").getOrThrow()

        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/users/delete/uid-1", request.path)
        assertEquals("Bearer token-falso", request.getHeader("Authorization"))
    }

    @Test
    fun `un error al eliminar la cuenta llega como fallo con su errorCode`() = runBlocking {
        respond("""{"error":"Internal server error","code":9000,"errorCode":"INTERNAL","requestId":"2b5e8c1f"}""", code = 500)

        val result = repository().deleteAccount("uid-1")

        assertEquals("INTERNAL", result.exceptionOrNull()?.toApiError()?.errorCode)
    }

    // GET /v2/users/{id} (getUser): solo el género, para los umbrales de nivel de Ver Hit.

    @Test
    fun `el genero de un usuario sale de GET v2 users id`() = runBlocking {
        respond(OpenApiFixtures.read("getUser.200.laser.json"))

        val gender = repository().getUserGender("p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A").getOrThrow()

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/v2/users/p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A", request.path)
        assertEquals(Gender.Male, gender)
    }

    @Test
    fun `un genero que la app no conoce es null y un usuario que no existe es un fallo con su errorCode`() = runBlocking {
        respond(OpenApiFixtures.read("getUser.200.laser.json").replace("\"male\"", "\"other\""))
        respond(OpenApiFixtures.read("getUser.404.USER_NOT_FOUND.json"), code = 404)

        assertEquals(null, repository().getUserGender("u1").getOrThrow())
        assertEquals("USER_NOT_FOUND", repository().getUserGender("u2").exceptionOrNull()?.toApiError()?.errorCode)
    }

    // GET /v2/users/{id} (getUser): peso corporal y récords para Subir Hit.

    @Test
    fun `getUser pide el perfil en la unidad pedida con peso corporal y records`() = runBlocking {
        respond(OpenApiFixtures.read("getUser.200.laser.json"))

        val user = repository().getUser("p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A", MeasureSystem.Metric).getOrThrow()

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/v2/users/p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A?unit=metric", request.path)
        assertEquals(Weight(82.3, WeightUnit.Kg), user.weight)
        assertEquals(Weight(152.5, WeightUnit.Kg), user.bestIn(ExerciseId.Squat)?.total)
    }

    @Test
    fun `getUser con errores del API llega como fallo con su errorCode`() = runBlocking {
        respond(OpenApiFixtures.read("getUser.400.UNIT_INVALID.json"), code = 400)
        respond(OpenApiFixtures.read("getUser.404.USER_NOT_FOUND.json"), code = 404)
        respond(OpenApiFixtures.read("getUser.429.RATE_LIMITED.json"), code = 429)

        val codes = List(3) { repository().getUser("u1").exceptionOrNull()?.toApiError()?.errorCode }

        assertEquals(listOf("UNIT_INVALID", "USER_NOT_FOUND", "RATE_LIMITED"), codes)
        assertEquals("/api/v2/users/u1", server.takeRequest().path)
    }

    private companion object {
        /** La respuesta 200 de `openapi.yaml` (v1) con los campos que devuelve `updatePersonalInfo`. */
        const val PATCH_OK = """{"message":"Personal info updated successfully","updatedFields":["measurementSystem","profilePic"],""" +
            """"updatedAt":1763500000,"photoUrls":{"profilePic":"https://cdn.hitbosss.app/users/uid-1/photos/profilePic.jpg","coverPic":null}}"""

        /** Unos bytes cualquiera (cabecera de JPEG): el servidor falso no mira la imagen. */
        val JPEG = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10, 0x4A, 0x46, 0x49, 0x46)
    }
}
