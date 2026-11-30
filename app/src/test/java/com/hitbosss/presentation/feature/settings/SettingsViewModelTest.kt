package com.hitbosss.presentation.feature.settings

import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.hitbosss.core.MeasureSystemStore
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.upload.PendingHitState
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.core.upload.UploadNotifications
import com.hitbosss.core.upload.UploadScheduler
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.model.ThemeMode
import com.hitbosss.domain.repository.UserRepository
import com.hitbosss.testing.UploadTestKit
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Ajustes (F8.1, SET-00.1/03.1/04.1/04.2/12.1/13.1): sistema de medida (lectura, hoja, confirmación, guardado con
 * `measurementSystem` y `unit`, vuelta atrás y «Reintentar» si falla, recarga de lo que depende de la unidad), Badge de
 * Hits pendientes, idioma, hojas de Soporte, Feedback y Compartir app (F8.4), cerrar sesión (conserva los pendientes) y
 * eliminar cuenta (borra los pendientes locales de la cuenta y sus trabajos, lo recordado de ella y la sesión; si falla,
 * todo sigue y «Reintentar» repite sin preguntar).
 *
 * Almacén y scheduler reales (Robolectric y WorkManager de pruebas; el servidor de la subida nunca se llama).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class SettingsViewModelTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val store = PendingHitStore(context)
    private val api = MockWebServer()
    private lateinit var workManager: WorkManager
    private val scheduler by lazy { UploadScheduler(workManager, UploadTestKit.pipeline(store, api.url("/api/").toString()), store, UploadNotifications(ApplicationProvider.getApplicationContext())) }
    private val auth = SettingsFakeAuth(UploadTestKit.UID)
    private val users = SettingsFakeUsers()
    private val terms = SettingsFakeTerms(UploadTestKit.UID, OTHER)
    private val refresh = RefreshCoordinator()
    private val measureSystems = MeasureSystemStore(refresh)
    private val themes = SettingsFakeThemes()
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val jobs = mutableListOf<Job>()
    private val viewModels = CopyOnWriteArrayList<SettingsViewModel>()
    private val refreshed = CopyOnWriteArrayList<String>()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        api.start()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        workManager = WorkManager.getInstance(context)
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
        jobs += scope.launch { refresh.ranking.collect { refreshed += "ranking:$it" } }
        jobs += scope.launch { refresh.profile.collect { refreshed += "profile:$it" } }
        jobs += scope.launch { refresh.metrics.collect { refreshed += "metrics" } }
    }

    @After
    fun tearDown() {
        jobs.forEach { it.cancel() }
        runBlocking { withTimeout(TIMEOUT_MS) { viewModels.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() } } }
        Dispatchers.resetMain()
        WorkManagerTestInitHelper.closeWorkDatabase()
        api.shutdown()
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
    }

    private fun stored(id: String, state: PendingHitState, owner: String = UploadTestKit.UID) {
        val hit = UploadTestKit.prepared(state).copy(clientHitId = id, uid = owner)
        store.create(hit, File(context.cacheDir, "v-$id.mp4").apply { writeBytes(ByteArray(16)) })
    }

    private fun viewModel(): Pair<SettingsViewModel, MutableList<SettingsEvent>> {
        val vm = SettingsViewModel(auth, users, terms, store, scheduler, refresh, measureSystems, themes)
        viewModels += vm
        val events = CopyOnWriteArrayList<SettingsEvent>()
        jobs += scope.launch { vm.events.collect { events += it } }
        return vm to events
    }

    private fun SettingsViewModel.awaitState(predicate: (SettingsUiState) -> Boolean): SettingsUiState =
        runBlocking { withTimeout(TIMEOUT_MS) { state.first(predicate) } }

    private fun awaitTrue(condition: () -> Boolean) = runBlocking {
        withTimeout(TIMEOUT_MS) { while (!condition()) delay(10) }
    }

    // ── Carga ─────────────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `lee el sistema de medida y cuenta los Hits pendientes de la cuenta que esperan al usuario`() {
        users.system = "imperial"
        stored("borrador", PendingHitState.Draft)
        stored("fallido", PendingHitState.Failed)
        stored("cancelado", PendingHitState.Cancelled)
        stored("subiendo", PendingHitState.Uploading)
        stored("ajeno", PendingHitState.Failed, owner = OTHER)

        val (vm, _) = viewModel()
        val state = vm.awaitState { it.pendingHits == 3 }

        assertEquals(MeasureSystem.Imperial, state.system)
        assertTrue(state.versionName.isNotBlank())
        assertNull(state.dialog)
    }

    @Test
    fun `el Badge sigue al almacen y sin lectura del sistema la fila va sin valor`() {
        users.personalInfoFails = true
        val (vm, _) = viewModel()
        assertEquals(0, vm.state.value.pendingHits)
        assertNull(vm.state.value.system)

        stored("nuevo", PendingHitState.NeedsAction)

        assertEquals(1, vm.awaitState { it.pendingHits == 1 }.pendingHits)
        assertNull(vm.state.value.system)
    }

    // ── Sistema de medida ─────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `tocar el sistema activo cierra la hoja sin preguntar`() {
        val (vm, _) = viewModel()
        vm.awaitState { it.system == MeasureSystem.Metric }

        vm.onAction(SettingsAction.OpenMeasureSheet)
        assertTrue(vm.state.value.measureSheet)
        assertEquals(MeasureSystem.Metric, vm.state.value.sheetSelection)
        vm.onAction(SettingsAction.SelectSystem(MeasureSystem.Metric))

        assertFalse(vm.state.value.measureSheet)
        assertNull(vm.state.value.dialog)
        assertTrue(users.patches.isEmpty())
    }

    @Test
    fun `elegir el otro pide confirmacion y Cancelar no cambia nada`() {
        val (vm, _) = viewModel()
        vm.awaitState { it.system == MeasureSystem.Metric }

        vm.onAction(SettingsAction.OpenMeasureSheet)
        vm.onAction(SettingsAction.SelectSystem(MeasureSystem.Imperial))

        assertFalse(vm.state.value.measureSheet)
        assertEquals(SettingsDialog.ConfirmSystem(MeasureSystem.Imperial), vm.state.value.dialog)
        assertEquals(MeasureSystem.Imperial, vm.state.value.sheetSelection)
        assertEquals(MeasureSystem.Metric, vm.state.value.system)

        vm.onAction(SettingsAction.DismissDialog)

        assertNull(vm.state.value.dialog)
        assertEquals(MeasureSystem.Metric, vm.state.value.system)
        assertTrue(users.patches.isEmpty())
    }

    @Test
    fun `Cambiar aplica al momento, guarda measurementSystem y unit y recarga ranking, perfil y metricas`() {
        val (vm, events) = viewModel()
        vm.awaitState { it.system == MeasureSystem.Metric }

        vm.onAction(SettingsAction.OpenMeasureSheet)
        vm.onAction(SettingsAction.SelectSystem(MeasureSystem.Imperial))
        vm.onAction(SettingsAction.ConfirmSystem)

        assertEquals(MeasureSystem.Imperial, vm.state.value.system)
        assertNull(vm.state.value.dialog)
        assertEquals(listOf(mapOf("measurementSystem" to "imperial", "unit" to "imperial")), users.patches.toList())
        awaitTrue { refreshed.size == 3 }
        assertEquals(setOf("ranking:Units", "profile:Units", "metrics"), refreshed.toSet())
        assertTrue(events.isEmpty())
    }

    @Test
    fun `con el sistema de la sesion no lee personal-info`() {
        measureSystems.update(MeasureSystem.Imperial)
        val (vm, _) = viewModel()

        assertEquals(MeasureSystem.Imperial, vm.state.value.system)
        assertEquals(0, users.personalInfoReads.get())
    }

    @Test
    fun `guardar el sistema lo deja en la sesion antes de avisar`() {
        measureSystems.update(MeasureSystem.Metric)
        var seenOnSignal: MeasureSystem? = null
        jobs += scope.launch { refresh.ranking.collect { seenOnSignal = measureSystems.current } }
        val (vm, _) = viewModel()

        vm.onAction(SettingsAction.SelectSystem(MeasureSystem.Imperial))
        vm.onAction(SettingsAction.ConfirmSystem)

        awaitTrue { seenOnSignal != null }
        assertEquals(MeasureSystem.Imperial, seenOnSignal)
        assertEquals(MeasureSystem.Imperial, measureSystems.current)
    }

    @Test
    fun `con el sistema en la sesion guardar otro da una sola tanda de avisos`() {
        measureSystems.update(MeasureSystem.Metric)
        val (vm, _) = viewModel()

        vm.onAction(SettingsAction.SelectSystem(MeasureSystem.Imperial))
        vm.onAction(SettingsAction.ConfirmSystem)

        awaitTrue { refreshed.size >= 3 }
        runBlocking { delay(200) }
        assertEquals(listOf("ranking:Units", "profile:Units", "metrics"), refreshed.toList())
    }

    @Test
    fun `si no se puede guardar el sistema la sesion sigue con el anterior`() {
        measureSystems.update(MeasureSystem.Metric)
        users.patchFails = true
        val (vm, events) = viewModel()

        vm.onAction(SettingsAction.SelectSystem(MeasureSystem.Imperial))
        vm.onAction(SettingsAction.ConfirmSystem)

        awaitTrue { events.isNotEmpty() }
        assertEquals(MeasureSystem.Metric, measureSystems.current)
    }

    @Test
    fun `si no se puede guardar vuelve al anterior, avisa y Reintentar guarda sin preguntar`() {
        users.patchFails = true
        val (vm, events) = viewModel()
        vm.awaitState { it.system == MeasureSystem.Metric }

        vm.onAction(SettingsAction.SelectSystem(MeasureSystem.Imperial))
        vm.onAction(SettingsAction.ConfirmSystem)

        assertEquals(MeasureSystem.Metric, vm.awaitState { it.system == MeasureSystem.Metric }.system)
        assertEquals(listOf<SettingsEvent>(SettingsEvent.SystemFailed(MeasureSystem.Imperial)), events.toList())
        assertTrue(refreshed.isEmpty())

        users.patchFails = false
        vm.onAction(SettingsAction.RetrySystem(MeasureSystem.Imperial))

        assertNull(vm.state.value.dialog)
        assertEquals(MeasureSystem.Imperial, vm.state.value.system)
        assertEquals(2, users.patches.size)
        awaitTrue { refreshed.size == 3 }
    }

    @Test
    fun `una lectura del sistema que llega tarde no pisa el que acaba de elegir el usuario`() {
        val gate = CompletableDeferred<Unit>()
        val slowUsers = object : UserRepository by users {
            override suspend fun getPersonalInfo(userId: String): Result<PersonalInfo> {
                gate.await()
                return users.getPersonalInfo(userId)
            }
        }
        val vm = SettingsViewModel(auth, slowUsers, terms, store, scheduler, refresh, measureSystems, themes)
            .also { viewModels += it }
        assertNull(vm.state.value.system)

        vm.onAction(SettingsAction.SelectSystem(MeasureSystem.Imperial))
        vm.onAction(SettingsAction.ConfirmSystem)
        gate.complete(Unit)

        awaitTrue { users.patches.isNotEmpty() }
        assertEquals(MeasureSystem.Imperial, vm.state.value.system)
    }

    // ── Idioma ────────────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `Continuar del aviso de idioma abre los ajustes del sistema y Cancelar solo cierra`() {
        val (vm, events) = viewModel()

        vm.onAction(SettingsAction.OpenLanguage)
        assertEquals(SettingsDialog.Language, vm.state.value.dialog)
        vm.onAction(SettingsAction.DismissDialog)
        assertNull(vm.state.value.dialog)
        assertTrue(events.isEmpty())

        vm.onAction(SettingsAction.OpenLanguage)
        vm.onAction(SettingsAction.ConfirmLanguage)

        assertNull(vm.state.value.dialog)
        assertEquals(listOf<SettingsEvent>(SettingsEvent.OpenLanguageSettings), events.toList())
    }

    // ── Cerrar sesión ─────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `Cerrar sesion cierra Firebase y olvida la cuenta de Google pero conserva los Hits pendientes`() {
        stored("borrador", PendingHitState.Draft)
        val (vm, events) = viewModel()

        vm.onAction(SettingsAction.OpenLogout)
        assertEquals(SettingsDialog.Logout, vm.state.value.dialog)
        vm.onAction(SettingsAction.ConfirmLogout)

        awaitTrue { events.isNotEmpty() }
        assertEquals(listOf<SettingsEvent>(SettingsEvent.LeaveToAccess), events.toList())
        assertEquals(1, auth.signOuts)
        assertEquals(1, auth.credentialClears)
        assertNotNull(store.get("borrador"))
        assertTrue(UploadTestKit.UID in terms.accepted)
        assertTrue(users.deletes.isEmpty())
    }

    @Test
    fun `confirmar cerrar sesion sin su dialogo abierto no cierra la sesion`() {
        val (vm, events) = viewModel()

        vm.onAction(SettingsAction.ConfirmLogout)
        vm.onAction(SettingsAction.OpenDeleteAccount)
        vm.onAction(SettingsAction.ConfirmLogout)

        assertEquals(SettingsDialog.DeleteAccount, vm.state.value.dialog)
        assertTrue(events.isEmpty())
        assertEquals(0, auth.signOuts)
        assertEquals(0, auth.credentialClears)
    }

    // ── Eliminar cuenta ───────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `eliminar la cuenta borra sus Hits pendientes y sus trabajos, lo recordado de ella y la sesion`() {
        stored("borrador", PendingHitState.Draft)
        stored("en-cola", PendingHitState.Queued)
        stored("ajeno", PendingHitState.Failed, owner = OTHER)
        scheduler.enqueue("en-cola")
        val (vm, events) = viewModel()
        vm.awaitState { it.pendingHits == 1 }

        vm.onAction(SettingsAction.OpenDeleteAccount)
        assertEquals(SettingsDialog.DeleteAccount, vm.state.value.dialog)
        vm.onAction(SettingsAction.ConfirmDeleteAccount)

        awaitTrue { events.isNotEmpty() }
        assertEquals(listOf<SettingsEvent>(SettingsEvent.LeaveToAccess), events.toList())
        assertEquals(listOf(UploadTestKit.UID), users.deletes.toList())
        assertNull(store.get("borrador"))
        assertNull(store.get("en-cola"))
        assertFalse(store.dir("borrador").exists())
        assertFalse(store.videoFile("en-cola").exists())
        assertNotNull(store.get("ajeno"))
        val work = workManager.getWorkInfosForUniqueWork(UploadScheduler.workName("en-cola")).get()
        assertTrue(work.all { it.state == WorkInfo.State.CANCELLED })
        assertFalse(UploadTestKit.UID in terms.accepted)
        assertTrue(OTHER in terms.accepted)
        assertEquals(1, auth.signOuts)
        assertEquals(1, auth.credentialClears)
        assertEquals(0, api.requestCount)
    }

    @Test
    fun `si no se puede eliminar la cuenta sigue activa, avisa y Reintentar repite sin preguntar`() {
        users.deleteFails = true
        stored("borrador", PendingHitState.Draft)
        val (vm, events) = viewModel()

        vm.onAction(SettingsAction.OpenDeleteAccount)
        vm.onAction(SettingsAction.ConfirmDeleteAccount)

        awaitTrue { events.isNotEmpty() }
        assertEquals(listOf<SettingsEvent>(SettingsEvent.DeleteFailed), events.toList())
        assertFalse(vm.state.value.deleting)
        assertNull(vm.state.value.dialog)
        assertNotNull(store.get("borrador"))
        assertEquals(0, auth.signOuts)
        assertTrue(UploadTestKit.UID in terms.accepted)

        users.deleteFails = false
        vm.onAction(SettingsAction.RetryDeleteAccount)

        awaitTrue { events.size == 2 }
        assertNull(vm.state.value.dialog)
        assertEquals(SettingsEvent.LeaveToAccess, events.last())
        assertEquals(2, users.deletes.size)
        assertNull(store.get("borrador"))
        assertEquals(1, auth.signOuts)
    }

    @Test
    fun `mientras se borra la cuenta la pantalla queda bloqueada y no abre nada`() {
        val gate = CompletableDeferred<Unit>()
        val slowUsers = object : UserRepository by users {
            override suspend fun deleteAccount(userId: String): Result<Unit> {
                gate.await()
                return users.deleteAccount(userId)
            }
        }
        val vm = SettingsViewModel(auth, slowUsers, terms, store, scheduler, refresh, measureSystems, themes)
            .also { viewModels += it }

        vm.onAction(SettingsAction.OpenDeleteAccount)
        vm.onAction(SettingsAction.ConfirmDeleteAccount)

        assertTrue(vm.state.value.deleting)
        vm.onAction(SettingsAction.OpenLogout)
        vm.onAction(SettingsAction.OpenMeasureSheet)
        vm.onAction(SettingsAction.RetryDeleteAccount)
        assertNull(vm.state.value.dialog)
        assertFalse(vm.state.value.measureSheet)

        gate.complete(Unit)
        awaitTrue { auth.signOuts == 1 }
        assertEquals(1, users.deletes.size)
    }

    @Test
    fun `Soporte, Feedback e Invitar abren su hoja y cerrarla la quita`() {
        val (vm) = viewModel()

        vm.onAction(SettingsAction.Support)
        assertEquals(SettingsSheet.Support, vm.state.value.sheet)
        vm.onAction(SettingsAction.Feedback)
        assertEquals(SettingsSheet.Feedback, vm.state.value.sheet)
        vm.onAction(SettingsAction.Invite)
        assertEquals(SettingsSheet.Invite, vm.state.value.sheet)

        vm.onAction(SettingsAction.CloseSheet)
        assertNull(vm.state.value.sheet)
    }

    @Test
    fun `Consultar las reglas cierra la hoja y las salidas a otras apps no cambian nada`() {
        val (vm, events) = viewModel()
        vm.onAction(SettingsAction.Support)
        vm.onAction(SettingsAction.SupportWrite)
        vm.onAction(SettingsAction.FeedbackMail)
        vm.onAction(SettingsAction.InviteShare(InviteTarget.WhatsApp))
        assertEquals(SettingsSheet.Support, vm.state.value.sheet)

        vm.onAction(SettingsAction.SupportRules)
        assertNull(vm.state.value.sheet)
        assertTrue(events.isEmpty())
    }

    @Test
    fun `Copiar pasa a Enlace copiado hasta cerrar la hoja y al abrirla de nuevo vuelve a Copiar`() {
        val (vm) = viewModel()
        vm.onAction(SettingsAction.Invite)
        assertFalse(vm.state.value.inviteCopied)

        vm.onAction(SettingsAction.InviteCopy)
        assertTrue(vm.state.value.inviteCopied)

        vm.onAction(SettingsAction.CloseSheet)
        vm.onAction(SettingsAction.Invite)
        assertFalse(vm.state.value.inviteCopied)
    }

    @Test
    fun `sin cuenta de Instagram definida no hay Mensaje de Instagram`() {
        val (vm) = viewModel()
        assertEquals(INSTAGRAM_DM_ACCOUNT != null, vm.state.value.instagram)
    }

    @Test
    fun `una hoja y un dialogo nunca se abren a la vez`() {
        val (vm) = viewModel()
        vm.onAction(SettingsAction.Invite)
        vm.onAction(SettingsAction.OpenLogout)
        assertNull(vm.state.value.sheet)
        assertEquals(SettingsDialog.Logout, vm.state.value.dialog)

        vm.onAction(SettingsAction.Feedback)
        assertNull(vm.state.value.dialog)
        assertEquals(SettingsSheet.Feedback, vm.state.value.sheet)
    }

    // F15.25: tema

    @Test
    fun `el tema sale del guardado y sigue sus cambios`() {
        themes.setMode(ThemeMode.Dark)
        val (vm) = viewModel()
        assertEquals(ThemeMode.Dark, vm.state.value.theme)

        themes.setMode(ThemeMode.Light)
        assertEquals(ThemeMode.Light, vm.state.value.theme)
    }

    @Test
    fun `elegir un tema lo guarda al momento y cierra la hoja, sin dialogo`() {
        val (vm, events) = viewModel()
        vm.onAction(SettingsAction.OpenThemeSheet)
        assertTrue(vm.state.value.themeSheet)

        vm.onAction(SettingsAction.SelectTheme(ThemeMode.Dark))

        assertFalse(vm.state.value.themeSheet)
        assertNull(vm.state.value.dialog)
        assertEquals(ThemeMode.Dark, vm.state.value.theme)
        assertEquals(listOf(ThemeMode.Dark), themes.saved)
        assertTrue(events.isEmpty())
        assertTrue(users.patches.isEmpty())
    }

    @Test
    fun `tocar el tema activo solo cierra la hoja`() {
        val (vm) = viewModel()
        vm.onAction(SettingsAction.OpenThemeSheet)
        vm.onAction(SettingsAction.SelectTheme(ThemeMode.System))

        assertFalse(vm.state.value.themeSheet)
        assertTrue(themes.saved.isEmpty())
    }

    @Test
    fun `la hoja del tema se cierra y no convive con otra hoja ni con un dialogo`() {
        val (vm) = viewModel()
        vm.onAction(SettingsAction.OpenThemeSheet)
        vm.onAction(SettingsAction.CloseThemeSheet)
        assertFalse(vm.state.value.themeSheet)

        vm.onAction(SettingsAction.OpenThemeSheet)
        vm.onAction(SettingsAction.OpenMeasureSheet)
        assertFalse(vm.state.value.themeSheet)
        assertTrue(vm.state.value.measureSheet)

        vm.onAction(SettingsAction.OpenThemeSheet)
        assertFalse(vm.state.value.measureSheet)
        vm.onAction(SettingsAction.OpenLogout)
        assertFalse(vm.state.value.themeSheet)
        assertEquals(SettingsDialog.Logout, vm.state.value.dialog)

        vm.onAction(SettingsAction.OpenThemeSheet)
        assertNull(vm.state.value.dialog)
        vm.onAction(SettingsAction.Support)
        assertFalse(vm.state.value.themeSheet)
    }

    private companion object {
        const val OTHER = "otra-cuenta"
        const val TIMEOUT_MS = 5_000L
    }
}
