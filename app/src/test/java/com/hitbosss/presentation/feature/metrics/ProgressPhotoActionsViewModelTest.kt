package com.hitbosss.presentation.feature.metrics

import android.content.Context
import androidx.compose.ui.unit.IntRect
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.core.MeasureSystemStore
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.domain.model.ProgressPhoto
import com.hitbosss.presentation.feature.metrics.ProgressFixtures.DEC_14_2025
import com.hitbosss.presentation.feature.metrics.ProgressFixtures.FEB_28_2026
import com.hitbosss.presentation.feature.metrics.ProgressFixtures.OCT_12_2025
import com.hitbosss.presentation.feature.metrics.ProgressFixtures.photo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Progreso › Evolución visual · reemplazar y borrar una foto (D9, F15.14; sin Figma, como iOS): la pulsación larga abre
 * el menú; «Reemplazar foto» abre la hoja y la cámara o el selector vuelven con la foto que se reemplaza (`PATCH`, la foto
 * se queda en su sitio y se olvida su imagen cacheada); «Eliminar foto» pide confirmación y borra (`DELETE`; si ya no
 * existía, también sale), con «Reintentar» si falla.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class ProgressPhotoActionsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val refresh = RefreshCoordinator()
    private val viewModels = mutableListOf<ProgressViewModel>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
        dispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }

    private fun viewModel(metrics: FakeBodyMetrics, files: FakeProgressPhotos = FakeProgressPhotos()) =
        ProgressViewModel(
            metrics, FakePersonalInfo(), FakeSession("uid-marcos"), refresh, files, MeasureSystemStore(refresh),
            context,
        ).also { viewModels += it }

    private val ProgressViewModel.photos: List<ProgressPhoto>
        get() = (((state.value.physical as PhysicalContent.Loaded).photos as PhysicalSection.Ready).value).photos

    private fun httpError(code: Int, errorCode: String, number: Int) = HttpException(
        Response.error<Any>(
            code,
            """{"error":"x","code":$number,"errorCode":"$errorCode"}""".toResponseBody("application/json".toMediaType()),
        ),
    )

    private val oct = photo(1, OCT_12_2025)
    private val dec = photo(2, DEC_14_2025)
    private val feb = photo(3, FEB_28_2026)
    private val anchor = IntRect(16, 400, 374, 700)

    private fun metricsWithThree() = FakeBodyMetrics().apply { photos = Result.success(listOf(feb, dec, oct)) }

    // Menú

    @Test
    fun `mantener pulsada una foto abre su menu anclado y tocar fuera lo cierra`() = runTest(dispatcher) {
        val vm = viewModel(metricsWithThree())
        advanceUntilIdle()

        vm.onAction(ProgressAction.OpenPhotoMenu(dec, anchor))
        assertEquals(PhotoMenu(dec, anchor), vm.state.value.photoMenu)

        vm.onAction(ProgressAction.ClosePhotoMenu)
        assertNull(vm.state.value.photoMenu)
    }

    @Test
    fun `una foto sin id no abre el menu`() = runTest(dispatcher) {
        val vm = viewModel(metricsWithThree())
        advanceUntilIdle()

        vm.onAction(ProgressAction.OpenPhotoMenu(dec.copy(id = null), anchor))

        assertNull(vm.state.value.photoMenu)
    }

    // Reemplazar

    @Test
    fun `Reemplazar foto abre la hoja y sus filas abren la camara o el selector con la foto que cambia`() = runTest(dispatcher) {
        val vm = viewModel(metricsWithThree())
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.OpenPhotoMenu(dec, anchor))
            vm.onAction(ProgressAction.ReplacePhoto)
            assertNull(vm.state.value.photoMenu)
            assertEquals(PhysicalSheet.ReplacePhoto(dec), vm.state.value.sheet)
            vm.onAction(ProgressAction.TakePhoto)
            assertNull(vm.state.value.sheet)
            assertEquals(ProgressEvent.OpenCamera(FakeProgressPhotos.CAMERA, replacing = 2), awaitItem())

            vm.onAction(ProgressAction.OpenPhotoMenu(dec, anchor))
            vm.onAction(ProgressAction.ReplacePhoto)
            vm.onAction(ProgressAction.ChoosePhoto)
            assertEquals(ProgressEvent.OpenGallery(replacing = 2), awaitItem())
        }
    }

    @Test
    fun `la foto elegida para reemplazar se sube con PATCH y queda en su sitio con la imagen nueva`() = runTest(dispatcher) {
        val metrics = metricsWithThree()
        val files = FakeProgressPhotos()
        val vm = viewModel(metrics, files)
        advanceUntilIdle()
        vm.onAction(ProgressAction.SelectPhotoMode(PhotoMode.Compare))
        vm.onAction(ProgressAction.ComparePhoto(1))

        vm.events.test {
            vm.onAction(ProgressAction.PhotoPicked("content://media/picker/7", replacing = 2))
            assertEquals(ProgressEvent.PhotoReplaced, awaitItem())
        }

        assertEquals(listOf("content://media/picker/7"), files.prepared)
        assertEquals(listOf(Triple(2L, "/cache/progress/photo-1.jpg", "metric")), metrics.replaces)
        assertTrue(metrics.uploads.isEmpty())
        assertEquals(listOf(1L, 2L, 3L), vm.photos.map { it.id })
        assertEquals("https://fotos.example/2-nueva.jpg", vm.photos[1].photoUrl)
        // La vista no cambia (no es una foto nueva).
        assertEquals(PhotoView(PhotoMode.Compare, left = 1), vm.state.value.photoView)
        assertEquals(listOf(2L), files.forgotten)
        assertEquals(listOf("/cache/progress/photo-1.jpg"), files.deleted)
        assertFalse(vm.state.value.uploadingPhoto)
    }

    @Test
    fun `la foto de la camara para reemplazar tambien va con PATCH`() = runTest(dispatcher) {
        val metrics = metricsWithThree()
        val files = FakeProgressPhotos()
        val vm = viewModel(metrics, files)
        advanceUntilIdle()

        vm.onAction(ProgressAction.CameraResult(saved = true, replacing = 3))
        advanceUntilIdle()

        assertEquals(listOf(FakeProgressPhotos.CAMERA), files.prepared)
        assertEquals(listOf(3L), metrics.replaces.map { it.first })
        assertTrue(metrics.uploads.isEmpty())
    }

    @Test
    fun `el reemplazo que llega antes que los datos se manda al terminar la carga`() = runTest(dispatcher) {
        val metrics = metricsWithThree().apply { compositionGate = CompletableDeferred() }
        val vm = viewModel(metrics)

        vm.onAction(ProgressAction.CameraResult(saved = true, replacing = 2))
        advanceUntilIdle()
        assertTrue(metrics.replaces.isEmpty())

        metrics.compositionGate!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf(2L), metrics.replaces.map { it.first })
        assertTrue(metrics.uploads.isEmpty())
    }

    @Test
    fun `sin conexion al reemplazar avisa con Reintentar que vuelve a reemplazar la misma foto`() = runTest(dispatcher) {
        val metrics = metricsWithThree().apply { replaceResult = Result.failure(IOException("sin red")) }
        val files = FakeProgressPhotos()
        val vm = viewModel(metrics, files)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.PhotoPicked("content://media/picker/7", replacing = 2))
            val event = awaitItem() as ProgressEvent.PhotoFailed
            assertTrue(event.error.offline)
            assertEquals("/cache/progress/photo-1.jpg", event.retryPath)
            assertEquals(2L, event.replacing)
            assertTrue(files.forgotten.isEmpty())

            metrics.replaceResult = null
            vm.onAction(ProgressAction.RetryPhotoUpload(event.retryPath!!, event.replacing))
            assertEquals(ProgressEvent.PhotoReplaced, awaitItem())
        }
        assertEquals(listOf(2L, 2L), metrics.replaces.map { it.first })
        assertTrue(metrics.uploads.isEmpty())
        assertEquals(1, files.prepared.size)
    }

    @Test
    fun `si la foto a reemplazar ya no existe avisa sin Reintentar y vuelve a pedir las fotos`() = runTest(dispatcher) {
        val metrics = metricsWithThree().apply { replaceResult = Result.failure(httpError(404, "MET_PHOTO_NOT_FOUND", 6013)) }
        val files = FakeProgressPhotos()
        val vm = viewModel(metrics, files)
        advanceUntilIdle()
        metrics.photos = Result.success(listOf(feb, oct))

        vm.events.test {
            vm.onAction(ProgressAction.PhotoPicked("content://media/picker/7", replacing = 2))
            val event = awaitItem() as ProgressEvent.PhotoFailed
            assertNull(event.retryPath)
            assertNull(event.replacing)
        }
        advanceUntilIdle()

        assertEquals(2, metrics.photoCalls.size)
        assertEquals(listOf(1L, 3L), vm.photos.map { it.id })
        assertEquals(listOf("/cache/progress/photo-1.jpg"), files.deleted)
    }

    @Test
    fun `mientras se sube una foto Reemplazar no abre la hoja`() = runTest(dispatcher) {
        val metrics = metricsWithThree()
        val files = FakeProgressPhotos().apply { prepareGate = CompletableDeferred() }
        val vm = viewModel(metrics, files)
        advanceUntilIdle()

        vm.onAction(ProgressAction.PhotoPicked("content://media/picker/7"))
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenPhotoMenu(dec, anchor))
        vm.onAction(ProgressAction.ReplacePhoto)

        assertNull(vm.state.value.photoMenu)
        assertNull(vm.state.value.sheet)
        files.prepareGate!!.complete(Unit)
    }

    // Eliminar

    @Test
    fun `Eliminar foto pide confirmacion y Cancelar no borra nada`() = runTest(dispatcher) {
        val metrics = metricsWithThree()
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.onAction(ProgressAction.OpenPhotoMenu(dec, anchor))
        vm.onAction(ProgressAction.AskDeletePhoto)
        assertNull(vm.state.value.photoMenu)
        assertEquals(dec, vm.state.value.photoDeletion)

        vm.onAction(ProgressAction.DismissDeletePhoto)
        advanceUntilIdle()
        assertNull(vm.state.value.photoDeletion)
        assertTrue(metrics.deletedPhotos.isEmpty())
    }

    @Test
    fun `confirmar borra la foto, la saca de la tarjeta, olvida su imagen y avisa`() = runTest(dispatcher) {
        val metrics = metricsWithThree()
        val files = FakeProgressPhotos()
        val vm = viewModel(metrics, files)
        advanceUntilIdle()
        vm.onAction(ProgressAction.SelectPhotoMode(PhotoMode.Compare))
        vm.onAction(ProgressAction.ComparePhoto(1))

        vm.events.test {
            vm.onAction(ProgressAction.OpenPhotoMenu(oct, anchor))
            vm.onAction(ProgressAction.AskDeletePhoto)
            vm.onAction(ProgressAction.ConfirmDeletePhoto)
            assertNull(vm.state.value.photoDeletion)
            assertEquals(ProgressEvent.PhotoDeleted, awaitItem())
        }

        assertEquals(listOf(1L), metrics.deletedPhotos)
        assertEquals(listOf(2L, 3L), vm.photos.map { it.id })
        assertEquals(listOf(1L), files.forgotten)
        // La de la izquierda sigue siendo la del 14 dic (ahora en el puesto 0).
        assertEquals(PhotoView(PhotoMode.Compare, left = 0), vm.state.value.photoView)
    }

    @Test
    fun `si la foto ya no existia tambien sale de la tarjeta`() = runTest(dispatcher) {
        val metrics = metricsWithThree().apply { deletePhotoResult = Result.failure(httpError(404, "MET_PHOTO_NOT_FOUND", 6013)) }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.OpenPhotoMenu(feb, anchor))
            vm.onAction(ProgressAction.AskDeletePhoto)
            vm.onAction(ProgressAction.ConfirmDeletePhoto)
            assertEquals(ProgressEvent.PhotoDeleted, awaitItem())
        }
        assertEquals(listOf(1L, 2L), vm.photos.map { it.id })
    }

    @Test
    fun `si falla el borrado la foto se queda y Reintentar la vuelve a borrar una sola vez`() = runTest(dispatcher) {
        val metrics = metricsWithThree().apply { deletePhotoResult = Result.failure(IOException("sin red")) }
        val files = FakeProgressPhotos()
        val vm = viewModel(metrics, files)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.OpenPhotoMenu(dec, anchor))
            vm.onAction(ProgressAction.AskDeletePhoto)
            vm.onAction(ProgressAction.ConfirmDeletePhoto)
            val event = awaitItem() as ProgressEvent.PhotoDeleteFailed
            assertTrue(event.error.offline)
            assertEquals(2L, event.photoId)
            assertEquals(listOf(1L, 2L, 3L), vm.photos.map { it.id })
            assertTrue(files.forgotten.isEmpty())

            metrics.deletePhotoResult = Result.success(Unit)
            metrics.deletePhotoGate = CompletableDeferred()
            vm.onAction(ProgressAction.RetryDeletePhoto(2))
            vm.onAction(ProgressAction.RetryDeletePhoto(2))
            advanceUntilIdle()
            metrics.deletePhotoGate!!.complete(Unit)
            assertEquals(ProgressEvent.PhotoDeleted, awaitItem())
        }
        assertEquals(listOf(2L, 2L), metrics.deletedPhotos)
        assertEquals(listOf(1L, 3L), vm.photos.map { it.id })
    }

    // Vista de Comparado tras borrar

    @Test
    fun `al borrar una foto la de la izquierda de Comparado sigue siendo la misma o vuelve a la primera`() {
        val view = PhotoView(PhotoMode.Compare, left = 2)
        assertEquals(PhotoView(PhotoMode.Compare, left = 1), view.without(0))
        assertEquals(PhotoView(PhotoMode.Compare, left = null), view.without(2))
        assertEquals(view, view.without(4))
        assertEquals(PhotoView(PhotoMode.Compare), PhotoView(PhotoMode.Compare).without(0))
    }
}
