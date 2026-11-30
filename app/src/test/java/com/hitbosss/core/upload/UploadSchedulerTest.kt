package com.hitbosss.core.upload

import android.app.NotificationManager
import android.content.Context
import android.os.Looper
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.BackoffPolicy
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.WorkManagerTestInitHelper
import com.hitbosss.testing.UploadTestKit
import com.hitbosss.testing.UploadTestKit.ID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * [UploadScheduler] sobre el WorkManager de pruebas (`WorkManagerTestInitHelper`): trabajo único por Hit, `KEEP` al
 * publicar, `REPLACE` en el reintento salvo que esté `RUNNING`, restricciones y backoff, y cancelar en el orden que
 * no deja pendientes huérfanos. El trabajo que corre es un doble que espera a que lo paren.
 */
@RunWith(AndroidJUnit4::class)
class UploadSchedulerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val api = MockWebServer()
    private lateinit var store: PendingHitStore
    private lateinit var workManager: WorkManager
    private lateinit var scheduler: UploadScheduler
    private val started = CountDownLatch(1)
    @Volatile private var stateWhenStopped: PendingHitState? = null

    @Before
    fun setUp() {
        api.start()
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
        store = PendingHitStore(context)
        val config = Configuration.Builder()
            .setMinimumLoggingLevel(Log.DEBUG)
            .setExecutor(Executors.newSingleThreadExecutor())
            .setWorkerFactory(object : WorkerFactory() {
                override fun createWorker(appContext: Context, workerClassName: String, workerParameters: WorkerParameters) =
                    WaitingWorker(appContext, workerParameters)
            })
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            config,
            WorkManagerTestInitHelper.ExecutorsMode.PRESERVE_EXECUTORS,
        )
        workManager = WorkManager.getInstance(context)
        scheduler = UploadScheduler(workManager, UploadTestKit.pipeline(store, api.url("/api/").toString()), store, UploadNotifications(ApplicationProvider.getApplicationContext()))
    }

    @After
    fun tearDown() {
        // Con ejecutores reales, WorkManager abre la base en su hilo (ForceStopRunnable) al arrancar; cerrarla a la vez
        // se bloquea para siempre. La consulta va por el mismo ejecutor serie: al volver, ese arranque ya terminó.
        workManager.getWorkInfosByTag("teardown").get(10, TimeUnit.SECONDS)
        WorkManagerTestInitHelper.closeWorkDatabase()
        api.shutdown()
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
    }

    @Test
    fun `publicar encola un solo trabajo por Hit aunque se llame dos veces (KEEP)`() {
        scheduler.enqueue(ID)
        val first = infos().single()
        scheduler.enqueue(ID)

        val after = infos().single()
        assertEquals(first.id, after.id)
        assertEquals(WorkInfo.State.ENQUEUED, after.state)
        assertTrue(UploadScheduler.TAG in after.tags)
        // Otro Hit, otro trabajo.
        scheduler.enqueue("otro")
        assertEquals(1, workManager.getWorkInfosForUniqueWork(UploadScheduler.workName("otro")).get().size)
    }

    @Test
    fun `el trabajo pide red, es expedited con respaldo y tiene backoff exponencial`() {
        scheduler.enqueue(ID)

        val info = infos().single()
        assertEquals(NetworkType.CONNECTED, info.constraints.requiredNetworkType)
        // `WorkInfo` no enseña expedited ni backoff: se leen de la petición que encola.
        val workSpec = scheduler.request(ID).workSpec
        assertEquals(NetworkType.CONNECTED, workSpec.constraints.requiredNetworkType)
        assertTrue(workSpec.expedited)
        assertEquals(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST, workSpec.outOfQuotaPolicy)
        assertEquals(BackoffPolicy.EXPONENTIAL, workSpec.backoffPolicy)
        assertEquals(TimeUnit.SECONDS.toMillis(30), workSpec.backoffDelayDuration)
        assertEquals(UploadWorker::class.java.name, workSpec.workerClassName)
        assertEquals(ID, workSpec.input.getString(UploadWorker.KEY_CLIENT_HIT_ID))
    }

    @Test
    fun `hay actividad con un trabajo en cola o esperando su reintento, y no cuando acaba`() = runBlocking<Unit> {
        assertFalse(scheduler.observeActivity().first())
        scheduler.enqueue(ID)
        assertTrue(scheduler.observeActivity().first { it })
        workManager.cancelUniqueWork(UploadScheduler.workName(ID)).result.get()
        assertFalse(scheduler.observeActivity().first())

        // Un trabajo que ya lo intentó una vez (lo que deja `Result.retry()`): espera su backoff y cuenta.
        val retry = OneTimeWorkRequestBuilder<UploadWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .setInitialRunAttemptCount(1)
            .addTag(UploadScheduler.TAG)
            .build()
        workManager.enqueueUniqueWork("retry", ExistingWorkPolicy.KEEP, retry).result.get()
        assertTrue(scheduler.observeActivity().first { it })
        workManager.cancelUniqueWork("retry").result.get()
    }

    @Test
    fun `reintentar sustituye un trabajo en espera (REPLACE)`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Queued), UploadTestKit.finalVideo(context.cacheDir))
        scheduler.enqueue(ID)
        val waiting = infos().single()

        scheduler.retry(ID)

        val now = infos().filter { !it.state.isFinished }
        assertEquals(1, now.size)
        assertNotEquals(waiting.id, now.single().id)
        // El sustituido se cancela (y WorkManager puede borrarlo ya).
        val old = workManager.getWorkInfoById(waiting.id).get()
        assertTrue(old == null || old.state == WorkInfo.State.CANCELLED)
    }

    @Test
    fun `reintentar a mano pone a cero la cuenta de reintentos con red`() = runBlocking<Unit> {
        store.create(
            UploadTestKit.prepared(PendingHitState.Queued).copy(networkRetries = 4),
            UploadTestKit.finalVideo(context.cacheDir),
        )

        scheduler.retry(ID)

        assertEquals(0, store.get(ID)!!.networkRetries)
        assertEquals(1, infos().count { !it.state.isFinished })
    }

    @Test
    fun `reintentar no toca un trabajo que esta corriendo`() = runBlocking<Unit> {
        scheduler.enqueue(ID)
        val running = runIt()

        scheduler.retry(ID)

        val now = infos().single()
        assertEquals(running, now.id)
        assertEquals(WorkInfo.State.RUNNING, now.state)
        workManager.cancelUniqueWork(UploadScheduler.workName(ID)).result.get()
    }

    @Test
    fun `cancelar marca Cancelled antes de parar el trabajo y borra el pendiente con onlyPending`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Uploading, hitId = 812), UploadTestKit.finalVideo(context.cacheDir))
        api.enqueue(MockResponse().setResponseCode(204))
        scheduler.enqueue(ID)
        val running = runIt()

        val outcome = scheduler.cancel(ID)

        assertTrue(outcome is UploadOutcome.Cancelled)
        awaitState(running, WorkInfo.State.CANCELLED)
        // Cuando el trabajo se paró, el Hit ya estaba en Cancelled.
        assertEquals(PendingHitState.Cancelled, waitFor { stateWhenStopped })
        val delete = api.takeRequest(5, TimeUnit.SECONDS)!!
        assertEquals("DELETE", delete.method)
        assertEquals("/api/v2/hits/812?onlyPending=true", delete.path)
        // La copia local se queda (Hits pendientes).
        assertEquals(PendingHitState.Cancelled, store.get(ID)!!.state)
        assertTrue(store.videoFile(ID).exists())
    }

    @Test
    fun `cancelar un Hit sin trabajo ni hitId solo lo marca`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Queued), UploadTestKit.finalVideo(context.cacheDir))

        assertTrue(scheduler.cancel(ID) is UploadOutcome.Cancelled)
        assertEquals(0, api.requestCount)
        assertEquals(PendingHitState.Cancelled, store.get(ID)!!.state)
    }

    @Test
    fun `cancelar uno ya publicado que no se pudo leer lo vuelve a encolar para recogerlo`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Uploading, hitId = 812), UploadTestKit.finalVideo(context.cacheDir))
        api.enqueue(
            MockResponse().setResponseCode(409).setHeader("Content-Type", "application/json")
                .setBody(com.hitbosss.testing.OpenApiFixtures.read("deleteHit.409.RANK_HIT_NOT_PENDING.json")),
        )
        api.enqueue(MockResponse().setResponseCode(503))
        scheduler.enqueue(ID)
        val first = infos().single().id

        val outcome = scheduler.cancel(ID)

        assertTrue(outcome is UploadOutcome.Retry)
        assertEquals(PendingHitState.Completing, store.get(ID)!!.state)
        val again = infos().single { it.id != first }
        assertEquals(WorkInfo.State.ENQUEUED, again.state)
    }

    // ── Hits pendientes (F5.7) ─────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `reintentar un Hit que no se sube solo lo pasa a Queued sin error y lo encola`() = runBlocking<Unit> {
        val waiting = listOf(PendingHitState.Failed, PendingHitState.NeedsAction, PendingHitState.Cancelled, PendingHitState.Draft)
        for (state in waiting) {
            store.create(
                UploadTestKit.prepared(state).copy(
                    networkRetries = 5,
                    lastError = PendingError("USER_BODYWEIGHT_REQUIRED", "Bodyweight required"),
                ),
                UploadTestKit.finalVideo(context.cacheDir),
            )

            scheduler.retry(ID)

            val hit = store.get(ID)!!
            assertEquals("desde $state", PendingHitState.Queued, hit.state)
            assertEquals(0, hit.networkRetries)
            assertNull(hit.lastError)
            assertEquals(1, infos().count { !it.state.isFinished })
            workManager.cancelUniqueWork(UploadScheduler.workName(ID)).result.get()
        }
        // Nada de red: el `POST` lo hará el worker.
        assertEquals(0, api.requestCount)
    }

    @Test
    fun `reintentar un Failed por tamano firmado cancela antes el pendiente del servidor`() = runBlocking<Unit> {
        store.create(
            UploadTestKit.prepared(PendingHitState.Failed, hitId = 812)
                .copy(lastError = PendingError(message = "${UploadPipeline.SIGNED_SIZE_MISMATCH} 151000 != file 150000")),
            UploadTestKit.finalVideo(context.cacheDir),
        )
        api.enqueue(MockResponse().setResponseCode(204))

        scheduler.retry(ID)

        val delete = api.takeRequest(5, TimeUnit.SECONDS)!!
        assertEquals("DELETE", delete.method)
        assertEquals("/api/v2/hits/812?onlyPending=true", delete.path)
        // Mismo `hitId` y `clientHitId`: el `POST` siguiente reactiva el cancelado con el tamaño de ahora.
        val hit = store.get(ID)!!
        assertEquals(PendingHitState.Queued, hit.state)
        assertEquals(812, hit.hitId)
        assertEquals(1, infos().count { !it.state.isFinished })
    }

    @Test
    fun `reintentar un Failed por otro motivo no cancela nada en el servidor`() = runBlocking<Unit> {
        store.create(
            UploadTestKit.prepared(PendingHitState.Failed, hitId = 812)
                .copy(lastError = PendingError("RANK_VIDEO_NOT_RECEIVED", "Video not received")),
            UploadTestKit.finalVideo(context.cacheDir),
        )

        scheduler.retry(ID)

        assertEquals(0, api.requestCount)
        assertEquals(PendingHitState.Queued, store.get(ID)!!.state)
    }

    @Test
    fun `borrar quita video y meta, cancela el pendiente con onlyPending y quita el trabajo`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Failed, hitId = 812), UploadTestKit.finalVideo(context.cacheDir))
        api.enqueue(MockResponse().setResponseCode(204))
        scheduler.enqueue(ID)

        scheduler.discard(ID)

        assertNull(store.get(ID))
        assertFalse(store.dir(ID).exists())
        val delete = api.takeRequest(5, TimeUnit.SECONDS)!!
        assertEquals("DELETE", delete.method)
        assertEquals("/api/v2/hits/812?onlyPending=true", delete.path)
        assertTrue(infos().all { it.state == WorkInfo.State.CANCELLED })
    }

    /**
     * F15.34: quitar un trabajo en espera de su reintento no ejecuta el worker; su «Reintentando…» (fija) no puede
     * quedarse huérfana al borrar la cuenta ni al borrar el Hit.
     */
    @Test
    fun `borrar la cuenta o el Hit quita su Reintentando`() = runBlocking<Unit> {
        val manager = context.getSystemService(NotificationManager::class.java)
        val notifications = UploadNotifications(context)
        store.create(UploadTestKit.prepared(PendingHitState.Creating), UploadTestKit.finalVideo(context.cacheDir))
        scheduler.enqueue(ID)
        notifications.show(UploadNotice.Retrying(store.get(ID)!!, 0.4f))
        assertEquals(1, shadowOf(manager).activeNotifications.size)

        assertEquals(1, scheduler.forgetAccount(UploadTestKit.UID))

        assertEquals(0, shadowOf(manager).activeNotifications.size)

        store.create(UploadTestKit.prepared(PendingHitState.Queued), UploadTestKit.finalVideo(context.cacheDir))
        notifications.show(UploadNotice.Retrying(store.get(ID)!!, 0.4f))
        assertEquals(1, shadowOf(manager).activeNotifications.size)

        scheduler.discard(ID)

        assertNull(store.get(ID))
        assertEquals(0, shadowOf(manager).activeNotifications.size)
    }

    @Test
    fun `borrar un Hit sin hitId no llama al servidor y un 404 o sin red se ignoran`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Draft), UploadTestKit.finalVideo(context.cacheDir))
        scheduler.discard(ID)
        assertNull(store.get(ID))
        assertEquals(0, api.requestCount)

        store.create(UploadTestKit.prepared(PendingHitState.Cancelled, hitId = 812), UploadTestKit.finalVideo(context.cacheDir))
        api.enqueue(
            MockResponse().setResponseCode(404).setHeader("Content-Type", "application/json")
                .setBody("""{"error":"Not found","errorCode":"HIT_NOT_FOUND"}"""),
        )
        scheduler.discard(ID)
        assertNull(store.get(ID))
        assertEquals(1, api.requestCount)
    }

    @Test
    fun `borrar un Hit de otra cuenta no lo toca`() = runBlocking<Unit> {
        store.create(
            UploadTestKit.prepared(PendingHitState.Failed, hitId = 812).copy(uid = "otra"),
            UploadTestKit.finalVideo(context.cacheDir),
        )

        scheduler.discard(ID)

        assertTrue(store.videoFile(ID).exists())
        assertEquals(0, api.requestCount)
    }

    @Test
    fun `el barrido encola los Hits activos sin trabajo y no toca los demas`() = runBlocking<Unit> {
        val video = { UploadTestKit.finalVideo(context.cacheDir) }
        store.create(UploadTestKit.prepared(PendingHitState.Queued), video())
        store.create(UploadTestKit.prepared(PendingHitState.Uploading).copy(clientHitId = "con-trabajo"), video())
        store.create(UploadTestKit.prepared(PendingHitState.Failed).copy(clientHitId = "fallido"), video())
        store.create(UploadTestKit.prepared(PendingHitState.Queued).copy(clientHitId = "ajeno", uid = "otra"), video())
        scheduler.enqueue("con-trabajo")
        val existing = workManager.getWorkInfosForUniqueWork(UploadScheduler.workName("con-trabajo")).get().single().id

        val swept = scheduler.resumeOrphans(UploadTestKit.UID)

        assertEquals(2, swept)
        assertEquals(1, infos().count { !it.state.isFinished })
        // `KEEP`: el que ya tenía trabajo conserva el suyo.
        assertEquals(existing, workManager.getWorkInfosForUniqueWork(UploadScheduler.workName("con-trabajo")).get().single().id)
        assertTrue(workManager.getWorkInfosForUniqueWork(UploadScheduler.workName("fallido")).get().isEmpty())
        assertTrue(workManager.getWorkInfosForUniqueWork(UploadScheduler.workName("ajeno")).get().isEmpty())
    }

    @Test
    fun `al acabar el mantenimiento relanza ya los Hits activos que esperaban por el`() = runBlocking<Unit> {
        val video = { UploadTestKit.finalVideo(context.cacheDir) }
        val maintenance = PendingError("MAINTENANCE", "The service is under maintenance, please try again later.")
        store.create(UploadTestKit.prepared(PendingHitState.Completing, hitId = 812).copy(lastError = maintenance), video())
        store.create(UploadTestKit.prepared(PendingHitState.Creating).copy(clientHitId = "red", lastError = PendingError(message = "HTTP 500")), video())
        store.create(UploadTestKit.prepared(PendingHitState.Failed).copy(clientHitId = "fallido", lastError = maintenance), video())
        store.create(
            UploadTestKit.prepared(PendingHitState.Creating).copy(clientHitId = "ajeno", uid = "otra", lastError = maintenance),
            video(),
        )
        scheduler.enqueue(ID)
        val waiting = infos().single()

        val resumed = scheduler.resumeAfterMaintenance(UploadTestKit.UID)

        assertEquals(1, resumed)
        // `REPLACE`: el que esperaba su backoff arranca ya, en el mismo paso.
        val now = workManager.getWorkInfosForUniqueWork(UploadScheduler.workName(ID)).get().filter { !it.state.isFinished }
        assertNotEquals(waiting.id, now.single().id)
        assertEquals(PendingHitState.Completing, store.get(ID)!!.state)
        // Sin el aviso: los fallos de la pasada nueva cuentan para el tope.
        assertEquals(null, store.get(ID)!!.lastError)
        assertEquals("HTTP 500", store.get("red")!!.lastError?.message)
        assertTrue(workManager.getWorkInfosForUniqueWork(UploadScheduler.workName("red")).get().isEmpty())
        assertTrue(workManager.getWorkInfosForUniqueWork(UploadScheduler.workName("fallido")).get().isEmpty())
        assertTrue(workManager.getWorkInfosForUniqueWork(UploadScheduler.workName("ajeno")).get().isEmpty())
    }

    // ── Ayudas ──────────────────────────────────────────────────────────────────────────────────────────────────

    private fun infos(): List<WorkInfo> =
        workManager.getWorkInfosForUniqueWork(UploadScheduler.workName(ID)).get()

    /** Cumple las restricciones y espera a que el doble esté corriendo. Devuelve el id del trabajo. */
    private fun runIt(): java.util.UUID {
        val id = infos().single().id
        WorkManagerTestInitHelper.getTestDriver(context)!!.setAllConstraintsMet(id)
        waitFor { if (started.count == 0L) true else null }
        awaitState(id, WorkInfo.State.RUNNING)
        return id
    }

    private fun awaitState(id: java.util.UUID, state: WorkInfo.State) {
        waitFor { workManager.getWorkInfoById(id).get()?.state?.takeIf { it == state } }
    }

    private fun <T : Any> waitFor(read: () -> T?): T {
        val until = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < until) {
            // WorkManager pasa por el hilo principal: con el looper en pausa de Robolectric hay que vaciarlo.
            shadowOf(Looper.getMainLooper()).idle()
            read()?.let { return it }
            Thread.sleep(10)
        }
        error("no llegó a tiempo")
    }

    /** Hace de subida: corre hasta que lo paran y apunta en qué estado estaba el Hit en ese momento. */
    private inner class WaitingWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): ListenableWorker.Result {
            started.countDown()
            try {
                awaitCancellation()
            } catch (e: CancellationException) {
                stateWhenStopped = store.get(ID)?.state
                throw e
            }
        }
    }
}
