package com.hitbosss.presentation.feature.upload

import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.hitbosss.R
import com.hitbosss.core.upload.PendingError
import com.hitbosss.core.upload.PendingHit
import com.hitbosss.core.upload.PendingHitState
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.core.upload.PendingLoad
import com.hitbosss.core.upload.PendingTrim
import com.hitbosss.core.upload.UploadScheduler
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.testing.UploadTestKit
import java.io.File
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Hits pendientes (F5.7, UPL-14.2–14.5): la lista (solo los que esperan al usuario, el más reciente primero, con su
 * motivo), «Subir» (a `Queued` y al worker; un borrador de la 3.x abre antes Revisar Hit), borrar (vídeo, `meta` y el
 * pendiente del servidor con `onlyPending`) y el barrido de Hits activos sin trabajo al entrar.
 *
 * Almacén y scheduler reales (Robolectric, WorkManager de pruebas y el API en un MockWebServer); el almacén emite desde
 * `Dispatchers.IO`: se espera al estado con un tope de tiempo.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class PendingHitsViewModelTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val store = PendingHitStore(context)
    private val api = MockWebServer()
    private lateinit var workManager: WorkManager
    private var uid: String? = UploadTestKit.UID
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val jobs = mutableListOf<Job>()
    private val retried = CopyOnWriteArrayList<String>()
    private val swept = CopyOnWriteArrayList<String>()
    private var retryFails = false

    private val scheduler by lazy {
        object : UploadScheduler(workManager, UploadTestKit.pipeline(store, api.url("/api/").toString()), store) {
            override suspend fun retry(clientHitId: String) {
                retried += clientHitId
                if (retryFails) throw IOException("disco lleno")
                super.retry(clientHitId)
            }

            override suspend fun resumeOrphans(uid: String): Int {
                swept += uid
                return super.resumeOrphans(uid)
            }
        }
    }

    private val auth = object : AuthRepository {
        override fun currentUser() = uid?.let { AuthUser(it, null, null, null) }
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no")
        override suspend fun sendPasswordReset(email: String) = error("no")
        override suspend fun verifyPasswordResetCode(code: String) = error("no")
        override suspend fun confirmPasswordReset(code: String, newPassword: String) = error("no")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no")
        override fun signOut() = Unit
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        api.start()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        workManager = WorkManager.getInstance(context)
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
    }

    private val viewModels = CopyOnWriteArrayList<PendingHitsViewModel>()

    @After
    fun tearDown() {
        jobs.forEach { it.cancel() }
        // Como en UploadStatusViewModelTest (F5.fix-2): esperar a que el viewModelScope acabe antes de resetMain().
        runBlocking { withTimeout(TIMEOUT_MS) { viewModels.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() } } }
        Dispatchers.resetMain()
        WorkManagerTestInitHelper.closeWorkDatabase()
        api.shutdown()
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
    }

    // ── Datos ──────────────────────────────────────────────────────────────────────────────────────────────────

    private fun stored(
        id: String,
        state: PendingHitState,
        performedAt: Long = 1_761_134_400L,
        hitId: Int? = null,
        owner: String = UploadTestKit.UID,
        error: PendingError? = null,
        migrated: Boolean = false,
        unit: String = "metric",
        exercise: String = "deadlift",
    ): PendingHit {
        val hit = UploadTestKit.prepared(state, hitId = hitId).copy(
            clientHitId = id,
            uid = owner,
            performedAt = performedAt,
            lastError = error,
            migrated = migrated,
            unit = unit,
            exercise = exercise,
            load = listOf(PendingLoad("bar", 20.0), PendingLoad("plates", 165.0)),
        )
        store.create(hit, File(context.cacheDir, "v-$id.mp4").apply { writeBytes(ByteArray(16)) })
        return hit
    }

    private fun viewModel(): Pair<PendingHitsViewModel, MutableList<PendingHitsEvent>> {
        val vm = PendingHitsViewModel(store, scheduler, auth)
        viewModels += vm
        val events = CopyOnWriteArrayList<PendingHitsEvent>()
        jobs += scope.launch { vm.events.collect { events += it } }
        vm.start()
        return vm to events
    }

    private fun PendingHitsViewModel.awaitState(predicate: (PendingHitsUiState) -> Boolean): PendingHitsUiState =
        runBlocking { withTimeout(TIMEOUT_MS) { state.first(predicate) } }

    private fun awaitTrue(condition: () -> Boolean) = runBlocking {
        withTimeout(TIMEOUT_MS) { while (!condition()) kotlinx.coroutines.delay(10) }
    }

    private fun PendingHitsViewModel.ids() = state.value.hits.map { it.clientHitId }

    // ── Lista ─────────────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `lista solo los que esperan al usuario de la cuenta, el mas reciente primero`() {
        stored("viejo", PendingHitState.Failed, performedAt = 1_760_875_200L)
        stored("nuevo", PendingHitState.Draft, performedAt = 1_761_134_400L)
        stored("medio", PendingHitState.Cancelled, performedAt = 1_761_048_000L)
        stored("falta", PendingHitState.NeedsAction, performedAt = 1_760_000_000L)
        stored("subiendo", PendingHitState.Uploading)
        stored("en-cola", PendingHitState.Queued)
        stored("publicado", PendingHitState.Published)
        stored("ajeno", PendingHitState.Failed, owner = "otra-cuenta")

        val (vm, _) = viewModel()
        val state = vm.awaitState { !it.loading }

        assertEquals(listOf("nuevo", "medio", "viejo", "falta"), state.hits.map { it.clientHitId })
        val row = state.hits.first()
        assertEquals(Sport.Powerlifting, row.sport)
        assertEquals(ExerciseId.Deadlift, row.exercise)
        assertEquals(Weight(185.0, WeightUnit.Kg), row.total)
        assertEquals(1_761_134_400L, row.performedAt)
        assertNull(row.issue)
        assertEquals(store.videoFile("nuevo"), row.video)
    }

    @Test
    fun `en imperial el total va en libras y sin sesion la lista sale vacia`() {
        stored("lbs", PendingHitState.Failed, unit = "imperial")
        val (vm, _) = viewModel()
        assertEquals(WeightUnit.Lbs, vm.awaitState { it.hits.isNotEmpty() }.hits.single().total.unit)

        uid = null
        val (anonymous, _) = viewModel()
        val state = anonymous.state.value
        assertFalse(state.loading)
        assertTrue(state.hits.isEmpty())
    }

    @Test
    fun `cada Hit lleva su motivo, el de NeedsAction con el texto de su errorCode`() {
        stored("peso", PendingHitState.NeedsAction, error = PendingError("USER_BODYWEIGHT_REQUIRED", "Bodyweight required"))
        stored("desglose", PendingHitState.NeedsAction, error = PendingError("RANK_LOAD_INVALID", "Invalid load"))
        stored("grande", PendingHitState.NeedsAction, error = PendingError("PAYLOAD_TOO_LARGE", "Too large"))
        stored("sin-codigo", PendingHitState.NeedsAction, error = PendingError(message = "segments missing"))
        stored("fallido", PendingHitState.Failed, error = PendingError("RANK_VIDEO_NOT_RECEIVED", "Not received"))
        stored("cancelado", PendingHitState.Cancelled)

        val (vm, _) = viewModel()
        val issues = vm.awaitState { it.hits.size == 6 }.hits.associate { it.clientHitId to it.issue }

        assertEquals(PendingHitIssue.Error(R.string.err_bodyweight_required), issues["peso"])
        assertEquals(PendingHitIssue.Error(R.string.err_load_invalid), issues["desglose"])
        assertEquals(PendingHitIssue.Error(R.string.err_payload_too_large), issues["grande"])
        assertEquals(PendingHitIssue.Error(R.string.upload_notif_failed_title), issues["sin-codigo"])
        assertEquals(PendingHitIssue.Error(R.string.upload_notif_failed_title), issues["fallido"])
        assertEquals(PendingHitIssue.Cancelled, issues["cancelado"])
    }

    // ── Subir ─────────────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `subir un Failed lo pasa a Queued, lo encola y sale de la lista`() {
        stored("fallido", PendingHitState.Failed, error = PendingError("RANK_VIDEO_NOT_RECEIVED", "Not received"))
        stored("otro", PendingHitState.Draft)
        val (vm, events) = viewModel()
        vm.awaitState { it.hits.size == 2 }

        vm.onAction(PendingHitsAction.Upload("fallido"))

        vm.awaitState { it.hits.map { h -> h.clientHitId } == listOf("otro") }
        assertEquals(listOf("fallido"), retried)
        val hit = store.get("fallido")!!
        assertEquals(PendingHitState.Queued, hit.state)
        assertNull(hit.lastError)
        val work = workManager.getWorkInfosForUniqueWork(UploadScheduler.workName("fallido")).get()
        assertEquals(1, work.count { it.state == WorkInfo.State.ENQUEUED })
        assertTrue(events.isEmpty())
    }

    @Test
    fun `subir un borrador de la 3x abre antes Revisar Hit y no encola nada`() {
        stored("migrado", PendingHitState.Draft, migrated = true)
        val (vm, events) = viewModel()
        vm.awaitState { it.hits.isNotEmpty() }

        vm.onAction(PendingHitsAction.Upload("migrado"))

        awaitTrue { events.isNotEmpty() }
        assertEquals(listOf<PendingHitsEvent>(PendingHitsEvent.OpenReview("migrado")), events.toList())
        assertTrue(retried.isEmpty())
        assertEquals(PendingHitState.Draft, store.get("migrado")!!.state)
        assertTrue(workManager.getWorkInfosForUniqueWork(UploadScheduler.workName("migrado")).get().isEmpty())
    }

    @Test
    fun `subir un borrador de la 4_0 lo encola sin pasar por la revision`() {
        stored("borrador", PendingHitState.Draft)
        val (vm, events) = viewModel()
        vm.awaitState { it.hits.isNotEmpty() }

        vm.onAction(PendingHitsAction.Upload("borrador"))

        vm.awaitState { it.hits.isEmpty() }
        assertEquals(PendingHitState.Queued, store.get("borrador")!!.state)
        assertTrue(events.isEmpty())
    }

    @Test
    fun `si no se puede encolar avisa y el Hit sigue en la lista`() {
        stored("fallido", PendingHitState.Failed)
        retryFails = true
        val (vm, events) = viewModel()
        vm.awaitState { it.hits.isNotEmpty() }

        vm.onAction(PendingHitsAction.Upload("fallido"))

        awaitTrue { events.isNotEmpty() }
        assertEquals(listOf<PendingHitsEvent>(PendingHitsEvent.UploadFailed), events.toList())
        assertEquals(PendingHitState.Failed, store.get("fallido")!!.state)
        assertEquals(listOf("fallido"), vm.ids())
    }

    // ── Borrar ────────────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `borrar pide confirmacion y cancelar el Dialog no toca nada`() {
        stored("fallido", PendingHitState.Failed, hitId = 812)
        val (vm, _) = viewModel()
        vm.awaitState { it.hits.isNotEmpty() }

        vm.onAction(PendingHitsAction.AskDelete("fallido"))
        assertEquals("fallido", vm.state.value.confirmDelete)
        vm.onAction(PendingHitsAction.DismissDelete)

        assertNull(vm.state.value.confirmDelete)
        assertTrue(store.videoFile("fallido").exists())
        assertEquals(0, api.requestCount)
    }

    @Test
    fun `borrar quita video y meta y cancela el pendiente del servidor con onlyPending`() {
        stored("fallido", PendingHitState.Failed, hitId = 812)
        stored("otro", PendingHitState.Cancelled)
        api.enqueue(MockResponse().setResponseCode(204))
        val (vm, _) = viewModel()
        vm.awaitState { it.hits.size == 2 }

        vm.onAction(PendingHitsAction.AskDelete("fallido"))
        vm.onAction(PendingHitsAction.ConfirmDelete)

        assertNull(vm.state.value.confirmDelete)
        vm.awaitState { it.hits.map { h -> h.clientHitId } == listOf("otro") }
        assertNull(store.get("fallido"))
        assertFalse(store.dir("fallido").exists())
        val delete = api.takeRequest(5, TimeUnit.SECONDS)!!
        assertEquals("DELETE", delete.method)
        assertEquals("/api/v2/hits/812?onlyPending=true", delete.path)
    }

    @Test
    fun `borrar un Hit que no llego al servidor no llama al API`() {
        stored("borrador", PendingHitState.Draft)
        val (vm, _) = viewModel()
        vm.awaitState { it.hits.isNotEmpty() }

        vm.onAction(PendingHitsAction.AskDelete("borrador"))
        vm.onAction(PendingHitsAction.ConfirmDelete)

        vm.awaitState { it.hits.isEmpty() && !it.loading }
        assertNull(store.get("borrador"))
        assertEquals(0, api.requestCount)
    }

    // ── Ver el vídeo ──────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `tocar la fila abre su video desde el inicio del recorte y atras lo cierra`() {
        stored("fallido", PendingHitState.Failed)
        store.update("fallido") { it.copy(video = null, trim = PendingTrim(4.0, 30.0)) }
        val (vm, _) = viewModel()
        vm.awaitState { it.hits.isNotEmpty() }

        vm.onAction(PendingHitsAction.Play("fallido"))
        val playing = vm.state.value.playing!!
        assertEquals("fallido", playing.clientHitId)
        assertEquals(4.0, playing.videoStart, 0.0)
        assertEquals(store.videoFile("fallido"), playing.video)

        vm.onAction(PendingHitsAction.ClosePlayer)
        assertNull(vm.state.value.playing)
    }

    @Test
    fun `un Hit sin video no se puede abrir`() {
        stored("sin-video", PendingHitState.Failed)
        store.videoFile("sin-video").delete()
        store.save(store.get("sin-video")!!)
        val (vm, _) = viewModel()
        val row = vm.awaitState { it.hits.isNotEmpty() }.hits.single()

        assertNull(row.video)
        vm.onAction(PendingHitsAction.Play("sin-video"))
        assertNull(vm.state.value.playing)
    }

    // ── Barrido ───────────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `al entrar encola los Hits activos que se quedaron sin trabajo`() {
        stored("huerfano", PendingHitState.Queued)
        stored("fallido", PendingHitState.Failed)

        val (vm, _) = viewModel()
        vm.awaitState { !it.loading }

        awaitTrue { swept.isNotEmpty() }
        assertEquals(listOf(UploadTestKit.UID), swept.toList())
        awaitTrue { workManager.getWorkInfosForUniqueWork(UploadScheduler.workName("huerfano")).get().isNotEmpty() }
        assertTrue(workManager.getWorkInfosForUniqueWork(UploadScheduler.workName("fallido")).get().isEmpty())
        // El activo no sale en la lista (el progreso va en la notificación).
        assertEquals(listOf("fallido"), vm.ids())
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
