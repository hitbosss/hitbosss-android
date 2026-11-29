package com.hitbosss.data.repository

import com.hitbosss.core.network.MaintenanceInterceptor
import com.hitbosss.core.network.MaintenanceMonitor
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.MeasureSystemStore
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.RefreshReason
import com.hitbosss.core.SessionEvents
import com.hitbosss.core.di.NetworkModule
import com.hitbosss.core.network.AuthInterceptor
import com.hitbosss.core.network.TokenAuthenticator
import com.hitbosss.core.network.TokenRefresh
import com.hitbosss.data.remote.HitbosssApi
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.testing.MutableClock
import com.hitbosss.testing.OpenApiFixtures
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.Retrofit

/**
 * Caché corta de `GET /v2/users/{id}` (F12.2), compartida por [UserRepositoryImpl] y [ProfileRepositoryImpl] contra
 * MockWebServer: Ver Hit (género) → Ver perfil = 1 llamada; tras invalidar el perfil, caducar o cambiar de sesión, 2.
 * Robolectric por `toApiError()` de los repositorios (usa `android.util.Log`).
 */
@RunWith(AndroidJUnit4::class)
class UserCacheTest {

    private val server = MockWebServer()
    private val refresh = RefreshCoordinator()
    private val measureSystems = MeasureSystemStore(refresh)
    private val clock = MutableClock()
    private lateinit var users: UserRepositoryImpl
    private lateinit var profiles: ProfileRepositoryImpl

    @Before
    fun setUp() {
        server.start()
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
        val baseUrl = server.url("/api/").toString()
        val apiV2 = NetworkModule.hitbosssApiV2(apiBaseUrl = baseUrl, json = json, client = client)
        val cache = UserCache(apiV2, measureSystems, refresh, clock)
        users = UserRepositoryImpl(api, cache, measureSystems)
        profiles = ProfileRepositoryImpl(apiV2, cache)
    }

    @After
    fun tearDown() = server.shutdown()

    private fun enqueueUsers(n: Int) = repeat(n) {
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody(OpenApiFixtures.read("getUser.200.laser.json")),
        )
    }

    @Test
    fun `ver hit y luego ver perfil piden la ficha una vez`() = runBlocking {
        enqueueUsers(2)

        assertEquals(Gender.Male, users.getUserGender(ID).getOrThrow())
        val user = profiles.getUser(ID).getOrThrow()

        assertEquals(1, server.requestCount)
        assertEquals(ID, user.ref.id)
    }

    @Test
    fun `sin unidad cuenta como la de la sesion y con otra unidad es otra llamada`() = runBlocking {
        enqueueUsers(2)
        measureSystems.update(MeasureSystem.Metric)

        profiles.getUser(ID)
        users.getUser(ID, MeasureSystem.Metric)
        assertEquals(1, server.requestCount)
        profiles.getUser(ID, MeasureSystem.Imperial)

        assertEquals(2, server.requestCount)
    }

    @Test
    fun `tras invalidar el perfil se vuelve a pedir`() = runBlocking {
        enqueueUsers(5)

        profiles.getUser(ID)
        refresh.invalidateProfile(RefreshReason.Body)
        profiles.getUser(ID)
        refresh.onHitUploaded()
        profiles.getUser(ID)
        refresh.onUnitsChanged()
        profiles.getUser(ID)
        refresh.onTrainingsChanged()
        profiles.getUser(ID)

        assertEquals(5, server.requestCount)
    }

    @Test
    fun `tras caducar se vuelve a pedir`() = runBlocking {
        enqueueUsers(2)

        profiles.getUser(ID)
        clock.advance(UserCache.TTL_MS - 1)
        users.getUserGender(ID)
        assertEquals(1, server.requestCount)
        clock.advance(1)
        users.getUserGender(ID)

        assertEquals(2, server.requestCount)
    }

    @Test
    fun `al cambiar de sesion, al tirar o al editar la ficha no queda nada`() = runBlocking {
        enqueueUsers(3)
        server.enqueue(MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(PATCH))
        enqueueUsers(1)

        profiles.getUser(ID)
        refresh.onSessionChanged()
        profiles.getUser(ID)
        profiles.forgetCachedUsers()
        profiles.getUser(ID)
        assertTrue(users.updateProfile(ID, mapOf("description" to "x"), null, null).isSuccess)
        profiles.getUser(ID)

        // 4 fichas + el PATCH.
        assertEquals(5, server.requestCount)
    }

    @Test
    fun `cambiar de sesion olvida el sistema de medida`() {
        measureSystems.update(MeasureSystem.Imperial)
        refresh.onSessionChanged()
        assertEquals(null, measureSystems.current)
    }

    private companion object {
        const val ID = "p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A"

        /** La respuesta 200 de `openapi.yaml` (v1) de `updatePersonalInfo`. */
        const val PATCH =
            """{"message":"Personal info updated successfully","updatedFields":["description"],"updatedAt":1763500000}"""
    }
}
