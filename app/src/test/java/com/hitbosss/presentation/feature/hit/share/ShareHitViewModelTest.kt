package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.core.video.VideoUnavailableException
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Participation
import com.hitbosss.domain.model.RankingPage
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingSummaryItem
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.SportRanking
import com.hitbosss.domain.repository.HitRepository
import com.hitbosss.domain.repository.RankingRepository
import com.hitbosss.domain.repository.UploadHitResult
import com.hitbosss.presentation.feature.hit.figmaHit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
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
import java.io.File
import java.io.IOException

/**
 * Compartir Hit: el total «de N» de `/summary` sin filtros (y sin él si falla o el Hit no cuenta), el vídeo a la hoja del
 * sistema, el avance mientras se genera, cancelar y los errores (Hit que no se lee, sin vídeo, sin red; un 403 relee el
 * Hit y reintenta una vez).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class ShareHitViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val viewModels = mutableListOf<ShareHitViewModel>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        // F5.fix-2: parar el viewModelScope antes de devolver Main. Los vídeos a medias (con la puerta cerrada) acaban
        // al cancelarse en el despachador de pruebas: se le deja correr antes de esperar.
        viewModels.forEach { it.viewModelScope.coroutineContext.job.cancel() }
        dispatcher.scheduler.advanceUntilIdle()
        runBlocking { viewModels.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() } }
        Dispatchers.resetMain()
    }

    private class FakeHits(var hit: Result<HitDetail> = Result.success(figmaHit())) : HitRepository {
        val gets = mutableListOf<Int>()
        override suspend fun getHit(hitId: Int, unit: MeasureSystem?): Result<HitDetail> {
            gets += hitId
            return hit
        }

        override suspend fun uploadHit(videoFile: File, fields: Map<String, String>, onProgress: ((Float) -> Unit)?):
            Result<UploadHitResult> = error("no usado")
        override suspend fun getLastLoad(exercise: ExerciseId, unit: MeasureSystem?): Result<List<LoadPart>?> = error("no usado")
        override suspend fun reportHit(hitId: Int, reason: ReportReason, comment: String?): Result<Unit> = error("no usado")
        override suspend fun getHiddenHits(unit: String): Result<List<Participation>> = error("no usado")
    }

    private class FakeRanking(
        var summary: Result<List<RankingSummaryItem>> = Result.success(
            listOf(RankingSummaryItem(ExerciseId.BenchPress, 9_000), RankingSummaryItem(ExerciseId.Squat, 10_482)),
        ),
    ) : RankingRepository {
        val queries = mutableListOf<RankingQuery>()
        override suspend fun getRankingSummary(query: RankingQuery): Result<List<RankingSummaryItem>> {
            queries += query
            return summary
        }

        override suspend fun getRanking(sport: String, unit: String?): Result<SportRanking> = error("no usado")
        override suspend fun getRankingPage(query: RankingQuery, offset: Int, limit: Int, unit: MeasureSystem?):
            Result<RankingPage> = error("no usado")
    }

    private class FakeGenerator : ShareHitVideoGenerator {
        val calls = mutableListOf<Pair<HitDetail, Int?>>()
        var gate: CompletableDeferred<Unit>? = null
        var failure: Exception? = null

        /** Lo que lanza cada llamada, por orden, antes de [failure]. */
        val failures = ArrayDeque<Exception>()
        var cancelled = false
        val file = File("hitbosss-hit-812.mp4")

        override suspend fun generate(hit: HitDetail, rankingTotal: Int?, onProgress: (Float) -> Unit): ShareHitVideo {
            calls += hit to rankingTotal
            onProgress(0.4f)
            try {
                gate?.await()
            } catch (e: kotlinx.coroutines.CancellationException) {
                cancelled = true
                throw e
            }
            failures.removeFirstOrNull()?.let { throw it }
            failure?.let { throw it }
            return ShareHitVideo(file, branded = true)
        }
    }

    private fun vm(hits: FakeHits = FakeHits(), ranking: FakeRanking = FakeRanking(), generator: FakeGenerator = FakeGenerator()) =
        ShareHitViewModel(hits, ranking, generator, context).also { viewModels += it }

    @Test
    fun `comparte el video con el total sin filtros de su ejercicio`() = runTest(dispatcher) {
        val ranking = FakeRanking()
        val generator = FakeGenerator()
        val vm = vm(ranking = ranking, generator = generator)
        vm.events.test {
            vm.share(figmaHit())
            assertEquals(ShareHitEvent.Share(generator.file), awaitItem())
        }
        assertEquals(listOf(RankingQuery(Sport.Powerlifting, ExerciseId.Squat)), ranking.queries)
        assertEquals(10_482, generator.calls.single().second)
        assertNull(vm.state.value.preparing)
    }

    @Test
    fun `mientras se genera la hoja enseña el avance`() = runTest(dispatcher) {
        val generator = FakeGenerator().apply { gate = CompletableDeferred() }
        val vm = vm(generator = generator)
        vm.share(figmaHit())
        assertEquals(0f, vm.state.value.preparing)
        runCurrent()
        assertEquals(0.4f, vm.state.value.preparing)
        generator.gate!!.complete(Unit)
        runCurrent()
        assertNull(vm.state.value.preparing)
    }

    @Test
    fun `si summary falla el puesto va sin total`() = runTest(dispatcher) {
        val generator = FakeGenerator()
        val vm = vm(ranking = FakeRanking(Result.failure(IOException("sin red"))), generator = generator)
        vm.events.test {
            vm.share(figmaHit())
            assertTrue(awaitItem() is ShareHitEvent.Share)
        }
        assertNull(generator.calls.single().second)
    }

    @Test
    fun `un Hit que ya no cuenta no pide el total`() = runTest(dispatcher) {
        val ranking = FakeRanking()
        val vm = vm(ranking = ranking)
        vm.events.test {
            vm.share(figmaHit().copy(position = null))
            assertTrue(awaitItem() is ShareHitEvent.Share)
        }
        assertTrue(ranking.queries.isEmpty())
    }

    @Test
    fun `desde el modal se lee el Hit por id`() = runTest(dispatcher) {
        val hits = FakeHits()
        val generator = FakeGenerator()
        val vm = vm(hits = hits, generator = generator)
        vm.events.test {
            vm.share(812)
            assertTrue(awaitItem() is ShareHitEvent.Share)
        }
        assertEquals(listOf(812), hits.gets)
        assertEquals(figmaHit(), generator.calls.single().first)
    }

    @Test
    fun `si no se puede leer el Hit avisa del error y no genera nada`() = runTest(dispatcher) {
        val generator = FakeGenerator()
        val vm = vm(hits = FakeHits(Result.failure(IOException("sin red"))), generator = generator)
        vm.events.test {
            vm.share(812)
            assertTrue(awaitItem() is ShareHitEvent.Failed)
        }
        assertTrue(generator.calls.isEmpty())
        assertNull(vm.state.value.preparing)
    }

    @Test
    fun `un video que no esta disponible avisa con el error generico, no sin conexion`() = runTest(dispatcher) {
        listOf(
            VideoUnavailableException(message = "Hit sin vídeo"),
            VideoUnavailableException(404, "HTTP 404"),
            VideoUnavailableException(message = "Vídeo demasiado grande"),
        ).forEach { unavailable ->
            val hits = FakeHits()
            val generator = FakeGenerator().apply { failure = unavailable }
            val vm = vm(hits = hits, generator = generator)
            vm.events.test {
                vm.share(figmaHit())
                val failed = awaitItem() as ShareHitEvent.Failed
                assertFalse(failed.error.offline)
            }
            // Solo un 403 relee el Hit.
            assertTrue(hits.gets.isEmpty())
            assertEquals(1, generator.calls.size)
            assertNull(vm.state.value.preparing)
        }
    }

    @Test
    fun `sin red al bajar el video avisa como sin conexion`() = runTest(dispatcher) {
        val generator = FakeGenerator().apply { failure = IOException("timeout") }
        val vm = vm(generator = generator)
        vm.events.test {
            vm.share(figmaHit())
            val failed = awaitItem() as ShareHitEvent.Failed
            assertTrue(failed.error.offline)
        }
        assertNull(vm.state.value.preparing)
    }

    @Test
    fun `un 403 relee el Hit y lo genera con la URL nueva`() = runTest(dispatcher) {
        val fresh = figmaHit().copy(videoUrl = "https://cdn.test/v2.mp4")
        val hits = FakeHits(Result.success(fresh))
        val generator = FakeGenerator().apply { failures += VideoUnavailableException(403, "HTTP 403") }
        val vm = vm(hits = hits, generator = generator)
        vm.events.test {
            vm.share(figmaHit())
            assertEquals(ShareHitEvent.Share(generator.file), awaitItem())
        }
        assertEquals(listOf(812), hits.gets)
        assertEquals(listOf(figmaHit(), fresh), generator.calls.map { it.first })
        assertEquals(10_482, generator.calls.last().second)
    }

    @Test
    fun `un segundo 403 no reintenta mas`() = runTest(dispatcher) {
        val hits = FakeHits()
        val generator = FakeGenerator().apply { failure = VideoUnavailableException(403, "HTTP 403") }
        val vm = vm(hits = hits, generator = generator)
        vm.events.test {
            vm.share(figmaHit())
            val failed = awaitItem() as ShareHitEvent.Failed
            assertFalse(failed.error.offline)
        }
        assertEquals(listOf(812), hits.gets)
        assertEquals(2, generator.calls.size)
        assertNull(vm.state.value.preparing)
    }

    @Test
    fun `cancelar para el video y no comparte nada`() = runTest(dispatcher) {
        val generator = FakeGenerator().apply { gate = CompletableDeferred() }
        val vm = vm(generator = generator)
        vm.events.test {
            vm.share(figmaHit())
            runCurrent()
            vm.cancel()
            runCurrent()
            assertTrue(generator.cancelled)
            assertNull(vm.state.value.preparing)
            expectNoEvents()
        }
    }

    @Test
    fun `un segundo toque mientras se genera no empieza otro video`() = runTest(dispatcher) {
        val generator = FakeGenerator().apply { gate = CompletableDeferred() }
        val vm = vm(generator = generator)
        vm.share(figmaHit())
        runCurrent()
        vm.share(figmaHit())
        runCurrent()
        assertEquals(1, generator.calls.size)
    }

    @Test
    fun `tras cancelar se puede volver a compartir`() = runTest(dispatcher) {
        val generator = FakeGenerator().apply { gate = CompletableDeferred() }
        val vm = vm(generator = generator)
        vm.share(figmaHit())
        runCurrent()
        vm.cancel()
        generator.gate = null
        vm.events.test {
            vm.share(figmaHit())
            assertTrue(awaitItem() is ShareHitEvent.Share)
        }
        assertEquals(2, generator.calls.size)
    }
}
