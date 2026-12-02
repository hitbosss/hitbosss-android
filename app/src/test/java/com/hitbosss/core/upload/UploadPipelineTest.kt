package com.hitbosss.core.upload

import com.hitbosss.core.network.MaintenanceInterceptor
import com.hitbosss.core.network.MaintenanceMonitor
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.RefreshReason
import com.hitbosss.core.SessionEvents
import com.hitbosss.core.di.NetworkModule
import com.hitbosss.core.network.AuthInterceptor
import com.hitbosss.core.network.TokenAuthenticator
import com.hitbosss.core.network.TokenRefresh
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.testing.OpenApiFixtures
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.QueueDispatcher
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * [UploadPipeline] contra dos MockWebServer (API v2 y S3) con los ejemplos del OpenAPI (04-testing §2 «Subida»). El
 * almacén es el real sobre `filesDir` de Robolectric; el export, un doble que escribe bytes conocidos.
 */
@RunWith(AndroidJUnit4::class)
class UploadPipelineTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val api = MockWebServer()
    private val s3 = MockWebServer()
    private val json = NetworkModule.provideJson()
    private lateinit var store: PendingHitStore
    private val exporter = FakeExporter()
    private var sessionUid: String? = UID
    private val refresh = RefreshCoordinator()
    private val sessionEvents = SessionEvents()

    @Before
    fun setUp() {
        // Sin respuesta en cola = sin red (nunca se queda colgado esperando).
        for (server in listOf(api, s3)) {
            (server.dispatcher as QueueDispatcher)
                .setFailFast(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
            server.start()
        }
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
        store = PendingHitStore(context).apply { clock = { NOW } }
    }

    @After
    fun tearDown() {
        api.shutdown()
        s3.shutdown()
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
    }

    private fun pipeline(): UploadPipeline {
        val client = NetworkModule.provideOkHttpClient(
            AuthInterceptor { "token-falso" },
            TokenAuthenticator(refreshToken = { TokenRefresh.NoSession }, sessionEvents = sessionEvents),
            MaintenanceInterceptor(MaintenanceMonitor()),
        )
        return UploadPipeline(
            store = store,
            api = NetworkModule.hitbosssApiV2(api.url("/api/").toString(), json, client),
            json = json,
            s3 = NetworkModule.s3OkHttpClient(),
            exporter = exporter,
            auth = FakeAuth { sessionUid },
            refresh = refresh,
        ).apply {
            clock = { NOW }
            videoNotReceivedDelayMs = 1
        }
    }

    // ── Camino feliz y cabeceras ────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `camino feliz exporta, crea, sube con las cabeceras exactas, completa y solo entonces borra el video`() = runTest {
        store.create(queued(), recording())
        enqueueApi(pendingWithS3Url("createHit.201.json", signedSize = EXPORTED.size), 201)
        s3.enqueue(MockResponse().setResponseCode(200))
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))
        val progress = mutableListOf<Float>()

        val outcome = pipeline().run(ID) { progress += it }

        // Export con el recorte guardado sobre la grabación original.
        assertEquals(listOf(PendingTrim(1.0, 9.0)), exporter.trims)
        assertArrayEquals(RAW, exporter.sources.single())

        val create = api.takeRequest()
        assertEquals("POST", create.method)
        assertEquals("/api/v2/hits", create.path)
        assertEquals("Bearer token-falso", create.getHeader("Authorization"))
        val body = json.parseToJsonElement(create.body.readUtf8()).jsonObject
        assertEquals(ID, body["clientHitId"]!!.jsonPrimitive.content)
        assertEquals("powerlifting", body["sport"]!!.jsonPrimitive.content)
        assertEquals("squat", body["exercise"]!!.jsonPrimitive.content)
        assertEquals("metric", body["unit"]!!.jsonPrimitive.content)
        assertEquals(PERFORMED_AT, body["performedAt"]!!.jsonPrimitive.long)
        assertEquals(
            json.parseToJsonElement("""[{"type":"bar","weight":20.0},{"type":"plates","weight":132.5}]"""),
            body["load"],
        )
        assertEquals(json.parseToJsonElement("""{"weighInStart":0.0,"weighInEnd":3.0,"liftStart":3.0}"""), body["segments"])
        // `sizeBytes` y duración del fichero **final** (el exportado), no de la grabación.
        assertEquals(
            json.parseToJsonElement("""{"contentType":"video/mp4","sizeBytes":${EXPORTED.size},"durationSeconds":7.5}"""),
            body["video"],
        )
        // Hit normal: sin registro que sustituir, el campo no va.
        assertNull(body["trainingId"])

        val put = s3.takeRequest()
        assertEquals("PUT", put.method)
        // El `Content-Length` que llega es el firmado y el del fichero.
        assertEquals(EXPORTED.size.toLong(), put.bodySize)
        assertEquals("/hitbosss-media/videos/clip.mp4?X-Amz-Signature=firma", put.path)
        assertEquals("video/mp4", put.getHeader("Content-Type"))
        assertEquals(EXPORTED.size.toString(), put.getHeader("Content-Length"))
        assertNull(put.getHeader("Transfer-Encoding"))
        assertNull(put.getHeader("Authorization"))
        assertNull(put.getHeader("X-App-Version"))
        assertNull(put.getHeader("X-Client-Version"))
        assertArrayEquals(EXPORTED, put.body.readByteArray())

        val complete = api.takeRequest()
        assertEquals("POST", complete.method)
        assertEquals("/api/v2/hits/812/complete", complete.path)
        assertEquals("""{"unit":"metric"}""", complete.body.readUtf8())

        outcome as UploadOutcome.Published
        assertEquals(16, outcome.detail?.position)
        assertEquals(21, outcome.detail?.previousPosition)
        val saved = store.get(ID)!!
        assertEquals(PendingHitState.Published, saved.state)
        assertEquals(812, saved.hitId)
        assertEquals(812, saved.published?.hitId)
        assertFalse(store.videoFile(ID).exists())
        assertTrue(store.dir(ID).listFiles()!!.none { it.name.endsWith(".mp4") })
        assertEquals(1f, progress.last())
        assertEquals(1, saved.attempts)
    }

    @Test
    fun `el video final sustituye a la grabacion y el recorte queda aplicado`() = runTest {
        store.create(queued(), recording())
        enqueueApi(OpenApiFixtures.read("createHit.409.USER_BODYWEIGHT_REQUIRED.json"), 409)

        pipeline().run(ID)

        val saved = store.get(ID)!!
        assertArrayEquals(EXPORTED, store.videoFile(ID).readBytes())
        assertEquals(PendingVideo("video/mp4", EXPORTED.size.toLong(), 7.5), saved.video)
        assertNull(saved.trim)
        assertFalse(File(store.dir(ID), UploadPipeline.FINAL).exists())
    }

    // ── Repetición idempotente ──────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `repetir con un Hit ya publicado (200 HitDetail) termina sin subir nada`() = runTest {
        store.create(queued(), recording())
        enqueueApi(OpenApiFixtures.read("createHit.200.alreadyPublished.json"))

        val outcome = pipeline().run(ID)

        assertTrue(outcome is UploadOutcome.Published)
        assertEquals(1, api.requestCount)
        assertEquals(0, s3.requestCount)
        assertEquals(PendingHitState.Published, store.get(ID)!!.state)
        assertFalse(store.videoFile(ID).exists())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `publicar invalida ranking y perfil una sola vez aunque se repita la pasada`() = runTest {
        val ranking = mutableListOf<RefreshReason>()
        val profile = mutableListOf<RefreshReason>()
        val collectors = listOf(
            launch(UnconfinedTestDispatcher(testScheduler)) { refresh.ranking.collect { ranking += it } },
            launch(UnconfinedTestDispatcher(testScheduler)) { refresh.profile.collect { profile += it } },
        )
        store.create(queued(), recording())
        enqueueApi(OpenApiFixtures.read("createHit.200.alreadyPublished.json"))

        assertTrue(pipeline().run(ID) is UploadOutcome.Published)
        // Otra pasada sobre el que ya está `Published` (p. ej. el trabajo repetido): no vuelve a invalidar.
        assertTrue(pipeline().run(ID) is UploadOutcome.Published)

        assertEquals(listOf(RefreshReason.Hits), ranking)
        assertEquals(listOf(RefreshReason.Hits), profile)
        collectors.forEach { it.cancel() }
    }

    @Test
    fun `repetir con el pendiente vivo (200 pendiente) sube a la URL nueva`() = runTest {
        store.create(prepared(PendingHitState.Creating), finalVideo())
        enqueueApi(pendingWithS3Url("createHit.200.stillPending.json"))
        s3.enqueue(MockResponse().setResponseCode(200))
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))

        assertTrue(pipeline().run(ID) is UploadOutcome.Published)
        assertEquals(ID, json.parseToJsonElement(api.takeRequest().body.readUtf8()).jsonObject["clientHitId"]!!.jsonPrimitive.content)
        assertEquals(1, s3.requestCount)
        assertTrue(exporter.trims.isEmpty())
    }

    // ── URL caducada ────────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `un 403 de S3 pide URL nueva y repite el PUT una vez`() = runTest {
        store.create(prepared(PendingHitState.Creating), finalVideo())
        enqueueApi(pendingWithS3Url("createHit.201.json"), 201)
        s3.enqueue(MockResponse().setResponseCode(403))
        enqueueApi(pendingWithS3Url("renewUploadUrl.200.json", path = "/renovada.mp4"))
        s3.enqueue(MockResponse().setResponseCode(200))
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))

        val outcome = pipeline().run(ID)

        assertTrue(outcome is UploadOutcome.Published)
        assertEquals("/api/v2/hits", api.takeRequest().path)
        val renew = api.takeRequest()
        assertEquals("POST", renew.method)
        assertEquals("/api/v2/hits/812/upload-url", renew.path)
        assertEquals("/api/v2/hits/812/complete", api.takeRequest().path)
        assertEquals("/hitbosss-media/videos/clip.mp4?X-Amz-Signature=firma", s3.takeRequest().path)
        val second = s3.takeRequest()
        assertEquals("/renovada.mp4", second.path)
        assertEquals(FINAL_BYTES.size.toString(), second.getHeader("Content-Length"))
    }

    @Test
    fun `un segundo 403 tras renovar no se repite en bucle y conserva el video`() = runTest {
        store.create(prepared(PendingHitState.Creating), finalVideo())
        enqueueApi(pendingWithS3Url("createHit.201.json"), 201)
        s3.enqueue(MockResponse().setResponseCode(403))
        enqueueApi(pendingWithS3Url("renewUploadUrl.200.json"))
        s3.enqueue(MockResponse().setResponseCode(403))

        val outcome = pipeline().run(ID)

        assertTrue(outcome is UploadOutcome.Retry)
        assertEquals(2, s3.requestCount)
        assertEquals(PendingHitState.Uploading, store.get(ID)!!.state)
        assertTrue(store.videoFile(ID).exists())
    }

    @Test
    fun `si el tamano firmado no es el del fichero no se hace el PUT y el video se queda`() = runTest {
        store.create(prepared(PendingHitState.Creating), finalVideo())
        enqueueApi(pendingWithS3Url("createHit.200.stillPending.json", signedSize = 48_000_000))

        val outcome = pipeline().run(ID)

        assertTrue(outcome is UploadOutcome.Failed)
        assertEquals(0, s3.requestCount)
        assertEquals(1, api.requestCount)
        assertEquals(PendingHitState.Failed, store.get(ID)!!.state)
        assertArrayEquals(FINAL_BYTES, store.videoFile(ID).readBytes())
    }

    @Test
    fun `una URL que ya ha caducado se renueva antes de subir`() = runTest {
        store.create(prepared(PendingHitState.Creating), finalVideo())
        enqueueApi(pendingWithS3Url("createHit.201.json", expiresAt = NOW - 10), 201)
        enqueueApi(pendingWithS3Url("renewUploadUrl.200.json", path = "/renovada.mp4"))
        s3.enqueue(MockResponse().setResponseCode(200))
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))

        assertTrue(pipeline().run(ID) is UploadOutcome.Published)
        assertEquals(1, s3.requestCount)
        assertEquals("/renovada.mp4", s3.takeRequest().path)
    }

    // ── RANK_HIT_EXPIRED ────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `RANK_HIT_EXPIRED en complete vuelve a crear con el mismo clientHitId sin avisar`() = runTest {
        store.create(prepared(PendingHitState.Completing, hitId = 812), finalVideo())
        enqueueApi(OpenApiFixtures.read("completeHit.410.RANK_HIT_EXPIRED.json"), 410)
        enqueueApi(pendingWithS3Url("createHit.200.stillPending.json"))
        s3.enqueue(MockResponse().setResponseCode(200))
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))

        val outcome = pipeline().run(ID)

        assertTrue(outcome is UploadOutcome.Published)
        assertEquals("/api/v2/hits/812/complete", api.takeRequest().path)
        val again = api.takeRequest()
        assertEquals("/api/v2/hits", again.path)
        assertEquals(ID, json.parseToJsonElement(again.body.readUtf8()).jsonObject["clientHitId"]!!.jsonPrimitive.content)
        assertEquals(1, s3.requestCount)
    }

    @Test
    fun `RANK_HIT_EXPIRED al renovar la URL tambien vuelve a crear`() = runTest {
        store.create(prepared(PendingHitState.Uploading, hitId = 812), finalVideo())
        enqueueApi(OpenApiFixtures.read("renewUploadUrl.410.RANK_HIT_EXPIRED.json"), 410)
        enqueueApi(pendingWithS3Url("createHit.200.stillPending.json"))
        s3.enqueue(MockResponse().setResponseCode(200))
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))

        assertTrue(pipeline().run(ID) is UploadOutcome.Published)
        assertEquals("/api/v2/hits/812/upload-url", api.takeRequest().path)
        assertEquals("/api/v2/hits", api.takeRequest().path)
    }

    // ── RANK_VIDEO_NOT_RECEIVED ─────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `RANK_VIDEO_NOT_RECEIVED reintenta complete con espera y publica cuando llega`() = runTest {
        store.create(prepared(PendingHitState.Completing, hitId = 812), finalVideo())
        enqueueApi(OpenApiFixtures.read("completeHit.409.RANK_VIDEO_NOT_RECEIVED.json"), 409)
        enqueueApi(OpenApiFixtures.read("completeHit.409.RANK_VIDEO_NOT_RECEIVED.json"), 409)
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))

        assertTrue(pipeline().run(ID) is UploadOutcome.Published)
        assertEquals(3, api.requestCount)
    }

    @Test
    fun `RANK_VIDEO_NOT_RECEIVED tras 3 reintentos pide reintento y la siguiente pasada vuelve a subir`() = runTest {
        store.create(prepared(PendingHitState.Completing, hitId = 812), finalVideo())
        repeat(4) { enqueueApi(OpenApiFixtures.read("completeHit.409.RANK_VIDEO_NOT_RECEIVED.json"), 409) }

        val outcome = pipeline().run(ID)

        assertTrue(outcome is UploadOutcome.Retry)
        assertEquals(4, api.requestCount)
        assertEquals(0, s3.requestCount)
        val saved = store.get(ID)!!
        assertEquals(PendingHitState.Uploading, saved.state)
        assertEquals("RANK_VIDEO_NOT_RECEIVED", saved.lastError?.errorCode)
        assertTrue(store.videoFile(ID).exists())

        // Siguiente pasada: URL nueva, PUT y complete.
        enqueueApi(pendingWithS3Url("renewUploadUrl.200.json"))
        s3.enqueue(MockResponse().setResponseCode(200))
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))
        assertTrue(pipeline().run(ID) is UploadOutcome.Published)
        assertEquals(1, s3.requestCount)
    }

    // ── NeedsAction ─────────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `USER_BODYWEIGHT_REQUIRED deja el Hit en NeedsAction, sin subir ni reintentar solo`() = runTest {
        store.create(queued(), recording())
        enqueueApi(OpenApiFixtures.read("createHit.409.USER_BODYWEIGHT_REQUIRED.json"), 409)

        val outcome = pipeline().run(ID)

        assertTrue(outcome is UploadOutcome.NeedsAction)
        val saved = store.get(ID)!!
        assertEquals(PendingHitState.NeedsAction, saved.state)
        assertEquals("USER_BODYWEIGHT_REQUIRED", saved.lastError?.errorCode)
        assertEquals(0, s3.requestCount)
        assertTrue(store.videoFile(ID).exists())
        // No se vuelve a intentar hasta que el usuario corrija y lo encole.
        assertEquals(UploadOutcome.Skipped(SkipReason.NotQueued), pipeline().run(ID))
        assertEquals(1, api.requestCount)
    }

    @Test
    fun `RANK_LOAD_INVALID y PAYLOAD_TOO_LARGE tambien son NeedsAction`() = runTest {
        for (fixture in listOf("createHit.400.RANK_LOAD_INVALID.json" to 400, "createHit.413.PAYLOAD_TOO_LARGE.json" to 413)) {
            store.create(prepared(PendingHitState.Creating), finalVideo())
            enqueueApi(OpenApiFixtures.read(fixture.first), fixture.second)
            assertTrue(fixture.first, pipeline().run(ID) is UploadOutcome.NeedsAction)
        }
    }

    // ── Cancelar ────────────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `cancelar borra el pendiente del servidor con onlyPending y conserva la copia local`() = runTest {
        store.create(prepared(PendingHitState.Uploading, hitId = 812), finalVideo())
        api.enqueue(MockResponse().setResponseCode(204))

        val outcome = pipeline().cancel(ID)

        assertTrue(outcome is UploadOutcome.Cancelled)
        val delete = api.takeRequest()
        assertEquals("DELETE", delete.method)
        assertEquals("/api/v2/hits/812?onlyPending=true", delete.path)
        assertEquals(PendingHitState.Cancelled, store.get(ID)!!.state)
        assertArrayEquals(FINAL_BYTES, store.videoFile(ID).readBytes())
        // Un cancelado no se sube solo.
        assertEquals(UploadOutcome.Skipped(SkipReason.NotQueued), pipeline().run(ID))
        assertEquals(1, api.requestCount)
    }

    @Test
    fun `cancelar con RANK_HIT_NOT_PENDING lo trata como publicado`() = runTest {
        store.create(prepared(PendingHitState.Completing, hitId = 812), finalVideo())
        enqueueApi(OpenApiFixtures.read("deleteHit.409.RANK_HIT_NOT_PENDING.json"), 409)
        enqueueApi(OpenApiFixtures.read("getHit.200.published.json"))

        val outcome = pipeline().cancel(ID)

        assertTrue(outcome is UploadOutcome.Published)
        assertEquals("/api/v2/hits/812?onlyPending=true", api.takeRequest().path)
        val get = api.takeRequest()
        assertEquals("GET", get.method)
        assertEquals("/api/v2/hits/812?unit=metric", get.path)
        assertEquals(PendingHitState.Published, store.get(ID)!!.state)
        assertFalse(store.videoFile(ID).exists())
    }

    @Test
    fun `cancelar sin hitId o con el servidor caido no borra nada local`() = runTest {
        store.create(queued(), recording())
        assertTrue(pipeline().cancel(ID) is UploadOutcome.Cancelled)
        assertEquals(0, api.requestCount)

        store.create(prepared(PendingHitState.Uploading, hitId = 812), finalVideo())
        api.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertTrue(pipeline().cancel(ID) is UploadOutcome.Cancelled)
        assertTrue(store.videoFile(ID).exists())
    }

    @Test
    fun `cancelar con el POST en vuelo guarda el hitId y cancela tambien en el servidor`() = runTest {
        store.create(prepared(PendingHitState.Creating), finalVideo())
        val pipeline = pipeline()
        api.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.method) {
                "POST" -> {
                    // El usuario cancela mientras el servidor crea el pendiente: aún no hay `hitId` local.
                    assertTrue(runBlocking { pipeline.cancel(ID) } is UploadOutcome.Cancelled)
                    MockResponse().setResponseCode(201).setHeader("Content-Type", "application/json")
                        .setBody(pendingWithS3Url("createHit.201.json"))
                }
                "DELETE" -> MockResponse().setResponseCode(204)
                else -> MockResponse().setResponseCode(500)
            }
        }

        val outcome = pipeline.run(ID)

        assertTrue(outcome is UploadOutcome.Cancelled)
        assertEquals("/api/v2/hits", api.takeRequest().path)
        val delete = api.takeRequest()
        assertEquals("DELETE", delete.method)
        assertEquals("/api/v2/hits/812?onlyPending=true", delete.path)
        val saved = store.get(ID)!!
        assertEquals(PendingHitState.Cancelled, saved.state)
        assertEquals(812, saved.hitId)
        assertEquals(0, s3.requestCount)
        assertArrayEquals(FINAL_BYTES, store.videoFile(ID).readBytes())
    }

    @Test
    fun `parar el trabajo con el POST en vuelo no deja el pendiente huerfano en el servidor`() = runTest {
        store.create(prepared(PendingHitState.Creating), finalVideo())
        val pipeline = pipeline()
        lateinit var pass: Job
        api.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.method) {
                "POST" -> {
                    // Cancelar (UploadScheduler): primero marca Cancelled y luego para el trabajo, todo con el POST en
                    // vuelo. La respuesta llega después de parar.
                    runBlocking { pipeline.cancel(ID) }
                    pass.cancel()
                    Thread.sleep(100)
                    MockResponse().setResponseCode(201).setHeader("Content-Type", "application/json")
                        .setBody(pendingWithS3Url("createHit.201.json"))
                }
                "DELETE" -> MockResponse().setResponseCode(204)
                else -> MockResponse().setResponseCode(500)
            }
        }

        pass = launch(Dispatchers.IO) { pipeline.run(ID) }
        pass.join()

        assertTrue(pass.isCancelled)
        assertEquals("/api/v2/hits", api.takeRequest(5, TimeUnit.SECONDS)!!.path)
        val delete = api.takeRequest(5, TimeUnit.SECONDS)!!
        assertEquals("DELETE", delete.method)
        assertEquals("/api/v2/hits/812?onlyPending=true", delete.path)
        val saved = store.get(ID)!!
        assertEquals(PendingHitState.Cancelled, saved.state)
        assertEquals(812, saved.hitId)
        assertEquals(0, s3.requestCount)
    }

    @Test
    fun `RANK_HIT_NOT_PENDING al renovar la URL lee el Hit y lo da por publicado`() = runTest {
        store.create(prepared(PendingHitState.Uploading, hitId = 812), finalVideo())
        enqueueApi(OpenApiFixtures.read("renewUploadUrl.409.RANK_HIT_NOT_PENDING.json"), 409)
        enqueueApi(OpenApiFixtures.read("getHit.200.published.json"))

        assertTrue(pipeline().run(ID) is UploadOutcome.Published)
        assertEquals("/api/v2/hits/812/upload-url", api.takeRequest().path)
        assertEquals("/api/v2/hits/812?unit=metric", api.takeRequest().path)
        assertEquals(0, s3.requestCount)
    }

    // ── Proceso muerto a mitad ──────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `muerto en Uploading retoma con URL nueva sin volver a exportar ni a crear`() = runTest {
        store.create(prepared(PendingHitState.Uploading, hitId = 812), finalVideo())
        enqueueApi(pendingWithS3Url("renewUploadUrl.200.json"))
        s3.enqueue(MockResponse().setResponseCode(200))
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))

        assertTrue(pipeline().run(ID) is UploadOutcome.Published)
        assertEquals("/api/v2/hits/812/upload-url", api.takeRequest().path)
        assertEquals("/api/v2/hits/812/complete", api.takeRequest().path)
        assertArrayEquals(FINAL_BYTES, s3.takeRequest().body.readByteArray())
        assertTrue(exporter.trims.isEmpty())
    }

    @Test
    fun `muerto en Creating repite el POST con el mismo clientHitId`() = runTest {
        store.create(prepared(PendingHitState.Creating), finalVideo())
        enqueueApi(OpenApiFixtures.read("createHit.200.alreadyPublished.json"))

        assertTrue(pipeline().run(ID) is UploadOutcome.Published)
        assertEquals(ID, json.parseToJsonElement(api.takeRequest().body.readUtf8()).jsonObject["clientHitId"]!!.jsonPrimitive.content)
        assertTrue(exporter.trims.isEmpty())
    }

    @Test
    fun `muerto tras exportar y antes de guardar el meta vuelve a exportar desde la grabacion`() = runTest {
        store.create(queued(), recording())
        File(store.dir(ID), UploadPipeline.FINAL).writeBytes(byteArrayOf(9, 9)) // export a medias, sin anotar
        enqueueApi(OpenApiFixtures.read("createHit.200.alreadyPublished.json"))

        pipeline().run(ID)

        assertArrayEquals(RAW, exporter.sources.single())
        val sent = json.parseToJsonElement(api.takeRequest().body.readUtf8()).jsonObject["video"]!!.jsonObject
        assertEquals(EXPORTED.size.toLong(), sent["sizeBytes"]!!.jsonPrimitive.long)
    }

    @Test
    fun `muerto tras guardar el meta y antes de mover el final sube el final sin recortar otra vez`() = runTest {
        // `meta` con `video` (export anotado) pero `video.mp4` aún es la grabación y el final está en `final.mp4`.
        store.create(prepared(PendingHitState.Creating), recording())
        File(store.dir(ID), UploadPipeline.FINAL).writeBytes(FINAL_BYTES)
        enqueueApi(pendingWithS3Url("createHit.201.json"), 201)
        s3.enqueue(MockResponse().setResponseCode(200))
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))

        assertTrue(pipeline().run(ID) is UploadOutcome.Published)
        assertTrue(exporter.trims.isEmpty())
        assertArrayEquals(FINAL_BYTES, s3.takeRequest().body.readByteArray())
    }

    // ── El vídeo no se borra antes de publicar ──────────────────────────────────────────────────────────────────

    @Test
    fun `sin red en el PUT el video se queda y el estado sigue en Uploading`() = runTest {
        store.create(prepared(PendingHitState.Creating), finalVideo())
        enqueueApi(pendingWithS3Url("createHit.201.json"), 201)
        s3.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))

        val outcome = pipeline().run(ID)

        assertTrue(outcome is UploadOutcome.Retry)
        assertEquals(PendingHitState.Uploading, store.get(ID)!!.state)
        assertArrayEquals(FINAL_BYTES, store.videoFile(ID).readBytes())
    }

    @Test
    fun `un 5xx del API o de S3 pide reintento sin borrar el video`() = runTest {
        store.create(prepared(PendingHitState.Creating), finalVideo())
        api.enqueue(MockResponse().setResponseCode(503))
        assertTrue(pipeline().run(ID) is UploadOutcome.Retry)
        assertEquals(PendingHitState.Creating, store.get(ID)!!.state)

        enqueueApi(pendingWithS3Url("createHit.201.json"), 201)
        s3.enqueue(MockResponse().setResponseCode(500))
        assertTrue(pipeline().run(ID) is UploadOutcome.Retry)

        enqueueApi(pendingWithS3Url("renewUploadUrl.200.json"))
        s3.enqueue(MockResponse().setResponseCode(200))
        api.enqueue(MockResponse().setResponseCode(500))
        assertTrue(pipeline().run(ID) is UploadOutcome.Retry)
        assertEquals(PendingHitState.Completing, store.get(ID)!!.state)
        assertTrue(store.videoFile(ID).exists())
    }

    @Test
    fun `un fallo del export deja la grabacion intacta y el Hit en Failed`() = runTest {
        store.create(queued(), recording())
        exporter.fail = true

        val outcome = pipeline().run(ID)

        assertTrue(outcome is UploadOutcome.Failed)
        assertArrayEquals(RAW, store.videoFile(ID).readBytes())
        assertEquals(0, api.requestCount)
    }

    // ── Sesión caducada (Login/Flujo 10.3) ─────────────────────────────────────────────────────────────────────

    /**
     * Un 401 definitivo (el token no se puede renovar: el `TokenAuthenticator` avisa de la sesión caducada) deja el Hit
     * en Hits pendientes: `Failed` con el vídeo y el `meta`, sin reintentar solo con una sesión que ya no vale. El
     * diálogo dice «lo tienes en Hits pendientes»; desde allí, «Reintentar» lo sube con el mismo `clientHitId`.
     */
    @Test
    fun `un 401 definitivo al crear deja el Hit en Hits pendientes con su video`() = runTest {
        store.create(prepared(PendingHitState.Creating), finalVideo())
        enqueueApi(OpenApiFixtures.read("createHit.401.AUTH_INVALID.json"), 401)
        var expired = false
        val listening = backgroundScope.launch { sessionEvents.expired.collect { expired = true } }
        runCurrent()

        val outcome = pipeline().run(ID)

        assertTrue(outcome is UploadOutcome.Failed)
        val hit = store.list(UID).single()
        assertEquals(PendingHitState.Failed, hit.state)
        assertEquals("AUTH_INVALID", hit.lastError?.errorCode)
        assertArrayEquals(FINAL_BYTES, store.videoFile(ID).readBytes())
        assertEquals(0, s3.requestCount)
        runCurrent()
        assertTrue("el shell se entera de la sesión caducada", expired)
        listening.cancel()
    }

    @Test
    fun `un 401 definitivo tras subir el video conserva el hitId y el video`() = runTest {
        store.create(prepared(PendingHitState.Completing, hitId = 812), finalVideo())
        enqueueApi(OpenApiFixtures.read("completeHit.401.AUTH_INVALID.json"), 401)

        val outcome = pipeline().run(ID)

        assertTrue(outcome is UploadOutcome.Failed)
        val hit = store.list(UID).single()
        assertEquals(PendingHitState.Failed, hit.state)
        assertEquals(812, hit.hitId)
        assertTrue(store.videoFile(ID).exists())
    }

    // ── Otra cuenta ─────────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `un Hit de otra cuenta, o sin sesion, no se sube ni se cancela`() = runTest {
        store.create(queued().copy(uid = "otra-cuenta"), recording())

        assertEquals(UploadOutcome.Skipped(SkipReason.OtherUser), pipeline().run(ID))
        assertEquals(UploadOutcome.Skipped(SkipReason.OtherUser), pipeline().cancel(ID))
        sessionUid = null
        assertEquals(UploadOutcome.Skipped(SkipReason.OtherUser), pipeline().run(ID))

        assertEquals(0, api.requestCount)
        assertEquals(0, s3.requestCount)
        assertTrue(exporter.trims.isEmpty())
        assertEquals(PendingHitState.Queued, store.get(ID)!!.state)
    }

    @Test
    fun `un borrador no se sube y un Hit que no existe se ignora`() = runTest {
        store.create(queued().copy(state = PendingHitState.Draft), recording())
        assertEquals(UploadOutcome.Skipped(SkipReason.NotQueued), pipeline().run(ID))
        assertEquals(UploadOutcome.Skipped(SkipReason.NotFound), pipeline().run("no-existe"))
        assertEquals(0, api.requestCount)
    }

    @Test
    fun `un registro convertido en Hit manda su trainingId en createHit (F15-47)`() = runTest {
        store.create(queued().copy(trainingId = 31), recording())
        enqueueApi(pendingWithS3Url("createHit.201.json", signedSize = EXPORTED.size), 201)
        s3.enqueue(MockResponse().setResponseCode(200))
        enqueueApi(OpenApiFixtures.read("completeHit.200.published.json"))

        val outcome = pipeline().run(ID) {}

        val body = json.parseToJsonElement(api.takeRequest().body.readUtf8()).jsonObject
        assertEquals(31L, body["trainingId"]!!.jsonPrimitive.long)
        assertTrue(outcome is UploadOutcome.Published)
    }

    // ── Ayudas ──────────────────────────────────────────────────────────────────────────────────────────────────

    private fun queued() = PendingHit(
        clientHitId = ID,
        uid = UID,
        sport = "powerlifting",
        exercise = "squat",
        unit = "metric",
        load = listOf(PendingLoad("bar", 20.0), PendingLoad("plates", 132.5)),
        performedAt = PERFORMED_AT,
        segments = PendingSegments(0.0, 3.0, 3.0),
        trim = PendingTrim(1.0, 9.0),
        state = PendingHitState.Queued,
        createdAt = NOW,
    )

    /** Ya exportado: `video.mp4` es el final ([FINAL_BYTES]). */
    private fun prepared(state: PendingHitState, hitId: Int? = null) = queued().copy(
        trim = null,
        video = PendingVideo("video/mp4", FINAL_BYTES.size.toLong(), 7.5),
        state = state,
        hitId = hitId,
    )

    private fun recording(): File =
        File(context.cacheDir, "rec-${System.nanoTime()}.mp4").apply { writeBytes(RAW) }

    private fun finalVideo(): File =
        File(context.cacheDir, "final-${System.nanoTime()}.mp4").apply { writeBytes(FINAL_BYTES) }

    private fun enqueueApi(body: String, code: Int = 200) {
        api.enqueue(MockResponse().setResponseCode(code).setHeader("Content-Type", "application/json").setBody(body))
    }

    /**
     * Ejemplo del OpenAPI con `upload.url` apuntando al S3 de prueba (la del ejemplo es el bucket real: nunca se
     * llama) y `Content-Length` firmado = [signedSize] (por defecto, el del fichero ya preparado).
     */
    private fun pendingWithS3Url(
        fixture: String,
        path: String = "/hitbosss-media/videos/clip.mp4?X-Amz-Signature=firma",
        expiresAt: Long? = null,
        signedSize: Int = FINAL_BYTES.size,
    ): String {
        val root = json.parseToJsonElement(OpenApiFixtures.read(fixture)).jsonObject
        val upload = root["upload"]!!.jsonObject
        val newUpload = buildJsonObject {
            upload.forEach { (k, v) -> put(k, v) }
            put("url", JsonPrimitive(s3.url(path).toString()))
            put("headers", buildJsonObject {
                put("Content-Type", JsonPrimitive("video/mp4"))
                put("Content-Length", JsonPrimitive(signedSize.toString()))
            })
            if (expiresAt != null) put("expiresAt", JsonPrimitive(expiresAt))
        }
        return JsonObject(root + ("upload" to newUpload)).toString()
    }

    private class FakeExporter : VideoExporter {
        val trims = mutableListOf<PendingTrim?>()
        val sources = mutableListOf<ByteArray>()
        var fail = false

        override suspend fun export(source: File, trim: PendingTrim?, output: File): ExportedVideo {
            if (fail) throw IOException("export roto")
            trims += trim
            sources += source.readBytes()
            output.writeBytes(EXPORTED)
            return ExportedVideo(7.5)
        }
    }

    private class FakeAuth(private val uid: () -> String?) : AuthRepository {
        override fun currentUser() = uid()?.let { AuthUser(it, null, null, null) }
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no")
        override suspend fun sendPasswordReset(email: String) = error("no")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no")
        override fun signOut() = Unit
    }

    private companion object {
        const val ID = "6F1C2B9E-4D7A-4C21-9E3B-7A0D5C8F1E42"
        const val UID = "p3Lq8XvN2kRt7WmZc4Yb9Hs1Df6A"
        const val NOW = 1700000000L
        const val PERFORMED_AT = 1699999000L
        val RAW = ByteArray(300) { 1 }
        val EXPORTED = ByteArray(200_000) { (it % 251).toByte() }
        val FINAL_BYTES = ByteArray(150_000) { (it % 13).toByte() }
    }
}
