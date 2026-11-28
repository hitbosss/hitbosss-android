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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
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
 * Hits archivados (Ajustes · Flujo 09): primera página y sus estados (cargando, error con «Reintentar», vacío),
 * paginación de 50 en 50 sin repetir ni pedir dos veces, recarga al volver, y cómo refleja lo que hace el menú sin
 * recargar: un Hit que el `RefreshCoordinator` da por cambiado (mostrado o que ya no existe) o que llega eliminado sale de
 * la cuadrícula y del recuento.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class ArchivedHitsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val viewModels = mutableListOf<ArchivedHitsViewModel>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        // El VM escucha el RefreshCoordinator sin fin: se cancela y el planificador de prueba termina la cancelación
        // (un `join` bloqueante esperaría a un despachador que nadie avanza).
        viewModels.forEach { it.viewModelScope.cancel() }
        dispatcher.scheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }

    private fun TestScope.setUpVm(repo: FakeArchivedHits): Pair<ArchivedHitsViewModel, RefreshCoordinator> {
        val refresh = RefreshCoordinator()
        val vm = ArchivedHitsViewModel(repo, refresh, context).also { viewModels += it }
        return vm to refresh
    }

    @Test
    fun `carga la primera pagina con el sistema del usuario`() = runTest(dispatcher) {
        val repo = FakeArchivedHits(hits(3))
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
    fun `sin archivados queda vacio`() = runTest(dispatcher) {
        val (vm) = setUpVm(FakeArchivedHits(emptyList()))
        advanceUntilIdle()

        assertFalse(vm.state.value.loading)
        assertTrue(vm.state.value.hits.isEmpty())
        assertNull(vm.state.value.error)
    }

    @Test
    fun `si la primera carga falla enseña el error y Reintentar vuelve a pedirla`() = runTest(dispatcher) {
        val repo = FakeArchivedHits(hits(2)).apply { failNext = true }
        val (vm) = setUpVm(repo)
        advanceUntilIdle()

        assertFalse(vm.state.value.loading)
        assertNotNull(vm.state.value.error)
        assertTrue(vm.state.value.error!!.offline)

        vm.onAction(ArchivedHitsAction.Retry)
        assertTrue(vm.state.value.loading)
        assertNull(vm.state.value.error)
        advanceUntilIdle()

        assertEquals(listOf(1, 2), vm.state.value.hits.map { it.hitId })
        assertEquals(2, repo.listCalls.size)
    }

    @Test
    fun `pagina de 50 en 50 hasta el total sin pedir dos veces la misma`() = runTest(dispatcher) {
        val repo = FakeArchivedHits(hits(120))
        val (vm) = setUpVm(repo)
        advanceUntilIdle()
        assertEquals(50, vm.state.value.hits.size)
        assertTrue(vm.state.value.canLoadMore)

        vm.onAction(ArchivedHitsAction.LoadMore)
        vm.onAction(ArchivedHitsAction.LoadMore)
        assertTrue(vm.state.value.loadingMore)
        advanceUntilIdle()
        assertEquals(100, vm.state.value.hits.size)
        assertFalse(vm.state.value.loadingMore)

        vm.onAction(ArchivedHitsAction.LoadMore)
        advanceUntilIdle()
        assertEquals((1..120).toList(), vm.state.value.hits.map { it.hitId })
        assertFalse(vm.state.value.canLoadMore)

        vm.onAction(ArchivedHitsAction.LoadMore)
        advanceUntilIdle()
        assertEquals(listOf(0, 50, 100), repo.listCalls.map { it.offset })
    }

    @Test
    fun `si falla la pagina siguiente avisa, conserva la lista y se puede volver a pedir`() = runTest(dispatcher) {
        val repo = FakeArchivedHits(hits(60))
        val (vm) = setUpVm(repo)
        advanceUntilIdle()

        vm.events.test {
            repo.failNext = true
            vm.onAction(ArchivedHitsAction.LoadMore)
            advanceUntilIdle()
            assertTrue(awaitItem() is ArchivedHitsEvent.ShowError)
            assertEquals(50, vm.state.value.hits.size)
            assertFalse(vm.state.value.loadingMore)
            assertTrue(vm.state.value.canLoadMore)

            vm.onAction(ArchivedHitsAction.LoadMore)
            advanceUntilIdle()
            assertEquals(60, vm.state.value.hits.size)
        }
    }

    @Test
    fun `al volver recarga sin vaciar la lista y si falla se queda la que habia`() = runTest(dispatcher) {
        val repo = FakeArchivedHits(hits(3))
        val (vm) = setUpVm(repo)
        advanceUntilIdle()

        repo.items = hits(2)
        vm.onAction(ArchivedHitsAction.Resumed)
        assertFalse(vm.state.value.loading)
        assertEquals(3, vm.state.value.hits.size)
        advanceUntilIdle()
        assertEquals(listOf(1, 2), vm.state.value.hits.map { it.hitId })

        repo.failNext = true
        vm.onAction(ArchivedHitsAction.Resumed)
        advanceUntilIdle()
        assertEquals(listOf(1, 2), vm.state.value.hits.map { it.hitId })
        assertNull(vm.state.value.error)
    }

    @Test
    fun `un Hit mostrado (aqui o en Ver Hit) o que ya no existe sale de la cuadricula y del recuento`() =
        runTest(dispatcher) {
            val repo = FakeArchivedHits(hits(3))
            val (vm, refresh) = setUpVm(repo)
            advanceUntilIdle()

            refresh.onHitChanged(2)
            runCurrent()
            assertEquals(listOf(1, 3), vm.state.value.hits.map { it.hitId })
            assertEquals(2, vm.state.value.total)

            // Uno que no está (p. ej. archivado en otra pantalla): nada cambia; entra al volver.
            refresh.onHitChanged(99)
            runCurrent()
            assertEquals(listOf(1, 3), vm.state.value.hits.map { it.hitId })
            assertEquals(2, vm.state.value.total)
            // Sin recargar la lista.
            assertEquals(1, repo.listCalls.size)
        }

    @Test
    fun `uno eliminado desde el menu sale de la cuadricula sin recargar`() = runTest(dispatcher) {
        val repo = FakeArchivedHits(hits(3))
        val (vm) = setUpVm(repo)
        advanceUntilIdle()

        vm.onAction(ArchivedHitsAction.Deleted(1))
        vm.onAction(ArchivedHitsAction.Deleted(1))

        assertEquals(listOf(2, 3), vm.state.value.hits.map { it.hitId })
        assertEquals(2, vm.state.value.total)
        assertEquals(1, repo.listCalls.size)
    }

    @Test
    fun `tras quitar uno la pagina siguiente empieza donde queda la lista`() = runTest(dispatcher) {
        val repo = FakeArchivedHits(hits(70))
        val (vm) = setUpVm(repo)
        advanceUntilIdle()

        repo.items = repo.items.filterNot { it.hitId == 10 }
        vm.onAction(ArchivedHitsAction.Deleted(10))
        vm.onAction(ArchivedHitsAction.LoadMore)
        advanceUntilIdle()

        assertEquals(49, repo.listCalls.last().offset)
        assertEquals((1..70).filter { it != 10 }, vm.state.value.hits.map { it.hitId })
        assertFalse(vm.state.value.canLoadMore)
    }

    @Test
    fun `navegar y abrir el menu no tocan el estado`() = runTest(dispatcher) {
        val (vm) = setUpVm(FakeArchivedHits(hits(2)))
        advanceUntilIdle()
        val before = vm.state.value

        vm.onAction(ArchivedHitsAction.OpenHit(1))
        vm.onAction(ArchivedHitsAction.OpenMenu(before.hits.first(), anchor = null))
        vm.onAction(ArchivedHitsAction.Back)

        assertEquals(before, vm.state.value)
    }

    private data class Call(val offset: Int, val limit: Int, val unit: MeasureSystem?)

    /** Los archivados del servidor ([items]) servidos por páginas. */
    private class FakeArchivedHits(var items: List<HitSummary>) : ProfileRepository {
        val listCalls = mutableListOf<Call>()
        var failNext = false

        override suspend fun listHiddenHits(offset: Int, limit: Int, unit: MeasureSystem?): Result<Page<HitSummary>> {
            listCalls += Call(offset, limit, unit)
            if (failNext) {
                failNext = false
                return Result.failure(IOException("sin red"))
            }
            return Result.success(Page(items.drop(offset).take(limit), items.size, offset, limit))
        }

        override suspend fun setHitVisibility(hitId: Int, hidden: Boolean): Result<Boolean> = error("no usado")
        override suspend fun deleteHit(hitId: Int): Result<Unit> = error("no usado")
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
