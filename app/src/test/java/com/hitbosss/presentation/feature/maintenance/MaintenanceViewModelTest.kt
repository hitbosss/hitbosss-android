package com.hitbosss.presentation.feature.maintenance

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.hitbosss.BuildConfig
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.network.MaintenanceMonitor
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.core.upload.UploadNotifications
import com.hitbosss.core.upload.UploadScheduler
import com.hitbosss.domain.model.AppConfig
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.Maintenance
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.ConfigRepository
import com.hitbosss.testing.UploadTestKit
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.TimeZone

/**
 * Pantalla de mantenimiento (Login/Flujo 10.2): visible mientras el monitor lo diga; con la pantalla a la vista consulta
 * `GET /config` cada 60 s («solo mientras la pantalla está abierta»), «Reintentar» consulta ya, y al terminar recarga lo
 * abierto y relanza las subidas que esperaban. El repositorio falso hace lo que el de verdad: enciende o apaga el
 * monitor con cada respuesta. Al volver del segundo plano, esa consulta mira también la versión mínima (Login/Flujo
 * 10.1, F15.49).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class MaintenanceViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val monitor = MaintenanceMonitor()
    private val refresh = RefreshCoordinator()
    private var rankingReloads = 0
    private val resumed = mutableListOf<String>()
    private var uid: String? = UploadTestKit.UID

    /** `/config` de mentira: [until] mientras [on]; [fail] = sin red (no toca el monitor). */
    private inner class FakeConfig : ConfigRepository {
        var calls = 0
        var minimumVersion = "1.0.0"
        var on = true
        var until: Long? = null
        var fail = false
        override suspend fun getConfig(): Result<AppConfig> {
            calls++
            if (fail) return Result.failure(IOException("sin red"))
            if (on) monitor.enter(until) else monitor.exit()
            return Result.success(AppConfig(minimumVersion, if (on) Maintenance(until) else null))
        }
    }

    private val config = FakeConfig()

    private val auth = object : AuthRepository {
        override fun currentUser() = uid?.let { AuthUser(it, null, null, null) }
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no")
        override suspend fun sendPasswordReset(email: String) = error("no")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no")
        override fun signOut() = Unit
    }

    private lateinit var scheduler: UploadScheduler

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        val store = PendingHitStore(context)
        scheduler = object : UploadScheduler(
            WorkManager.getInstance(context),
            UploadTestKit.pipeline(store, "http://localhost:9/api/"),
            store,
            UploadNotifications(ApplicationProvider.getApplicationContext()),
        ) {
            override suspend fun resumeAfterMaintenance(uid: String): Int {
                resumed += uid
                return 0
            }
        }
        refresh.clearWithRanking { rankingReloads++ }
    }

    private val defaultZone = TimeZone.getDefault()

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        TimeZone.setDefault(defaultZone)
    }

    private val viewModels = mutableListOf<MaintenanceViewModel>()

    /** Reloj que se puede adelantar (la hora de vuelta se compara con él). */
    private var nowS = NOW_S
    private val clock = object : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId?): Clock = this
        override fun instant(): Instant = Instant.ofEpochSecond(nowS)
    }

    private fun viewModel() = MaintenanceViewModel(monitor, config, scheduler, auth, refresh, clock).also { viewModels += it }

    /**
     * `runTest` con el reloj virtual; al acabar se cancelan los ViewModels (si no, `runTest` seguiría avanzando el reloj
     * detrás de la consulta de cada 60 s, que no acaba nunca mientras dura el mantenimiento).
     */
    private fun test(body: suspend TestScope.() -> Unit): TestResult = runTest(dispatcher) {
        try {
            body()
        } finally {
            viewModels.forEach { it.viewModelScope.cancel() }
        }
    }

    @Test
    fun `sin mantenimiento no se ve ni consulta aunque este a la vista`() = test {
        val vm = viewModel()
        vm.onStart()
        advanceTimeBy(5 * 60_000)
        runCurrent()

        assertFalse(vm.state.value.visible)
        assertEquals(0, config.calls)
    }

    @Test
    fun `a la vista consulta cada 60 s mientras dure`() = test {
        monitor.enter(until = null)
        val vm = viewModel()
        vm.onStart()
        runCurrent()
        assertTrue(vm.state.value.visible)

        advanceTimeBy(59_000)
        runCurrent()
        assertEquals(0, config.calls)
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(1, config.calls)
        advanceTimeBy(60_000)
        runCurrent()
        assertEquals(2, config.calls)
        assertTrue(vm.state.value.visible)
    }

    @Test
    fun `sin red sigue en mantenimiento y vuelve a consultar a los 60 s`() = test {
        monitor.enter(until = null)
        config.fail = true
        val vm = viewModel()
        vm.onStart()
        advanceTimeBy(120_000)
        runCurrent()

        assertEquals(2, config.calls)
        assertTrue(vm.state.value.visible)
    }

    @Test
    fun `en segundo plano no consulta y al volver consulta enseguida`() = test {
        monitor.enter(until = null)
        val vm = viewModel()
        vm.onStart()
        runCurrent()
        vm.onStop()
        advanceTimeBy(10 * 60_000)
        runCurrent()
        assertEquals(0, config.calls)

        vm.onStart()
        runCurrent()

        assertEquals(1, config.calls)
    }

    @Test
    fun `Reintentar consulta ya y la cuenta de 60 s empieza de nuevo`() = test {
        monitor.enter(until = null)
        val vm = viewModel()
        vm.onStart()
        advanceTimeBy(30_000)
        runCurrent()

        vm.onRetry()
        runCurrent()
        assertEquals(1, config.calls)

        // A los 60 s del primer arranque ya no: a los 60 s del toque.
        advanceTimeBy(59_000)
        runCurrent()
        assertEquals(1, config.calls)
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(2, config.calls)
    }

    @Test
    fun `Reintentar sin mantenimiento no consulta`() = test {
        val vm = viewModel()
        vm.onStart()
        vm.onRetry()
        runCurrent()

        assertEquals(0, config.calls)
    }

    @Test
    fun `al acabar se quita, recarga lo abierto, relanza las subidas y deja de consultar`() = test {
        monitor.enter(until = null)
        val vm = viewModel()
        vm.onStart()
        runCurrent()
        config.on = false

        vm.onRetry()
        runCurrent()

        assertFalse(vm.state.value.visible)
        assertNull(monitor.state.value)
        assertEquals(1, rankingReloads)
        assertEquals(listOf(UploadTestKit.UID), resumed)
        advanceTimeBy(5 * 60_000)
        runCurrent()
        assertEquals(1, config.calls)
    }

    @Test
    fun `si acaba sin sesion recarga pero no relanza subidas`() = test {
        uid = null
        monitor.enter(until = null)
        viewModel()
        runCurrent()

        monitor.exit()
        runCurrent()

        assertEquals(1, rankingReloads)
        assertTrue(resumed.isEmpty())
    }

    @Test
    fun `la hora de vuelta solo si aun no ha pasado`() = test {
        val vm = viewModel()
        monitor.enter(until = NOW_S + 3_600)
        runCurrent()
        assertEquals(NOW_S + 3_600, vm.state.value.returnAt)

        monitor.enter(until = NOW_S - 60)
        runCurrent()
        assertTrue(vm.state.value.visible)
        assertNull(vm.state.value.returnAt)

        monitor.enter(until = null)
        runCurrent()
        assertNull(vm.state.value.returnAt)
    }

    @Test
    fun `la hora de vuelta se deja de mostrar en la consulta siguiente a que pase`() = test {
        config.until = NOW_S + 90
        monitor.enter(until = NOW_S + 90)
        val vm = viewModel()
        vm.onStart()
        runCurrent()
        assertEquals(NOW_S + 90, vm.state.value.returnAt)

        nowS = NOW_S + 120
        advanceTimeBy(60_000)
        runCurrent()

        assertEquals(1, config.calls)
        assertTrue(vm.state.value.visible)
        assertNull(vm.state.value.returnAt)
    }

    // El día de la vuelta (F15.16b): se cuenta en la zona del sistema, no en UTC.

    /** Un instante en hora de Madrid (UTC+1 en invierno: el día local no es el de UTC cerca de medianoche). */
    private fun madrid(day: Int, hour: Int, minute: Int = 0): Long =
        ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, MADRID).toEpochSecond()

    private fun TestScope.returnDayFor(now: Long, until: Long): ReturnDay? {
        TimeZone.setDefault(TimeZone.getTimeZone(MADRID))
        nowS = now
        val vm = viewModel()
        monitor.enter(until = until)
        runCurrent()
        assertEquals(until, vm.state.value.returnAt)
        return vm.state.value.returnDay
    }

    @Test
    fun `vuelta hoy`() = test {
        assertEquals(ReturnDay.Today, returnDayFor(now = madrid(1, 10), until = madrid(1, 18)))
    }

    @Test
    fun `vuelta manana`() = test {
        assertEquals(ReturnDay.Tomorrow, returnDayFor(now = madrid(1, 10), until = madrid(2, 18)))
    }

    @Test
    fun `vuelta dentro de 3 dias`() = test {
        assertEquals(ReturnDay.Later, returnDayFor(now = madrid(1, 10), until = madrid(4, 18)))
    }

    @Test
    fun `sin hora de vuelta no hay dia`() = test {
        val vm = viewModel()
        monitor.enter(until = null)
        runCurrent()
        assertNull(vm.state.value.returnDay)
    }

    @Test
    fun `cruce de medianoche - en hora local es manana aunque en UTC sea el mismo dia`() = test {
        // 23:30 y 00:30 de Madrid = 22:30 y 23:30 UTC del día 1.
        assertEquals(ReturnDay.Tomorrow, returnDayFor(now = madrid(1, 23, 30), until = madrid(2, 0, 30)))
    }

    @Test
    fun `cruce de medianoche - al pasar las 00 la consulta siguiente dice hoy`() = test {
        TimeZone.setDefault(TimeZone.getTimeZone(MADRID))
        nowS = madrid(1, 23, 59)
        val until = madrid(2, 0, 30)
        config.until = until
        monitor.enter(until = until)
        val vm = viewModel()
        vm.onStart()
        runCurrent()
        assertEquals(ReturnDay.Tomorrow, vm.state.value.returnDay)

        nowS = madrid(2, 0, 0) + 30
        advanceTimeBy(60_000)
        runCurrent()

        assertEquals(1, config.calls)
        assertEquals(until, vm.state.value.returnAt)
        assertEquals(ReturnDay.Today, vm.state.value.returnDay)
    }

    // Versión mínima al volver del segundo plano (10.1, F15.49)

    /** Sin mantenimiento: arranque (lo mira el splash), segundo plano y vuelta; devuelve las consultas de la vuelta. */
    private suspend fun TestScope.backFromBackground(vm: MaintenanceViewModel): Int {
        vm.onStart()
        runCurrent()
        vm.onStop()
        advanceTimeBy(10 * 60_000)
        runCurrent()
        val before = config.calls
        vm.onStart()
        runCurrent()
        return config.calls - before
    }

    @Test
    fun `al volver con una version inferior a la minima pide la actualizacion obligatoria`() = test {
        config.on = false
        config.minimumVersion = "999.0.0"
        val vm = viewModel()
        vm.onStart()
        runCurrent()
        assertFalse(vm.forceUpdate.value)
        assertEquals(0, config.calls)

        assertEquals(1, backFromBackground(vm))
        assertTrue(vm.forceUpdate.value)
        assertFalse(vm.state.value.visible)
    }

    @Test
    fun `al volver con la version minima igual a la instalada no pasa nada`() = test {
        config.on = false
        config.minimumVersion = BuildConfig.VERSION_NAME
        val vm = viewModel()

        assertEquals(1, backFromBackground(vm))
        assertFalse(vm.forceUpdate.value)
    }

    @Test
    fun `al volver con una version superior a la minima no pasa nada`() = test {
        config.on = false
        config.minimumVersion = "0.0.1"
        val vm = viewModel()

        assertEquals(1, backFromBackground(vm))
        assertFalse(vm.forceUpdate.value)
    }

    @Test
    fun `al volver sin red no bloquea`() = test {
        config.on = false
        config.fail = true
        config.minimumVersion = "999.0.0"
        val vm = viewModel()

        assertEquals(1, backFromBackground(vm))
        assertFalse(vm.forceUpdate.value)
        assertFalse(vm.state.value.visible)
    }

    @Test
    fun `al volver con mantenimiento una sola consulta sirve para las dos cosas`() = test {
        monitor.enter(until = null)
        config.minimumVersion = "999.0.0"
        val vm = viewModel()

        assertEquals(1, backFromBackground(vm))
        assertTrue(vm.forceUpdate.value)
        assertTrue(vm.state.value.visible)
    }

    @Test
    fun `al volver la respuesta enciende el mantenimiento si el API ha entrado en el`() = test {
        config.on = false
        val vm = viewModel()
        vm.onStart()
        runCurrent()
        vm.onStop()
        config.on = true
        vm.onStart()
        runCurrent()

        assertEquals(1, config.calls)
        assertTrue(vm.state.value.visible)
        assertFalse(vm.forceUpdate.value)
    }

    private companion object {
        const val NOW_S = 1_800_000_000L
        val MADRID: ZoneId = ZoneId.of("Europe/Madrid")
    }
}
