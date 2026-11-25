package com.hitbosss.presentation.feature.settings

import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.core.RefreshCoordinator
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
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.ProfileRepository
import com.hitbosss.presentation.feature.hit.RefreshLog
import com.hitbosss.presentation.feature.hit.apiFailure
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
import java.io.IOException

/**
 * Hits ocultos (SET-14.1, B5): primera página y sus estados (cargando, error con «Reintentar», vacío), paginación de 50
 * en 50 sin repetir ni pedir dos veces, recarga al volver, «Mostrar» y borrar solo tras el Dialog (quitan el Hit de la
 * lista y avisan al `RefreshCoordinator`), una acción a la vez y los errores (`HIT_NOT_FOUND` lo quita; el resto, Toast).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class HiddenHitsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val viewModels = mutableListOf<HiddenHitsViewModel>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        runBlocking { viewModels.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() } }
        Dispatchers.resetMain()
    }

    private fun TestScope.setUpVm(repo: FakeHiddenHits): Pair<HiddenHitsViewModel, RefreshLog> {
        val refresh = RefreshCoordinator()
        val log = RefreshLog(backgroundScope, refresh)
        runCurrent()
        val vm = HiddenHitsViewModel(repo, refresh, context).also { viewModels += it }
        return vm to log
    }

    @Test
    fun `carga la primera pagina con el sistema del usuario`() = runTest(dispatcher) {
        val repo = FakeHiddenHits(hits(3))
        val (vm) = setUpVm(repo)
        assertTrue(vm.state.value.loading)

        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.loading)
        assertNull(state.error)
        assertEquals(listOf(1, 2, 3), state.hits.map { it.hitId })
        assertEquals(3, state.total)
        assertFalse(state.canLoadMore)
        assertEquals(listOf(Call(0, 50, null)), repo.listCalls)
    }

    @Test
    fun `sin ocultos queda vacio`() = runTest(dispatcher) {
        val (vm) = setUpVm(FakeHiddenHits(emptyList()))
        advanceUntilIdle()

        assertFalse(vm.state.value.loading)
        assertTrue(vm.state.value.hits.isEmpty())
        assertNull(vm.state.value.error)
    }

    @Test
    fun `si la primera carga falla enseña el error y Reintentar vuelve a pedirla`() = runTest(dispatcher) {
        val repo = FakeHiddenHits(hits(2)).apply { failNext = true }
        val (vm) = setUpVm(repo)
        advanceUntilIdle()

        assertFalse(vm.state.value.loading)
        assertNotNull(vm.state.value.error)
        assertTrue(vm.state.value.error!!.offline)

        vm.onAction(HiddenHitsAction.Retry)
        assertTrue(vm.state.value.loading)
        assertNull(vm.state.value.error)
        advanceUntilIdle()

        assertEquals(listOf(1, 2), vm.state.value.hits.map { it.hitId })
        assertEquals(2, repo.listCalls.size)
    }

    @Test
    fun `pagina de 50 en 50 hasta el total sin pedir dos veces la misma`() = runTest(dispatcher) {
        val repo = FakeHiddenHits(hits(120))
        val (vm) = setUpVm(repo)
        advanceUntilIdle()
        assertEquals(50, vm.state.value.hits.size)
        assertTrue(vm.state.value.canLoadMore)

        vm.onAction(HiddenHitsAction.LoadMore)
        vm.onAction(HiddenHitsAction.LoadMore)
        assertTrue(vm.state.value.loadingMore)
        advanceUntilIdle()
        assertEquals(100, vm.state.value.hits.size)
        assertFalse(vm.state.value.loadingMore)

        vm.onAction(HiddenHitsAction.LoadMore)
        advanceUntilIdle()
        assertEquals((1..120).toList(), vm.state.value.hits.map { it.hitId })
        assertFalse(vm.state.value.canLoadMore)

        vm.onAction(HiddenHitsAction.LoadMore)
        advanceUntilIdle()
        assertEquals(listOf(0, 50, 100), repo.listCalls.map { it.offset })
    }

    @Test
    fun `si falla la pagina siguiente avisa, conserva la lista y se puede volver a pedir`() = runTest(dispatcher) {
        val repo = FakeHiddenHits(hits(60))
        val (vm) = setUpVm(repo)
        advanceUntilIdle()

        vm.events.test {
            repo.failNext = true
            vm.onAction(HiddenHitsAction.LoadMore)
            advanceUntilIdle()
            assertTrue(awaitItem() is HiddenHitsEvent.ShowError)
            assertEquals(50, vm.state.value.hits.size)
            assertFalse(vm.state.value.loadingMore)
            assertTrue(vm.state.value.canLoadMore)

            vm.onAction(HiddenHitsAction.LoadMore)
            advanceUntilIdle()
            assertEquals(60, vm.state.value.hits.size)
        }
    }

    @Test
    fun `al volver recarga sin vaciar la lista y si falla se queda la que habia`() = runTest(dispatcher) {
        val repo = FakeHiddenHits(hits(3))
        val (vm) = setUpVm(repo)
        advanceUntilIdle()

        repo.items = hits(2)
        vm.onAction(HiddenHitsAction.Resumed)
        assertFalse(vm.state.value.loading)
        assertEquals(3, vm.state.value.hits.size)
        advanceUntilIdle()
        assertEquals(listOf(1, 2), vm.state.value.hits.map { it.hitId })

        repo.failNext = true
        vm.onAction(HiddenHitsAction.Resumed)
        advanceUntilIdle()
        assertEquals(listOf(1, 2), vm.state.value.hits.map { it.hitId })
        assertNull(vm.state.value.error)
    }

    @Test
    fun `mostrar pasa por el Dialog, pide hidden false, lo quita y recarga el Hit, el ranking y el perfil`() =
        runTest(dispatcher) {
            val repo = FakeHiddenHits(hits(3))
            val (vm, log) = setUpVm(repo)
            advanceUntilIdle()

            vm.events.test {
                vm.onAction(HiddenHitsAction.AskRestore(2))
                assertEquals(HiddenHitsDialog.Restore(2), vm.state.value.dialog)
                advanceUntilIdle()
                assertTrue(repo.visibilityCalls.isEmpty())

                vm.onAction(HiddenHitsAction.Confirm)
                assertNull(vm.state.value.dialog)
                assertTrue(vm.state.value.busy)
                advanceUntilIdle()

                assertEquals(listOf(2 to false), repo.visibilityCalls)
                assertEquals(HiddenHitsEvent.Restored, awaitItem())
            }
            assertEquals(listOf(1, 3), vm.state.value.hits.map { it.hitId })
            assertEquals(2, vm.state.value.total)
            assertFalse(vm.state.value.busy)
            assertEquals(listOf(2), log.hits)
            assertEquals(1, log.rankings)
            assertEquals(1, log.profiles)
            // Sin recargar la lista.
            assertEquals(1, repo.listCalls.size)
        }

    @Test
    fun `borrar pasa por el Dialog Destructive, borra, lo quita y recarga ranking y perfil`() = runTest(dispatcher) {
        val repo = FakeHiddenHits(hits(3))
        val (vm, log) = setUpVm(repo)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(HiddenHitsAction.AskDelete(1))
            assertEquals(HiddenHitsDialog.Delete(1), vm.state.value.dialog)
            vm.onAction(HiddenHitsAction.Dismiss)
            assertNull(vm.state.value.dialog)
            advanceUntilIdle()
            assertTrue(repo.deleteCalls.isEmpty())

            vm.onAction(HiddenHitsAction.AskDelete(1))
            vm.onAction(HiddenHitsAction.Confirm)
            advanceUntilIdle()

            assertEquals(listOf(1), repo.deleteCalls)
            assertEquals(HiddenHitsEvent.Deleted, awaitItem())
        }
        assertEquals(listOf(2, 3), vm.state.value.hits.map { it.hitId })
        assertTrue(log.hits.isEmpty())
        assertEquals(1, log.rankings)
        assertEquals(1, log.profiles)
    }

    @Test
    fun `tras quitar uno la pagina siguiente empieza donde queda la lista`() = runTest(dispatcher) {
        val repo = FakeHiddenHits(hits(70))
        val (vm) = setUpVm(repo)
        advanceUntilIdle()

        vm.onAction(HiddenHitsAction.AskDelete(10))
        vm.onAction(HiddenHitsAction.Confirm)
        advanceUntilIdle()
        vm.onAction(HiddenHitsAction.LoadMore)
        advanceUntilIdle()

        assertEquals(49, repo.listCalls.last().offset)
        assertEquals((1..70).filter { it != 10 }, vm.state.value.hits.map { it.hitId })
        assertFalse(vm.state.value.canLoadMore)
    }

    @Test
    fun `una accion a la vez`() = runTest(dispatcher) {
        val repo = FakeHiddenHits(hits(3))
        val (vm) = setUpVm(repo)
        advanceUntilIdle()
        repo.gate = CompletableDeferred()

        vm.onAction(HiddenHitsAction.AskRestore(1))
        vm.onAction(HiddenHitsAction.Confirm)
        advanceUntilIdle()
        vm.onAction(HiddenHitsAction.AskDelete(2))
        vm.onAction(HiddenHitsAction.Confirm)
        assertNull(vm.state.value.dialog)

        repo.gate!!.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf(1 to false), repo.visibilityCalls)
        assertTrue(repo.deleteCalls.isEmpty())
    }

    @Test
    fun `HIT_NOT_FOUND lo quita, recarga ese Hit y avisa que ya no existe`() = runTest(dispatcher) {
        val repo = FakeHiddenHits(hits(2)).apply { visibility = Result.failure(apiFailure(404, "HIT_NOT_FOUND")) }
        val (vm, log) = setUpVm(repo)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(HiddenHitsAction.AskRestore(2))
            vm.onAction(HiddenHitsAction.Confirm)
            advanceUntilIdle()
            assertEquals(HiddenHitsEvent.NotFound, awaitItem())
        }
        assertEquals(listOf(1), vm.state.value.hits.map { it.hitId })
        assertEquals(listOf(2), log.hits)
        assertFalse(vm.state.value.busy)
    }

    @Test
    fun `otro error avisa y el Hit sigue en la lista`() = runTest(dispatcher) {
        val repo = FakeHiddenHits(hits(2)).apply { delete = Result.failure(IOException("sin red")) }
        val (vm, log) = setUpVm(repo)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(HiddenHitsAction.AskDelete(1))
            vm.onAction(HiddenHitsAction.Confirm)
            advanceUntilIdle()
            val event = awaitItem()
            assertTrue(event is HiddenHitsEvent.ShowError && event.error.offline)
        }
        assertEquals(listOf(1, 2), vm.state.value.hits.map { it.hitId })
        assertFalse(vm.state.value.busy)
        assertEquals(0, log.profiles)
    }

    private data class Call(val offset: Int, val limit: Int, val unit: MeasureSystem?)

    /** Los ocultos del servidor ([items]) servidos por páginas; mostrar y borrar los quitan, como el servidor. */
    private class FakeHiddenHits(var items: List<HitSummary>) : ProfileRepository {
        val listCalls = mutableListOf<Call>()
        val visibilityCalls = mutableListOf<Pair<Int, Boolean>>()
        val deleteCalls = mutableListOf<Int>()
        var failNext = false
        var visibility: Result<Boolean>? = null
        var delete: Result<Unit>? = null
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun listHiddenHits(offset: Int, limit: Int, unit: MeasureSystem?): Result<Page<HitSummary>> {
            listCalls += Call(offset, limit, unit)
            if (failNext) {
                failNext = false
                return Result.failure(IOException("sin red"))
            }
            return Result.success(Page(items.drop(offset).take(limit), items.size, offset, limit))
        }

        override suspend fun setHitVisibility(hitId: Int, hidden: Boolean): Result<Boolean> {
            visibilityCalls += hitId to hidden
            gate?.await()
            return (visibility ?: Result.success(hidden)).onSuccess { items = items.filterNot { it.hitId == hitId } }
        }

        override suspend fun deleteHit(hitId: Int): Result<Unit> {
            deleteCalls += hitId
            gate?.await()
            return (delete ?: Result.success(Unit)).onSuccess { items = items.filterNot { it.hitId == hitId } }
        }

        override suspend fun getUser(userId: String, unit: MeasureSystem?): Result<UserSummary> = error("no usado")
        override suspend fun getUserByUsername(username: String, unit: MeasureSystem?): Result<UserSummary> =
            error("no usado")
        override suspend fun listUserHits(
            userId: String,
            sport: Sport?,
            status: HitStatusFilter,
            offset: Int,
            limit: Int,
            unit: MeasureSystem?,
        ): Result<Page<HitSummary>> = error("no usado")
        override suspend fun countUserHits(userId: String, sport: Sport?, status: HitStatusFilter): Result<Int> =
            error("no usado")
        override suspend fun getUserProgress(userId: String, unit: MeasureSystem?): Result<List<ExerciseProgress>> =
            error("no usado")
        override suspend fun reportUser(userId: String, reason: ReportReason, comment: String?): Result<Unit> =
            error("no usado")
        override suspend fun editHit(hitId: Int, segments: Segments, unit: MeasureSystem?): Result<HitDetail> =
            error("no usado")
        override suspend fun getOwnOfficialPosition(sport: Sport): Result<Int?> = error("no usado")
    }

    private companion object {
        fun hits(n: Int) = (1..n).map { id ->
            HitSummary(
                hitId = id,
                sport = Sport.Powerlifting,
                exercise = ExerciseId.Deadlift,
                total = Weight(180.0, WeightUnit.Kg),
                hitPoints = 120.0,
                videoUrl = null,
                performedAt = 1_696_000_500L - id,
                publishedAt = 1_696_000_500L - id,
                status = HitRankStatus.Beaten,
                position = null,
                isHidden = true,
            )
        }
    }
}
