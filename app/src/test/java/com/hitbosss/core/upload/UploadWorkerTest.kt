package com.hitbosss.core.upload

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.ForegroundUpdater
import androidx.work.ListenableWorker
import androidx.work.ProgressUpdater
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.google.common.util.concurrent.ListenableFuture
import com.hitbosss.HitbosssApp
import com.hitbosss.R
import com.hitbosss.core.di.NetworkModule
import com.hitbosss.core.network.ConnectivityObserver
import com.hitbosss.testing.OpenApiFixtures
import com.hitbosss.testing.UploadTestKit
import com.hitbosss.testing.UploadTestKit.FINAL_BYTES
import com.hitbosss.testing.UploadTestKit.ID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.QueueDispatcher
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

/**
 * [UploadWorker] con `TestListenableWorkerBuilder`: traduce cada `UploadOutcome` a su `Result`, va en primer plano
 * (`dataSync`) si se puede y sigue si no, y publica el progreso. El API es un MockWebServer; el `PUT` va por el cliente
 * S3 inyectado de debug, con el S3 falso (A25): la URL firmada es la del bucket real del ejemplo y no sale nada.
 */
@RunWith(AndroidJUnit4::class)
class UploadWorkerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val api = MockWebServer()
    private lateinit var store: PendingHitStore
    private val foregrounds = CopyOnWriteArrayList<ForegroundInfo>()
    private val progress = CopyOnWriteArrayList<Float>()
    private lateinit var batch: UploadBatch

    @Before
    fun setUp() {
        (api.dispatcher as QueueDispatcher)
            .setFailFast(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        api.start()
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
        store = PendingHitStore(context)
        batch = UploadBatch(store)
    }

    @After
    fun tearDown() {
        api.shutdown()
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
    }

    @Test
    fun `camino feliz en primer plano dataSync, con progreso, publica y no sale nada a amazonaws`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Creating), UploadTestKit.finalVideo(context.cacheDir))
        enqueueApi(createdWithRealBucketUrl(), 201)
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))

        val result = worker().doWork()

        assertEquals(ListenableWorker.Result.success(workDataOf(UploadWorker.KEY_OUTCOME to "published")), result)
        assertEquals(PendingHitState.Published, store.get(ID)!!.state)
        assertFalse(store.videoFile(ID).exists())
        // Solo create y complete llegan al API; el PUT lo contestó el S3 falso sin red.
        assertEquals("/api/v2/hits", api.takeRequest().path)
        assertEquals("/api/v2/hits/812/complete", api.takeRequest().path)
        assertEquals(2, api.requestCount)
        // En primer plano desde el principio, tipo dataSync, y la notificación sigue el progreso.
        assertTrue(foregrounds.isNotEmpty())
        foregrounds.forEach {
            assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC, it.foregroundServiceType)
            assertEquals(UploadNotifications.FOREGROUND_ID, it.notificationId)
        }
        assertTrue(foregrounds.size > 1)
        assertEquals(1f, progress.last())
        // «Preparando» hasta el PUT; después «Subiendo» con su %.
        assertEquals(context.getString(R.string.upload_notif_preparing), foregrounds.first().notification.text())
        assertTrue(foregrounds.drop(1).all {
            it.notification.text().startsWith(context.getString(R.string.upload_notif_uploading, ""))
        })
    }

    /**
     * F15.23: una sola notificación por subida. Mientras sube, solo la de primer plano ([UploadNotifications.FOREGROUND_ID],
     * sin etiqueta); la de estado del Hit ([UploadNotifications.STATUS_ID], etiqueta = `clientHitId`) que quedara de una
     * pasada anterior («Esperando conexión») se quita antes de ir a primer plano; al acabar, solo la de estado.
     */
    @Test
    fun `una sola notificacion por subida - la de estado anterior se quita antes del primer plano y la final la sustituye`() =
        runBlocking<Unit> {
            store.create(UploadTestKit.prepared(PendingHitState.Creating), UploadTestKit.finalVideo(context.cacheDir))
            UploadNotifications(context).show(UploadNotice.WaitingNetwork(store.get(ID)!!, 0.4f))
            assertNotNull(statusNotification())
            enqueueApi(createdWithRealBucketUrl(), 201)
            enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))
            val statusWhileForeground = CopyOnWriteArrayList<Notification?>()

            worker(foreground = ForegroundUpdater { _, _, info ->
                foregrounds += info
                statusWhileForeground += statusNotification()
                ImmediateFuture(null)
            }).doWork()

            assertTrue(foregrounds.size > 1)
            foregrounds.forEach { assertEquals(UploadNotifications.FOREGROUND_ID, it.notificationId) }
            assertTrue(statusWhileForeground.all { it == null })
            val manager = context.getSystemService(NotificationManager::class.java)
            val posted = shadowOf(manager).activeNotifications
            assertEquals(1, posted.size)
            assertEquals(ID, posted.single().tag)
            assertEquals(UploadNotifications.STATUS_ID, posted.single().id)
            assertTrue(posted.single().notification.title().startsWith(context.getString(R.string.upload_notif_published)))
        }

    @Test
    fun `con otro Hit en cola la notificacion es Varios Hits, 1 de 2, con Ver`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Creating), UploadTestKit.finalVideo(context.cacheDir))
        store.create(
            UploadTestKit.prepared(PendingHitState.Queued).copy(clientHitId = OTHER_ID, createdAt = 1700000100L),
            UploadTestKit.finalVideo(context.cacheDir),
        )
        enqueueApi(createdWithRealBucketUrl(), 201)
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))

        worker().doWork()

        val many = context.getString(R.string.upload_notif_many_title, "2")
        assertTrue(foregrounds.isNotEmpty())
        foregrounds.forEach { assertEquals(many, it.notification.title()) }
        assertTrue(
            foregrounds.last().notification.text()
                .startsWith(context.getString(R.string.upload_notif_many_text, "1", "2", "")),
        )
        assertEquals(context.getString(R.string.upload_notif_view), foregrounds.last().notification.actions.single().title)
        // El segundo, tras publicarse el primero: 2 de 2.
        assertEquals(UploadBatchPosition(index = 2, total = 2), batch.positionOf(store.get(OTHER_ID)!!))
    }

    @Test
    fun `una pasada que retoma en Completing no dice Preparando`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Completing, hitId = 812), UploadTestKit.finalVideo(context.cacheDir))
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))

        worker().doWork()

        val text = foregrounds.single().notification.text()
        assertTrue(text.startsWith(context.getString(R.string.upload_notif_uploading, "")))
        assertTrue("100" in text)
    }

    @Test
    fun `si setForeground lanza ForegroundServiceStartNotAllowedException la subida sigue sin servicio`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Creating), UploadTestKit.finalVideo(context.cacheDir))
        enqueueApi(createdWithRealBucketUrl(), 201)
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))
        var attempts = 0
        val refusing = ForegroundUpdater { _, _, _ ->
            attempts++
            ImmediateFuture(ForegroundServiceStartNotAllowedException("app en segundo plano"))
        }

        val result = worker(foreground = refusing).doWork()

        assertEquals(ListenableWorker.Result.success(workDataOf(UploadWorker.KEY_OUTCOME to "published")), result)
        assertEquals(PendingHitState.Published, store.get(ID)!!.state)
        // Se intentó una vez y no se insiste en cada progreso.
        assertEquals(1, attempts)
        assertEquals(1f, progress.last())
        // «Subida detenida» mientras tanto; al publicar la sustituye «Hit publicado», que suena.
        val notification = statusNotification()!!
        assertTrue(notification.title().startsWith(context.getString(R.string.upload_notif_published)))
        assertEquals(UploadNotifications.ALERTS_CHANNEL_ID, notification.channelId)
    }

    @Test
    fun `un fallo pasajero pide reintento y conserva el video y el paso`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Creating), UploadTestKit.finalVideo(context.cacheDir))
        api.enqueue(MockResponse().setResponseCode(503))

        assertEquals(ListenableWorker.Result.retry(), worker().doWork())
        assertEquals(PendingHitState.Creating, store.get(ID)!!.state)
        assertTrue(store.videoFile(ID).exists())
    }

    @Test
    fun `NeedsAction y Failed terminan sin reintento`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Creating), UploadTestKit.finalVideo(context.cacheDir))
        enqueueApi(OpenApiFixtures.read("createHit.409.USER_BODYWEIGHT_REQUIRED.json"), 409)

        assertEquals(
            ListenableWorker.Result.failure(workDataOf(UploadWorker.KEY_OUTCOME to "needs_action")),
            worker().doWork(),
        )
        assertEquals(PendingHitState.NeedsAction, store.get(ID)!!.state)

        // Sin vídeo local no se puede subir: Failed.
        store.update(ID) { it.copy(state = PendingHitState.Queued, video = null) }
        store.deleteVideo(ID)
        assertEquals(
            ListenableWorker.Result.failure(workDataOf(UploadWorker.KEY_OUTCOME to "failed")),
            worker().doWork(),
        )
    }

    @Test
    fun `cancelado, inexistente o sin id no sube nada`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Cancelled, hitId = 812), UploadTestKit.finalVideo(context.cacheDir))
        assertEquals(
            ListenableWorker.Result.success(workDataOf(UploadWorker.KEY_OUTCOME to "skipped")),
            worker().doWork(),
        )
        assertEquals(
            ListenableWorker.Result.success(workDataOf(UploadWorker.KEY_OUTCOME to "skipped")),
            worker(id = "no-existe").doWork(),
        )
        assertEquals(ListenableWorker.Result.failure(), worker(id = null).doWork())
        assertEquals(0, api.requestCount)
        assertTrue(foregrounds.isEmpty())
        assertTrue(store.videoFile(ID).exists())
    }

    @Test
    fun `al publicar la notificacion pasa a Hit publicado con Ver Hit`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Creating), UploadTestKit.finalVideo(context.cacheDir))
        enqueueApi(createdWithRealBucketUrl(), 201)
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))

        worker().doWork()

        val notification = statusNotification()!!
        // Suena: canal de avisos y sin «solo avisar una vez» (sustituye a la de estado del Hit si la había).
        assertEquals(UploadNotifications.ALERTS_CHANNEL_ID, notification.channelId)
        assertTrue(notification.flags and Notification.FLAG_ONLY_ALERT_ONCE == 0)
        assertTrue(notification.title().startsWith(context.getString(R.string.upload_notif_published)))
        assertEquals(context.getString(R.string.upload_notif_view_hit), notification.actions.single().title)
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT == 0)
    }

    @Test
    fun `un Retry sin red deja Esperando conexion fija con Cancelar`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Creating), UploadTestKit.finalVideo(context.cacheDir))
        api.enqueue(MockResponse().setResponseCode(503))

        assertEquals(ListenableWorker.Result.retry(), worker(online = false, runAttemptCount = 10).doWork())

        val notification = statusNotification()!!
        assertTrue(notification.text().startsWith(context.getString(R.string.upload_notif_waiting_network, "")))
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertEquals(context.getString(R.string.common_cancel), notification.actions.single().title)
        // Sin red no se agota el tope: sigue en su paso.
        assertEquals(PendingHitState.Creating, store.get(ID)!!.state)
    }

    @Test
    fun `parado por WorkManager al irse la red deja Esperando conexion`() {
        store.create(UploadTestKit.prepared(PendingHitState.Completing, hitId = 812), UploadTestKit.finalVideo(context.cacheDir))
        api.enqueue(MockResponse().setHeadersDelay(2, TimeUnit.SECONDS))
        val worker = worker(online = false)

        val future = worker.startWork()
        api.takeRequest(5, TimeUnit.SECONDS)!!
        worker.stop(androidx.work.WorkInfo.STOP_REASON_CONSTRAINT_CONNECTIVITY)
        runCatching { future.get(5, TimeUnit.SECONDS) }

        // La notificación se pone al acabar de pararse (tras cancelar el futuro).
        val until = System.currentTimeMillis() + 5_000
        while (statusNotification() == null && System.currentTimeMillis() < until) Thread.sleep(10)
        val notification = statusNotification()!!
        assertTrue(notification.text().startsWith(context.getString(R.string.upload_notif_waiting_network, "")))
        // Retoma por su paso al volver la red.
        assertEquals(PendingHitState.Completing, store.get(ID)!!.state)
    }

    @Test
    fun `un Retry con red reintenta con Reintentando y suma uno a la cuenta propia`() = runBlocking<Unit> {
        store.create(
            UploadTestKit.prepared(PendingHitState.Creating).copy(networkRetries = UploadWorker.MAX_NETWORK_RETRIES - 2),
            UploadTestKit.finalVideo(context.cacheDir),
        )
        api.enqueue(MockResponse().setResponseCode(503))

        // `runAttemptCount` alto (cortes de red anteriores) no cuenta para el tope.
        val result = worker(runAttemptCount = 20).doWork()

        assertEquals(ListenableWorker.Result.retry(), result)
        assertRetrying(statusNotification())
        assertEquals(PendingHitState.Creating, store.get(ID)!!.state)
        assertEquals(UploadWorker.MAX_NETWORK_RETRIES - 1, store.get(ID)!!.networkRetries)
    }

    /**
     * F15.34: entre intentos la notificación de estado dice «Reintentando…» (fija, con Cancelar); el intento siguiente
     * la quita antes de ir a primer plano y, al publicar, queda solo «Hit publicado». Una sola activa en todo momento.
     */
    @Test
    fun `Reintentando entre intentos, el siguiente vuelve a primer plano y al publicar queda Hit publicado`() =
        runBlocking<Unit> {
            store.create(UploadTestKit.prepared(PendingHitState.Creating), UploadTestKit.finalVideo(context.cacheDir))
            val manager = context.getSystemService(NotificationManager::class.java)
            api.enqueue(MockResponse().setResponseCode(503))

            assertEquals(ListenableWorker.Result.retry(), worker().doWork())

            val waiting = shadowOf(manager).activeNotifications
            assertEquals(1, waiting.size)
            assertEquals(ID, waiting.single().tag)
            assertEquals(UploadNotifications.STATUS_ID, waiting.single().id)
            assertRetrying(waiting.single().notification)

            foregrounds.clear()
            enqueueApi(createdWithRealBucketUrl(), 201)
            enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))
            val statusWhileForeground = CopyOnWriteArrayList<Notification?>()

            val result = worker(runAttemptCount = 1, foreground = ForegroundUpdater { _, _, info ->
                foregrounds += info
                statusWhileForeground += statusNotification()
                ImmediateFuture(null)
            }).doWork()

            assertEquals(ListenableWorker.Result.success(workDataOf(UploadWorker.KEY_OUTCOME to "published")), result)
            // En el intento siguiente, solo la de primer plano: «Preparando» y después «Subiendo».
            assertTrue(foregrounds.size > 1)
            foregrounds.forEach { assertEquals(UploadNotifications.FOREGROUND_ID, it.notificationId) }
            assertEquals(context.getString(R.string.upload_notif_preparing), foregrounds.first().notification.text())
            assertTrue(statusWhileForeground.all { it == null })
            val posted = shadowOf(manager).activeNotifications
            assertEquals(1, posted.size)
            assertEquals(UploadNotifications.STATUS_ID, posted.single().id)
            assertTrue(posted.single().notification.title().startsWith(context.getString(R.string.upload_notif_published)))
        }

    @Test
    fun `Retry sin red y paradas por conectividad no gastan el tope`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Creating), UploadTestKit.finalVideo(context.cacheDir))
        repeat(UploadWorker.MAX_NETWORK_RETRIES + 1) { attempt ->
            api.enqueue(MockResponse().setResponseCode(503))
            assertEquals(ListenableWorker.Result.retry(), worker(online = false, runAttemptCount = attempt).doWork())
        }
        stopByConnectivity(runAttemptCount = 7)
        stopByConnectivity(runAttemptCount = 8)
        api.enqueue(MockResponse().setResponseCode(503))

        assertEquals(ListenableWorker.Result.retry(), worker(online = true, runAttemptCount = 9).doWork())
        assertEquals(PendingHitState.Creating, store.get(ID)!!.state)
        assertEquals(1, store.get(ID)!!.networkRetries)
    }

    @Test
    fun `el tope salta tras 5 Retry con red, pasa a Failed y avisa No se pudo subir`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Creating), UploadTestKit.finalVideo(context.cacheDir))
        repeat(UploadWorker.MAX_NETWORK_RETRIES - 1) { attempt ->
            api.enqueue(MockResponse().setResponseCode(503))
            assertEquals(ListenableWorker.Result.retry(), worker(runAttemptCount = attempt).doWork())
        }
        api.enqueue(MockResponse().setResponseCode(503))

        val result = worker(runAttemptCount = UploadWorker.MAX_NETWORK_RETRIES - 1).doWork()

        assertEquals(ListenableWorker.Result.failure(workDataOf(UploadWorker.KEY_OUTCOME to "failed")), result)
        val hit = store.get(ID)!!
        assertEquals(PendingHitState.Failed, hit.state)
        assertEquals("HTTP 503", hit.lastError?.message)
        assertTrue(store.videoFile(ID).exists())
        val notification = statusNotification()!!
        assertEquals(UploadNotifications.ALERTS_CHANNEL_ID, notification.channelId)
        assertEquals(context.getString(R.string.upload_notif_failed_title), notification.title())
    }

    /**
     * API en mantenimiento (F6.16): cada llamada da 503 `MAINTENANCE` durante horas. El Hit nunca pasa a `Failed` ni se
     * borra su vídeo: se reintenta con espera, sin gastar el tope, y conserva el paso.
     */
    @Test
    fun `un 503 MAINTENANCE al crear no gasta el tope ni da el Hit por fallido`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Creating), UploadTestKit.finalVideo(context.cacheDir))
        repeat(UploadWorker.MAX_NETWORK_RETRIES * 2) { attempt ->
            api.enqueue(maintenance())
            assertEquals(ListenableWorker.Result.retry(), worker(runAttemptCount = attempt).doWork())
        }

        val hit = store.get(ID)!!
        assertEquals(PendingHitState.Creating, hit.state)
        assertEquals(0, hit.networkRetries)
        assertEquals("MAINTENANCE", hit.lastError?.errorCode)
        assertTrue(store.videoFile(ID).exists())
        // Mientras dura el mantenimiento, «Reintentando…» (F15.34).
        assertRetrying(statusNotification())
    }

    @Test
    fun `un 503 MAINTENANCE en complete deja el Hit en Completing con su video`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Completing, hitId = 812), UploadTestKit.finalVideo(context.cacheDir))
        repeat(UploadWorker.MAX_NETWORK_RETRIES * 2) { attempt ->
            api.enqueue(maintenance())
            assertEquals(ListenableWorker.Result.retry(), worker(runAttemptCount = attempt).doWork())
        }

        val hit = store.get(ID)!!
        assertEquals(PendingHitState.Completing, hit.state)
        assertEquals(0, hit.networkRetries)
        assertTrue(store.videoFile(ID).exists())
        // «Reintentando…» con la barra llena: el vídeo ya estaba entregado (como su «Subiendo · 100 %»).
        val notification = statusNotification()
        assertRetrying(notification)
        assertEquals(100, notification!!.extras.getInt(Notification.EXTRA_PROGRESS))
        assertTrue(api.takeRequest().path!!.endsWith("/v2/hits/812/complete"))
    }

    /**
     * La pasada no arrastra el aviso de mantenimiento de la anterior: si acabara en `Retry` sin error propio (un fallo
     * de disco), contaría para el tope y no reintentaría para siempre. Se mira el `meta` cuando llega la llamada.
     */
    @Test
    fun `cada pasada empieza sin el aviso de mantenimiento de la anterior`() = runBlocking<Unit> {
        store.create(
            UploadTestKit.prepared(PendingHitState.Creating).copy(lastError = PendingError("MAINTENANCE", "maintenance")),
            UploadTestKit.finalVideo(context.cacheDir),
        )
        val seen = CopyOnWriteArrayList<PendingError?>()
        api.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                seen += store.get(ID)!!.lastError
                return MockResponse().setResponseCode(503)
            }
        }

        assertEquals(ListenableWorker.Result.retry(), worker().doWork())

        assertEquals(listOf<PendingError?>(null), seen)
        // Un 503 que no es de mantenimiento sí cuenta.
        assertEquals(1, store.get(ID)!!.networkRetries)
    }

    /** `components/examples/MAINTENANCE` del OpenAPI v2 (hitbosss-api F6.16), con su `Retry-After`. */
    private fun maintenance() = MockResponse().setResponseCode(503).setHeader("Content-Type", "application/json")
        .setHeader("Retry-After", "60")
        .setBody(
            """{"error":"The service is under maintenance, please try again later.","code":9001,""" +
                """"errorCode":"MAINTENANCE","requestId":"3e9a0b6c","details":{"until":1900000000}}""",
        )

    @Test
    fun `sin servicio en primer plano, Subida detenida con Abrir, tambien tras pararla el sistema`() {
        store.create(UploadTestKit.prepared(PendingHitState.Completing, hitId = 812), UploadTestKit.finalVideo(context.cacheDir))
        api.enqueue(MockResponse().setHeadersDelay(2, TimeUnit.SECONDS))
        val refusing = ForegroundUpdater { _, _, _ -> ImmediateFuture(ForegroundServiceStartNotAllowedException("fondo")) }
        val worker = worker(online = true, foreground = refusing)

        val future = worker.startWork()
        api.takeRequest(5, TimeUnit.SECONDS)!!
        // Sin servicio (el proceso se puede congelar), «Subida detenida» desde el principio y no un % que se quede fijo.
        assertEquals(context.getString(R.string.upload_notif_stopped_title), statusNotification()!!.title())
        stopLikeWorkManager(worker, future, androidx.work.WorkInfo.STOP_REASON_QUOTA)

        val stopped = context.getString(R.string.upload_notif_stopped_title)
        val until = System.currentTimeMillis() + 5_000
        while (statusNotification()?.title() != stopped && System.currentTimeMillis() < until) Thread.sleep(10)
        val notification = statusNotification()!!
        assertEquals(stopped, notification.title())
        assertEquals(context.getString(R.string.upload_notif_stopped_text), notification.text())
        assertEquals(context.getString(R.string.upload_notif_open), notification.actions.single().title)
        assertEquals(UploadNotifications.PROGRESS_CHANNEL_ID, notification.channelId)
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT == 0)
        // Nada cambia en la subida: retoma por su paso.
        assertEquals(PendingHitState.Completing, store.get(ID)!!.state)
    }

    @Test
    fun `en primer plano, el tope de dataSync tambien deja Subida detenida`() {
        store.create(UploadTestKit.prepared(PendingHitState.Completing, hitId = 812), UploadTestKit.finalVideo(context.cacheDir))
        api.enqueue(MockResponse().setHeadersDelay(2, TimeUnit.SECONDS))
        val worker = worker(online = true)

        val future = worker.startWork()
        api.takeRequest(5, TimeUnit.SECONDS)!!
        stopLikeWorkManager(worker, future, androidx.work.WorkInfo.STOP_REASON_FOREGROUND_SERVICE_TIMEOUT)

        val until = System.currentTimeMillis() + 5_000
        while (statusNotification() == null && System.currentTimeMillis() < until) Thread.sleep(10)
        assertEquals(context.getString(R.string.upload_notif_stopped_title), statusNotification()!!.title())
    }

    /**
     * F15.34: la app quita el trabajo (borrar el Hit, cuenta eliminada) con una llamada en vuelo que la pasada devuelve
     * como `Retry`: no hay intento siguiente, así que no se deja «Reintentando…».
     */
    @Test
    fun `parado por la app con la pasada acabando en Retry no deja Reintentando`() {
        store.create(UploadTestKit.prepared(PendingHitState.Completing, hitId = 812), UploadTestKit.finalVideo(context.cacheDir))
        api.enqueue(MockResponse().setResponseCode(503).setHeadersDelay(1, TimeUnit.SECONDS))
        val worker = worker(online = true)

        val future = worker.startWork()
        api.takeRequest(5, TimeUnit.SECONDS)!!
        // Solo `stop`: la pasada sigue hasta su 503 y acaba en `Retry` con el trabajo ya parado.
        worker.stop(androidx.work.WorkInfo.STOP_REASON_CANCELLED_BY_APP)

        assertEquals(ListenableWorker.Result.retry(), future.get(5, TimeUnit.SECONDS))
        assertEquals(null, statusNotification())
    }

    @Test
    fun `parado por la app (quitar el trabajo) quita la de Subida detenida`() {
        store.create(UploadTestKit.prepared(PendingHitState.Completing, hitId = 812), UploadTestKit.finalVideo(context.cacheDir))
        api.enqueue(MockResponse().setHeadersDelay(2, TimeUnit.SECONDS))
        val refusing = ForegroundUpdater { _, _, _ -> ImmediateFuture(ForegroundServiceStartNotAllowedException("fondo")) }
        val worker = worker(online = true, foreground = refusing)

        val future = worker.startWork()
        api.takeRequest(5, TimeUnit.SECONDS)!!
        stopLikeWorkManager(worker, future, androidx.work.WorkInfo.STOP_REASON_CANCELLED_BY_APP)

        val until = System.currentTimeMillis() + 5_000
        while (statusNotification() != null && System.currentTimeMillis() < until) Thread.sleep(10)
        assertEquals(null, statusNotification())
        assertEquals(PendingHitState.Completing, store.get(ID)!!.state)
    }

    @Test
    fun `NeedsAction avisa No se pudo subir en el canal de avisos`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Creating), UploadTestKit.finalVideo(context.cacheDir))
        enqueueApi(OpenApiFixtures.read("createHit.409.USER_BODYWEIGHT_REQUIRED.json"), 409)

        worker().doWork()

        val notification = statusNotification()!!
        assertEquals(UploadNotifications.ALERTS_CHANNEL_ID, notification.channelId)
        assertEquals(context.getString(R.string.upload_notif_failed_title), notification.title())
    }

    @Test
    fun `getForegroundInfo da una notificacion en curso de tipo dataSync`() = runBlocking<Unit> {
        val info = worker().getForegroundInfo()

        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC, info.foregroundServiceType)
        assertEquals(UploadNotifications.PROGRESS_CHANNEL_ID, info.notification.channelId)
        assertTrue(info.notification.flags and android.app.Notification.FLAG_ONGOING_EVENT != 0)
    }

    @Test
    fun `la app crea el worker con Hilt (HiltWorkerFactory de workManagerConfiguration)`() {
        val app = context as HitbosssApp

        val worker = TestListenableWorkerBuilder<UploadWorker>(context)
            .setInputData(workDataOf(UploadWorker.KEY_CLIENT_HIT_ID to ID))
            .setWorkerFactory(app.workManagerConfiguration.workerFactory)
            .build()

        assertTrue(worker is UploadWorker)
    }

    // ── Ayudas ──────────────────────────────────────────────────────────────────────────────────────────────────

    private fun worker(
        id: String? = ID,
        online: Boolean = true,
        runAttemptCount: Int = 0,
        foreground: ForegroundUpdater = ForegroundUpdater { _, _, info ->
            foregrounds += info
            ImmediateFuture(null)
        },
    ): UploadWorker {
        val pipeline = UploadTestKit.pipeline(store, api.url("/api/").toString(), s3 = NetworkModule.provideS3OkHttpClient())
        return TestListenableWorkerBuilder<UploadWorker>(context)
            .setInputData(id?.let { workDataOf(UploadWorker.KEY_CLIENT_HIT_ID to it) } ?: Data.EMPTY)
            .setWorkerFactory(object : WorkerFactory() {
                override fun createWorker(appContext: Context, workerClassName: String, workerParameters: WorkerParameters) =
                    UploadWorker(
                        appContext,
                        workerParameters,
                        pipeline,
                        store,
                        UploadNotifications(appContext),
                        ConnectivityObserver(MutableStateFlow(online)),
                        batch,
                    )
            })
            .setForegroundUpdater(foreground)
            .setRunAttemptCount(runAttemptCount)
            .setProgressUpdater(ProgressUpdater { _, _, data ->
                progress += data.getFloat(UploadWorker.KEY_PROGRESS, -1f)
                ImmediateFuture(null)
            })
            .build()
    }

    /** Como `WorkerWrapper`: primero `stop(reason)` y después cancela el futuro (el `stop` solo no corta la pasada). */
    private fun stopLikeWorkManager(worker: ListenableWorker, future: ListenableFuture<*>, reason: Int) {
        worker.stop(reason)
        future.cancel(true)
        runCatching { future.get(5, TimeUnit.SECONDS) }
    }

    /** Una pasada que WorkManager para por falta de red con el `complete` en vuelo. */
    private fun stopByConnectivity(runAttemptCount: Int) {
        store.update(ID) { it.copy(state = PendingHitState.Completing, hitId = 812) }
        api.enqueue(MockResponse().setHeadersDelay(2, TimeUnit.SECONDS))
        val worker = worker(online = false, runAttemptCount = runAttemptCount)
        val future = worker.startWork()
        api.takeRequest(5, TimeUnit.SECONDS)!!
        worker.stop(androidx.work.WorkInfo.STOP_REASON_CONSTRAINT_CONNECTIVITY)
        runCatching { future.get(5, TimeUnit.SECONDS) }
        val until = System.currentTimeMillis() + 5_000
        while (store.get(ID)?.lastError?.message?.startsWith("stopped") != true && System.currentTimeMillis() < until) {
            Thread.sleep(10)
        }
        store.update(ID) { it.copy(state = PendingHitState.Creating) }
    }

    /** «Reintentando…» (F15.34): fija, en el canal de progreso, con Cancelar. */
    private fun assertRetrying(notification: Notification?) {
        assertNotNull(notification)
        assertEquals(context.getString(R.string.upload_notif_retrying), notification!!.text())
        assertEquals(UploadNotifications.PROGRESS_CHANNEL_ID, notification.channelId)
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertEquals(context.getString(R.string.common_cancel), notification.actions.single().title)
    }

    /** La notificación de estado del Hit (la de primer plano la gestiona WorkManager). */
    private fun statusNotification(): Notification? =
        shadowOf(context.getSystemService(NotificationManager::class.java))
            .getNotification(ID, UploadNotifications.STATUS_ID)

    private companion object {
        const val OTHER_ID = "0B8E5F3A-1C2D-4E6F-8A9B-3C4D5E6F7A8B"
    }

    private fun Notification.title() = extras.getCharSequence(Notification.EXTRA_TITLE).toString()

    private fun Notification.text() = extras.getCharSequence(Notification.EXTRA_TEXT).toString()

    private fun enqueueApi(body: String, code: Int = 200) {
        api.enqueue(MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body))
    }

    /** Ejemplo del OpenAPI tal cual (URL del bucket real), con el tamaño firmado del fichero y sin caducar. */
    private fun createdWithRealBucketUrl(): String {
        val body = OpenApiFixtures.read("createHit.201.json")
            .replace("\"48000000\"", "\"${FINAL_BYTES.size}\"")
            .replace("1700003600", "4102444800")
        check("amazonaws.com" in body)
        return body
    }

    /** `ListenableFuture` ya resuelto (con [error] = fallido, como lo devuelve el sistema). */
    private class ImmediateFuture(private val error: Throwable?) : ListenableFuture<Void> {
        override fun addListener(listener: Runnable, executor: Executor) = executor.execute(listener)
        override fun cancel(mayInterruptIfRunning: Boolean) = false
        override fun isCancelled() = false
        override fun isDone() = true
        override fun get(): Void? = if (error != null) throw ExecutionException(error) else null
        override fun get(timeout: Long, unit: TimeUnit): Void? = get()
    }
}
