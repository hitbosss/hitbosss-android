package com.hitbosss.presentation.feature.upload

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.upload.PendingHit
import com.hitbosss.core.upload.PendingHitState
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.CreateUserData
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Measurement
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.StrengthMark
import com.hitbosss.domain.model.UserBest
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.HitRepository
import com.hitbosss.domain.repository.UserRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import com.hitbosss.presentation.navigation.Routes
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

/**
 * Subir Hit (UPL-09.1, UPL-10): valores iniciales de `last-load` (y B39 sin Hit), unidad del usuario, total, nivel y
 * tag con cada tecla, redondeo al salir del campo, error de discos, comprobación del peso corporal (B40), cambio de
 * ejercicio y aviso de Hits sin subir. En español (separador «,»).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class UploadHitViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val kg = WeightUnit.Kg

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        File(context.filesDir, "pending").deleteRecursively()
    }

    private class FakeHits : HitRepository {
        val lastLoads = mutableMapOf<ExerciseId, Result<List<LoadPart>?>>()
        val requested = mutableListOf<ExerciseId>()
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun getLastLoad(exercise: ExerciseId, unit: MeasureSystem?): Result<List<LoadPart>?> {
            requested += exercise
            gate?.await()
            return lastLoads[exercise] ?: Result.success(null)
        }

        override suspend fun getHit(hitId: Int, unit: MeasureSystem?): Result<HitDetail> = error("no usado")
        override suspend fun reportHit(hitId: Int, reason: ReportReason, comment: String?): Result<Unit> = error("no usado")
    }

    private class FakeUsers(
        var system: String = "metric",
        var user: Result<UserSummary> = Result.success(summary()),
    ) : UserRepository {
        val userCalls = mutableListOf<String>()

        override suspend fun getPersonalInfo(userId: String): Result<PersonalInfo> =
            Result.success(PersonalInfo(gender = "male", weight = Measurement(82.3, "kg"), measurementSystem = system))

        override suspend fun getUser(userId: String, unit: MeasureSystem?): Result<UserSummary> {
            userCalls += userId
            return user
        }

        override suspend fun getUserGender(userId: String): Result<Gender?> = error("no usado")
        override suspend fun createUser(userId: String, data: CreateUserData): Result<Unit> = error("no usado")
        override suspend fun deleteAccount(userId: String): Result<Unit> = error("no usado")
        override suspend fun updateProfile(userId: String, fields: Map<String, String>, profilePic: File?, coverPic: File?):
            Result<Unit> = error("no usado")
    }

    private class Session(private val uid: String?) : AuthRepository {
        override fun currentUser() = uid?.let { AuthUser(it, null, null, null) }
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no")
        override suspend fun sendPasswordReset(email: String) = error("no")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no")
        override fun signOut() = Unit
    }

    private val store = PendingHitStore(context)

    private fun viewModel(
        hits: FakeHits = FakeHits(),
        users: FakeUsers = FakeUsers(),
        exercise: String? = "squat",
        metrics: FakeMetricsRepository = FakeMetricsRepository(),
        refresh: RefreshCoordinator = RefreshCoordinator(),
        args: Map<String, Any?> = emptyMap(),
    ) = UploadHitViewModel(
        SavedStateHandle(mapOf(UploadHitViewModel.EXERCISE to exercise) + args),
        users,
        hits,
        metrics,
        refresh,
        Session(UID),
        store,
        context,
    )

    private fun load(bar: Double, plates: Double, unit: WeightUnit = kg) =
        Result.success(listOf(LoadPart(LoadType.Bar, Weight(bar, unit)), LoadPart(LoadType.Plates, Weight(plates, unit))))

    private fun UploadHitViewModel.type(field: WeightField, text: String) = onAction(UploadHitAction.ChangeWeight(field, text))

    private fun UploadHitViewModel.blur(field: WeightField) {
        onAction(UploadHitAction.FocusChanged(field, focused = true))
        onAction(UploadHitAction.FocusChanged(field, focused = false))
    }

    @Test
    fun `abre con el ultimo Hit del ejercicio del Ranking, 160 + 20 = 180 kg Elite que supera tu record`() = runTest(dispatcher) {
        val hits = FakeHits().apply { lastLoads[ExerciseId.Squat] = load(20.0, 160.0) }
        val vm = viewModel(hits)
        advanceUntilIdle()

        val s = vm.state.value
        assertEquals(listOf(ExerciseId.Squat), hits.requested)
        assertEquals("160", s.plates)
        assertEquals("20", s.bar)
        assertEquals(Weight(180.0, kg), s.total)
        assertEquals(Level.Elite, s.level)
        assertEquals(WeightComparison.Beats(Weight(7.5, kg)), s.comparison)
        assertFalse(s.platesError)
        assertTrue(s.canRecord)
    }

    @Test
    fun `desde convertir en Hit de un registro abre con su desglose y no pide el del ultimo Hit`() = runTest(dispatcher) {
        val hits = FakeHits().apply { lastLoads[ExerciseId.Deadlift] = load(20.0, 100.0) }
        val args = mapOf(Routes.UploadHit.UNIT to "kg", Routes.UploadHit.BAR to "20.0", Routes.UploadHit.PLATES to "162.5")
        val vm = viewModel(hits, exercise = "deadlift", args = args)
        advanceUntilIdle()

        val s = vm.state.value
        assertEquals(ExerciseId.Deadlift, s.exercise)
        assertEquals("162,5", s.plates)
        assertEquals("20", s.bar)
        assertEquals(Weight(182.5, kg), s.total)
        assertTrue(hits.requested.isEmpty())
    }

    @Test
    fun `sin Hit previo, barra 20 y discos vacios con el error y Grabar desactivado (B39)`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        val s = vm.state.value
        assertEquals("", s.plates)
        assertEquals("20", s.bar)
        assertEquals(Weight(20.0, kg), s.total)
        assertTrue(s.platesError)
        assertFalse(s.canRecord)
        // Error de discos: sin nivel ni tag (UPL-10.A1).
        assertNull(s.level)
        assertNull(s.comparison)
    }

    @Test
    fun `en libras sin Hit previo la barra es de 45 lb y se redondea a 5 lb`() = runTest(dispatcher) {
        val users = FakeUsers(system = "imperial", user = Result.success(summary(unit = WeightUnit.Lbs, record = null)))
        val vm = viewModel(users = users)
        advanceUntilIdle()

        assertEquals(WeightUnit.Lbs, vm.state.value.unit)
        assertEquals("45", vm.state.value.bar)
        vm.type(WeightField.Plates, "317")
        vm.blur(WeightField.Plates)
        assertEquals("315", vm.state.value.plates)
        assertEquals(Weight(360.0, WeightUnit.Lbs), vm.state.value.total)
        // 360 lb = 163,29 kg: Avanzado (140–169 kg) en sentadilla de hombre; sin récord, «Tu primer Hit».
        assertEquals(Level.Advanced, vm.state.value.level)
        assertEquals(WeightComparison.FirstHit, vm.state.value.comparison)
    }

    @Test
    fun `el total, el nivel y el tag cambian con cada tecla, sin esperar al redondeo`() = runTest(dispatcher) {
        val hits = FakeHits().apply { lastLoads[ExerciseId.Squat] = load(20.0, 160.0) }
        val vm = viewModel(hits)
        advanceUntilIdle()
        vm.onAction(UploadHitAction.FocusChanged(WeightField.Plates, focused = true))

        vm.type(WeightField.Plates, "1")
        assertEquals(Weight(21.0, kg), vm.state.value.total)
        assertEquals(Level.Beginner, vm.state.value.level)
        assertEquals(WeightComparison.LevelDown(Weight(151.5, kg)), vm.state.value.comparison)
        // Mientras se escribe en Discos no se marca el error, pero con los discos vacíos no hay nivel ni tag (solo la
        // barra daría «Principiante · Bajas de nivel»).
        vm.type(WeightField.Plates, "")
        assertFalse(vm.state.value.platesError)
        assertNull(vm.state.value.level)
        assertNull(vm.state.value.comparison)
        vm.type(WeightField.Plates, "0")
        assertFalse(vm.state.value.platesError)
        assertNull(vm.state.value.level)
        assertNull(vm.state.value.comparison)
        vm.type(WeightField.Plates, "17")
        vm.type(WeightField.Plates, "170")
        assertEquals(Weight(190.0, kg), vm.state.value.total)
        assertEquals(WeightComparison.Beats(Weight(17.5, kg)), vm.state.value.comparison)
        vm.type(WeightField.Plates, "152,5")
        assertEquals(WeightComparison.Equals, vm.state.value.comparison)
        vm.type(WeightField.Plates, "150")
        assertEquals(WeightComparison.Below(Weight(2.5, kg)), vm.state.value.comparison)
        vm.type(WeightField.Plates, "140")
        // 160 kg: por debajo del mínimo de Élite (170) → «Bajas de nivel» con el nivel nuevo arriba (C6).
        assertEquals(Level.Advanced, vm.state.value.level)
        assertEquals(WeightComparison.LevelDown(Weight(12.5, kg)), vm.state.value.comparison)
    }

    @Test
    fun `subes de nivel desde un record de otro nivel (C5)`() = runTest(dispatcher) {
        val users = FakeUsers(user = Result.success(summary(record = Weight(160.0, kg))))
        val hits = FakeHits().apply { lastLoads[ExerciseId.Squat] = load(20.0, 152.5) }
        val vm = viewModel(hits, users)
        advanceUntilIdle()

        assertEquals(Level.Elite, vm.state.value.level)
        assertEquals(WeightComparison.LevelUp(Weight(12.5, kg)), vm.state.value.comparison)
    }

    @Test
    fun `al salir del campo se redondea a 2,5 kg y se acepta la coma o el punto`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()

        vm.onAction(UploadHitAction.FocusChanged(WeightField.Plates, focused = true))
        vm.type(WeightField.Plates, "171.3")
        assertEquals("171.3", vm.state.value.plates)
        vm.onAction(UploadHitAction.FocusChanged(WeightField.Plates, focused = false))
        assertEquals("172,5", vm.state.value.plates)

        vm.blur(WeightField.Bar)
        assertEquals("20", vm.state.value.bar)
        vm.type(WeightField.Bar, "16,2")
        vm.blur(WeightField.Bar)
        assertEquals("15", vm.state.value.bar)
        assertEquals(Weight(187.5, kg), vm.state.value.total)
        // Lo que no vale no entra (segundo separador).
        vm.type(WeightField.Bar, "1,5,")
        assertEquals("15", vm.state.value.bar)
    }

    @Test
    fun `discos vacios o a 0 al salir del campo marca el error y desactiva Grabar (UPL-10 A1)`() = runTest(dispatcher) {
        val hits = FakeHits().apply { lastLoads[ExerciseId.Squat] = load(20.0, 160.0) }
        val vm = viewModel(hits)
        advanceUntilIdle()

        vm.onAction(UploadHitAction.FocusChanged(WeightField.Plates, focused = true))
        vm.type(WeightField.Plates, "0")
        assertFalse(vm.state.value.platesError)
        vm.onAction(UploadHitAction.FocusChanged(WeightField.Plates, focused = false))

        assertTrue(vm.state.value.platesError)
        assertFalse(vm.state.value.canRecord)
        assertNull(vm.state.value.comparison)
        vm.events.test {
            vm.onAction(UploadHitAction.Record)
            expectNoEvents()
        }
    }

    @Test
    fun `por encima de 500 kg hay error, ni nivel ni tag, y no se graba ni se guarda el registro (F15-17)`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository()
        val hits = FakeHits().apply { lastLoads[ExerciseId.Squat] = load(20.0, 160.0) }
        val vm = viewModel(hits, metrics = metrics)
        advanceUntilIdle()

        // 480 + 20 = 500: justo el tope, vale.
        vm.type(WeightField.Plates, "480")
        assertFalse(vm.state.value.overMax)
        assertTrue(vm.state.value.canRecord)
        // 481 se redondea a 480 al grabar: tampoco pasa (se mira como se mandará).
        vm.type(WeightField.Plates, "481")
        assertFalse(vm.state.value.overMax)
        // 5600 (el hallazgo de F14.3): error también mientras se escribe, con el foco en Discos.
        vm.onAction(UploadHitAction.FocusChanged(WeightField.Plates, focused = true))
        vm.type(WeightField.Plates, "5600")
        val s = vm.state.value
        assertTrue(s.overMax)
        assertEquals(Weight(500.0, kg), s.maxTotal)
        assertFalse(s.canRecord)
        assertFalse(s.canSaveRecord)
        assertNull(s.level)
        assertNull(s.comparison)
        vm.events.test {
            vm.onAction(UploadHitAction.Record)
            vm.onAction(UploadHitAction.SaveAsRecord)
            advanceUntilIdle()
            expectNoEvents()
        }
        assertTrue(metrics.created.isEmpty())
        assertNull(vm.state.value.sheet)
        // También la barra cuenta: 480 + 22,5 pasa el tope.
        vm.type(WeightField.Plates, "480")
        vm.type(WeightField.Bar, "22,5")
        assertTrue(vm.state.value.overMax)
    }

    @Test
    fun `en libras el tope es 1102 lb`() = runTest(dispatcher) {
        val users = FakeUsers(system = "imperial", user = Result.success(summary(unit = WeightUnit.Lbs, record = null)))
        val vm = viewModel(users = users)
        advanceUntilIdle()

        assertEquals(Weight(1102.0, WeightUnit.Lbs), vm.state.value.maxTotal)
        // 1055 + 45 = 1100: vale; 1060 + 45 = 1105: no.
        vm.type(WeightField.Plates, "1055")
        assertTrue(vm.state.value.canRecord)
        vm.type(WeightField.Plates, "1060")
        assertTrue(vm.state.value.overMax)
        assertFalse(vm.state.value.canRecord)
    }

    @Test
    fun `un registro de mas de 500 kg que se convierte en Hit abre con el error`() = runTest(dispatcher) {
        val vm = viewModel(
            args = mapOf(Routes.UploadHit.UNIT to "kg", Routes.UploadHit.BAR to "20", Routes.UploadHit.PLATES to "600"),
        )
        advanceUntilIdle()

        assertTrue(vm.state.value.overMax)
        assertFalse(vm.state.value.canRecord)
    }

    @Test
    fun `Grabar redondea y pasa a grabar con el total y el desglose`() = runTest(dispatcher) {
        val hits = FakeHits().apply { lastLoads[ExerciseId.Squat] = load(20.0, 160.0) }
        val vm = viewModel(hits)
        advanceUntilIdle()
        vm.type(WeightField.Plates, "161")

        vm.events.test {
            vm.onAction(UploadHitAction.Record)
            assertEquals(
                UploadHitEvent.Record(
                    ExerciseId.Squat,
                    Weight(180.0, kg),
                    listOf(LoadPart(LoadType.Bar, Weight(20.0, kg)), LoadPart(LoadType.Plates, Weight(160.0, kg))),
                ),
                awaitItem(),
            )
        }
        assertEquals("160", vm.state.value.plates)
    }

    @Test
    fun `sin peso corporal no se graba y el aviso lleva a completarlo (B40)`() = runTest(dispatcher) {
        val users = FakeUsers(user = Result.success(summary(bodyWeight = null)))
        val hits = FakeHits().apply { lastLoads[ExerciseId.Squat] = load(20.0, 160.0) }
        val vm = viewModel(hits, users)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(UploadHitAction.Record)
            expectNoEvents()
            assertTrue(vm.state.value.bodyWeightRequired)
            vm.onAction(UploadHitAction.DismissBodyWeight)
            assertFalse(vm.state.value.bodyWeightRequired)
            vm.onAction(UploadHitAction.Record)
            vm.onAction(UploadHitAction.AddBodyWeight)
            assertEquals(UploadHitEvent.AddBodyWeight, awaitItem())
        }
        assertFalse(vm.state.value.bodyWeightRequired)
    }

    @Test
    fun `si no se puede leer el perfil no hay nivel ni tag y se deja grabar`() = runTest(dispatcher) {
        val users = FakeUsers(user = Result.failure(IOException("sin red")))
        val hits = FakeHits().apply { lastLoads[ExerciseId.Squat] = load(20.0, 160.0) }
        val vm = viewModel(hits, users)
        advanceUntilIdle()

        assertNull(vm.state.value.level)
        assertNull(vm.state.value.comparison)
        vm.events.test {
            vm.onAction(UploadHitAction.Record)
            assertTrue(awaitItem() is UploadHitEvent.Record)
        }
    }

    @Test
    fun `si falla last-load se queda con los valores por defecto`() = runTest(dispatcher) {
        val hits = FakeHits().apply { lastLoads[ExerciseId.Squat] = Result.failure(IOException("sin red")) }
        val vm = viewModel(hits)
        advanceUntilIdle()

        assertEquals("20", vm.state.value.bar)
        assertEquals("", vm.state.value.plates)
    }

    @Test
    fun `cambiar de ejercicio pide su ultimo Hit y recalcula con su record`() = runTest(dispatcher) {
        val hits = FakeHits().apply {
            lastLoads[ExerciseId.Squat] = load(20.0, 160.0)
            lastLoads[ExerciseId.Deadlift] = load(20.0, 200.0)
        }
        val vm = viewModel(hits)
        advanceUntilIdle()

        vm.onAction(UploadHitAction.OpenExercises)
        assertEquals(UploadHitSheet.Exercise, vm.state.value.sheet)
        vm.onAction(UploadHitAction.SelectExercise(ExerciseId.Deadlift))
        assertNull(vm.state.value.sheet)
        advanceUntilIdle()

        assertEquals(listOf(ExerciseId.Squat, ExerciseId.Deadlift), hits.requested)
        assertEquals(ExerciseId.Deadlift, vm.state.value.exercise)
        assertEquals("200", vm.state.value.plates)
        // Sin récord en peso muerto en el perfil de ejemplo: primer Hit.
        assertEquals(WeightComparison.FirstHit, vm.state.value.comparison)
        // El mismo ejercicio no vuelve a pedir nada.
        vm.onAction(UploadHitAction.SelectExercise(ExerciseId.Deadlift))
        advanceUntilIdle()
        assertEquals(2, hits.requested.size)
    }

    @Test
    fun `lo escrito antes de que llegue last-load no se pisa`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        val hits = FakeHits().apply {
            lastLoads[ExerciseId.Squat] = load(20.0, 160.0)
            this.gate = gate
        }
        val vm = viewModel(hits)
        advanceUntilIdle()

        vm.type(WeightField.Plates, "100")
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals("100", vm.state.value.plates)
    }

    @Test
    fun `desde el sumatorio o sin ejercicio abre con Sentadilla`() = runTest(dispatcher) {
        assertEquals(ExerciseId.Squat, viewModel(exercise = "official").state.value.exercise)
        assertEquals(ExerciseId.Squat, viewModel(exercise = null).state.value.exercise)
        assertEquals(ExerciseId.Snatch, viewModel(exercise = "snatch").state.value.exercise)
        assertEquals(Sport.Crossfit, viewModel(exercise = "snatch").state.value.sport)
    }

    @Test
    fun `cuenta los Hits sin subir de tu cuenta (fallidos, cancelados, por revisar o sin enviar)`() = runTest(dispatcher) {
        listOf(
            "a" to PendingHitState.Failed,
            "b" to PendingHitState.Cancelled,
            "c" to PendingHitState.Draft,
            "d" to PendingHitState.NeedsAction,
            "e" to PendingHitState.Uploading,
            "f" to PendingHitState.Published,
        ).forEach { (id, state) -> store.save(pending(id, UID, state)) }
        store.save(pending("g", "otro-uid", PendingHitState.Failed))

        val vm = viewModel()

        assertEquals(4, vm.state.first { it.pendingCount > 0 }.pendingCount)
    }

    @Test
    fun `las hojas se abren y se cierran`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.onAction(UploadHitAction.OpenWeightHelp)
        assertEquals(UploadHitSheet.WeightHelp, vm.state.value.sheet)
        vm.onAction(UploadHitAction.CloseSheet)
        assertNull(vm.state.value.sheet)
    }

    // F5.8 — Guardar como registro, editar y convertir en Hit (UPL-11.1, 12.1, 12.2, 13.1)

    private fun training(id: Long, weight: Double, at: Long = 1_700_000_000) =
        StrengthMark(weightKg = weight, performedAt = at, isHit = false, trainingId = id)

    private fun hitMark(weight: Double) = StrengthMark(weightKg = weight, performedAt = 1_690_000_000, isHit = true, hitId = 812)

    /** Subir Hit con 160 + 20 = 180 kg escritos (el ejemplo del Figma). */
    private fun kotlinx.coroutines.test.TestScope.withFigmaWeights(
        metrics: FakeMetricsRepository,
        refresh: RefreshCoordinator = RefreshCoordinator(),
    ): UploadHitViewModel {
        val hits = FakeHits().apply { lastLoads[ExerciseId.Squat] = load(20.0, 160.0) }
        val vm = viewModel(hits, metrics = metrics, refresh = refresh)
        advanceUntilIdle()
        return vm
    }

    @Test
    fun `guardar como registro sin id del API localiza el registro nuevo en la evolucion (B19) y marca +7,5 kg`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply {
            // Antes: tu mejor marca (Hit) de 172,5 y un registro viejo; después, además, el registro nuevo.
            evolutions += Result.success(listOf(hitMark(172.5), training(7, 150.0)))
            evolutions += Result.success(listOf(hitMark(172.5), training(7, 150.0), training(31, 180.0, at = 1_782_000_000)))
        }
        val refresh = RefreshCoordinator()
        val vm = withFigmaWeights(metrics, refresh)

        refresh.metrics.test {
            vm.onAction(UploadHitAction.SaveAsRecord)
            advanceUntilIdle()
            awaitItem()
        }

        val (exercise, sent, _) = metrics.created.single()
        assertEquals(ExerciseId.Squat, exercise)
        assertEquals(listOf(LoadPart(LoadType.Bar, Weight(20.0, kg)), LoadPart(LoadType.Plates, Weight(160.0, kg))), sent)
        assertEquals(listOf(Triple("squat", "all", "metric"), Triple("squat", "all", "metric")), metrics.evolutionCalls)
        val s = vm.state.value
        assertEquals(UploadHitSheet.RecordSaved, s.sheet)
        assertFalse(s.savingRecord)
        val record = s.savedRecord!!
        assertEquals(31L, record.trainingId)
        assertFalse(record.idFromApi)
        assertEquals(RecordMark.NewBest(Weight(7.5, kg)), record.mark)
        assertEquals(Weight(160.0, kg), record.plates)
        assertEquals(Weight(20.0, kg), record.bar)
        assertEquals(Weight(180.0, kg), record.total)
    }

    @Test
    fun `si el API devuelve el id se usa y no se vuelve a leer la evolucion`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply {
            evolutions += Result.success(emptyList())
            createResult = Result.success(42L)
        }
        val vm = withFigmaWeights(metrics)

        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()

        assertEquals(1, metrics.evolutionCalls.size)
        assertEquals(42L, vm.state.value.savedRecord?.trainingId)
        assertTrue(vm.state.value.savedRecord!!.idFromApi)
        assertEquals(RecordMark.First, vm.state.value.savedRecord?.mark)
    }

    @Test
    fun `sin la evolucion de antes no hay etiqueta y el id se busca por total y fecha`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply {
            evolutions += Result.failure(IOException("sin red"))
            evolutions += Result.success(listOf(training(5, 180.0, at = 1_600_000_000)))
        }
        val vm = withFigmaWeights(metrics)

        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()

        val record = vm.state.value.savedRecord!!
        assertNull(record.mark)
        // El de 180 kg es de otra fecha: no es el recién creado, sin «Editar».
        assertNull(record.trainingId)
    }

    @Test
    fun `si guardar falla sale el error y no se abre la hoja`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply { createResult = Result.failure(IOException("sin red")) }
        val vm = withFigmaWeights(metrics)

        vm.events.test {
            vm.onAction(UploadHitAction.SaveAsRecord)
            advanceUntilIdle()
            assertTrue(awaitItem() is UploadHitEvent.Error)
        }
        assertNull(vm.state.value.sheet)
        assertFalse(vm.state.value.savingRecord)
        assertTrue(vm.state.value.canSaveRecord)
    }

    @Test
    fun `con los discos vacios no se guarda el registro (P15, como Grabar Hit)`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository()
        val vm = viewModel(metrics = metrics)
        advanceUntilIdle()

        assertFalse(vm.state.value.canSaveRecord)
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()

        assertTrue(metrics.created.isEmpty())
        assertNull(vm.state.value.sheet)
    }

    // F15.52 — «Editar» del registro recién guardado con discos y barra (como Evolución, MTS-22.3)

    private fun UploadHitViewModel.typeEdit(field: WeightField, text: String) =
        onAction(UploadHitAction.ChangeRecordEditWeight(field, text))

    @Test
    fun `editar abre con los discos, la barra y la fecha del registro y manda el desglose con el id provisional`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply {
            evolutions += Result.success(emptyList())
            evolutions += Result.success(listOf(training(31, 180.0, at = System.currentTimeMillis() / 1000)))
        }
        val vm = withFigmaWeights(metrics, RefreshCoordinator())
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()

        vm.onAction(UploadHitAction.EditRecord)
        assertEquals(UploadHitSheet.EditRecord, vm.state.value.sheet)
        val form = vm.state.value.recordEdit!!.form
        assertEquals("160", form.plates)
        assertEquals("20", form.bar)
        assertEquals(ExerciseId.Squat, form.exercise)
        // Los discos cambian a 162,4: el total de la caja, sin redondear mientras se escribe.
        vm.typeEdit(WeightField.Plates, "162,4")
        assertEquals(182.4, vm.state.value.recordEdit!!.shownTotal!!, 0.001)
        vm.events.test {
            vm.onAction(UploadHitAction.SaveRecordEdit)
            advanceUntilIdle()
            assertEquals(UploadHitEvent.RecordUpdated, awaitItem())
        }

        // Se redondean los discos (162,5) y se manda `load`; el total es la suma.
        assertEquals(
            FakeMetricsRepository.Update(31, 182.5, "metric", null, load(20.0, 162.5).getOrThrow()),
            metrics.updates.single(),
        )
        assertNull(vm.state.value.sheet)
        assertNull(vm.state.value.recordEdit)
        // Subir Hit sigue con lo escrito.
        assertEquals("160", vm.state.value.plates)
    }

    @Test
    fun `editar solo la barra no redondea los discos y solo la fecha no cambia los pesos`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply { createResult = Result.success(32L) }
        val vm = withFigmaWeights(metrics)
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()
        val performedAt = vm.state.value.savedRecord!!.performedAt

        vm.onAction(UploadHitAction.EditRecord)
        vm.typeEdit(WeightField.Bar, "16,1")
        vm.onAction(UploadHitAction.SaveRecordEdit)
        advanceUntilIdle()
        // La barra se redondea (15); los discos mandan su valor original.
        assertEquals(FakeMetricsRepository.Update(32, 175.0, "metric", null, load(15.0, 160.0).getOrThrow()), metrics.updates.last())

        // Otro registro y solo cambio de día: el total y el desglose originales, la fecha nueva a la misma hora.
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()
        vm.onAction(UploadHitAction.EditRecord)
        val day = vm.state.value.recordEdit!!.form.date
        vm.onAction(UploadHitAction.SelectRecordDate(day.minusDays(1)))
        vm.onAction(UploadHitAction.SaveRecordEdit)
        advanceUntilIdle()
        assertNull(vm.state.value.savedRecord)
        val update = metrics.updates.last()
        assertEquals(32L, update.trainingId)
        assertEquals(180.0, update.weight, 0.0)
        assertEquals(load(20.0, 160.0).getOrThrow(), update.load)
        assertTrue(kotlin.math.abs(update.performedAt!! - (performedAt - 86_400)) <= 3_700)
    }

    @Test
    fun `editar sin cambiar nada cierra la hoja sin llamar al API`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply { createResult = Result.success(42L) }
        val vm = withFigmaWeights(metrics)
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()
        vm.onAction(UploadHitAction.EditRecord)

        vm.events.test {
            vm.onAction(UploadHitAction.SaveRecordEdit)
            advanceUntilIdle()
            expectNoEvents()
        }
        assertTrue(metrics.updates.isEmpty())
        assertNull(vm.state.value.sheet)
        assertNull(vm.state.value.recordEdit)
    }

    @Test
    fun `editar admite un registro solo de barra pero no un total a 0`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply { createResult = Result.success(42L) }
        val vm = withFigmaWeights(metrics)
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()
        vm.onAction(UploadHitAction.EditRecord)

        vm.typeEdit(WeightField.Plates, "0")
        vm.typeEdit(WeightField.Bar, "0")
        assertFalse(vm.state.value.recordEdit!!.canSave)
        vm.onAction(UploadHitAction.SaveRecordEdit)
        advanceUntilIdle()
        assertTrue(metrics.updates.isEmpty())

        vm.typeEdit(WeightField.Bar, "20")
        assertTrue(vm.state.value.recordEdit!!.canSave)
        vm.onAction(UploadHitAction.SaveRecordEdit)
        advanceUntilIdle()
        assertEquals(FakeMetricsRepository.Update(42, 20.0, "metric", null, load(20.0, 0.0).getOrThrow()), metrics.updates.single())
    }

    @Test
    fun `editar por encima de 500 kg no se guarda (F15-17)`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply { createResult = Result.success(42L) }
        val vm = withFigmaWeights(metrics)
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()
        vm.onAction(UploadHitAction.EditRecord)

        // 481 + 20 se guardaría como 480 + 20: vale.
        vm.typeEdit(WeightField.Plates, "481")
        assertFalse(vm.state.value.recordEdit!!.overMax)
        vm.typeEdit(WeightField.Plates, "5600")
        assertTrue(vm.state.value.recordEdit!!.overMax)
        vm.events.test {
            vm.onAction(UploadHitAction.SaveRecordEdit)
            advanceUntilIdle()
            expectNoEvents()
        }
        assertTrue(metrics.updates.isEmpty())
        assertEquals(UploadHitSheet.EditRecord, vm.state.value.sheet)
        assertFalse(vm.state.value.recordEdit!!.form.saving)
    }

    @Test
    fun `si editar falla el error queda en la hoja y se quita al escribir`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply {
            createResult = Result.success(42L)
            updateResult = Result.failure(IOException("sin red"))
        }
        val vm = withFigmaWeights(metrics)
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()
        vm.onAction(UploadHitAction.EditRecord)
        vm.typeEdit(WeightField.Plates, "162,5")

        vm.onAction(UploadHitAction.SaveRecordEdit)
        advanceUntilIdle()

        val edit = vm.state.value.recordEdit!!
        assertEquals(UploadHitSheet.EditRecord, vm.state.value.sheet)
        assertFalse(edit.form.saving)
        assertTrue(edit.error != null)
        assertEquals("162,5", edit.form.plates)
        vm.typeEdit(WeightField.Plates, "165")
        assertNull(vm.state.value.recordEdit!!.error)
    }

    @Test
    fun `convertir en Hit cierra la hoja y deja Subir Hit con el ejercicio y el desglose (UPL-13-1)`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply { createResult = Result.success(42L) }
        val vm = withFigmaWeights(metrics)
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()

        vm.onAction(UploadHitAction.ConvertRecordToHit)

        val s = vm.state.value
        assertNull(s.sheet)
        assertNull(s.savedRecord)
        assertEquals(ExerciseId.Squat, s.exercise)
        assertEquals("160", s.plates)
        assertEquals("20", s.bar)
        assertTrue(s.canRecord)
    }

    // F15.47 — Convertir un registro en Hit manda su `trainingId` (UPL-13.1: no se duplica el punto)

    /** El `trainingId` con el que «Grabar Hit» pasa a grabar. */
    private suspend fun kotlinx.coroutines.test.TestScope.recordedTrainingId(vm: UploadHitViewModel): Long? {
        var id: Long? = null
        vm.events.test {
            vm.onAction(UploadHitAction.Record)
            advanceUntilIdle()
            // Antes puede haber otros (el Toast de «Registro actualizado»).
            var event = awaitItem()
            while (event !is UploadHitEvent.Record) event = awaitItem()
            id = event.trainingId
        }
        return id
    }

    @Test
    fun `convertir en Hit el registro recien guardado lleva su id a la grabacion`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply { createResult = Result.success(42L) }
        val vm = withFigmaWeights(metrics)
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()

        vm.onAction(UploadHitAction.ConvertRecordToHit)

        assertEquals(42L, recordedTrainingId(vm))
    }

    @Test
    fun `editar el registro recien guardado sin convertirlo no lo enlaza (solo Convertir en Hit enlaza)`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply { createResult = Result.success(42L) }
        val vm = withFigmaWeights(metrics)
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()
        vm.onAction(UploadHitAction.EditRecord)
        vm.typeEdit(WeightField.Plates, "165")
        vm.onAction(UploadHitAction.SaveRecordEdit)
        advanceUntilIdle()
        // Vuelve a Subir Hit (UPL-12.2) sin la hoja.
        assertNull(vm.state.value.sheet)
        assertEquals(42L, metrics.updates.single().trainingId)

        assertNull(recordedTrainingId(vm))
    }

    @Test
    fun `el id localizado en la evolucion (B19) sirve para Editar pero no para convertir en Hit`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply {
            // El 201 sin id: B19 lo localiza en la evolución de después.
            evolutions += Result.success(emptyList())
            evolutions += Result.success(listOf(training(31, 180.0, at = System.currentTimeMillis() / 1000)))
        }
        val vm = withFigmaWeights(metrics)
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()
        assertEquals(31L, vm.state.value.savedRecord?.trainingId)
        assertFalse(vm.state.value.savedRecord!!.idFromApi)

        vm.onAction(UploadHitAction.ConvertRecordToHit)

        assertNull(recordedTrainingId(vm))
    }

    @Test
    fun `cerrar la hoja del registro sin convertirlo graba un Hit normal`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply { createResult = Result.success(42L) }
        val vm = withFigmaWeights(metrics)
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()

        vm.onAction(UploadHitAction.CloseSheet)

        assertNull(recordedTrainingId(vm))
    }

    @Test
    fun `cambiar de ejercicio tras convertir graba un Hit normal (el API no admite otro ejercicio)`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply { createResult = Result.success(42L) }
        val vm = withFigmaWeights(metrics)
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()
        vm.onAction(UploadHitAction.ConvertRecordToHit)

        vm.onAction(UploadHitAction.SelectExercise(ExerciseId.Deadlift))
        advanceUntilIdle()
        vm.onAction(UploadHitAction.SelectExercise(ExerciseId.Squat))
        advanceUntilIdle()
        vm.type(WeightField.Plates, "160")

        assertNull(recordedTrainingId(vm))
    }

    @Test
    fun `guardar otro registro tras convertir el primero deja de enlazarlo`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply { createResult = Result.success(42L) }
        val vm = withFigmaWeights(metrics)
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()
        vm.onAction(UploadHitAction.ConvertRecordToHit)

        metrics.createResult = Result.success(43L)
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()
        vm.onAction(UploadHitAction.CloseSheet)

        assertNull(recordedTrainingId(vm))
    }

    @Test
    fun `desde convertir en Hit de Progreso el id del registro llega en la ruta y va a la grabacion`() = runTest(dispatcher) {
        val args = mapOf(
            Routes.UploadHit.UNIT to "kg",
            Routes.UploadHit.BAR to "20.0",
            Routes.UploadHit.PLATES to "162.5",
            Routes.UploadHit.TRAINING_ID to 77L,
        )
        val vm = viewModel(exercise = "deadlift", args = args)
        advanceUntilIdle()

        assertEquals(77L, recordedTrainingId(vm))

        vm.onAction(UploadHitAction.SelectExercise(ExerciseId.Squat))
        advanceUntilIdle()
        vm.type(WeightField.Plates, "160")
        assertNull(recordedTrainingId(vm))
    }

    @Test
    fun `ver en mi progreso lleva al ejercicio del registro`() = runTest(dispatcher) {
        val metrics = FakeMetricsRepository().apply { createResult = Result.success(42L) }
        val vm = withFigmaWeights(metrics)
        vm.onAction(UploadHitAction.SaveAsRecord)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(UploadHitAction.ViewRecordProgress)
            assertEquals(UploadHitEvent.OpenProgress(ExerciseId.Squat), awaitItem())
        }
        assertNull(vm.state.value.sheet)
    }

    private fun pending(id: String, uid: String, state: PendingHitState) = PendingHit(
        clientHitId = id,
        uid = uid,
        sport = "powerlifting",
        exercise = "squat",
        unit = "metric",
        performedAt = 1_700_000_000,
        state = state,
        createdAt = 1_700_000_000,
    )

    private companion object {
        const val UID = "u-marcos"

        /** Perfil de ejemplo: hombre, 82,3 kg, récord en sentadilla de 172,5 kg (el del Figma). */
        fun summary(
            unit: WeightUnit = WeightUnit.Kg,
            bodyWeight: Weight? = Weight(82.3, unit),
            record: Weight? = Weight(172.5, unit),
        ) = UserSummary(
            ref = UserRef(UID, "marcos_vidal", null, "ES"),
            gender = Gender.Male,
            weight = bodyWeight,
            age = 27,
            bests = listOfNotNull(
                record?.let { UserBest(Sport.Powerlifting, ExerciseId.Squat, 812, it, 101.4, 9, Level.Elite, Level.Advanced) },
            ),
            isOwn = true,
        )
    }
}
