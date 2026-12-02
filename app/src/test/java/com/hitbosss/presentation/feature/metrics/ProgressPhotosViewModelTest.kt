package com.hitbosss.presentation.feature.metrics

import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.R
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
 * Progreso › Físico › Evolución visual (M5, MTF-13.x, 14.x): carga de las fotos (de la más antigua a la más reciente) con
 * fallo solo de su sección, hoja «Añadir foto», cámara y selector del sistema (B23), preparación y subida (la foto nueva
 * entra en la tarjeta), errores del API (`MET_METRICS_REQUIRED`, `MET_PHOTO_LIMIT_REACHED`: sin «Reintentar»; sin
 * conexión: con «Reintentar» del mismo fichero), una sola subida a la vez y el modo Comparado.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class ProgressPhotosViewModelTest {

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

    private fun viewModel(metrics: FakeBodyMetrics = FakeBodyMetrics(), files: FakeProgressPhotos = FakeProgressPhotos()) =
        ProgressViewModel(
            metrics, FakePersonalInfo(), FakeSession("uid-marcos"), refresh, files, MeasureSystemStore(refresh),
            context,
        )
            .also { viewModels += it }

    private val ProgressViewModel.loaded: PhysicalContent.Loaded
        get() = state.value.physical as PhysicalContent.Loaded

    private val ProgressViewModel.photos: List<ProgressPhoto>
        get() = ((loaded.photos as PhysicalSection.Ready).value).photos

    private fun httpError(code: Int, errorCode: String, number: Int) = HttpException(
        Response.error<Any>(
            code,
            """{"error":"x","code":$number,"errorCode":"$errorCode"}""".toResponseBody("application/json".toMediaType()),
        ),
    )

    private val threePhotos = listOf(photo(3, FEB_28_2026), photo(2, DEC_14_2025), photo(1, OCT_12_2025))

    // Carga

    @Test
    fun `carga las fotos en la unidad del usuario de la mas antigua a la mas reciente`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply { photos = Result.success(threePhotos) }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        assertEquals(listOf("metric"), metrics.photoCalls)
        assertEquals(listOf(1L, 2L, 3L), vm.photos.map { it.id })
    }

    @Test
    fun `si fallan las fotos solo su seccion queda en error y Reintentar pide solo las fotos`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply { photos = Result.failure(IOException("sin red")) }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        val error = vm.loaded.photos as PhysicalSection.Error
        assertTrue(error.error.offline)
        assertEquals(51.0, vm.loaded.data.weight)
        assertTrue(vm.loaded.goals is PhysicalSection.Ready)

        metrics.photos = Result.success(threePhotos)
        val compositionCalls = metrics.compositionCalls.size
        vm.onAction(ProgressAction.RetryPhotos)
        assertEquals(PhysicalSection.Loading, vm.loaded.photos)
        advanceUntilIdle()

        assertEquals(listOf(1L, 2L, 3L), vm.photos.map { it.id })
        assertEquals(compositionCalls, metrics.compositionCalls.size)
    }

    // Hoja y origen de la foto

    @Test
    fun `el mas abre la hoja y sus filas abren la camara o el selector cerrandola`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.OpenAddPhoto)
            assertEquals(PhysicalSheet.AddPhoto, vm.state.value.sheet)
            vm.onAction(ProgressAction.TakePhoto)
            assertNull(vm.state.value.sheet)
            assertEquals(ProgressEvent.OpenCamera(FakeProgressPhotos.CAMERA), awaitItem())

            vm.onAction(ProgressAction.OpenAddPhoto)
            vm.onAction(ProgressAction.ChoosePhoto)
            assertNull(vm.state.value.sheet)
            assertEquals(ProgressEvent.OpenGallery(), awaitItem())
        }
    }

    @Test
    fun `la foto de la camara se prepara desde su destino y si se cancela no pasa nada`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val files = FakeProgressPhotos()
        val vm = viewModel(metrics, files)
        advanceUntilIdle()

        vm.onAction(ProgressAction.CameraResult(saved = false))
        advanceUntilIdle()
        assertTrue(files.prepared.isEmpty())

        vm.onAction(ProgressAction.CameraResult(saved = true))
        advanceUntilIdle()
        assertEquals(listOf(FakeProgressPhotos.CAMERA), files.prepared)
        assertEquals(listOf("/cache/progress/photo-1.jpg" to "metric"), metrics.uploads)
    }

    @Test
    fun `la foto de la camara que llega antes que los datos se sube al terminar la carga`() = runTest(dispatcher) {
        // El proceso murió con la cámara abierta: el resultado llega con el ViewModel nuevo aún cargando.
        val metrics = FakeBodyMetrics().apply { compositionGate = CompletableDeferred() }
        val files = FakeProgressPhotos()
        val vm = viewModel(metrics, files)

        vm.onAction(ProgressAction.CameraResult(saved = true))
        advanceUntilIdle()
        assertTrue(files.prepared.isEmpty())

        metrics.compositionGate!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf(FakeProgressPhotos.CAMERA), files.prepared)
        assertEquals(listOf("/cache/progress/photo-1.jpg" to "metric"), metrics.uploads)
        assertEquals(listOf(99L), vm.photos.map { it.id })
    }

    // Permiso de cámara (MTF-13.6 con la cámara, como Editar perfil)

    @Test
    fun `camara negada abre Necesitamos tu camara y Dar permiso vuelve a preguntar`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.CameraDenied(canAskAgain = true))
            assertTrue(vm.state.value.cameraPermission)
            vm.onAction(ProgressAction.GrantCameraPermission)
            assertEquals(ProgressEvent.RequestCameraPermission, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `camara denegada para siempre Dar permiso abre los ajustes de la app`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.CameraDenied(canAskAgain = false))
            assertTrue(vm.state.value.cameraPermission)
            vm.onAction(ProgressAction.GrantCameraPermission)
            assertEquals(ProgressEvent.OpenAppSettings, awaitItem())
            // Sin permiso todavía, volver a la app no abre la cámara (lo filtra la Route) y el aviso sigue a la vista.
            expectNoEvents()
            assertTrue(vm.state.value.cameraPermission)
        }
    }

    @Test
    fun `al volver de Ajustes con permiso se abre la camara para la foto que se cambiaba`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.CameraDenied(canAskAgain = false, replacing = 2))
            vm.onAction(ProgressAction.ResumedWithCameraPermission)
            assertEquals(ProgressEvent.OpenCamera(FakeProgressPhotos.CAMERA, replacing = 2), awaitItem())
            assertFalse(vm.state.value.cameraPermission)
            // Sin el aviso a la vista, volver a la app no abre nada.
            vm.onAction(ProgressAction.ResumedWithCameraPermission)
            expectNoEvents()
        }
    }

    @Test
    fun `el permiso concedido quita el aviso y abre la camara`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.CameraDenied(canAskAgain = true))
            vm.onAction(ProgressAction.CameraPermissionGranted(replacing = 3))
            assertEquals(ProgressEvent.OpenCamera(FakeProgressPhotos.CAMERA, replacing = 3), awaitItem())
            assertFalse(vm.state.value.cameraPermission)
        }
    }

    @Test
    fun `Ahora no o cambiar de pestana vuelven sin el aviso`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(ProgressAction.CameraDenied(canAskAgain = true))
        vm.onAction(ProgressAction.DismissCameraPermission)
        assertFalse(vm.state.value.cameraPermission)

        vm.onAction(ProgressAction.CameraDenied(canAskAgain = true))
        vm.onAction(ProgressAction.SelectTab(ProgressTab.Strength))
        assertFalse(vm.state.value.cameraPermission)
    }

    @Test
    fun `camara o selector sin app avisan sin subir nada`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.PhotoAppMissing(camera = true))
            assertEquals(context.getString(R.string.auth_profile_photo_no_camera), (awaitItem() as ProgressEvent.PhotoFailed).error.message)
            vm.onAction(ProgressAction.PhotoAppMissing(camera = false))
            val missing = awaitItem() as ProgressEvent.PhotoFailed
            assertEquals(context.getString(R.string.auth_profile_photo_no_gallery), missing.error.message)
            assertNull(missing.retryPath)
        }
    }

    // Subida

    @Test
    fun `la foto elegida se prepara, se sube y entra en la tarjeta como la mas reciente`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply { photos = Result.success(threePhotos) }
        val files = FakeProgressPhotos()
        val vm = viewModel(metrics, files)
        advanceUntilIdle()
        vm.onAction(ProgressAction.SelectPhotoMode(PhotoMode.Compare))
        vm.onAction(ProgressAction.ComparePhoto(1))
        metrics.uploadGate = CompletableDeferred()

        vm.onAction(ProgressAction.PhotoPicked("content://media/picker/7"))
        advanceUntilIdle()
        assertTrue(vm.state.value.uploadingPhoto)
        assertEquals(listOf("content://media/picker/7"), files.prepared)
        metrics.uploadGate!!.complete(Unit)
        advanceUntilIdle()

        assertFalse(vm.state.value.uploadingPhoto)
        assertEquals(listOf(1L, 2L, 3L, 99L), vm.photos.map { it.id })
        // MTF-13.4: la tarjeta enseña la foto nueva en Individual.
        assertEquals(PhotoView(), vm.state.value.photoView)
        assertEquals(listOf("/cache/progress/photo-1.jpg"), files.deleted)
    }

    @Test
    fun `si la subida no devuelve la foto se vuelven a pedir las fotos`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply { uploadResult = Result.success(null) }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        metrics.photos = Result.success(listOf(ProgressFixtures.uploadedPhoto))

        vm.onAction(ProgressAction.PhotoPicked("content://media/picker/7"))
        advanceUntilIdle()

        assertEquals(2, metrics.photoCalls.size)
        assertEquals(listOf(99L), vm.photos.map { it.id })
    }

    @Test
    fun `sin medida de hoy avisa con su texto y sin Reintentar`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply {
            photos = Result.success(threePhotos)
            uploadResult = Result.failure(httpError(409, "MET_METRICS_REQUIRED", 6020))
        }
        val files = FakeProgressPhotos()
        val vm = viewModel(metrics, files)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.PhotoPicked("content://media/picker/7"))
            val event = awaitItem() as ProgressEvent.PhotoFailed
            assertEquals(context.getString(R.string.metrics_photo_needs_update), event.error.message)
            assertNull(event.retryPath)
        }
        assertFalse(vm.state.value.uploadingPhoto)
        assertEquals(3, vm.photos.size)
        assertEquals(listOf("/cache/progress/photo-1.jpg"), files.deleted)
    }

    @Test
    fun `con el limite de 10 fotos al dia avisa con su texto y sin Reintentar`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply { uploadResult = Result.failure(httpError(409, "MET_PHOTO_LIMIT_REACHED", 6021)) }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.PhotoPicked("content://media/picker/7"))
            val event = awaitItem() as ProgressEvent.PhotoFailed
            assertEquals(context.getString(R.string.metrics_photo_limit), event.error.message)
            assertNull(event.retryPath)
        }
    }

    @Test
    fun `sin conexion avisa con Reintentar que vuelve a subir el mismo fichero`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply { uploadResult = Result.failure(IOException("sin red")) }
        val files = FakeProgressPhotos()
        val vm = viewModel(metrics, files)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.PhotoPicked("content://media/picker/7"))
            val event = awaitItem() as ProgressEvent.PhotoFailed
            assertTrue(event.error.offline)
            assertEquals("/cache/progress/photo-1.jpg", event.retryPath)
            assertTrue(files.deleted.isEmpty())

            metrics.uploadResult = null
            vm.onAction(ProgressAction.RetryPhotoUpload(event.retryPath!!))
            advanceUntilIdle()
        }
        assertEquals(listOf("/cache/progress/photo-1.jpg", "/cache/progress/photo-1.jpg"), metrics.uploads.map { it.first })
        assertEquals(1, files.prepared.size)
        assertEquals(listOf(99L), vm.photos.map { it.id })
    }

    @Test
    fun `un error 5xx tambien deja Reintentar`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply { uploadResult = Result.failure(httpError(503, "INTERNAL_ERROR", 9000)) }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.PhotoPicked("content://media/picker/7"))
            assertEquals("/cache/progress/photo-1.jpg", (awaitItem() as ProgressEvent.PhotoFailed).retryPath)
        }
    }

    @Test
    fun `Reintentar con el fichero ya borrado avisa de que no se puede usar la foto`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.RetryPhotoUpload("/cache/progress/photo-viejo.jpg"))
            assertEquals(context.getString(R.string.auth_profile_photo_failed), (awaitItem() as ProgressEvent.PhotoFailed).error.message)
        }
        assertTrue(metrics.uploads.isEmpty())
    }

    @Test
    fun `una foto que no se puede leer avisa y no se sube`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val files = FakeProgressPhotos(prepareResult = { Result.failure(IllegalArgumentException("no es una imagen")) })
        val vm = viewModel(metrics, files)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(ProgressAction.PhotoPicked("content://media/picker/7"))
            val event = awaitItem() as ProgressEvent.PhotoFailed
            assertEquals(context.getString(R.string.auth_profile_photo_failed), event.error.message)
            assertNull(event.retryPath)
        }
        assertTrue(metrics.uploads.isEmpty())
        assertFalse(vm.state.value.uploadingPhoto)
    }

    @Test
    fun `mientras sube no abre la hoja ni empieza otra subida`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val files = FakeProgressPhotos()
        val vm = viewModel(metrics, files)
        advanceUntilIdle()
        files.prepareGate = CompletableDeferred()

        vm.onAction(ProgressAction.PhotoPicked("content://media/picker/7"))
        advanceUntilIdle()
        assertTrue(vm.state.value.uploadingPhoto)
        vm.onAction(ProgressAction.OpenAddPhoto)
        vm.onAction(ProgressAction.PhotoPicked("content://media/picker/8"))
        advanceUntilIdle()
        assertNull(vm.state.value.sheet)

        files.prepareGate!!.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("content://media/picker/7"), files.prepared)
        assertEquals(1, metrics.uploads.size)
    }

    // Comparado

    @Test
    fun `Comparado empieza con la primera y la ultima y otra miniatura cambia la izquierda`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply { photos = Result.success(threePhotos) }
        val vm = viewModel(metrics)
        advanceUntilIdle()

        vm.onAction(ProgressAction.SelectPhotoMode(PhotoMode.Compare))
        assertEquals(PhotoMode.Compare, vm.state.value.photoView.mode)
        assertEquals(0 to 2, vm.state.value.photoView.comparison(3))

        vm.onAction(ProgressAction.ComparePhoto(1))
        assertEquals(1 to 2, vm.state.value.photoView.comparison(3))
        // La de la derecha no cambia nada.
        vm.onAction(ProgressAction.ComparePhoto(2))
        assertEquals(1 to 2, vm.state.value.photoView.comparison(3))

        vm.onAction(ProgressAction.SelectPhotoMode(PhotoMode.Individual))
        assertEquals(PhotoMode.Individual, vm.state.value.photoView.mode)
    }
}
