package com.hitbosss.core.upload

import android.app.ForegroundServiceStartNotAllowedException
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
import com.hitbosss.core.di.NetworkModule
import com.hitbosss.testing.OpenApiFixtures
import com.hitbosss.testing.UploadTestKit
import com.hitbosss.testing.UploadTestKit.FINAL_BYTES
import com.hitbosss.testing.UploadTestKit.ID
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.QueueDispatcher
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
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

    @Before
    fun setUp() {
        (api.dispatcher as QueueDispatcher)
            .setFailFast(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        api.start()
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
        store = PendingHitStore(context)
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
            assertEquals(UploadForegroundNotification.NOTIFICATION_ID, it.notificationId)
        }
        assertTrue(foregrounds.size > 1)
        assertEquals(1f, progress.last())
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
    fun `getForegroundInfo da una notificacion en curso de tipo dataSync`() = runBlocking<Unit> {
        val info = worker().getForegroundInfo()

        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC, info.foregroundServiceType)
        assertEquals(UploadForegroundNotification.CHANNEL_ID, info.notification.channelId)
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
                    UploadWorker(appContext, workerParameters, pipeline, store)
            })
            .setForegroundUpdater(foreground)
            .setProgressUpdater(ProgressUpdater { _, _, data ->
                progress += data.getFloat(UploadWorker.KEY_PROGRESS, -1f)
                ImmediateFuture(null)
            })
            .build()
    }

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
