package com.hitbosss.presentation.feature.metrics

import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.domain.model.MeasureSystem
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.IOException

/**
 * Progreso › Físico (MTF-01.1–01.6, 02.1–02.4): carga con la unidad del usuario, vacío, errores (primera carga y al
 * tirar), sub-pestaña, hojas de Medidas y Composición (prellenado, límites, solo lo que cambia, grasa en masa con B21),
 * guardado bien (tarjeta al día, perfil invalidado) y mal (hoja cerrada, datos anteriores, aviso y «Reintentar»).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class ProgressViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val refresh = RefreshCoordinator()
    private val viewModels = mutableListOf<ProgressViewModel>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    /** Corta los ViewModels (sus escuchas de [RefreshCoordinator] no acaban solas) y deja que terminen antes de soltar Main. */
    @After
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
        dispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }

    private fun viewModel(
        metrics: FakeBodyMetrics = FakeBodyMetrics(),
        users: FakePersonalInfo = FakePersonalInfo(),
        uid: String? = "uid-marcos",
    ) = ProgressViewModel(metrics, users, FakeSession(uid), refresh, context).also { viewModels += it }

    private val ProgressViewModel.data: PhysicalData
        get() = (state.value.physical as PhysicalContent.Loaded).data

    /** Cuenta las invalidaciones del perfil mientras dura la prueba. */
    private fun TestScope.profileInvalidations(): MutableList<Unit> {
        val seen = mutableListOf<Unit>()
        backgroundScope.launch { refresh.profile.collect { seen += it } }
        return seen
    }

    // Carga

    @Test
    fun `carga la composicion en la unidad del usuario`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val users = FakePersonalInfo()
        val vm = viewModel(metrics, users)
        assertEquals(PhysicalContent.Loading, vm.state.value.physical)
        advanceUntilIdle()
        assertEquals(listOf("uid-marcos"), users.calls)
        assertEquals(listOf("metric"), metrics.compositionCalls)
        assertEquals(PhysicalData(MeasureSystem.Metric, 178.0, 51.0, 14.4536, 38.9), vm.data)
        assertEquals(ProgressTab.Physical, vm.state.value.tab)
    }

    @Test
    fun `un usuario imperial pide la composicion en imperial`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val vm = viewModel(metrics, FakePersonalInfo(Result.success(ProgressFixtures.info("imperial", 180.0, 70.0))))
        advanceUntilIdle()
        assertEquals(listOf("imperial"), metrics.compositionCalls)
        assertEquals(MeasureSystem.Imperial, vm.data.system)
    }

    @Test
    fun `sin composicion usa la altura y el peso del perfil`() = runTest(dispatcher) {
        val vm = viewModel(FakeBodyMetrics(Result.success(null)), FakePersonalInfo(Result.success(ProgressFixtures.info(weight = 74.0))))
        advanceUntilIdle()
        assertEquals(PhysicalData(MeasureSystem.Metric, height = 178.0, weight = 74.0), vm.data)
        assertFalse(vm.data.isEmpty)
    }

    @Test
    fun `sin ninguna medida queda vacio`() = runTest(dispatcher) {
        val vm = viewModel(
            FakeBodyMetrics(Result.success(ProgressFixtures.composition(null, null, null, null))),
            FakePersonalInfo(Result.success(ProgressFixtures.info(weight = 0.0, height = 0.0))),
        )
        advanceUntilIdle()
        assertTrue(vm.data.isEmpty)
    }

    @Test
    fun `sin conexion en la primera carga y reintentar`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics(Result.failure(IOException("sin red")))
        val vm = viewModel(metrics)
        advanceUntilIdle()
        val error = (vm.state.value.physical as PhysicalContent.Error).error
        assertTrue(error.offline)

        metrics.composition = Result.success(ProgressFixtures.composition())
        vm.onAction(ProgressAction.Retry)
        assertEquals(PhysicalContent.Loading, vm.state.value.physical)
        advanceUntilIdle()
        assertEquals(51.0, vm.data.weight)
    }

    @Test
    fun `si falla personal-info no se pide la composicion`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val vm = viewModel(metrics, FakePersonalInfo(Result.failure(IOException())))
        advanceUntilIdle()
        assertTrue(vm.state.value.physical is PhysicalContent.Error)
        assertTrue(metrics.compositionCalls.isEmpty())
    }

    @Test
    fun `sin sesion es un error sin llamadas`() = runTest(dispatcher) {
        val users = FakePersonalInfo()
        val vm = viewModel(users = users, uid = null)
        advanceUntilIdle()
        assertTrue(vm.state.value.physical is PhysicalContent.Error)
        assertTrue(users.calls.isEmpty())
    }

    @Test
    fun `al tirar con datos y fallar se conservan los datos y se avisa`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        metrics.composition = Result.failure(IOException())
        vm.events.test {
            vm.onAction(ProgressAction.Refresh)
            assertTrue(vm.state.value.refreshing)
            advanceUntilIdle()
            assertTrue(awaitItem() is ProgressEvent.RefreshFailed)
        }
        assertFalse(vm.state.value.refreshing)
        assertEquals(51.0, vm.data.weight)
    }

    @Test
    fun `volver a la pestana con datos recientes no recarga`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.Appear)
        advanceUntilIdle()
        assertEquals(1, metrics.compositionCalls.size)
    }

    @Test
    fun `al invalidar metricas recarga en silencio`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        metrics.composition = Result.success(ProgressFixtures.composition(weight = 52.0))
        refresh.invalidateMetrics()
        advanceUntilIdle()
        assertEquals(2, metrics.compositionCalls.size)
        assertEquals(52.0, vm.data.weight)
    }

    @Test
    fun `cambia de sub-pestana`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(ProgressAction.SelectTab(ProgressTab.Strength))
        assertEquals(ProgressTab.Strength, vm.state.value.tab)
    }

    // Hoja de Medidas

    @Test
    fun `la hoja de medidas se abre con los valores actuales`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenMeasures)
        assertEquals(PhysicalSheet.Measures(height = "178", weight = "51", canSave = true), vm.state.value.sheet)
    }

    @Test
    fun `guardar el peso actualiza la tarjeta, recarga e invalida el perfil`() = runTest(dispatcher) {
        val invalidations = profileInvalidations()
        val metrics = FakeBodyMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenMeasures)
        vm.onAction(ProgressAction.ChangeWeight("70"))
        metrics.updateGate = CompletableDeferred()
        vm.onAction(ProgressAction.Save)
        runCurrent()
        assertTrue(vm.state.value.sheet!!.saving)
        // Mientras guarda no se puede cerrar ni editar.
        vm.onAction(ProgressAction.CloseSheet)
        vm.onAction(ProgressAction.ChangeWeight("71"))
        assertEquals("70", (vm.state.value.sheet as PhysicalSheet.Measures).weight)

        metrics.composition = Result.success(ProgressFixtures.composition(weight = 70.0))
        // La recarga queda en vuelo: la que pide el perfil invalidado no se suma a ella.
        metrics.compositionGate = CompletableDeferred()
        metrics.updateGate!!.complete(Unit)
        runCurrent()
        assertEquals(listOf(FakeBodyMetrics.Update(70.0, null, null, null, "metric")), metrics.updates)
        assertNull(vm.state.value.sheet)
        assertEquals(70.0, vm.data.weight)
        assertEquals(22.09, vm.data.bmi!!, 1e-2)
        metrics.compositionGate!!.complete(Unit)
        advanceUntilIdle()
        assertEquals(2, metrics.compositionCalls.size)
        assertEquals(1, invalidations.size)
    }

    @Test
    fun `sin cambios guardar cierra la hoja sin enviar`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenMeasures)
        vm.onAction(ProgressAction.Save)
        advanceUntilIdle()
        assertNull(vm.state.value.sheet)
        assertTrue(metrics.updates.isEmpty())
    }

    @Test
    fun `un peso fuera de los limites no deja guardar`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenMeasures)
        vm.onAction(ProgressAction.ChangeWeight("300"))
        assertFalse(vm.state.value.sheet!!.canSave)
        vm.onAction(ProgressAction.Save)
        advanceUntilIdle()
        assertTrue(metrics.updates.isEmpty())
        assertTrue(vm.state.value.sheet is PhysicalSheet.Measures)
    }

    @Test
    fun `una tecla que no vale se ignora`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenMeasures)
        vm.onAction(ProgressAction.ChangeWeight("51,25"))
        assertEquals("51", (vm.state.value.sheet as PhysicalSheet.Measures).weight)
    }

    @Test
    fun `si falla guardar el peso se cierra la hoja, se conserva lo anterior y se puede reintentar`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics(update = Result.failure(IOException()))
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(ProgressAction.OpenMeasures)
            vm.onAction(ProgressAction.ChangeWeight("70"))
            vm.onAction(ProgressAction.Save)
            advanceUntilIdle()
            val failed = awaitItem() as ProgressEvent.SaveFailed
            assertEquals(PhysicalSaveKind.Measures, failed.kind)
            assertTrue(failed.error.offline)
            assertNull(vm.state.value.sheet)
            assertEquals(51.0, vm.data.weight)

            metrics.update = Result.success(Unit)
            metrics.composition = Result.success(ProgressFixtures.composition(weight = 70.0))
            assertEquals(BodyUpdate(weight = 70.0), failed.update)
            vm.onAction(ProgressAction.RetrySave(failed.update, failed.kind))
            advanceUntilIdle()
            expectNoEvents()
        }
        assertEquals(2, metrics.updates.size)
        assertEquals(metrics.updates[0], metrics.updates[1])
        assertEquals(70.0, vm.data.weight)
    }

    @Test
    fun `reintentar el aviso de un guardado manda ese guardado aunque despues falle otro`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics(update = Result.failure(IOException()))
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(ProgressAction.OpenMeasures)
            vm.onAction(ProgressAction.ChangeWeight("70"))
            vm.onAction(ProgressAction.Save)
            advanceUntilIdle()
            val first = awaitItem() as ProgressEvent.SaveFailed
            vm.onAction(ProgressAction.OpenComposition)
            vm.onAction(ProgressAction.ChangeMuscle("40"))
            vm.onAction(ProgressAction.Save)
            advanceUntilIdle()
            val second = awaitItem() as ProgressEvent.SaveFailed
            assertEquals(BodyUpdate(muscle = 40.0), second.update)

            metrics.update = Result.success(Unit)
            vm.onAction(ProgressAction.RetrySave(first.update, first.kind))
            advanceUntilIdle()
        }
        assertEquals(FakeBodyMetrics.Update(70.0, null, null, null, "metric"), metrics.updates.last())
        assertEquals(3, metrics.updates.size)
    }

    @Test
    fun `reintentar con un envio en vuelo no manda otro`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics(update = Result.failure(IOException()))
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(ProgressAction.OpenMeasures)
            vm.onAction(ProgressAction.ChangeWeight("70"))
            vm.onAction(ProgressAction.Save)
            advanceUntilIdle()
            val failed = awaitItem() as ProgressEvent.SaveFailed
            metrics.update = Result.success(Unit)
            metrics.updateGate = CompletableDeferred()
            vm.onAction(ProgressAction.RetrySave(failed.update, failed.kind))
            runCurrent()
            vm.onAction(ProgressAction.RetrySave(failed.update, failed.kind))
            runCurrent()
            assertEquals(2, metrics.updates.size)
            metrics.updateGate!!.complete(Unit)
            advanceUntilIdle()
            expectNoEvents()
        }
        assertEquals(2, metrics.updates.size)
    }

    // Hoja de Composición

    @Test
    fun `la hoja de composicion pide la grasa en porcentaje`() = runTest(dispatcher) {
        val vm = viewModel(FakeBodyMetrics(Result.success(ProgressFixtures.composition(weight = 81.2))))
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenComposition)
        assertEquals(PhysicalSheet.Composition(fat = "17,8", muscle = "38,9", canSave = true), vm.state.value.sheet)
    }

    @Test
    fun `guardar la composicion manda la grasa en masa y no invalida el perfil`() = runTest(dispatcher) {
        val invalidations = profileInvalidations()
        val metrics = FakeBodyMetrics(Result.success(ProgressFixtures.composition(weight = 81.2)))
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenComposition)
        vm.onAction(ProgressAction.ChangeFat("16,9"))
        vm.onAction(ProgressAction.ChangeMuscle("39,4"))
        vm.onAction(ProgressAction.Save)
        advanceUntilIdle()
        val sent = metrics.updates.single()
        assertEquals(81.2 * 0.169, sent.fat!!, 1e-9)
        assertEquals(39.4, sent.muscle)
        assertNull(sent.weight)
        assertEquals("metric", sent.unit)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun `sin peso no se puede guardar la grasa`() = runTest(dispatcher) {
        val vm = viewModel(
            FakeBodyMetrics(Result.success(ProgressFixtures.composition(weight = null, fat = null))),
            FakePersonalInfo(Result.success(ProgressFixtures.info(weight = 0.0))),
        )
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenComposition)
        assertEquals("", (vm.state.value.sheet as PhysicalSheet.Composition).fat)
        vm.onAction(ProgressAction.ChangeFat("18"))
        assertFalse(vm.state.value.sheet!!.canSave)
    }

    @Test
    fun `si falla guardar la composicion el aviso es el de composicion`() = runTest(dispatcher) {
        val vm = viewModel(FakeBodyMetrics(update = Result.failure(IllegalStateException())))
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(ProgressAction.OpenComposition)
            vm.onAction(ProgressAction.ChangeMuscle("40"))
            vm.onAction(ProgressAction.Save)
            advanceUntilIdle()
            val failed = awaitItem() as ProgressEvent.SaveFailed
            assertEquals(PhysicalSaveKind.Composition, failed.kind)
            assertFalse(failed.error.offline)
        }
    }

    @Test
    fun `cerrar la hoja la descarta`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenComposition)
        vm.onAction(ProgressAction.CloseSheet)
        assertNull(vm.state.value.sheet)
    }

    private fun TestScope.runCurrent() = testScheduler.runCurrent()
}
