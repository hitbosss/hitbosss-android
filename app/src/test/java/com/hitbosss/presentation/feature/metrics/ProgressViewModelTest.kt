package com.hitbosss.presentation.feature.metrics

import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.core.MeasureSystemStore
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.RefreshReason
import com.hitbosss.domain.model.BodyHistoryPoint
import com.hitbosss.domain.model.GoalHistoryEntry
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.MetricGoal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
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
import java.time.LocalDate
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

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
    private val measureSystems = MeasureSystemStore(refresh)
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
    ) = ProgressViewModel(metrics, users, FakeSession(uid), refresh, FakeProgressPhotos(), measureSystems, context)
        .also { viewModels += it }

    private val ProgressViewModel.data: PhysicalData
        get() = (state.value.physical as PhysicalContent.Loaded).data

    /** Cuenta las invalidaciones del perfil mientras dura la prueba. */
    private fun TestScope.profileInvalidations(): MutableList<RefreshReason> {
        val seen = mutableListOf<RefreshReason>()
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
    fun `con el sistema de la sesion y composicion completa pide todo a la vez sin personal-info`() = runTest(dispatcher) {
        measureSystems.update(MeasureSystem.Imperial)
        val metrics = FakeBodyMetrics().apply { compositionGate = CompletableDeferred() }
        val users = FakePersonalInfo()
        val vm = viewModel(metrics, users)
        runCurrent()
        // Sin la espera de personal-info: la composición aún no ha respondido y los objetivos ya han salido.
        assertEquals(listOf("imperial"), metrics.compositionCalls)
        assertEquals(3, metrics.goalCalls.size)
        metrics.compositionGate?.complete(Unit)
        advanceUntilIdle()

        assertTrue(users.calls.isEmpty())
        assertEquals(MeasureSystem.Imperial, vm.data.system)
        assertEquals(178.0, vm.data.height!!, 0.0)
    }

    @Test
    fun `con el sistema de la sesion y sin altura medida pide personal-info para la del alta`() = runTest(dispatcher) {
        measureSystems.update(MeasureSystem.Metric)
        val users = FakePersonalInfo(Result.success(ProgressFixtures.info(height = 181.0)))
        val vm = viewModel(FakeBodyMetrics(Result.success(ProgressFixtures.composition(height = null))), users)
        advanceUntilIdle()

        assertEquals(listOf("uid-marcos"), users.calls)
        assertEquals(181.0, vm.data.height!!, 0.0)
        assertEquals(51.0, vm.data.weight!!, 0.0)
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
    fun `una invalidacion con una recarga en vuelo vuelve a cargar al acabar`() = runTest(dispatcher) {
        val metrics = goalMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        // Una recarga en silencio en vuelo que ya trae el objetivo de antes (75).
        val gate = CompletableDeferred<Unit>()
        metrics.compositionGate = gate
        refresh.invalidateMetrics()
        passCoalesce()
        // Mientras dura, el objetivo cambia en otra pantalla y llega otra invalidación: no se puede perder.
        metrics.goals = metrics.goals + ("weight" to Result.success(MetricGoal("weight", 78.0, reached = false)))
        refresh.invalidateMetrics()
        passCoalesce()
        assertEquals(2, metrics.compositionCalls.size)
        metrics.compositionGate = null
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(3, metrics.compositionCalls.size)
        assertEquals(ActiveGoal(78.0, false), vm.goals.active[GoalMetric.Weight])
    }

    @Test
    fun `las senales seguidas de un cambio de sistema de medida dan una sola recarga`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val users = FakePersonalInfo()
        viewModel(metrics, users)
        advanceUntilIdle()
        // Lo que lanza Ajustes al cambiar el sistema de medida.
        refresh.onUnitsChanged()
        advanceTimeBy(REFRESH_COALESCE_MS - 1)
        runCurrent()
        assertEquals(1, metrics.compositionCalls.size)
        advanceUntilIdle()
        assertEquals(2, metrics.compositionCalls.size)
        assertEquals(2, users.calls.size)
    }

    @Test
    fun `subir, cambiar o borrar un hit o editar la ficha no recarga Fisico`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val users = FakePersonalInfo()
        viewModel(metrics, users)
        advanceUntilIdle()
        refresh.onHitUploaded()
        refresh.onHitChanged(7)
        refresh.onHitDeleted()
        refresh.invalidateProfile(RefreshReason.Info)
        refresh.invalidateRanking(RefreshReason.Info)
        refresh.invalidateProfile(RefreshReason.Body)
        advanceUntilIdle()
        assertEquals(1, metrics.compositionCalls.size)
        assertEquals(3, metrics.goalCalls.size)
        assertEquals(1, users.calls.size)
    }

    @Test
    fun `guardar el peso con el perfil escuchado no repite la carga por su propio aviso`() = runTest(dispatcher) {
        val invalidations = profileInvalidations()
        val metrics = FakeBodyMetrics()
        val users = FakePersonalInfo()
        val vm = viewModel(metrics, users)
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenMeasures)
        vm.onAction(ProgressAction.ChangeWeight("70"))
        vm.onAction(ProgressAction.Save)
        advanceUntilIdle()
        // personal-info + composición + 3 objetivos + 3 historiales + fotos, una vez tras guardar (9, no 18).
        assertEquals(2, users.calls.size)
        assertEquals(2, metrics.compositionCalls.size)
        assertEquals(6, metrics.goalCalls.size)
        assertEquals(6, metrics.historyCalls.size)
        assertEquals(2, metrics.photoCalls.size)
        assertEquals(listOf(RefreshReason.Body), invalidations)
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
    fun `guardar el peso actualiza la tarjeta, recarga una sola vez e invalida la ficha del perfil`() = runTest(dispatcher) {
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
        // La recarga queda en vuelo; el perfil invalidado no deja otra al acabar (Físico no lo escucha: F12.1).
        metrics.compositionGate = CompletableDeferred()
        metrics.updateGate!!.complete(Unit)
        runCurrent()
        assertEquals(listOf(FakeBodyMetrics.Update(70.0, null, null, null, "metric")), metrics.updates)
        assertNull(vm.state.value.sheet)
        assertEquals(70.0, vm.data.weight)
        assertEquals(22.09, vm.data.bmi!!, 1e-2)
        metrics.compositionGate!!.complete(Unit)
        advanceUntilIdle()
        // La carga inicial y una recarga: `getBodyComposition` una vez más y `getGoal` ×3 más (no ×6).
        assertEquals(2, metrics.compositionCalls.size)
        assertEquals(6, metrics.goalCalls.size)
        assertEquals(6, metrics.historyCalls.size)
        assertEquals(listOf(RefreshReason.Body), invalidations)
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

    @Test
    fun `reintentar con un envio en vuelo que falla ignora el reintento y avisa del fallo`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics(update = Result.failure(IOException()))
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(ProgressAction.OpenMeasures)
            vm.onAction(ProgressAction.ChangeWeight("70"))
            vm.onAction(ProgressAction.Save)
            advanceUntilIdle()
            val failed = awaitItem() as ProgressEvent.SaveFailed
            metrics.updateGate = CompletableDeferred()
            vm.onAction(ProgressAction.RetrySave(failed.update, failed.kind))
            runCurrent()
            vm.onAction(ProgressAction.RetrySave(failed.update, failed.kind))
            runCurrent()
            assertEquals(2, metrics.updates.size)
            metrics.updateGate!!.complete(Unit)
            advanceUntilIdle()
            val again = awaitItem() as ProgressEvent.SaveFailed
            assertEquals(failed.update, again.update)
            expectNoEvents()
        }
        assertEquals(2, metrics.updates.size)
    }

    @Test
    fun `reintentar un envio distinto del que esta en vuelo si lo manda`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics(update = Result.failure(IOException()))
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(ProgressAction.OpenMeasures)
            vm.onAction(ProgressAction.ChangeWeight("70"))
            vm.onAction(ProgressAction.Save)
            advanceUntilIdle()
            val first = awaitItem() as ProgressEvent.SaveFailed
            metrics.updateGate = CompletableDeferred()
            vm.onAction(ProgressAction.OpenComposition)
            vm.onAction(ProgressAction.ChangeMuscle("40"))
            vm.onAction(ProgressAction.Save)
            runCurrent()
            vm.onAction(ProgressAction.RetrySave(first.update, first.kind))
            runCurrent()
            assertEquals(3, metrics.updates.size)
            assertEquals(FakeBodyMetrics.Update(70.0, null, null, null, "metric"), metrics.updates.last())
            metrics.updateGate!!.complete(Unit)
            advanceUntilIdle()
            cancelAndIgnoreRemainingEvents()
        }
    }

    // Objetivos (M3)

    private fun goalMetrics() = FakeBodyMetrics(Result.success(ProgressFixtures.composition(weight = 70.0, fat = 13.02))).apply {
        goals = mapOf(
            "weight" to Result.success(MetricGoal("weight", 75.0, reached = false)),
            "fat" to Result.success(MetricGoal("fat", 10.5, reached = false)),
        )
    }

    private val ProgressViewModel.goals: PhysicalGoals
        get() = ((state.value.physical as PhysicalContent.Loaded).goals as PhysicalSection.Ready).value

    private fun entry(id: Long?, target: Double, archived: Boolean, reached: Boolean? = null) =
        GoalHistoryEntry(id, target, createdAt = 1_772_323_200L, archivedAt = if (archived) 1_772_323_300L else null, reached = reached)

    @Test
    fun `carga el objetivo activo de cada metrica en la unidad del usuario`() = runTest(dispatcher) {
        val metrics = goalMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        assertEquals(listOf("weight" to "metric", "fat" to "metric", "muscle" to "metric"), metrics.goalCalls)
        assertEquals(
            mapOf(GoalMetric.Weight to ActiveGoal(75.0, false), GoalMetric.Fat to ActiveGoal(10.5, false)),
            vm.goals.active,
        )
        assertTrue(vm.goals.history.isEmpty())
    }

    @Test
    fun `sin ningun objetivo activo la seccion queda lista y vacia, no en error`() = runTest(dispatcher) {
        // El repositorio da éxito sin objetivo (`200 null` del API) para las tres métricas.
        val metrics = FakeBodyMetrics(Result.success(ProgressFixtures.composition(weight = 70.0, fat = 13.02))).apply {
            goals = GoalMetric.entries.associate { it.apiKey to Result.success(null) }
        }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        assertEquals(3, metrics.goalCalls.size)
        assertTrue(vm.goals.active.isEmpty())
    }

    @Test
    fun `si falla un objetivo solo cae la seccion y reintentar pide solo los objetivos`() = runTest(dispatcher) {
        val metrics = goalMetrics().apply { goals = goals + ("muscle" to Result.failure(IOException())) }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        val loaded = vm.state.value.physical as PhysicalContent.Loaded
        assertEquals(70.0, loaded.data.weight)
        assertTrue((loaded.goals as PhysicalSection.Error).error.offline)

        metrics.goals = goalMetrics().goals
        vm.onAction(ProgressAction.RetryGoals)
        assertEquals(PhysicalSection.Loading, (vm.state.value.physical as PhysicalContent.Loaded).goals)
        advanceUntilIdle()
        assertEquals(ActiveGoal(75.0, false), vm.goals.active[GoalMetric.Weight])
        assertEquals(1, metrics.compositionCalls.size)
        assertEquals(6, metrics.goalCalls.size)
    }

    @Test
    fun `una recarga en silencio que falla en objetivos conserva los que se ven`() = runTest(dispatcher) {
        val metrics = goalMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        metrics.goals = mapOf("weight" to Result.failure(IOException()))
        refresh.invalidateMetrics()
        advanceUntilIdle()
        assertEquals(ActiveGoal(75.0, false), vm.goals.active[GoalMetric.Weight])
    }

    @Test
    fun `si falla la composicion cae toda la pantalla aunque los objetivos vengan`() = runTest(dispatcher) {
        val metrics = goalMetrics().apply { composition = Result.failure(IOException()) }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        assertTrue(vm.state.value.physical is PhysicalContent.Error)
    }

    @Test
    fun `guardar un objetivo reinicia la recarga en vuelo`() = runTest(dispatcher) {
        val metrics = goalMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        // Una recarga en vuelo que ya trae el objetivo de antes (75).
        metrics.compositionGate = CompletableDeferred()
        refresh.invalidateMetrics()
        passCoalesce()
        metrics.goals = metrics.goals + ("weight" to Result.success(MetricGoal("weight", 78.0, reached = false)))
        vm.onAction(ProgressAction.OpenGoal(GoalMetric.Weight))
        vm.onAction(ProgressAction.ChangeGoalTarget("78"))
        vm.onAction(ProgressAction.Save)
        runCurrent()
        metrics.compositionGate!!.complete(Unit)
        advanceUntilIdle()
        assertEquals(ActiveGoal(78.0, false), vm.goals.active[GoalMetric.Weight])
        assertEquals(3, metrics.compositionCalls.size)
    }

    @Test
    fun `un reintentar viejo se descarta si el objetivo ya cambio`() = runTest(dispatcher) {
        val metrics = goalMetrics().apply { createGoalResult = Result.failure(IOException()) }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(ProgressAction.OpenGoal(GoalMetric.Weight))
            vm.onAction(ProgressAction.ChangeGoalTarget("78"))
            vm.onAction(ProgressAction.Save)
            advanceUntilIdle()
            val failed = awaitItem() as ProgressEvent.GoalSaveFailed
            assertEquals(ActiveGoal(75.0, false), failed.previous)

            metrics.createGoalResult = null
            metrics.goals = metrics.goals + ("weight" to Result.success(MetricGoal("weight", 80.0, reached = false)))
            vm.onAction(ProgressAction.OpenGoal(GoalMetric.Weight))
            vm.onAction(ProgressAction.ChangeGoalTarget("80"))
            vm.onAction(ProgressAction.Save)
            advanceUntilIdle()
            vm.onAction(ProgressAction.RetryGoal(failed.metric, failed.target, failed.previous))
            advanceUntilIdle()
            expectNoEvents()
        }
        assertEquals(listOf(78.0, 80.0), metrics.createdGoals.map { it.second })
        assertEquals(ActiveGoal(80.0, false), vm.goals.active[GoalMetric.Weight])
    }

    @Test
    fun `guardar desde la hoja el objetivo que ya va en vuelo cierra la hoja sin mandar otro`() = runTest(dispatcher) {
        val metrics = goalMetrics().apply { createGoalResult = Result.failure(IOException()) }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(ProgressAction.OpenGoal(GoalMetric.Weight))
            vm.onAction(ProgressAction.ChangeGoalTarget("78"))
            vm.onAction(ProgressAction.Save)
            advanceUntilIdle()
            val failed = awaitItem() as ProgressEvent.GoalSaveFailed
            metrics.createGoalResult = null
            metrics.createGate = CompletableDeferred()
            vm.onAction(ProgressAction.RetryGoal(failed.metric, failed.target, failed.previous))
            runCurrent()
            vm.onAction(ProgressAction.OpenGoal(GoalMetric.Weight))
            vm.onAction(ProgressAction.ChangeGoalTarget("78"))
            vm.onAction(ProgressAction.Save)
            assertNull(vm.state.value.sheet)
            metrics.createGate!!.complete(Unit)
            advanceUntilIdle()
            expectNoEvents()
        }
        assertEquals(2, metrics.createdGoals.size)
        assertEquals(ActiveGoal(78.0, false), vm.goals.active[GoalMetric.Weight])
    }

    @Test
    fun `borrar un objetivo que ya no existe cuenta como borrado`() = runTest(dispatcher) {
        val active = entry(3, 75.0, archived = false)
        val notFound = HttpException(
            Response.error<Unit>(
                404,
                """{"error":"Goal not found","code":6011,"errorCode":"MET_GOAL_NOT_FOUND"}"""
                    .toResponseBody("application/json".toMediaType()),
            ),
        )
        val metrics = goalMetrics().apply {
            goalHistory = mapOf("weight" to Result.success(listOf(active)))
            deleteGoalResult = Result.failure(notFound)
        }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.ToggleGoalHistory(GoalMetric.Weight))
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(ProgressAction.AskDeleteGoal(GoalMetric.Weight, active))
            vm.onAction(ProgressAction.ConfirmDeleteGoal)
            advanceUntilIdle()
            expectNoEvents()
        }
        assertNull(vm.goals.active[GoalMetric.Weight])
        assertEquals(emptyList<GoalHistoryEntry>(), (vm.goals.history[GoalMetric.Weight] as GoalHistoryState.Loaded).entries)
    }

    @Test
    fun `la hoja de objetivo se abre vacia y no deja guardar hasta que vale`() = runTest(dispatcher) {
        val vm = viewModel(goalMetrics())
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenGoal(GoalMetric.Weight))
        assertEquals(PhysicalSheet.Goal(GoalMetric.Weight, target = "", canSave = false), vm.state.value.sheet)
        vm.onAction(ProgressAction.ChangeGoalTarget("30"))
        assertFalse(vm.state.value.sheet!!.canSave)
        vm.onAction(ProgressAction.ChangeGoalTarget("78"))
        assertEquals(PhysicalSheet.Goal(GoalMetric.Weight, target = "78", canSave = true), vm.state.value.sheet)
    }

    @Test
    fun `guardar un objetivo cierra la hoja y la tarjeta pinta el nuevo`() = runTest(dispatcher) {
        val metrics = goalMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenGoal(GoalMetric.Muscle))
        vm.onAction(ProgressAction.ChangeGoalTarget("42"))
        vm.onAction(ProgressAction.Save)
        advanceUntilIdle()
        assertEquals(listOf(Triple("muscle", 42.0, "metric")), metrics.createdGoals)
        assertNull(vm.state.value.sheet)
        assertEquals(ActiveGoal(42.0, false), vm.goals.active[GoalMetric.Muscle])
        assertTrue(metrics.goalHistoryCalls.isEmpty())
    }

    @Test
    fun `el objetivo de grasa se escribe en porcentaje y se manda en masa`() = runTest(dispatcher) {
        val metrics = goalMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenGoal(GoalMetric.Fat))
        vm.onAction(ProgressAction.ChangeGoalTarget("15"))
        vm.onAction(ProgressAction.Save)
        advanceUntilIdle()
        val (metric, target, unit) = metrics.createdGoals.single()
        assertEquals("fat", metric)
        assertEquals(10.5, target, 1e-9)
        assertEquals("metric", unit)
    }

    @Test
    fun `guardar un objetivo con el historial abierto lo vuelve a pedir`() = runTest(dispatcher) {
        val metrics = goalMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.ToggleGoalHistory(GoalMetric.Weight))
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenGoal(GoalMetric.Weight))
        vm.onAction(ProgressAction.ChangeGoalTarget("78"))
        vm.onAction(ProgressAction.Save)
        advanceUntilIdle()
        assertEquals(listOf("weight", "weight"), metrics.goalHistoryCalls)
    }

    @Test
    fun `si falla guardar el objetivo se cierra la hoja, se avisa y se puede reintentar`() = runTest(dispatcher) {
        val metrics = goalMetrics().apply { createGoalResult = Result.failure(IOException()) }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(ProgressAction.OpenGoal(GoalMetric.Weight))
            vm.onAction(ProgressAction.ChangeGoalTarget("78"))
            vm.onAction(ProgressAction.Save)
            advanceUntilIdle()
            val failed = awaitItem() as ProgressEvent.GoalSaveFailed
            assertEquals(GoalMetric.Weight, failed.metric)
            assertEquals(78.0, failed.target, 0.0)
            assertNull(vm.state.value.sheet)
            assertEquals(ActiveGoal(75.0, false), vm.goals.active[GoalMetric.Weight])

            metrics.createGoalResult = null
            vm.onAction(ProgressAction.RetryGoal(failed.metric, failed.target, failed.previous))
            advanceUntilIdle()
            expectNoEvents()
        }
        assertEquals(2, metrics.createdGoals.size)
        assertEquals(ActiveGoal(78.0, false), vm.goals.active[GoalMetric.Weight])
    }

    @Test
    fun `el historial se pide al desplegar y se pliega`() = runTest(dispatcher) {
        val metrics = goalMetrics().apply {
            goalHistory = mapOf("weight" to Result.success(listOf(entry(3, 75.0, archived = false), entry(2, 72.0, true, true))))
        }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.ToggleGoalHistory(GoalMetric.Weight))
        assertEquals(GoalHistoryState.Loading, vm.goals.history[GoalMetric.Weight])
        advanceUntilIdle()
        assertEquals(2, (vm.goals.history[GoalMetric.Weight] as GoalHistoryState.Loaded).entries.size)
        vm.onAction(ProgressAction.ToggleGoalHistory(GoalMetric.Weight))
        assertFalse(GoalMetric.Weight in vm.goals.history)
        assertEquals(listOf("weight"), metrics.goalHistoryCalls)
    }

    @Test
    fun `si falla el historial se pliega y se avisa`() = runTest(dispatcher) {
        val metrics = goalMetrics().apply { goalHistory = mapOf("weight" to Result.failure(IOException())) }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(ProgressAction.ToggleGoalHistory(GoalMetric.Weight))
            advanceUntilIdle()
            assertTrue(awaitItem() is ProgressEvent.RefreshFailed)
        }
        assertFalse(GoalMetric.Weight in vm.goals.history)
    }

    @Test
    fun `borrar el activo desde el historial deja la tarjeta sin objetivo`() = runTest(dispatcher) {
        val active = entry(3, 75.0, archived = false)
        val archived = entry(2, 72.0, archived = true, reached = true)
        val metrics = goalMetrics().apply { goalHistory = mapOf("weight" to Result.success(listOf(active, archived))) }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.ToggleGoalHistory(GoalMetric.Weight))
        advanceUntilIdle()
        vm.onAction(ProgressAction.AskDeleteGoal(GoalMetric.Weight, active))
        assertEquals(GoalDeletion(GoalMetric.Weight, 3, active = true), vm.state.value.goalDeletion)
        vm.onAction(ProgressAction.ConfirmDeleteGoal)
        assertNull(vm.state.value.goalDeletion)
        advanceUntilIdle()
        assertEquals(listOf(3L), metrics.deletedGoals)
        assertNull(vm.goals.active[GoalMetric.Weight])
        assertEquals(listOf(archived), (vm.goals.history[GoalMetric.Weight] as GoalHistoryState.Loaded).entries)
        // Las demás métricas no cambian.
        assertEquals(ActiveGoal(10.5, false), vm.goals.active[GoalMetric.Fat])
    }

    @Test
    fun `borrar uno archivado deja el activo`() = runTest(dispatcher) {
        val archived = entry(2, 72.0, archived = true, reached = true)
        val metrics = goalMetrics().apply {
            goalHistory = mapOf("weight" to Result.success(listOf(entry(3, 75.0, false), archived)))
        }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.ToggleGoalHistory(GoalMetric.Weight))
        advanceUntilIdle()
        vm.onAction(ProgressAction.AskDeleteGoal(GoalMetric.Weight, archived))
        vm.onAction(ProgressAction.ConfirmDeleteGoal)
        advanceUntilIdle()
        assertEquals(listOf(2L), metrics.deletedGoals)
        assertEquals(ActiveGoal(75.0, false), vm.goals.active[GoalMetric.Weight])
        assertEquals(1, (vm.goals.history[GoalMetric.Weight] as GoalHistoryState.Loaded).entries.size)
    }

    @Test
    fun `cancelar el dialogo no borra`() = runTest(dispatcher) {
        val metrics = goalMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.AskDeleteGoal(GoalMetric.Weight, entry(3, 75.0, false)))
        vm.onAction(ProgressAction.DismissDeleteGoal)
        advanceUntilIdle()
        assertNull(vm.state.value.goalDeletion)
        assertTrue(metrics.deletedGoals.isEmpty())
    }

    @Test
    fun `una fila sin id no se puede borrar`() = runTest(dispatcher) {
        val vm = viewModel(goalMetrics())
        advanceUntilIdle()
        vm.onAction(ProgressAction.AskDeleteGoal(GoalMetric.Weight, entry(null, 75.0, false)))
        assertNull(vm.state.value.goalDeletion)
    }

    @Test
    fun `si falla borrar todo sigue igual y se puede reintentar`() = runTest(dispatcher) {
        val active = entry(3, 75.0, archived = false)
        val metrics = goalMetrics().apply {
            goalHistory = mapOf("weight" to Result.success(listOf(active)))
            deleteGoalResult = Result.failure(IOException())
        }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.ToggleGoalHistory(GoalMetric.Weight))
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(ProgressAction.AskDeleteGoal(GoalMetric.Weight, active))
            vm.onAction(ProgressAction.ConfirmDeleteGoal)
            advanceUntilIdle()
            val failed = awaitItem() as ProgressEvent.GoalDeleteFailed
            assertEquals(ActiveGoal(75.0, false), vm.goals.active[GoalMetric.Weight])
            assertEquals(listOf(active), (vm.goals.history[GoalMetric.Weight] as GoalHistoryState.Loaded).entries)

            metrics.deleteGoalResult = Result.success(Unit)
            metrics.deleteGate = CompletableDeferred()
            vm.onAction(ProgressAction.RetryDeleteGoal(failed.deletion))
            runCurrent()
            vm.onAction(ProgressAction.RetryDeleteGoal(failed.deletion))
            metrics.deleteGate!!.complete(Unit)
            advanceUntilIdle()
            expectNoEvents()
        }
        assertEquals(listOf(3L, 3L), metrics.deletedGoals)
        assertNull(vm.goals.active[GoalMetric.Weight])
    }

    @Test
    fun `una recarga conserva el historial desplegado`() = runTest(dispatcher) {
        val metrics = goalMetrics().apply { goalHistory = mapOf("weight" to Result.success(listOf(entry(3, 75.0, false)))) }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.ToggleGoalHistory(GoalMetric.Weight))
        advanceUntilIdle()
        refresh.invalidateMetrics()
        advanceUntilIdle()
        assertTrue(vm.goals.history[GoalMetric.Weight] is GoalHistoryState.Loaded)
    }

    // Estadísticas (M4)

    private val ProgressViewModel.stats: PhysicalSection<PhysicalStats>
        get() = (state.value.physical as PhysicalContent.Loaded).stats

    private fun point(id: Long, value: Double) = BodyHistoryPoint(id, value, 1_780_000_000L + id)

    @Test
    fun `carga el historial de las tres metricas de los ultimos 3 meses en su unidad`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply { history = mapOf("weight" to Result.success(listOf(point(1, 70.0)))) }
        val vm = viewModel(metrics, FakePersonalInfo(Result.success(ProgressFixtures.info("imperial", 180.0, 70.0))))
        advanceUntilIdle()
        assertEquals(
            listOf("weight", "fat", "muscle").map { Triple(it, "3m", "imperial") }.toSet(),
            metrics.historyCalls.toSet(),
        )
        val stats = (vm.stats as PhysicalSection.Ready).value
        assertEquals(listOf(point(1, 70.0)), stats.history[GoalMetric.Weight])
        assertEquals(emptyList<BodyHistoryPoint>(), stats.history[GoalMetric.Muscle])
    }

    @Test
    fun `si falla el historial solo Estadisticas queda en error y reintentar pide solo el historial`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply { history = mapOf("fat" to Result.failure(IOException("sin red"))) }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        assertTrue((vm.stats as PhysicalSection.Error).error.offline)
        assertEquals(51.0, vm.data.weight)

        metrics.history = emptyMap()
        vm.onAction(ProgressAction.RetryStats)
        assertEquals(PhysicalSection.Loading, vm.stats)
        advanceUntilIdle()
        assertTrue(vm.stats is PhysicalSection.Ready)
        assertEquals(1, metrics.compositionCalls.size)
        assertEquals(6, metrics.historyCalls.size)
    }

    @Test
    fun `un reintento viejo no pisa la seccion de una recarga mas nueva`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply { history = mapOf("weight" to Result.failure(IOException())) }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        assertTrue(vm.stats is PhysicalSection.Error)

        // El reintento sale con la respuesta vieja y se queda esperando…
        metrics.history = mapOf("weight" to Result.success(listOf(point(1, 70.0))))
        metrics.historyGate = CompletableDeferred()
        val gate = metrics.historyGate!!
        vm.onAction(ProgressAction.RetryStats)
        runCurrent()
        // …mientras una recarga trae la nueva.
        metrics.history = mapOf("weight" to Result.success(listOf(point(1, 70.0), point(2, 69.5))))
        metrics.historyGate = null
        vm.onAction(ProgressAction.Refresh)
        advanceUntilIdle()
        assertEquals(2, (vm.stats as PhysicalSection.Ready).value.history[GoalMetric.Weight]?.size)

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(2, (vm.stats as PhysicalSection.Ready).value.history[GoalMetric.Weight]?.size)
    }

    @Test
    fun `una recarga en silencio que falla en estadisticas conserva las que se ven`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics().apply { history = mapOf("weight" to Result.success(listOf(point(1, 70.0)))) }
        val vm = viewModel(metrics)
        advanceUntilIdle()
        metrics.history = mapOf("weight" to Result.failure(IOException()))
        refresh.invalidateMetrics()
        advanceUntilIdle()
        assertEquals(listOf(point(1, 70.0)), (vm.stats as PhysicalSection.Ready).value.history[GoalMetric.Weight])
    }

    @Test
    fun `cada tarjeta de evolucion cambia entre semana y mes`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        assertTrue(vm.state.value.statsRanges.isEmpty())
        vm.onAction(ProgressAction.SelectStatsRange(GoalMetric.Fat, EvolutionRange.Month))
        assertEquals(mapOf(GoalMetric.Fat to EvolutionRange.Month), vm.state.value.statsRanges)
        vm.onAction(ProgressAction.SelectStatsRange(GoalMetric.Fat, EvolutionRange.Week))
        assertEquals(EvolutionRange.Week, vm.state.value.statsRanges[GoalMetric.Fat])
    }

    // Registros (MTF-07.2–09.4)

    @Test
    fun `anadir registro abre la hoja vacia con la fecha de hoy y no deja guardar hasta que vale`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenRecord(GoalMetric.Weight))
        assertEquals(PhysicalSheet.Record(GoalMetric.Weight, "", LocalDate.now()), vm.state.value.sheet)
        vm.onAction(ProgressAction.Save)
        advanceUntilIdle()
        assertTrue(metrics.updates.isEmpty())
        vm.onAction(ProgressAction.ChangeRecordValue("300"))
        assertFalse(vm.state.value.sheet!!.canSave)
        vm.onAction(ProgressAction.ChangeRecordValue("72,4"))
        assertTrue(vm.state.value.sheet!!.canSave)
        // Una tecla que no vale se ignora.
        vm.onAction(ProgressAction.ChangeRecordValue("72,45"))
        assertEquals("72,4", (vm.state.value.sheet as PhysicalSheet.Record).value)
    }

    @Test
    fun `guardar un registro de peso manda solo el peso, cierra la hoja, recarga e invalida el perfil`() = runTest(dispatcher) {
        val invalidations = profileInvalidations()
        val metrics = FakeBodyMetrics()
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenRecord(GoalMetric.Weight))
        vm.onAction(ProgressAction.ChangeRecordValue("72,4"))
        metrics.updateGate = CompletableDeferred()
        vm.onAction(ProgressAction.Save)
        runCurrent()
        assertTrue(vm.state.value.sheet!!.saving)
        vm.onAction(ProgressAction.CloseSheet)
        assertTrue(vm.state.value.sheet is PhysicalSheet.Record)
        // El servidor ya lo tiene: la recarga lo trae.
        metrics.composition = Result.success(ProgressFixtures.composition(weight = 72.4))
        metrics.updateGate!!.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf(FakeBodyMetrics.Update(72.4, null, null, null, "metric")), metrics.updates)
        assertNull(vm.state.value.sheet)
        assertEquals(72.4, vm.data.weight)
        // Se recarga (la gráfica pinta el punto nuevo, MTF-07.4).
        assertEquals(2, metrics.compositionCalls.size)
        assertEquals(2, metrics.historyCalls.count { it.first == "weight" })
        assertEquals(listOf(RefreshReason.Body), invalidations)
    }

    @Test
    fun `un registro de grasa se escribe en porcentaje y se manda en masa con el ultimo peso`() = runTest(dispatcher) {
        val invalidations = profileInvalidations()
        val metrics = FakeBodyMetrics(Result.success(ProgressFixtures.composition(weight = 80.0)))
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenRecord(GoalMetric.Fat))
        vm.onAction(ProgressAction.ChangeRecordValue("17,5"))
        vm.onAction(ProgressAction.Save)
        advanceUntilIdle()
        assertEquals(listOf(FakeBodyMetrics.Update(null, null, null, 14.0, "metric")), metrics.updates)
        assertTrue(invalidations.isEmpty())
    }

    @Test
    fun `un registro de musculo en imperial va en su unidad`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics()
        val vm = viewModel(metrics, FakePersonalInfo(Result.success(ProgressFixtures.info("imperial", 180.0, 70.0))))
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenRecord(GoalMetric.Muscle))
        // 9 lb está por debajo del mínimo imperial (11).
        vm.onAction(ProgressAction.ChangeRecordValue("9"))
        assertFalse(vm.state.value.sheet!!.canSave)
        vm.onAction(ProgressAction.ChangeRecordValue("86"))
        vm.onAction(ProgressAction.Save)
        advanceUntilIdle()
        assertEquals(listOf(FakeBodyMetrics.Update(null, null, 86.0, null, "imperial")), metrics.updates)
    }

    @Test
    fun `sin peso no se puede anadir un registro de grasa`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics(Result.success(ProgressFixtures.composition(weight = null)))
        val vm = viewModel(metrics, FakePersonalInfo(Result.success(ProgressFixtures.info(weight = 0.0))))
        advanceUntilIdle()
        vm.onAction(ProgressAction.OpenRecord(GoalMetric.Fat))
        vm.onAction(ProgressAction.ChangeRecordValue("17"))
        assertFalse(vm.state.value.sheet!!.canSave)
    }

    @Test
    fun `si falla guardar un registro se cierra la hoja, se avisa y se puede reintentar`() = runTest(dispatcher) {
        val metrics = FakeBodyMetrics(update = Result.failure(IOException()))
        val vm = viewModel(metrics)
        advanceUntilIdle()
        vm.events.test {
            vm.onAction(ProgressAction.OpenRecord(GoalMetric.Muscle))
            vm.onAction(ProgressAction.ChangeRecordValue("39,1"))
            vm.onAction(ProgressAction.Save)
            advanceUntilIdle()
            val failed = awaitItem() as ProgressEvent.SaveFailed
            assertEquals(PhysicalSaveKind.Record, failed.kind)
            assertEquals(BodyUpdate(muscle = 39.1), failed.update)
            assertNull(vm.state.value.sheet)
            assertEquals(38.9, vm.data.muscle)

            metrics.update = Result.success(Unit)
            metrics.composition = Result.success(ProgressFixtures.composition(muscle = 39.1))
            vm.onAction(ProgressAction.RetrySave(failed.update, failed.kind))
            advanceUntilIdle()
            expectNoEvents()
        }
        assertEquals(2, metrics.updates.size)
        assertEquals(39.1, vm.data.muscle)
    }

    private fun TestScope.runCurrent() = testScheduler.runCurrent()

    /** Deja pasar la ventana en la que se juntan las señales de [RefreshCoordinator]: la recarga sale. */
    private fun TestScope.passCoalesce() {
        testScheduler.advanceTimeBy(REFRESH_COALESCE_MS)
        testScheduler.runCurrent()
    }
}
