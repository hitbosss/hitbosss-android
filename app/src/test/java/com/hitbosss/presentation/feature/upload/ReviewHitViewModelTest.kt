package com.hitbosss.presentation.feature.upload

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import app.cash.turbine.test
import com.hitbosss.core.upload.PendingHit
import com.hitbosss.core.upload.PendingHitState
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.core.upload.PendingLoad
import com.hitbosss.core.upload.PendingSegments
import com.hitbosss.core.upload.PendingTrim
import com.hitbosss.core.upload.UploadNotificationPermission
import com.hitbosss.core.upload.UploadNotifications
import com.hitbosss.core.upload.UploadScheduler
import com.hitbosss.core.video.VideoInspector
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.navigation.Routes
import com.hitbosss.testing.UploadTestKit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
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

/**
 * Revisar Hit y publicar (UPL-09.6; B42, B54, B55): el borrador se lee con su «Inicio»; «Publicar Hit» guarda recorte y
 * segmentos, pasa a `Queued` **antes** de encolar y vuelve al Ranking; el permiso de notificaciones solo la primera vez;
 * si encolar falla, vuelve a `Draft` y avisa; atrás guarda los ajustes sin publicar.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class ReviewHitViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val store = PendingHitStore(context)
    private lateinit var workManager: WorkManager

    /** Lo que había en el almacén en el momento de encolar. */
    private val atEnqueue = mutableListOf<PendingHit?>()
    private var enqueueFails = false

    private val scheduler by lazy {
        object : UploadScheduler(workManager, UploadTestKit.pipeline(store, "http://localhost:9/api/"), store, UploadNotifications(ApplicationProvider.getApplicationContext())) {
            override fun enqueue(clientHitId: String) {
                if (enqueueFails) throw IllegalStateException("WorkManager no disponible")
                atEnqueue += store.get(clientHitId)
            }
        }
    }

    private class Inspector(private val duration: Double?) : VideoInspector {
        override fun durationSeconds(file: File) = duration
        override fun frames(file: File, count: Int, width: Int, height: Int): List<Bitmap> =
            List(count) { Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888) }
    }

    private class Permission(var ask: Boolean) : UploadNotificationPermission {
        var marked = 0
        override fun shouldAsk() = ask
        override fun markAsked() {
            marked++
            ask = false
        }
    }

    private val permission = Permission(ask = false)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        workManager = WorkManager.getInstance(context)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        WorkManagerTestInitHelper.closeWorkDatabase()
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
    }

    private fun draft(segments: PendingSegments? = PendingSegments(0.0, 10.0, 10.0), unit: String = "metric"): PendingHit {
        val hit = PendingHit(
            clientHitId = UploadTestKit.ID,
            uid = UploadTestKit.UID,
            sport = "powerlifting",
            exercise = "squat",
            unit = unit,
            load = listOf(PendingLoad("bar", 20.0), PendingLoad("plates", 160.0)),
            performedAt = 1_795_000_000L,
            segments = segments,
            state = PendingHitState.Draft,
            createdAt = 1_795_000_000L,
        )
        store.create(hit, File(context.cacheDir, "rec.mp4").apply { writeBytes(ByteArray(1024)) })
        return hit
    }

    private fun TestScope.viewModel(duration: Double? = 23.0): ReviewHitViewModel =
        ReviewHitViewModel(
            SavedStateHandle(mapOf(Routes.ReviewHit.CLIENT_HIT_ID to UploadTestKit.ID)),
            store,
            scheduler,
            Inspector(duration),
            permission,
        ).apply {
            io = dispatcher
            start()
            advanceUntilIdle()
        }

    @Test
    fun `lee el borrador con su desglose, el total y el Inicio marcado al grabar`() = runTest(dispatcher) {
        draft()
        val vm = viewModel()

        val s = vm.state.value
        assertEquals(Sport.Powerlifting, s.sport)
        assertEquals(ExerciseId.Squat, s.exercise)
        assertEquals(Weight(180.0, WeightUnit.Kg), s.total)
        assertEquals(
            listOf(LoadPart(LoadType.Bar, Weight(20.0, WeightUnit.Kg)), LoadPart(LoadType.Plates, Weight(160.0, WeightUnit.Kg))),
            s.load,
        )
        assertEquals(store.videoFile(UploadTestKit.ID), s.video)
        assertEquals(ReviewTimeline(23.0, 0.0, 23.0, 10.0), s.timeline)
        assertEquals(8, s.frames.size)
    }

    @Test
    fun `en libras el total y el desglose van en lbs`() = runTest(dispatcher) {
        draft(unit = "imperial")
        val vm = viewModel()

        assertEquals(Weight(180.0, WeightUnit.Lbs), vm.state.value.total)
    }

    @Test
    fun `sin Inicio (corte a 2 30) empieza en medio`() = runTest(dispatcher) {
        draft(segments = null)
        val vm = viewModel(duration = 150.0)

        assertEquals(75.0, vm.state.value.timeline!!.liftStart, 0.0)
    }

    @Test
    fun `sin borrador o con un video que no se puede leer avisa y cierra`() = runTest(dispatcher) {
        draft()
        val vm = ReviewHitViewModel(
            SavedStateHandle(mapOf(Routes.ReviewHit.CLIENT_HIT_ID to UploadTestKit.ID)),
            store,
            scheduler,
            Inspector(null),
            permission,
        ).apply { io = dispatcher }

        vm.events.test {
            vm.start()
            assertEquals(ReviewHitEvent.Unreadable, awaitItem())
        }
        assertNull(vm.state.value.timeline)
    }

    @Test
    fun `publicar tal cual deja el Hit en Queued con sus segmentos antes de encolar y vuelve al Ranking`() = runTest(dispatcher) {
        draft()
        val vm = viewModel()

        vm.events.test {
            vm.onAction(ReviewHitAction.Publish)
            assertEquals(ReviewHitEvent.Published, awaitItem())
        }

        val queued = atEnqueue.single()!!
        assertEquals(PendingHitState.Queued, queued.state)
        assertNull(queued.trim)
        assertEquals(PendingSegments(0.0, 10.0, 10.0), queued.segments)
        assertEquals(PendingHitState.Queued, store.get(UploadTestKit.ID)!!.state)
        assertEquals(0, permission.marked)
    }

    @Test
    fun `publicar con recorte e Inicio movido guarda el recorte y los segundos del video recortado`() = runTest(dispatcher) {
        draft()
        val vm = viewModel()
        vm.onAction(ReviewHitAction.MoveTrimStart(4.0))
        vm.onAction(ReviewHitAction.MoveTrimEnd(19.0))
        vm.onAction(ReviewHitAction.StepLiftStart(+1))
        vm.onAction(ReviewHitAction.StepLiftStart(+1))
        vm.onAction(ReviewHitAction.MoveLiftStart(13.5))
        vm.onAction(ReviewHitAction.StepLiftStart(-1))

        vm.events.test {
            vm.onAction(ReviewHitAction.Publish)
            assertEquals(ReviewHitEvent.Published, awaitItem())
        }

        val queued = atEnqueue.single()!!
        assertEquals(PendingHitState.Queued, queued.state)
        assertEquals(PendingTrim(4.0, 19.0), queued.trim)
        assertEquals(PendingSegments(0.0, 8.5, 8.5), queued.segments)
        // El vídeo no se exporta aquí (lo hace el worker): sigue la grabación y sin datos del fichero final.
        assertNull(queued.video)
        assertTrue(store.videoFile(UploadTestKit.ID).exists())
    }

    @Test
    fun `la primera vez pide el permiso de notificaciones y encola al contestar`() = runTest(dispatcher) {
        draft()
        permission.ask = true
        val vm = viewModel()

        vm.events.test {
            vm.onAction(ReviewHitAction.Publish)
            assertEquals(ReviewHitEvent.AskNotifications, awaitItem())
            // Mientras pregunta, sigue como borrador (visible en Hits pendientes) con los ajustes ya guardados.
            val waiting = store.get(UploadTestKit.ID)!!
            assertEquals(PendingHitState.Draft, waiting.state)
            assertEquals(PendingSegments(0.0, 10.0, 10.0), waiting.segments)
            assertTrue(atEnqueue.isEmpty())

            vm.onAction(ReviewHitAction.NotificationsAnswered)
            assertEquals(ReviewHitEvent.Published, awaitItem())
        }
        assertEquals(1, permission.marked)
        assertEquals(PendingHitState.Queued, atEnqueue.single()!!.state)
    }

    @Test
    fun `si no se puede encolar vuelve a Draft, avisa y se puede volver a publicar`() = runTest(dispatcher) {
        draft()
        enqueueFails = true
        val vm = viewModel()

        vm.events.test {
            vm.onAction(ReviewHitAction.Publish)
            assertEquals(ReviewHitEvent.PublishFailed, awaitItem())
        }
        assertEquals(PendingHitState.Draft, store.get(UploadTestKit.ID)!!.state)
        assertFalse(vm.state.value.publishing)

        enqueueFails = false
        vm.events.test {
            vm.onAction(ReviewHitAction.Publish)
            assertEquals(ReviewHitEvent.Published, awaitItem())
        }
        assertEquals(PendingHitState.Queued, store.get(UploadTestKit.ID)!!.state)
    }

    @Test
    fun `si el borrador ya no existe al publicar avisa y no encola`() = runTest(dispatcher) {
        draft()
        val vm = viewModel()
        store.delete(UploadTestKit.ID)

        vm.events.test {
            vm.onAction(ReviewHitAction.Publish)
            assertEquals(ReviewHitEvent.PublishFailed, awaitItem())
        }
        assertTrue(atEnqueue.isEmpty())
    }

    @Test
    fun `publicando no se mueve el recorte ni se publica dos veces`() = runTest(dispatcher) {
        draft()
        permission.ask = true
        val vm = viewModel()

        vm.onAction(ReviewHitAction.Publish)
        vm.onAction(ReviewHitAction.Publish)
        advanceUntilIdle()
        vm.onAction(ReviewHitAction.MoveTrimStart(5.0))

        assertTrue(vm.state.value.publishing)
        assertEquals(0.0, vm.state.value.timeline!!.trimStart, 0.0)
        assertEquals(1, permission.marked)
    }

    @Test
    fun `atras guarda los ajustes como borrador sin publicar`() = runTest(dispatcher) {
        draft()
        val vm = viewModel()
        vm.onAction(ReviewHitAction.MoveTrimEnd(15.0))
        vm.onAction(ReviewHitAction.StepLiftStart(-1))

        vm.events.test {
            vm.onAction(ReviewHitAction.Back)
            assertEquals(ReviewHitEvent.Close, awaitItem())
        }

        val saved = store.get(UploadTestKit.ID)!!
        assertEquals(PendingHitState.Draft, saved.state)
        assertEquals(PendingTrim(0.0, 15.0), saved.trim)
        assertEquals(PendingSegments(0.0, 9.0, 9.0), saved.segments)
        assertTrue(atEnqueue.isEmpty())
    }

    @Test
    fun `al volver a revisar retoma el recorte guardado`() = runTest(dispatcher) {
        draft()
        store.update(UploadTestKit.ID) { it.copy(trim = PendingTrim(2.0, 15.0), segments = PendingSegments(0.0, 7.0, 7.0)) }
        val vm = viewModel()

        assertEquals(ReviewTimeline(23.0, 2.0, 15.0, 9.0), vm.state.value.timeline)
    }

    @Test
    fun `Peso abre y cierra Comprobar peso`() = runTest(dispatcher) {
        draft()
        val vm = viewModel()

        vm.onAction(ReviewHitAction.OpenCheckWeight)
        assertTrue(vm.state.value.checkWeight)
        vm.onAction(ReviewHitAction.CloseSheet)
        assertFalse(vm.state.value.checkWeight)
        assertNotNull(vm.state.value.timeline)
    }
}
