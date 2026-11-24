package com.hitbosss.presentation.feature.hit

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.video.PublishedVideoDownloader
import com.hitbosss.core.video.VideoInspector
import com.hitbosss.core.video.VideoUnavailableException
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitStatus
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Participation
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.repository.HitRepository
import com.hitbosss.domain.repository.UploadHitResult
import com.hitbosss.presentation.feature.upload.ReviewHitAction
import com.hitbosss.presentation.feature.upload.ReviewTimeline
import com.hitbosss.presentation.navigation.Routes
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException

/**
 * Editar inicio de un Hit propio publicado (B5, API·D12): baja el vídeo publicado, abre la revisión con el «Inicio»
 * guardado (en medio en los antiguos sin segmentos, B50), no deja recortar, «Guardar inicio» manda solo `segments`
 * (`weighInStart = 0`, `weighInEnd = liftStart`, B55) y recarga el Hit; errores al abrir y al guardar (`HIT_NOT_FOUND`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class EditHitStartViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val viewModels = mutableListOf<EditHitStartViewModel>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        // El viewModelScope se espera antes de resetMain (F5.fix-2).
        runBlocking { viewModels.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() } }
        Dispatchers.resetMain()
        File(context.cacheDir, "edit-hit").deleteRecursively()
    }

    /** Devuelve [hit]; tras el primer `getHit`, [reread] si lo hay (el Hit con su `videoUrl` nuevo). */
    private class FakeHits(var hit: Result<HitDetail>, var reread: Result<HitDetail>? = null) : HitRepository {
        var gets = 0
        override suspend fun getHit(hitId: Int, unit: MeasureSystem?): Result<HitDetail> {
            gets++
            return if (gets > 1) reread ?: hit else hit
        }
        override suspend fun uploadHit(videoFile: File, fields: Map<String, String>, onProgress: ((Float) -> Unit)?):
            Result<UploadHitResult> = error("no usado")
        override suspend fun getLastLoad(exercise: ExerciseId, unit: MeasureSystem?): Result<List<LoadPart>?> = error("no usado")
        override suspend fun reportHit(hitId: Int, reason: ReportReason, comment: String?): Result<Unit> = error("no usado")
        override suspend fun getHiddenHits(unit: String): Result<List<Participation>> = error("no usado")
    }

    /** Escribe unos bytes en el destino (nunca sale a la red); [failures] = lo que lanza en cada llamada, por orden. */
    private class Downloader(vararg failures: Exception) : PublishedVideoDownloader {
        constructor(fails: Boolean) : this(*if (fails) arrayOf(IOException("sin red")) else emptyArray())

        private val pending = ArrayDeque(failures.toList())
        val urls = mutableListOf<String>()
        override suspend fun download(url: String, target: File) {
            urls += url
            pending.removeFirstOrNull()?.let { throw it }
            target.parentFile?.mkdirs()
            target.writeBytes(ByteArray(1024))
        }
    }

    private class Inspector(private val duration: Double?) : VideoInspector {
        override fun durationSeconds(file: File) = duration
        override fun frames(file: File, count: Int, width: Int, height: Int): List<Bitmap> =
            List(count) { Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888) }
    }

    private class Setup(
        val vm: EditHitStartViewModel,
        val profiles: FakeOwnHits,
        val downloader: Downloader,
        val log: RefreshLog,
        val hits: FakeHits,
    )

    private fun TestScope.setUpVm(
        hit: Result<HitDetail> = Result.success(figmaHit(isOwn = true)),
        reread: Result<HitDetail>? = null,
        duration: Double? = 20.0,
        downloader: Downloader = Downloader(),
        profiles: FakeOwnHits = FakeOwnHits().apply { edit = Result.success(figmaHit(isOwn = true)) },
    ): Setup {
        val refresh = RefreshCoordinator()
        val log = RefreshLog(backgroundScope, refresh)
        runCurrent()
        val hits = FakeHits(hit, reread)
        val vm = EditHitStartViewModel(
            SavedStateHandle(mapOf(Routes.EditHitStart.HIT_ID to 812)),
            hits,
            profiles,
            downloader,
            Inspector(duration),
            refresh,
            context,
            dispatcher,
        )
        viewModels += vm
        return Setup(vm, profiles, downloader, log, hits)
    }

    @Test
    fun `abre la revision con el video publicado bajado a la cache y el Inicio guardado, sin recorte`() = runTest(dispatcher) {
        val s = setUpVm()
        advanceUntilIdle()

        val state = s.vm.state.value
        assertEquals(listOf("https://cdn.test/v.mp4"), s.downloader.urls)
        assertEquals(File(File(context.cacheDir, "edit-hit"), "812.mp4"), state.video)
        assertTrue(state.video!!.exists())
        assertEquals(ReviewTimeline(duration = 20.0, trimStart = 0.0, trimEnd = 20.0, liftStart = 11.0), state.timeline)
        assertEquals(ExerciseId.Squat, state.exercise)
        assertEquals(figmaHit().total, state.total)
        assertEquals(figmaHit().load, state.load)
        assertEquals(8, state.frames.size)
    }

    @Test
    fun `un Hit antiguo sin segmentos abre con el Inicio en medio`() = runTest(dispatcher) {
        val s = setUpVm(hit = Result.success(figmaHit(isOwn = true, segments = Segments(0.0, 0.0, 0.0))))
        advanceUntilIdle()

        assertEquals(10.0, s.vm.state.value.timeline!!.liftStart, 1e-9)
    }

    @Test
    fun `las asas no se mueven y el Inicio si, tambien con menos y mas un segundo`() = runTest(dispatcher) {
        val s = setUpVm()
        advanceUntilIdle()

        s.vm.onAction(ReviewHitAction.MoveTrimStart(3.0))
        s.vm.onAction(ReviewHitAction.MoveTrimEnd(15.0))
        s.vm.onAction(ReviewHitAction.MoveLiftStart(6.5))
        s.vm.onAction(ReviewHitAction.StepLiftStart(1))

        val timeline = s.vm.state.value.timeline!!
        assertEquals(0.0, timeline.trimStart, 1e-9)
        assertEquals(20.0, timeline.trimEnd, 1e-9)
        assertEquals(7.5, timeline.liftStart, 1e-9)
    }

    @Test
    fun `guardar manda solo los segmentos con el pesaje hasta el Inicio, recarga el Hit y cierra`() = runTest(dispatcher) {
        val s = setUpVm()
        s.vm.events.test {
            advanceUntilIdle()
            s.vm.onAction(ReviewHitAction.StepLiftStart(1))
            s.vm.onAction(ReviewHitAction.Publish)
            assertTrue(s.vm.state.value.publishing)
            advanceUntilIdle()

            assertEquals(listOf(812 to Segments(0.0, 12.0, 12.0)), s.profiles.editCalls)
            assertEquals(EditHitStartEvent.Saved, awaitItem())
        }
        assertEquals(listOf(812), s.log.hits)
        assertEquals(1, s.log.profiles)
        assertEquals(1, s.log.rankings)
    }

    @Test
    fun `mientras guarda no se mueve el Inicio, no se guarda dos veces ni se sale`() = runTest(dispatcher) {
        val profiles = FakeOwnHits().apply {
            edit = Result.success(figmaHit(isOwn = true))
            gate = CompletableDeferred()
        }
        val s = setUpVm(profiles = profiles)
        s.vm.events.test {
            advanceUntilIdle()
            s.vm.onAction(ReviewHitAction.Publish)
            runCurrent()
            s.vm.onAction(ReviewHitAction.StepLiftStart(1))
            s.vm.onAction(ReviewHitAction.Publish)
            s.vm.onAction(ReviewHitAction.Back)
            assertEquals(11.0, s.vm.state.value.timeline!!.liftStart, 1e-9)

            profiles.gate!!.complete(Unit)
            advanceUntilIdle()
            assertEquals(1, profiles.editCalls.size)
            assertEquals(EditHitStartEvent.Saved, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `si guardar falla se queda en la pantalla con su texto para reintentar`() = runTest(dispatcher) {
        val profiles = FakeOwnHits().apply { edit = Result.failure(apiFailure(429, "RATE_LIMITED")) }
        val s = setUpVm(profiles = profiles)
        s.vm.events.test {
            advanceUntilIdle()
            s.vm.onAction(ReviewHitAction.Publish)
            advanceUntilIdle()

            val failed = awaitItem() as EditHitStartEvent.SaveFailed
            assertEquals(context.getString(com.hitbosss.R.string.err_too_many_requests), failed.error.message)
            assertFalse(s.vm.state.value.publishing)
        }
        assertTrue(s.log.hits.isEmpty())
    }

    @Test
    fun `HIT_NOT_FOUND al guardar avisa, recarga ese Hit y cierra`() = runTest(dispatcher) {
        val profiles = FakeOwnHits().apply { edit = Result.failure(apiFailure(404, "HIT_NOT_FOUND")) }
        val s = setUpVm(profiles = profiles)
        s.vm.events.test {
            advanceUntilIdle()
            s.vm.onAction(ReviewHitAction.Publish)
            advanceUntilIdle()

            assertEquals(EditHitStartEvent.NotFound, awaitItem())
        }
        assertEquals(listOf(812), s.log.hits)
    }

    @Test
    fun `HIT_NOT_FOUND al abrir avisa sin bajar nada`() = runTest(dispatcher) {
        val s = setUpVm(hit = Result.failure(apiFailure(404, "HIT_NOT_FOUND")))
        s.vm.events.test {
            advanceUntilIdle()

            assertEquals(EditHitStartEvent.NotFound, awaitItem())
        }
        assertTrue(s.downloader.urls.isEmpty())
        assertNull(s.vm.state.value.timeline)
    }

    @Test
    fun `sin red al bajar el video avisa como sin conexion y no hay revision`() = runTest(dispatcher) {
        val s = setUpVm(downloader = Downloader(fails = true))
        s.vm.events.test {
            advanceUntilIdle()

            val failed = awaitItem() as EditHitStartEvent.LoadFailed
            assertTrue(failed.error.offline)
        }
        assertNull(s.vm.state.value.timeline)
    }

    @Test
    fun `un video ilegible, un Hit ajeno o uno pendiente no se pueden editar`() = runTest(dispatcher) {
        val cases = listOf(
            setUpVm(duration = null),
            setUpVm(hit = Result.success(figmaHit(isOwn = false))),
            setUpVm(hit = Result.success(figmaHit(isOwn = true, status = HitStatus.Pending))),
        )
        cases.forEach { s ->
            s.vm.events.test {
                advanceUntilIdle()
                val failed = awaitItem() as EditHitStartEvent.LoadFailed
                assertFalse(failed.error.offline)
            }
            assertNull(s.vm.state.value.timeline)
            assertTrue(s.profiles.editCalls.isEmpty())
        }
    }

    @Test
    fun `un video que el servidor no da no es sin conexion`() = runTest(dispatcher) {
        val cases = listOf(
            VideoUnavailableException(404, "HTTP 404"),
            VideoUnavailableException(message = "Vídeo demasiado grande"),
        )
        cases.forEach { failure ->
            val s = setUpVm(downloader = Downloader(failure))
            s.vm.events.test {
                advanceUntilIdle()
                val failed = awaitItem() as EditHitStartEvent.LoadFailed
                assertFalse(failed.error.offline)
            }
            // Solo un 403 relee el Hit.
            assertEquals(1, s.hits.gets)
            assertNull(s.vm.state.value.timeline)
        }
    }

    @Test
    fun `un 403 relee el Hit y baja el video con la URL nueva`() = runTest(dispatcher) {
        val fresh = figmaHit(isOwn = true).copy(videoUrl = "https://cdn.test/v2.mp4")
        val s = setUpVm(reread = Result.success(fresh), downloader = Downloader(VideoUnavailableException(403, "HTTP 403")))
        s.vm.events.test {
            advanceUntilIdle()
            expectNoEvents()
        }
        assertEquals(2, s.hits.gets)
        assertEquals(listOf("https://cdn.test/v.mp4", "https://cdn.test/v2.mp4"), s.downloader.urls)
        assertNotNull(s.vm.state.value.timeline)
    }

    @Test
    fun `un 403 tras releer el Hit no reintenta mas y es un error generico`() = runTest(dispatcher) {
        val forbidden = VideoUnavailableException(403, "HTTP 403")
        val s = setUpVm(downloader = Downloader(forbidden, forbidden, forbidden))
        s.vm.events.test {
            advanceUntilIdle()
            val failed = awaitItem() as EditHitStartEvent.LoadFailed
            assertFalse(failed.error.offline)
        }
        assertEquals(2, s.hits.gets)
        assertEquals(2, s.downloader.urls.size)
        assertNull(s.vm.state.value.timeline)
    }

    @Test
    fun `atras sale sin guardar`() = runTest(dispatcher) {
        val s = setUpVm()
        s.vm.events.test {
            advanceUntilIdle()
            s.vm.onAction(ReviewHitAction.StepLiftStart(-1))
            s.vm.onAction(ReviewHitAction.Back)

            assertEquals(EditHitStartEvent.Close, awaitItem())
        }
        assertTrue(s.profiles.editCalls.isEmpty())
        assertNotNull(s.vm.state.value.timeline)
    }
}
