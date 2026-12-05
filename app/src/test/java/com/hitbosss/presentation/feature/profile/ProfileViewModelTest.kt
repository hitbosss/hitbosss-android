package com.hitbosss.presentation.feature.profile

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.RefreshReason
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.ExerciseProgress
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitStatusFilter
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Page
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.ProfileRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
import java.io.IOException
import java.util.Locale

/**
 * Mi ficha (PRF-01.1, 01.2, B6, B34): carga del perfil propio con el RK de cada disciplina (`officialPositions`, F15.45),
 * KG/HP, sin `bests`, errores (primera carga, refresco con datos, sin sesión), recargas (reintentar, tirar, al publicar) y
 * el perfil de otro (también con su RK).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class ProfileViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val refresh = RefreshCoordinator()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeProfiles(
        var user: Result<UserSummary> = Result.success(ProfileFixtures.user()),
        var progress: List<ExerciseProgress> = emptyList(),
    ) : ProfileRepository {
        val userCalls = mutableListOf<String>()
        var userGate: CompletableDeferred<Unit>? = null

        override suspend fun getUser(userId: String, unit: MeasureSystem?): Result<UserSummary> {
            userCalls += userId
            userGate?.await()
            return user
        }

        override suspend fun listUserHits(
            userId: String,
            sport: Sport?,
            status: HitStatusFilter,
            offset: Int,
            limit: Int,
            unit: MeasureSystem?,
        ): Result<Page<HitSummary>> = error("no usado")
        override suspend fun countUserHits(userId: String, sport: Sport?, status: HitStatusFilter): Result<Int> = error("no usado")
        override suspend fun getUserProgress(userId: String, unit: MeasureSystem?): Result<List<ExerciseProgress>> =
            Result.success(progress)
        override suspend fun reportUser(userId: String, reason: ReportReason, comment: String?): Result<Unit> = error("no usado")
        override suspend fun setHitVisibility(hitId: Int, hidden: Boolean): Result<Boolean> = error("no usado")
        override suspend fun editHit(hitId: Int, segments: Segments, unit: MeasureSystem?): Result<HitDetail> = error("no usado")
        override suspend fun deleteHit(hitId: Int): Result<Unit> = error("no usado")
        override suspend fun listHiddenHits(offset: Int, limit: Int, unit: MeasureSystem?): Result<Page<HitSummary>> =
            error("no usado")
    }

    private class Session(private val uid: String?) : AuthRepository {
        override fun currentUser() = uid?.let { AuthUser(it, null, null, null) }
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun sendPasswordReset(email: String) = error("no usado")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no usado")
        override fun signOut() = Unit
    }

    private fun viewModel(
        profiles: FakeProfiles,
        uid: String? = "uid-marcos",
        routeUserId: String? = null,
    ) = ProfileViewModel(
        SavedStateHandle(routeUserId?.let { mapOf("userId" to it) } ?: emptyMap()),
        profiles,
        Session(uid),
        refresh,
        context,
    )

    private fun ProfileUiState.loaded(): ProfileData = (content as ProfileContent.Loaded).data

    /** RK de cada fila de disciplina de «Mejores marcas» (`null` = «—»). */
    private fun ProfileData.disciplineRanks(): Map<Sport, String?> =
        bestMarkRows(this, Locale.forLanguageTag("es-ES")).filter { it.exercise == null }.associate { it.sport to it.position }

    @Test
    fun `carga mi ficha con los totales de la regla Official y el RK de cada disciplina`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = viewModel(profiles)
        // La pestaña Perfil no está apilada: sin flecha atrás.
        assertFalse(vm.state.value.stacked)
        assertEquals(ProfileContent.Loading, vm.state.value.content)

        advanceUntilIdle()

        val data = vm.state.value.loaded()
        // Solo `GET /v2/users/{id}`: el RK viene en `officialPositions` (ya no se pide el ranking official).
        assertEquals(listOf("uid-marcos"), profiles.userCalls)
        assertEquals(mapOf(Sport.Powerlifting to "3", Sport.Crossfit to "31"), data.disciplineRanks())
        // B34: en PowerHIT solo suma el peso muerto de más kilos (625), también en HP.
        assertEquals(Weight(952.5, WeightUnit.Kg), data.totals.weight)
        assertEquals(7630.0, data.totals.hitPoints, 0.0)
        assertEquals(7, data.totals.exerciseCount)
        assertEquals(ExerciseId.Deadlift, data.totals.starByWeight?.exercise)
        assertTrue(vm.state.value.isOwn)
        assertEquals(ProfileTab.Summary, vm.state.value.tab)
        assertEquals(ProfileStatsMode.Weight, vm.state.value.statsMode)
    }

    @Test
    fun `el segmentado cambia entre KG y HP sin volver a pedir nada`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = viewModel(profiles)
        advanceUntilIdle()

        vm.onAction(ProfileAction.SelectStatsMode(ProfileStatsMode.HitPoints))
        assertEquals(ProfileStatsMode.HitPoints, vm.state.value.statsMode)
        vm.onAction(ProfileAction.SelectStatsMode(ProfileStatsMode.Weight))
        assertEquals(ProfileStatsMode.Weight, vm.state.value.statsMode)
        advanceUntilIdle()

        assertEquals(1, profiles.userCalls.size)
    }

    @Test
    fun `las pestañas cambian la seleccionada`() = runTest(dispatcher) {
        val vm = viewModel(FakeProfiles())
        advanceUntilIdle()

        vm.onAction(ProfileAction.SelectTab(ProfileTab.Progress))
        assertEquals(ProfileTab.Progress, vm.state.value.tab)
        vm.onAction(ProfileAction.SelectTab(ProfileTab.Summary))
        assertEquals(ProfileTab.Summary, vm.state.value.tab)
    }

    @Test
    fun `Progreso llega con los objetivos del API`() = runTest(dispatcher) {
        val vm = viewModel(FakeProfiles(progress = ProfileFixtures.progressItems))
        advanceUntilIdle()

        vm.onAction(ProfileAction.SelectTab(ProfileTab.Progress))
        advanceUntilIdle()

        val items = (vm.state.value.progress as ProgressContent.Loaded).items
        assertEquals(Weight(130.0, WeightUnit.Kg), items.first { it.exercise == ExerciseId.BenchPress }.goal)
        assertNull(items.first { it.exercise == ExerciseId.SumoDeadlift }.goal)
    }

    @Test
    fun `sin bests la ficha queda a cero y sin ejercicio estrella`() = runTest(dispatcher) {
        val profiles = FakeProfiles(
            user = Result.success(ProfileFixtures.user(bests = emptyList(), officialPositions = emptyMap())),
        )
        val vm = viewModel(profiles)
        advanceUntilIdle()

        val data = vm.state.value.loaded()
        assertEquals(0.0, data.totals.weight.value, 0.0)
        assertEquals(0.0, data.totals.hitPoints, 0.0)
        assertEquals(0, data.totals.exerciseCount)
        assertNull(data.totals.starByWeight)
        assertNull(data.totals.starByHitPoints)
        assertTrue(data.disciplineRanks().values.all { it == null })
        // La unidad, la del peso del usuario.
        assertEquals(WeightUnit.Kg, data.totals.weight.unit)
    }

    @Test
    fun `en imperial los totales van en libras`() = runTest(dispatcher) {
        val lbs = listOf(ProfileFixtures.best(ExerciseId.Squat, 474.0, 1740.0, 9, WeightUnit.Lbs))
        val vm = viewModel(FakeProfiles(user = Result.success(ProfileFixtures.user(bests = lbs))))
        advanceUntilIdle()

        assertEquals(Weight(474.0, WeightUnit.Lbs), vm.state.value.loaded().totals.weight)
    }

    @Test
    fun `el peso total es el totalLifted del API y sin el se suman los bests`() = runTest(dispatcher) {
        val withTotal = viewModel(FakeProfiles(user = Result.success(ProfileFixtures.user(totalLifted = Weight(12480.5, WeightUnit.Kg)))))
        advanceUntilIdle()
        val totals = withTotal.state.value.loaded().totals
        assertEquals(Weight(12480.5, WeightUnit.Kg), totals.weight)
        // HitPoints y ejercicios siguen saliendo de los bests (F15.58).
        assertEquals(7630.0, totals.hitPoints, 0.0)
        assertEquals(7, totals.exerciseCount)
        val stats = totals.toStatsUi(ProfileStatsMode.Weight, Locale.forLanguageTag("es-ES"), hitPointsSymbol = "HP")
        assertEquals("12.480,5", stats.total)

        // PRE sin F6.25: sin `totalLifted`, la suma de los bests como antes.
        val legacy = viewModel(FakeProfiles(user = Result.success(ProfileFixtures.user(totalLifted = null))))
        advanceUntilIdle()
        assertEquals(Weight(952.5, WeightUnit.Kg), legacy.state.value.loaded().totals.weight)
    }

    @Test
    fun `un deporte sin total completo no viene en officialPositions y su RK es un guion`() = runTest(dispatcher) {
        val profiles = FakeProfiles(user = Result.success(ProfileFixtures.user(officialPositions = mapOf(Sport.Powerlifting to 3))))
        val vm = viewModel(profiles)
        advanceUntilIdle()

        assertEquals(mapOf(Sport.Powerlifting to "3", Sport.Crossfit to null), vm.state.value.loaded().disciplineRanks())
    }

    @Test
    fun `con el API sin officialPositions la ficha carga y los RK de disciplina van con guion`() = runTest(dispatcher) {
        val profiles = FakeProfiles(user = Result.success(ProfileFixtures.user(officialPositions = emptyMap())))
        val vm = viewModel(profiles)
        advanceUntilIdle()

        assertEquals(7, vm.state.value.loaded().totals.exerciseCount)
        assertTrue(vm.state.value.loaded().disciplineRanks().values.all { it == null })
    }

    @Test
    fun `si falla la primera carga se ve el error y reintentar vuelve a pedir`() = runTest(dispatcher) {
        val profiles = FakeProfiles(user = Result.failure(IOException("sin red")))
        val vm = viewModel(profiles)
        advanceUntilIdle()

        val error = (vm.state.value.content as ProfileContent.Error).error
        assertTrue(error.offline)

        profiles.user = Result.success(ProfileFixtures.user())
        vm.onAction(ProfileAction.Retry)
        assertEquals(ProfileContent.Loading, vm.state.value.content)
        advanceUntilIdle()

        assertEquals(2, profiles.userCalls.size)
        assertTrue(vm.state.value.content is ProfileContent.Loaded)
    }

    @Test
    fun `tirar para recargar con la ficha cargada que falla deja los datos y avisa con un Toast`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = viewModel(profiles)
        advanceUntilIdle()
        val before = vm.state.value.loaded()

        profiles.user = Result.failure(IOException("sin red"))
        vm.events.test {
            vm.onAction(ProfileAction.Refresh)
            assertTrue(vm.state.value.refreshing)
            advanceUntilIdle()

            val event = awaitItem() as ProfileEvent.ShowError
            assertTrue(event.error.offline)
            assertFalse(vm.state.value.refreshing)
            assertEquals(before, vm.state.value.loaded())
        }
    }

    @Test
    fun `tirar para recargar trae los datos nuevos`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = viewModel(profiles)
        advanceUntilIdle()

        profiles.user = Result.success(ProfileFixtures.user(bests = ProfileFixtures.bests.take(1)))
        vm.onAction(ProfileAction.Refresh)
        advanceUntilIdle()

        assertEquals(1, vm.state.value.loaded().totals.exerciseCount)
        assertFalse(vm.state.value.refreshing)
    }

    @Test
    fun `al publicar un Hit recarga en silencio y una recarga en curso no se repite`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = viewModel(profiles)
        advanceUntilIdle()

        val gate = CompletableDeferred<Unit>()
        profiles.userGate = gate
        refresh.onHitUploaded()
        advanceUntilIdle()
        // Sin skeleton ni indicador: la ficha sigue a la vista.
        assertTrue(vm.state.value.content is ProfileContent.Loaded)
        assertFalse(vm.state.value.refreshing)

        vm.onAction(ProfileAction.Refresh)
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(2, profiles.userCalls.size)
    }

    @Test
    fun `tras borrar o editar un peso la ficha enseña el nuevo sin reabrir, tambien con una carga en curso (F15-17)`() =
        runTest(dispatcher) {
            val profiles = FakeProfiles()
            val vm = viewModel(profiles)
            advanceUntilIdle()
            assertEquals(Weight(92.4, WeightUnit.Kg), vm.state.value.loaded().user.weight)

            // Editar en Físico › Más detalles (Body) mientras ya hay una carga en camino con el peso de antes.
            val gate = CompletableDeferred<Unit>()
            profiles.userGate = gate
            refresh.onHitUploaded()
            advanceUntilIdle()
            refresh.invalidateProfile(RefreshReason.Body)
            profiles.userGate = null
            profiles.user = Result.success(ProfileFixtures.user().copy(weight = Weight(90.0, WeightUnit.Kg)))
            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(Weight(90.0, WeightUnit.Kg), vm.state.value.loaded().user.weight)

            // Borrar el peso (Body) sin otra carga: se vuelve a pedir y se pinta.
            profiles.user = Result.success(ProfileFixtures.user().copy(weight = Weight(88.5, WeightUnit.Kg)))
            refresh.invalidateProfile(RefreshReason.Body)
            advanceUntilIdle()
            assertEquals(Weight(88.5, WeightUnit.Kg), vm.state.value.loaded().user.weight)
        }

    @Test
    fun `sin sesión no pide nada y enseña el error`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = viewModel(profiles, uid = null)
        advanceUntilIdle()

        val error = (vm.state.value.content as ProfileContent.Error).error
        assertEquals(context.getString(R.string.err_no_session), error.message)
        assertTrue(profiles.userCalls.isEmpty())
    }

    @Test
    fun `el perfil de otro trae su RK y no escucha las recargas del propio`() = runTest(dispatcher) {
        val jorge = ProfileFixtures.user(isOwn = false, id = "uid-jorge", officialPositions = mapOf(Sport.Crossfit to 12))
        val profiles = FakeProfiles(user = Result.success(jorge))
        val vm = viewModel(profiles, routeUserId = "uid-jorge")
        assertFalse(vm.state.value.isOwn)
        advanceUntilIdle()

        assertEquals(listOf("uid-jorge"), profiles.userCalls)
        // PowerHIT sin total completo: «—».
        assertEquals(mapOf(Sport.Powerlifting to null, Sport.Crossfit to "12"), vm.state.value.loaded().disciplineRanks())
        assertFalse(vm.state.value.isOwn)

        refresh.onHitUploaded()
        advanceUntilIdle()
        assertEquals(1, profiles.userCalls.size)
    }

    @Test
    fun `mi ficha abierta desde una ruta de perfil lleva su RK cuando el servidor dice que es mía`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = viewModel(profiles, routeUserId = "uid-marcos")
        advanceUntilIdle()

        assertTrue(vm.state.value.isOwn)
        assertEquals(mapOf(Sport.Powerlifting to "3", Sport.Crossfit to "31"), vm.state.value.loaded().disciplineRanks())
    }

    @Test
    fun `mi ficha apilada tambien se recarga al publicar un Hit`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        viewModel(profiles, routeUserId = "uid-marcos")
        advanceUntilIdle()

        refresh.onHitUploaded()
        advanceUntilIdle()

        assertEquals(2, profiles.userCalls.size)
    }
}
