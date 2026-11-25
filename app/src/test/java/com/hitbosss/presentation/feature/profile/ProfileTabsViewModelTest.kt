package com.hitbosss.presentation.feature.profile

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.RefreshReason
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.ExerciseProgress
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitRankStatus
import com.hitbosss.domain.model.HitStatusFilter
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Page
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserSummary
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

/**
 * Pestañas Hits (PRF-01.3–01.9) y Progreso (PRF-02.1) de la ficha: carga al abrirlas, ocultos fuera de las listas y de
 * las cuentas (B35, con todas las páginas de `/hits/hidden`), chips sin pedir nada, filtro de disciplina (H7: una →
 * `sport`, ninguna o las dos → sin `sport`), paginación de Superados (A21), vacíos, errores y recargas.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class ProfileTabsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val refresh = RefreshCoordinator()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Una llamada a `listUserHits`. */
    private data class HitsCall(val sport: Sport?, val status: HitStatusFilter, val offset: Int)

    /**
     * El servidor de mentira: [all] son todos los Hits del usuario tal como los da `/users/{id}/hits` al dueño (con los
     * ocultos mezclados como `beaten`); `/hits/hidden` da los ocultos en páginas de [hiddenPageSize].
     */
    private class FakeProfiles(
        var all: List<HitSummary> = ProfileFixtures.rankedHits() + ProfileFixtures.beatenHits(),
        var progress: Result<List<ExerciseProgress>> = Result.success(ProfileFixtures.progressItems),
        val hiddenPageSize: Int = 50,
    ) : ProfileRepository {
        val hitsCalls = mutableListOf<HitsCall>()
        val countCalls = mutableListOf<Sport?>()
        val hiddenOffsets = mutableListOf<Int>()
        var progressCalls = 0
        var failHits: Throwable? = null

        /** Las páginas de Superados con `offset` > 0 fallan. */
        var failBeatenMore = false

        private fun matching(sport: Sport?, status: HitStatusFilter) = all
            .filter { sport == null || it.sport == sport }
            .filter {
                when (status) {
                    HitStatusFilter.All -> true
                    HitStatusFilter.Ranked -> it.status == HitRankStatus.Ranked
                    HitStatusFilter.Beaten -> it.status == HitRankStatus.Beaten
                }
            }
            .sortedByDescending { it.publishedAt }

        override suspend fun listUserHits(
            userId: String,
            sport: Sport?,
            status: HitStatusFilter,
            offset: Int,
            limit: Int,
            unit: MeasureSystem?,
        ): Result<Page<HitSummary>> {
            hitsCalls += HitsCall(sport, status, offset)
            failHits?.let { return Result.failure(it) }
            if (failBeatenMore && status == HitStatusFilter.Beaten && offset > 0) return Result.failure(IOException("sin red"))
            val list = matching(sport, status)
            return Result.success(Page(list.drop(offset).take(limit), list.size, offset, limit))
        }

        override suspend fun countUserHits(userId: String, sport: Sport?, status: HitStatusFilter): Result<Int> {
            countCalls += sport
            failHits?.let { return Result.failure(it) }
            return Result.success(matching(sport, status).size)
        }

        override suspend fun listHiddenHits(offset: Int, limit: Int, unit: MeasureSystem?): Result<Page<HitSummary>> {
            hiddenOffsets += offset
            val hidden = all.filter { it.isHidden }
            return Result.success(Page(hidden.drop(offset).take(hiddenPageSize), hidden.size, offset, hiddenPageSize))
        }

        override suspend fun getUserProgress(userId: String, unit: MeasureSystem?): Result<List<ExerciseProgress>> {
            progressCalls++
            return progress
        }

        var userCalls = 0
        val positionCalls = mutableListOf<Sport>()

        /** Retiene la respuesta de la ficha hasta completarla (una carga en vuelo). */
        var userGate: CompletableDeferred<Unit>? = null
        var forgotUsers = 0

        override fun forgetCachedUsers() {
            forgotUsers++
        }

        override suspend fun getUser(userId: String, unit: MeasureSystem?): Result<UserSummary> {
            userCalls++
            userGate?.await()
            return Result.success(ProfileFixtures.user(isOwn = userId == "uid-marcos", id = userId))
        }

        override suspend fun getOwnOfficialPosition(sport: Sport): Result<Int?> {
            positionCalls += sport
            return Result.success(null)
        }
        override suspend fun getUserByUsername(username: String, unit: MeasureSystem?): Result<UserSummary> = error("no usado")
        override suspend fun reportUser(userId: String, reason: ReportReason, comment: String?): Result<Unit> = error("no usado")
        override suspend fun setHitVisibility(hitId: Int, hidden: Boolean): Result<Boolean> = error("no usado")
        override suspend fun editHit(hitId: Int, segments: Segments, unit: MeasureSystem?): Result<HitDetail> = error("no usado")
        override suspend fun deleteHit(hitId: Int): Result<Unit> = error("no usado")
    }

    private class Session(private val uid: String?) : AuthRepository {
        override fun currentUser() = uid?.let { AuthUser(it, null, null, null) }
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun sendPasswordReset(email: String) = error("no usado")
        override suspend fun verifyPasswordResetCode(code: String) = error("no usado")
        override suspend fun confirmPasswordReset(code: String, newPassword: String) = error("no usado")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no usado")
        override fun signOut() = Unit
    }

    private fun viewModel(profiles: FakeProfiles, routeUserId: String? = null) = ProfileViewModel(
        SavedStateHandle(routeUserId?.let { mapOf("userId" to it) } ?: emptyMap()),
        profiles,
        Session("uid-marcos"),
        refresh,
        context,
    )

    private fun ProfileUiState.hitsData(): HitsData = (hits as HitsContent.Loaded).data

    private fun kotlinx.coroutines.test.TestScope.openHits(profiles: FakeProfiles, routeUserId: String? = null): ProfileViewModel {
        val vm = viewModel(profiles, routeUserId)
        advanceUntilIdle()
        vm.onAction(ProfileAction.SelectTab(ProfileTab.Hits))
        assertEquals(HitsContent.Loading, vm.state.value.hits)
        advanceUntilIdle()
        return vm
    }

    // Carga

    @Test
    fun `no pide los Hits ni el progreso hasta abrir su pestaña`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = viewModel(profiles)
        advanceUntilIdle()

        assertNull(vm.state.value.hits)
        assertNull(vm.state.value.progress)
        assertTrue(profiles.hitsCalls.isEmpty())
        assertEquals(0, profiles.progressCalls)
    }

    @Test
    fun `al abrir Hits carga las dos secciones, En ranking en orden de catálogo, y los contadores por disciplina`() =
        runTest(dispatcher) {
            val profiles = FakeProfiles()
            val vm = openHits(profiles)

            val data = vm.state.value.hitsData()
            assertEquals(
                setOf(HitsCall(null, HitStatusFilter.Ranked, 0), HitsCall(null, HitStatusFilter.Beaten, 0)),
                profiles.hitsCalls.toSet(),
            )
            assertEquals(Sport.entries.toSet(), profiles.countCalls.toSet())
            assertEquals(listOf(1, 2, 3, 4, 5, 6), data.ranked.map { it.hitId })
            assertEquals(6, data.rankedCount)
            assertEquals(listOf(11, 12, 13), data.beaten.map { it.hitId })
            assertEquals(3, data.beatenCount)
            assertEquals(mapOf(Sport.Powerlifting to 7, Sport.Crossfit to 2), data.sportCounts)
            assertFalse(data.canLoadMore)
            assertEquals(HitsView.Sections(showRanked = true, showBeaten = true), vm.state.value.hitsView)
            // Volver a la pestaña no vuelve a pedir.
            vm.onAction(ProfileAction.SelectTab(ProfileTab.Summary))
            vm.onAction(ProfileAction.SelectTab(ProfileTab.Hits))
            advanceUntilIdle()
            assertEquals(2, profiles.hitsCalls.size)
        }

    @Test
    fun `los ocultos no salen en Superados ni cuentan, leyendo todas las páginas de ocultos`() = runTest(dispatcher) {
        val hidden = (0 until 5).map {
            ProfileFixtures.hit(100 + it, if (it < 3) ExerciseId.Squat else ExerciseId.Snatch, 180.0, 1_770_000_000L + it, hidden = true)
        }
        val profiles = FakeProfiles(all = ProfileFixtures.rankedHits() + ProfileFixtures.beatenHits() + hidden, hiddenPageSize = 2)
        val vm = openHits(profiles)

        val data = vm.state.value.hitsData()
        assertEquals(listOf(0, 2, 4), profiles.hiddenOffsets)
        assertTrue(data.beaten.none { it.isHidden })
        assertEquals(3, data.beatenCount)
        assertEquals(6, data.rankedCount)
        assertEquals(mapOf(Sport.Powerlifting to 7, Sport.Crossfit to 2), data.sportCounts)
    }

    @Test
    fun `en el perfil de otro no se piden ni se descuentan los ocultos de la sesión`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = openHits(profiles, routeUserId = "uid-jorge")

        assertTrue(profiles.hiddenOffsets.isEmpty())
        assertEquals(3, vm.state.value.hitsData().beatenCount)
    }

    // Chips

    @Test
    fun `los chips cambian las secciones sin pedir nada`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = openHits(profiles)
        val calls = profiles.hitsCalls.size

        vm.onAction(ProfileAction.SelectHitsChip(HitsChip.Ranked))
        assertEquals(HitsView.Sections(showRanked = true, showBeaten = false), vm.state.value.hitsView)
        vm.onAction(ProfileAction.SelectHitsChip(HitsChip.Beaten))
        assertEquals(HitsView.Sections(showRanked = false, showBeaten = true), vm.state.value.hitsView)
        advanceUntilIdle()

        assertEquals(calls, profiles.hitsCalls.size)
    }

    // Filtro de disciplina

    @Test
    fun `aplicar una disciplina pide sus secciones con sport y deja los contadores`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = openHits(profiles)
        profiles.hitsCalls.clear()

        vm.onAction(ProfileAction.OpenFilter)
        assertEquals(emptySet<Sport>(), vm.state.value.filterDraft)
        vm.onAction(ProfileAction.ToggleFilterSport(Sport.Crossfit))
        assertEquals(setOf(Sport.Crossfit), vm.state.value.filterDraft)
        // El borrador no se aplica hasta «Aplicar filtro».
        assertEquals(emptySet<Sport>(), vm.state.value.sportFilter)
        vm.onAction(ProfileAction.ApplyFilter)
        assertNull(vm.state.value.filterDraft)
        assertEquals(setOf(Sport.Crossfit), vm.state.value.sportFilter)
        assertEquals(HitsContent.Loading, vm.state.value.hits)
        advanceUntilIdle()

        val data = vm.state.value.hitsData()
        assertEquals(
            setOf(HitsCall(Sport.Crossfit, HitStatusFilter.Ranked, 0), HitsCall(Sport.Crossfit, HitStatusFilter.Beaten, 0)),
            profiles.hitsCalls.toSet(),
        )
        assertEquals(listOf(5, 6), data.ranked.map { it.hitId })
        assertTrue(data.beaten.isEmpty())
        assertEquals(0, data.beatenCount)
        assertEquals(mapOf(Sport.Powerlifting to 7, Sport.Crossfit to 2), data.sportCounts)
        assertEquals(HitsView.Sections(showRanked = true, showBeaten = true), vm.state.value.hitsView)
    }

    @Test
    fun `las dos disciplinas marcadas no filtran y de ninguna a las dos no pide nada`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = openHits(profiles)
        profiles.hitsCalls.clear()

        vm.onAction(ProfileAction.OpenFilter)
        vm.onAction(ProfileAction.ToggleFilterSport(Sport.Crossfit))
        vm.onAction(ProfileAction.ToggleFilterSport(Sport.Powerlifting))
        vm.onAction(ProfileAction.ApplyFilter)
        advanceUntilIdle()

        assertEquals(Sport.entries.toSet(), vm.state.value.sportFilter)
        assertTrue(profiles.hitsCalls.isEmpty())
        assertTrue(vm.state.value.hits is HitsContent.Loaded)
    }

    @Test
    fun `Limpiar quita el filtro y vuelve a pedir sin sport, Cerrar no aplica`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = openHits(profiles)
        vm.onAction(ProfileAction.OpenFilter)
        vm.onAction(ProfileAction.ToggleFilterSport(Sport.Powerlifting))
        vm.onAction(ProfileAction.ApplyFilter)
        advanceUntilIdle()

        vm.onAction(ProfileAction.OpenFilter)
        assertEquals(setOf(Sport.Powerlifting), vm.state.value.filterDraft)
        vm.onAction(ProfileAction.ToggleFilterSport(Sport.Powerlifting))
        vm.onAction(ProfileAction.DismissFilter)
        assertNull(vm.state.value.filterDraft)
        assertEquals(setOf(Sport.Powerlifting), vm.state.value.sportFilter)

        profiles.hitsCalls.clear()
        vm.onAction(ProfileAction.OpenFilter)
        vm.onAction(ProfileAction.ClearFilter)
        advanceUntilIdle()

        assertEquals(emptySet<Sport>(), vm.state.value.sportFilter)
        assertNull(vm.state.value.filterDraft)
        assertTrue(profiles.hitsCalls.all { it.sport == null })
        assertEquals(9, vm.state.value.hitsData().let { it.ranked.size + it.beaten.size })
    }

    // Vacíos

    @Test
    fun `sin Hits es el usuario nuevo`() = runTest(dispatcher) {
        val vm = openHits(FakeProfiles(all = emptyList()))

        assertEquals(HitsView.NewUser, vm.state.value.hitsView)
    }

    @Test
    fun `solo con ocultos también es el usuario nuevo`() = runTest(dispatcher) {
        val hidden = listOf(ProfileFixtures.hit(100, ExerciseId.Squat, 180.0, 1_770_000_000, hidden = true))
        val vm = openHits(FakeProfiles(all = hidden))

        assertEquals(HitsView.NewUser, vm.state.value.hitsView)
        assertTrue(vm.state.value.hitsData().beaten.isEmpty())
    }

    @Test
    fun `una disciplina sin Hits es Sin resultados y el filtro sigue activo`() = runTest(dispatcher) {
        val profiles = FakeProfiles(all = ProfileFixtures.rankedHits().filter { it.sport == Sport.Powerlifting })
        val vm = openHits(profiles)
        vm.onAction(ProfileAction.OpenFilter)
        vm.onAction(ProfileAction.ToggleFilterSport(Sport.Crossfit))
        vm.onAction(ProfileAction.ApplyFilter)
        advanceUntilIdle()

        assertEquals(HitsView.NoResults(Sport.Crossfit), vm.state.value.hitsView)
        assertEquals(setOf(Sport.Crossfit), vm.state.value.sportFilter)
    }

    // Paginación

    @Test
    fun `Superados se pagina de 50 en 50 hasta el final sin repetir`() = runTest(dispatcher) {
        val beaten = (0 until 120).map {
            ProfileFixtures.hit(1000 + it, ExerciseId.Squat, 100.0 + it, 1_700_000_000L - it * 60, HitRankStatus.Beaten)
        }
        val profiles = FakeProfiles(all = ProfileFixtures.rankedHits() + beaten)
        val vm = openHits(profiles)
        assertEquals(50, vm.state.value.hitsData().beaten.size)
        assertEquals(120, vm.state.value.hitsData().beatenCount)
        assertTrue(vm.state.value.hitsData().canLoadMore)

        vm.onAction(ProfileAction.LoadMoreHits)
        assertTrue(vm.state.value.hitsData().loadingMore)
        // Mientras llega una página no se pide otra.
        vm.onAction(ProfileAction.LoadMoreHits)
        advanceUntilIdle()
        assertEquals(100, vm.state.value.hitsData().beaten.size)

        vm.onAction(ProfileAction.LoadMoreHits)
        advanceUntilIdle()
        val data = vm.state.value.hitsData()
        assertEquals(120, data.beaten.size)
        assertEquals(beaten.map { it.hitId }, data.beaten.map { it.hitId })
        assertFalse(data.canLoadMore)
        assertFalse(data.loadingMore)

        vm.onAction(ProfileAction.LoadMoreHits)
        advanceUntilIdle()
        assertEquals(
            listOf(0, 50, 100),
            profiles.hitsCalls.filter { it.status == HitStatusFilter.Beaten }.map { it.offset },
        )
    }

    @Test
    fun `una página solo de ocultos pide la siguiente sola`() = runTest(dispatcher) {
        val visible = (0 until 50).map {
            ProfileFixtures.hit(1000 + it, ExerciseId.Squat, 100.0, 1_700_000_000L - it * 60, HitRankStatus.Beaten)
        }
        val hidden = (0 until 50).map {
            ProfileFixtures.hit(2000 + it, ExerciseId.Squat, 90.0, 1_690_000_000L - it * 60, hidden = true)
        }
        val tail = (0 until 5).map {
            ProfileFixtures.hit(3000 + it, ExerciseId.Squat, 80.0, 1_680_000_000L - it * 60, HitRankStatus.Beaten)
        }
        val profiles = FakeProfiles(all = visible + hidden + tail)
        val vm = openHits(profiles)
        assertEquals(55, vm.state.value.hitsData().beatenCount)

        vm.onAction(ProfileAction.LoadMoreHits)
        advanceUntilIdle()

        val data = vm.state.value.hitsData()
        assertEquals(55, data.beaten.size)
        assertFalse(data.canLoadMore)
        assertEquals(listOf(0, 50, 100), profiles.hitsCalls.filter { it.status == HitStatusFilter.Beaten }.map { it.offset })
    }

    // Errores y recargas

    @Test
    fun `si fallan los Hits se ve el error y Reintentar vuelve a pedir`() = runTest(dispatcher) {
        val profiles = FakeProfiles().apply { failHits = IOException("sin red") }
        val vm = openHits(profiles)

        assertTrue((vm.state.value.hits as HitsContent.Error).error.offline)
        assertNull(vm.state.value.hitsView)

        profiles.failHits = null
        vm.onAction(ProfileAction.RetryHits)
        assertEquals(HitsContent.Loading, vm.state.value.hits)
        advanceUntilIdle()
        assertTrue(vm.state.value.hits is HitsContent.Loaded)
    }

    @Test
    fun `tirar para recargar vuelve a pedir los Hits ya cargados y si falla deja los que había`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = openHits(profiles)
        val before = vm.state.value.hitsData()

        profiles.all = ProfileFixtures.rankedHits()
        vm.onAction(ProfileAction.Refresh)
        // Sin Skeleton: los Hits siguen a la vista.
        assertTrue(vm.state.value.hits is HitsContent.Loaded)
        advanceUntilIdle()
        assertTrue(vm.state.value.hitsData().beaten.isEmpty())

        profiles.failHits = IOException("sin red")
        profiles.all = ProfileFixtures.rankedHits() + ProfileFixtures.beatenHits()
        vm.onAction(ProfileAction.Refresh)
        advanceUntilIdle()
        assertTrue(vm.state.value.hitsData().beaten.isEmpty())
        assertEquals(before.ranked, vm.state.value.hitsData().ranked)
    }

    @Test
    fun `al publicar un Hit se recargan los Hits abiertos`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = openHits(profiles)
        val calls = profiles.hitsCalls.size

        refresh.onHitUploaded()
        advanceUntilIdle()

        assertEquals(calls + 2, profiles.hitsCalls.size)
    }

    /** Ficha propia con Hits y Progreso abiertos; devuelve las llamadas de la carga. */
    private fun kotlinx.coroutines.test.TestScope.openBothTabs(profiles: FakeProfiles): ProfileViewModel {
        val vm = openHits(profiles)
        vm.onAction(ProfileAction.SelectTab(ProfileTab.Progress))
        advanceUntilIdle()
        return vm
    }

    private data class Calls(val user: Int, val positions: Int, val hits: Int, val counts: Int, val progress: Int)

    private val FakeProfiles.calls get() = Calls(userCalls, positionCalls.size, hitsCalls.size, countCalls.size, progressCalls)

    @Test
    fun `el peso, la altura o los datos de la ficha recargan solo la ficha`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        openBothTabs(profiles)
        val before = profiles.calls

        refresh.invalidateProfile(RefreshReason.Body)
        advanceUntilIdle()
        assertEquals(before.copy(user = before.user + 1), profiles.calls)

        refresh.invalidateProfile(RefreshReason.Info)
        advanceUntilIdle()
        assertEquals(before.copy(user = before.user + 2), profiles.calls)
    }

    @Test
    fun `el sistema de medida recarga la ficha y las pestanas abiertas pero no los RK`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        openBothTabs(profiles)
        val before = profiles.calls

        refresh.onUnitsChanged()
        advanceUntilIdle()

        assertEquals(
            before.copy(user = before.user + 1, hits = before.hits + 2, counts = before.counts + 2, progress = before.progress + 1),
            profiles.calls,
        )
    }

    @Test
    fun `un Hit nuevo recarga la ficha, los RK y las pestanas abiertas`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        openBothTabs(profiles)
        val before = profiles.calls

        refresh.onHitUploaded()
        advanceUntilIdle()

        assertEquals(
            Calls(before.user + 1, before.positions + 2, before.hits + 2, before.counts + 2, before.progress + 1),
            profiles.calls,
        )
    }

    @Test
    fun `un Hit que llega con la ficha cargandose por el peso no se pierde`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        openBothTabs(profiles)
        val before = profiles.calls
        val gate = CompletableDeferred<Unit>()
        profiles.userGate = gate

        refresh.invalidateProfile(RefreshReason.Body)
        advanceUntilIdle()
        refresh.onHitUploaded()
        advanceUntilIdle()
        // Con la del peso en vuelo, la del Hit espera.
        assertEquals(before.copy(user = before.user + 1), profiles.calls)

        profiles.userGate = null
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(
            Calls(before.user + 2, before.positions + 2, before.hits + 2, before.counts + 2, before.progress + 1),
            profiles.calls,
        )
    }

    @Test
    fun `varios motivos con la ficha en vuelo dan una sola recarga con el mas amplio`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        openBothTabs(profiles)
        val before = profiles.calls
        val gate = CompletableDeferred<Unit>()
        profiles.userGate = gate

        refresh.invalidateProfile(RefreshReason.Info)
        advanceUntilIdle()
        refresh.invalidateProfile(RefreshReason.Body)
        refresh.onUnitsChanged()
        refresh.invalidateProfile(RefreshReason.Info)
        advanceUntilIdle()
        profiles.userGate = null
        gate.complete(Unit)
        advanceUntilIdle()

        // La de Info y, al acabar, una de unidad (ficha y pestañas, sin RK).
        assertEquals(
            before.copy(
                user = before.user + 2,
                hits = before.hits + 2,
                counts = before.counts + 2,
                progress = before.progress + 1,
            ),
            profiles.calls,
        )
    }

    @Test
    fun `un entrenamiento recarga solo la pestana Progreso`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        openBothTabs(profiles)
        val before = profiles.calls

        refresh.onTrainingsChanged()
        advanceUntilIdle()

        assertEquals(before.copy(progress = before.progress + 1), profiles.calls)
    }

    @Test
    fun `un entrenamiento sin la pestana Progreso abierta no pide nada`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = openHits(profiles)
        val before = profiles.calls

        refresh.onTrainingsChanged()
        advanceUntilIdle()

        assertEquals(before, profiles.calls)
        assertEquals(null, vm.state.value.progress)
    }

    @Test
    fun `tirar para recargar salta la cache de fichas`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = openHits(profiles)

        vm.onAction(ProfileAction.Refresh)
        advanceUntilIdle()

        assertEquals(1, profiles.forgotUsers)
    }

    // Progreso

    @Test
    fun `al abrir Progreso lo pide una vez`() = runTest(dispatcher) {
        val profiles = FakeProfiles()
        val vm = viewModel(profiles)
        advanceUntilIdle()

        vm.onAction(ProfileAction.SelectTab(ProfileTab.Progress))
        assertEquals(ProgressContent.Loading, vm.state.value.progress)
        advanceUntilIdle()

        assertEquals(ProgressContent.Loaded(ProfileFixtures.progressItems), vm.state.value.progress)
        vm.onAction(ProfileAction.SelectTab(ProfileTab.Hits))
        vm.onAction(ProfileAction.SelectTab(ProfileTab.Progress))
        advanceUntilIdle()
        assertEquals(1, profiles.progressCalls)
    }

    @Test
    fun `si falla el progreso se ve el error y Reintentar vuelve a pedir`() = runTest(dispatcher) {
        val profiles = FakeProfiles(progress = Result.failure(IOException("sin red")))
        val vm = viewModel(profiles)
        advanceUntilIdle()
        vm.onAction(ProfileAction.SelectTab(ProfileTab.Progress))
        advanceUntilIdle()
        assertTrue((vm.state.value.progress as ProgressContent.Error).error.offline)

        profiles.progress = Result.success(emptyList())
        vm.onAction(ProfileAction.RetryProgress)
        advanceUntilIdle()

        assertEquals(ProgressContent.Loaded(emptyList()), vm.state.value.progress)
        assertEquals(2, profiles.progressCalls)
    }

    @Test
    fun `una página de Superados que falla no se repite con LoadMoreHits y sí con una acción del usuario`() =
        runTest(dispatcher) {
            val beaten = (0 until 120).map {
                ProfileFixtures.hit(1000 + it, ExerciseId.Squat, 100.0, 1_700_000_000L - it * 60, HitRankStatus.Beaten)
            }
            val profiles = FakeProfiles(all = ProfileFixtures.rankedHits() + beaten).apply { failBeatenMore = true }
            val vm = openHits(profiles)
            fun retries() = profiles.hitsCalls.count { it.status == HitStatusFilter.Beaten && it.offset == 50 }

            vm.onAction(ProfileAction.LoadMoreHits)
            advanceUntilIdle()
            assertEquals(1, retries())
            assertFalse(vm.state.value.hitsData().loadingMore)

            // Llegar al final sin gesto (la lista cambió sola): no se repite.
            repeat(3) {
                vm.onAction(ProfileAction.LoadMoreHits)
                advanceUntilIdle()
            }
            assertEquals(1, retries())

            // El usuario desplaza hasta el final: se reintenta; y después, otra vez solo con su acción.
            vm.onAction(ProfileAction.RetryMoreHits)
            advanceUntilIdle()
            assertEquals(2, retries())
            vm.onAction(ProfileAction.LoadMoreHits)
            advanceUntilIdle()
            assertEquals(2, retries())

            // Cambiar de chip lo permite de nuevo.
            vm.onAction(ProfileAction.SelectHitsChip(HitsChip.Beaten))
            vm.onAction(ProfileAction.LoadMoreHits)
            advanceUntilIdle()
            assertEquals(3, retries())

            // Tirar para recargar también (vuelve a la primera página y la siguiente es la misma).
            vm.onAction(ProfileAction.Refresh)
            advanceUntilIdle()
            vm.onAction(ProfileAction.LoadMoreHits)
            advanceUntilIdle()
            assertEquals(4, retries())
        }
}
