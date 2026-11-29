package com.hitbosss.presentation.feature.launch

import com.hitbosss.core.SessionEvents
import com.hitbosss.core.network.MaintenanceMonitor
import com.hitbosss.domain.model.AppConfig
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.LoginResult
import com.hitbosss.domain.model.WhatsNew
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.ConfigRepository
import com.hitbosss.domain.repository.LoginRepository
import com.hitbosss.domain.repository.WhatsNewRepository
import com.hitbosss.domain.usecase.CheckMinimumVersionUseCase
import com.hitbosss.domain.usecase.GetCurrentUserUseCase
import com.hitbosss.presentation.navigation.ExpiredSession
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Decisión del arranque (login.md ANI-SPL «Datos»): versión mínima → sesión → `GET /login`, con el flujo crítico de la
 * doble capa de auth (si `/login` falla no se manda a la ficha), Acceso sin conexión sin sesión ni respuesta del API
 * (LOG-01.A) y la animación de entrada una vez por proceso. La versión mínima en sí, en `CheckMinimumVersionUseCaseTest`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LaunchViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeConfig(var result: Result<AppConfig> = Result.success(AppConfig("0.0.1"))) : ConfigRepository {
        var calls = 0
        var gate: CompletableDeferred<Unit>? = null
        override suspend fun getConfig(): Result<AppConfig> {
            calls++
            gate?.await()
            return result
        }
    }

    private class FakeLogin(var result: Result<LoginResult>) : LoginRepository {
        var calls = 0
        var gate: CompletableDeferred<Unit>? = null
        override suspend fun checkUserExists(): Result<LoginResult> {
            calls++
            gate?.await()
            return result
        }
    }

    private class FakeAuth(var user: AuthUser?) : AuthRepository {
        var calls = 0
        override fun currentUser(): AuthUser? {
            calls++
            return user
        }
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun sendPasswordReset(email: String) = error("no usado")
        override suspend fun confirmPasswordReset(code: String, newPassword: String) = error("no usado")
        override suspend fun verifyPasswordResetCode(code: String) = error("no usado")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no usado")
        var signOuts = 0
        override fun signOut() {
            signOuts++
        }
    }

    private class FakeWhatsNew : WhatsNewRepository {
        var recorded = 0
        override fun recordInstall() {
            recorded++
        }
        override fun pending(): WhatsNew? = null
        override fun markSeen() = Unit
    }

    private val user = AuthUser(uid = "u1", email = "tester@example.com", displayName = null, photoUrl = null)
    private val registered = Result.success(LoginResult(isUserInApi = true, measurementSystem = "metric"))
    private val unregistered = Result.success(LoginResult(isUserInApi = false, measurementSystem = null))

    private val config = FakeConfig()
    private val login = FakeLogin(registered)
    private val auth = FakeAuth(user)
    private val events = SessionEvents()
    private val whatsNew = FakeWhatsNew()
    private val maintenance = MaintenanceMonitor()

    private fun viewModel(gate: SplashIntroGate = SplashIntroGate()) =
        LaunchViewModel(
            CheckMinimumVersionUseCase(config),
            login,
            GetCurrentUserUseCase(auth),
            auth,
            maintenance,
            events,
            gate,
            whatsNew,
        )

    /**
     * B16: cada arranque pide fijar la instalación (el repositorio solo la escribe la primera vez), vaya a donde vaya
     * (también sin sesión o con la actualización obligatoria): así una instalación nueva que se actualiza antes de
     * llegar al Ranking sigue contando como nueva.
     */
    @Test
    fun `el arranque fija la instalacion para las novedades vaya a donde vaya`() = runTest(dispatcher) {
        auth.user = null
        config.result = Result.success(AppConfig("99.0.0"))
        viewModel()
        advanceUntilIdle()
        assertEquals(1, whatsNew.recorded)

        viewModel()
        assertEquals(2, whatsNew.recorded)
    }

    @Test
    fun `mientras decide el destino es LOADING`() = runTest(dispatcher) {
        config.gate = CompletableDeferred()
        val vm = viewModel()

        runCurrent()

        assertEquals(LaunchTarget.LOADING, vm.target.value)
        config.gate!!.complete(Unit)
        advanceUntilIdle()
        assertEquals(LaunchTarget.MAIN, vm.target.value)
    }

    @Test
    fun `sin sesion de Firebase va al acceso sin preguntar a la API`() = runTest(dispatcher) {
        auth.user = null
        val vm = viewModel()

        advanceUntilIdle()

        assertEquals(LaunchTarget.ACCESS, vm.target.value)
        assertEquals(0, login.calls)
    }

    @Test
    fun `con sesion y registrado en la API entra en la app`() = runTest(dispatcher) {
        val vm = viewModel()

        advanceUntilIdle()

        assertEquals(LaunchTarget.MAIN, vm.target.value)
        assertEquals(1, login.calls)
    }

    @Test
    fun `con sesion y sin registro en la API va a la ficha`() = runTest(dispatcher) {
        login.result = unregistered
        val vm = viewModel()

        advanceUntilIdle()

        assertEquals(LaunchTarget.COMPLETE_PROFILE, vm.target.value)
    }

    @Test
    fun `si GET login falla no se asume que no esta registrado y entra en la app`() = runTest(dispatcher) {
        login.result = Result.failure(IOException("sin red"))
        val vm = viewModel()

        advanceUntilIdle()

        assertEquals(LaunchTarget.MAIN, vm.target.value)
        assertEquals(1, login.calls)
    }

    /**
     * Login/Flujo 10.4: `GET /login` con 401 tras no poder renovar el token (el `TokenAuthenticator` avisa con
     * [SessionEvents.expired] antes de devolver el 401): directo a Iniciar sesión con el correo, y la sesión cerrada.
     */
    @Test
    fun `si la sesion caduca al pedir GET login va a iniciar sesion con el correo y cierra la sesion`() =
        runTest(dispatcher) {
            login.gate = CompletableDeferred()
            login.result = Result.failure(HttpException(Response.error<Any>(401, "{}".toResponseBody())))
            val vm = viewModel()
            runCurrent()

            events.sessionExpired()
            login.gate!!.complete(Unit)
            advanceUntilIdle()

            assertEquals(LaunchTarget.SIGN_IN_EXPIRED, vm.target.value)
            assertEquals(ExpiredSession(uid = "u1", email = "tester@example.com", google = false), vm.expiredSession)
            assertEquals(1, auth.signOuts)
        }

    @Test
    fun `con una cuenta de google el aviso lo dice`() = runTest(dispatcher) {
        auth.user = user.copy(google = true)
        login.gate = CompletableDeferred()
        login.result = Result.failure(HttpException(Response.error<Any>(401, "{}".toResponseBody())))
        val vm = viewModel()
        runCurrent()

        events.sessionExpired()
        login.gate!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(LaunchTarget.SIGN_IN_EXPIRED, vm.target.value)
        assertTrue(vm.expiredSession!!.google)
    }

    /** Flujo crítico: un fallo de `/login` que no es la sesión caducada sigue dejando entrar (ni ficha ni login). */
    @Test
    fun `un fallo de GET login sin sesion caducada entra en la app y no cierra la sesion`() = runTest(dispatcher) {
        login.result = Result.failure(HttpException(Response.error<Any>(401, "{}".toResponseBody())))
        val vm = viewModel()

        advanceUntilIdle()

        assertEquals(LaunchTarget.MAIN, vm.target.value)
        assertEquals(null, vm.expiredSession)
        assertEquals(0, auth.signOuts)
    }

    @Test
    fun `con una version menor que la minima va a actualizar sin mirar la sesion`() = runTest(dispatcher) {
        config.result = Result.success(AppConfig(minimumVersion = "999.0.0"))
        val vm = viewModel()

        advanceUntilIdle()

        assertEquals(LaunchTarget.FORCE_UPDATE, vm.target.value)
        assertEquals(0, auth.calls)
        assertEquals(0, login.calls)
    }

    @Test
    fun `si GET config falla no bloquea y sigue con la sesion`() = runTest(dispatcher) {
        config.result = Result.failure(IOException("sin red"))
        val vm = viewModel()

        advanceUntilIdle()

        assertEquals(LaunchTarget.MAIN, vm.target.value)
        assertEquals(1, config.calls)
    }

    @Test
    fun `sin sesion y sin respuesta de GET config va al acceso sin conexion (LOG-01A)`() = runTest(dispatcher) {
        config.result = Result.failure(IOException("sin red"))
        auth.user = null
        val vm = viewModel()

        advanceUntilIdle()

        assertEquals(LaunchTarget.ACCESS_OFFLINE, vm.target.value)
    }

    @Test
    fun `sin sesion y con un error con respuesta de GET config va al acceso (no bloquea)`() = runTest(dispatcher) {
        val body = """{"error":"Internal","errorCode":"INTERNAL"}""".toResponseBody()
        config.result = Result.failure(HttpException(Response.error<Any>(500, body)))
        auth.user = null
        val vm = viewModel()

        advanceUntilIdle()

        assertEquals(LaunchTarget.ACCESS, vm.target.value)
    }

    @Test
    fun `sin sesion y con GET config sin contestar en 4 s va al acceso sin conexion`() = runTest(dispatcher) {
        config.gate = CompletableDeferred()
        auth.user = null
        val vm = viewModel()

        advanceTimeBy(CheckMinimumVersionUseCase.TIMEOUT.inWholeMilliseconds + 100)

        assertEquals(LaunchTarget.ACCESS_OFFLINE, vm.target.value)
    }

    @Test
    fun `si GET config no contesta en 4 s no bloquea y sigue con la sesion`() = runTest(dispatcher) {
        config.gate = CompletableDeferred()
        val vm = viewModel()

        advanceTimeBy(CheckMinimumVersionUseCase.TIMEOUT.inWholeMilliseconds - 100)
        assertEquals(LaunchTarget.LOADING, vm.target.value)
        advanceTimeBy(200)
        advanceUntilIdle()

        assertEquals(LaunchTarget.MAIN, vm.target.value)
        assertEquals(1, login.calls)
    }

    @Test
    fun `si GET login no contesta en 6 s entra en la app y nunca va a la ficha`() = runTest(dispatcher) {
        login.result = unregistered
        login.gate = CompletableDeferred()
        val vm = viewModel()

        advanceTimeBy(LaunchViewModel.LOGIN_TIMEOUT.inWholeMilliseconds - 100)
        assertEquals(LaunchTarget.LOADING, vm.target.value)
        advanceTimeBy(200)

        assertEquals(LaunchTarget.MAIN, vm.target.value)
        // La respuesta tardía no cambia nada: la llamada se canceló al pasar el tope.
        login.gate!!.complete(Unit)
        advanceUntilIdle()
        assertEquals(LaunchTarget.MAIN, vm.target.value)
    }

    @Test
    fun `con el API colgado decide en 10 s como mucho`() = runTest(dispatcher) {
        config.gate = CompletableDeferred()
        login.gate = CompletableDeferred()
        val vm = viewModel()

        advanceTimeBy(9_900)
        assertEquals(LaunchTarget.LOADING, vm.target.value)
        advanceTimeBy(200)

        assertEquals(LaunchTarget.MAIN, vm.target.value)
    }

    // ── Mantenimiento (Login/Flujo 10.2): `/config` lo anuncia (el repositorio enciende el monitor) ──────────────

    @Test
    fun `con el API en mantenimiento espera en el splash y al acabar decide de nuevo y entra`() = runTest(dispatcher) {
        maintenance.enter(until = null)
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(LaunchTarget.LOADING, vm.target.value)
        assertEquals(1, config.calls)
        assertEquals(0, login.calls)

        maintenance.exit()
        advanceUntilIdle()

        assertEquals(LaunchTarget.MAIN, vm.target.value)
        assertEquals(2, config.calls)
        assertEquals(1, login.calls)
    }

    @Test
    fun `un 503 MAINTENANCE en GET login no deja entrar ni manda a la ficha y al acabar vuelve a preguntar`() =
        runTest(dispatcher) {
            login.result = Result.failure(HttpException(Response.error<Any>(503, MAINTENANCE_BODY.toResponseBody())))
            login.gate = CompletableDeferred()
            val vm = viewModel()
            runCurrent()
            // El interceptor lo ve mientras `/login` contesta.
            maintenance.enter(until = 1900000000)
            login.gate!!.complete(Unit)
            advanceUntilIdle()

            assertEquals(LaunchTarget.LOADING, vm.target.value)
            assertEquals(0, auth.signOuts)

            login.gate = null
            login.result = unregistered
            maintenance.exit()
            advanceUntilIdle()

            assertEquals(LaunchTarget.COMPLETE_PROFILE, vm.target.value)
            assertEquals(2, login.calls)
        }

    @Test
    fun `sin sesion y con el API en mantenimiento no va al acceso hasta que acaba`() = runTest(dispatcher) {
        auth.user = null
        maintenance.enter(until = null)
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(LaunchTarget.LOADING, vm.target.value)

        maintenance.exit()
        advanceUntilIdle()

        assertEquals(LaunchTarget.ACCESS, vm.target.value)
    }

    @Test
    fun `la actualizacion obligatoria va antes que el mantenimiento`() = runTest(dispatcher) {
        config.result = Result.success(AppConfig("99.0.0"))
        maintenance.enter(until = null)
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(LaunchTarget.FORCE_UPDATE, vm.target.value)
    }

    @Test
    fun `la animacion de entrada se pide una vez por proceso`() = runTest(dispatcher) {
        val gate = SplashIntroGate()
        val first = viewModel(gate)

        assertTrue(first.takeIntro())
        // La actividad recreada a mitad (mismo ViewModel) ya no la repite.
        assertFalse(first.takeIntro())
        // Otra apertura con el proceso vivo (ViewModel nuevo, mismo proceso), tampoco.
        assertFalse(viewModel(gate).takeIntro())
        advanceUntilIdle()
    }

    private companion object {
        /** `components/examples/MAINTENANCE` del OpenAPI v2 (hitbosss-api F6.16). */
        const val MAINTENANCE_BODY = """{"error":"The service is under maintenance, please try again later.",""" +
            """"code":9001,"errorCode":"MAINTENANCE","requestId":"3e9a0b6c","details":{"until":1900000000}}"""
    }
}
