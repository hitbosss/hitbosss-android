package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import android.net.Uri
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.core.media.ImageExporter
import com.hitbosss.core.media.PngImage
import com.hitbosss.core.media.ShareApp
import com.hitbosss.core.media.ShareApps
import com.hitbosss.core.video.VideoUnavailableException
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.RankingPage
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingSummaryItem
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.repository.HitRepository
import com.hitbosss.domain.repository.RankingRepository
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
 * Compartir Hit: el total «de N» de `/summary` sin filtros (y sin él si falla o el Hit no cuenta), el vídeo a su
 * destino, el avance mientras se genera, cancelar y los errores (Hit que no se lee, sin vídeo, sin red; un 403 relee el
 * Hit y reintenta una vez). Y los destinos (F15.13d): la app si está, si no la hoja del sistema; Stories con o sin App ID;
 * Guardar en la galería (vídeo e imagen, con y sin permiso); «Reintentar» tras el error.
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

    private open class FakeHits(var hit: Result<HitDetail> = Result.success(figmaHit())) : HitRepository {
        val gets = mutableListOf<Int>()
        override suspend fun getHit(hitId: Int, unit: MeasureSystem?): Result<HitDetail> {
            gets += hitId
            return hit
        }

        override suspend fun getLastLoad(exercise: ExerciseId, unit: MeasureSystem?): Result<List<LoadPart>?> = error("no usado")
        override suspend fun reportHit(hitId: Int, reason: ReportReason, comment: String?): Result<Unit> = error("no usado")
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

        override suspend fun getRankingPage(query: RankingQuery, offset: Int, limit: Int, unit: MeasureSystem?):
            Result<RankingPage> = error("no usado")
    }

    private class FakeGenerator : ShareHitVideoGenerator {
        val calls = mutableListOf<Pair<HitDetail, Int?>>()
        val formats = mutableListOf<ShareHitVideoFormat>()
        var gate: CompletableDeferred<Unit>? = null
        var failure: Exception? = null

        /** Lo que lanza cada llamada, por orden, antes de [failure]. */
        val failures = ArrayDeque<Exception>()
        var cancelled = false
        val file = File("hitbosss-hit-812.mp4")

        override suspend fun generate(
            hit: HitDetail,
            format: ShareHitVideoFormat,
            rankingTotal: Int?,
            onProgress: (Float) -> Unit,
        ): ShareHitVideo {
            calls += hit to rankingTotal
            formats += format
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

    private class FakeImages(private val failure: Exception? = null, private val saveFailure: Exception? = null) : ImageExporter {
        val uri: Uri = Uri.parse("content://com.hitbosss.fileprovider/shared/hit.png")
        val galleryUri: Uri = Uri.parse("content://media/external/images/media/7")
        val shared = mutableListOf<String>()
        val saved = mutableListOf<String>()
        val savedVideos = mutableListOf<Pair<String, File>>()
        override suspend fun saveToGallery(fileName: String, image: PngImage): Result<Uri?> {
            saveFailure?.let { return Result.failure(it) }
            saved += fileName
            return Result.success(galleryUri)
        }

        override suspend fun saveVideoToGallery(fileName: String, file: File): Result<Uri?> {
            saveFailure?.let { return Result.failure(it) }
            savedVideos += fileName to file
            return Result.success(galleryUri)
        }

        var pruned = 0
        override suspend fun pruneShared() {
            pruned++
        }

        override suspend fun shareableUri(fileName: String, image: PngImage): Result<Uri> {
            failure?.let { return Result.failure(it) }
            shared += fileName
            return Result.success(uri)
        }
    }

    /** Las apps del teléfono: [installed] por app (el paquete) y el App ID de Instagram. */
    private class FakeApps(
        private val installed: Map<ShareApp, String> = emptyMap(),
        override val instagramAppId: String? = null,
    ) : ShareApps {
        val asked = mutableListOf<Pair<ShareApp, String>>()
        override fun packageFor(app: ShareApp, mimeType: String): String? {
            asked += app to mimeType
            return installed[app]
        }
    }

    private val png = PngImage { }

    private fun vm(
        hits: FakeHits = FakeHits(),
        ranking: FakeRanking = FakeRanking(),
        generator: FakeGenerator = FakeGenerator(),
        images: FakeImages = FakeImages(),
        apps: FakeApps = FakeApps(),
    ) = ShareHitViewModel(hits, ranking, generator, images, apps, context).also { viewModels += it }

    /** El vídeo a la hoja del sistema. */
    private fun systemVideo(generator: FakeGenerator) =
        ShareHitEvent.Send(ShareHitMedia.Video(generator.file), ShareHitTarget.System)

    @Test
    fun `comparte el video con el total sin filtros de su ejercicio`() = runTest(dispatcher) {
        val ranking = FakeRanking()
        val generator = FakeGenerator()
        val vm = vm(ranking = ranking, generator = generator)
        vm.events.test {
            vm.shareEpic(figmaHit())
            assertEquals(systemVideo(generator), awaitItem())
        }
        assertEquals(listOf(RankingQuery(Sport.Powerlifting, ExerciseId.Squat)), ranking.queries)
        assertEquals(10_482, generator.calls.single().second)
        assertNull(vm.state.value.preparing)
    }

    @Test
    fun `mientras se genera la hoja enseña el avance`() = runTest(dispatcher) {
        val generator = FakeGenerator().apply { gate = CompletableDeferred() }
        val vm = vm(generator = generator)
        vm.shareEpic(figmaHit())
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
            vm.shareEpic(figmaHit())
            assertTrue(awaitItem() is ShareHitEvent.Send)
        }
        assertNull(generator.calls.single().second)
    }

    @Test
    fun `un Hit que ya no cuenta no pide el total`() = runTest(dispatcher) {
        val ranking = FakeRanking()
        val vm = vm(ranking = ranking)
        vm.events.test {
            vm.shareEpic(figmaHit().copy(position = null))
            assertTrue(awaitItem() is ShareHitEvent.Send)
        }
        assertTrue(ranking.queries.isEmpty())
    }

    @Test
    fun `desde el modal la hoja se abre al momento y lee el Hit por id`() = runTest(dispatcher) {
        val hits = FakeHits()
        val generator = FakeGenerator()
        val vm = vm(hits = hits, generator = generator)
        vm.share(812)
        val loading = vm.state.value.sheet!!
        assertEquals(812, loading.hitId)
        assertNull(loading.hit)
        assertFalse(loading.canShare)
        // Mientras lee, los destinos no hacen nada.
        vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.More))
        runCurrent()
        assertEquals(figmaHit(), vm.state.value.sheet!!.hit)
        assertTrue(generator.calls.isEmpty())
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.More))
            assertTrue(awaitItem() is ShareHitEvent.Send)
        }
        assertEquals(listOf(812), hits.gets)
        assertEquals(figmaHit(), generator.calls.single().first)
    }

    @Test
    fun `si no se puede leer el Hit cierra la hoja, avisa del error y no genera nada`() = runTest(dispatcher) {
        val generator = FakeGenerator()
        val vm = vm(hits = FakeHits(Result.failure(IOException("sin red"))), generator = generator)
        vm.events.test {
            vm.share(812)
            assertTrue(awaitItem() is ShareHitEvent.Failed)
        }
        assertNull(vm.state.value.sheet)
        assertTrue(generator.calls.isEmpty())
        assertNull(vm.state.value.preparing)
    }

    @Test
    fun `cerrar mientras lee el Hit no avisa de nada`() = runTest(dispatcher) {
        val hits = FakeHits()
        val vm = vm(hits = hits)
        vm.events.test {
            vm.share(812)
            vm.onAction(ShareHitAction.Close)
            runCurrent()
            assertNull(vm.state.value.sheet)
            expectNoEvents()
        }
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
                vm.shareEpic(figmaHit())
                val failed = awaitItem() as ShareHitEvent.PrepareFailed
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
            vm.shareEpic(figmaHit())
            val failed = awaitItem() as ShareHitEvent.PrepareFailed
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
            vm.shareEpic(figmaHit())
            assertEquals(systemVideo(generator), awaitItem())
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
            vm.shareEpic(figmaHit())
            val failed = awaitItem() as ShareHitEvent.PrepareFailed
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
            vm.shareEpic(figmaHit())
            runCurrent()
            vm.cancel()
            runCurrent()
            assertTrue(generator.cancelled)
            assertNull(vm.state.value.preparing)
            // Vuelve la hoja, sin aviso.
            assertTrue(vm.state.value.sheet != null)
            expectNoEvents()
        }
    }

    @Test
    fun `un segundo toque mientras se genera no empieza otro video`() = runTest(dispatcher) {
        val generator = FakeGenerator().apply { gate = CompletableDeferred() }
        val vm = vm(generator = generator)
        vm.shareEpic(figmaHit())
        runCurrent()
        vm.shareEpic(figmaHit())
        runCurrent()
        assertEquals(1, generator.calls.size)
    }

    @Test
    fun `tras cancelar se puede volver a compartir`() = runTest(dispatcher) {
        val generator = FakeGenerator().apply { gate = CompletableDeferred() }
        val vm = vm(generator = generator)
        vm.shareEpic(figmaHit())
        runCurrent()
        vm.cancel()
        generator.gate = null
        vm.events.test {
            vm.shareEpic(figmaHit())
            assertTrue(awaitItem() is ShareHitEvent.Send)
        }
        assertEquals(2, generator.calls.size)
    }

    // Hoja «Compartir Hit» (F15.13a, SHR-15)

    @Test
    fun `compartir abre la hoja en Video con Epico y no genera nada`() = runTest(dispatcher) {
        val generator = FakeGenerator()
        val vm = vm(generator = generator)
        vm.share(figmaHit())
        runCurrent()
        val sheet = vm.state.value.sheet!!
        assertEquals(ShareHitTab.Video, sheet.tab)
        assertEquals(ShareHitFormat.Epic, sheet.format)
        assertEquals(listOf(ShareHitFormat.Epic, ShareHitFormat.CleanA, ShareHitFormat.CleanB), sheet.formats)
        assertTrue(sheet.canShare)
        assertNull(vm.state.value.preparing)
        assertTrue(generator.calls.isEmpty())
    }

    @Test
    fun `cada pestana recuerda su formato`() = runTest(dispatcher) {
        val vm = vm()
        vm.share(figmaHit())
        vm.onAction(ShareHitAction.SelectPage(1))
        assertEquals(ShareHitFormat.CleanA, vm.state.value.sheet!!.format)
        vm.onAction(ShareHitAction.SelectTab(ShareHitTab.Image))
        assertEquals(ShareHitFormat.DarkCard, vm.state.value.sheet!!.format)
        assertEquals(
            listOf(ShareHitFormat.DarkCard, ShareHitFormat.LightCard, ShareHitFormat.Minimal),
            vm.state.value.sheet!!.formats,
        )
        vm.onAction(ShareHitAction.SelectPage(2))
        assertEquals(ShareHitFormat.Minimal, vm.state.value.sheet!!.format)
        vm.onAction(ShareHitAction.SelectTab(ShareHitTab.Video))
        assertEquals(ShareHitFormat.CleanA, vm.state.value.sheet!!.format)
        // Fuera de rango, el último.
        vm.onAction(ShareHitAction.SelectPage(9))
        assertEquals(ShareHitFormat.CleanB, vm.state.value.sheet!!.format)
    }

    @Test
    fun `sin las apps los destinos de video van a la hoja del sistema y la hoja vuelve al acabar`() = runTest(dispatcher) {
        SENDING.forEach { destination ->
            val generator = FakeGenerator()
            val vm = vm(generator = generator)
            vm.share(figmaHit())
            vm.events.test {
                vm.onAction(ShareHitAction.ShareTo(destination))
                // «Preparando»: la hoja sigue en el estado (oculta) y vuelve al acabar.
                assertEquals(0f, vm.state.value.preparing)
                assertTrue(vm.state.value.sheet != null)
                assertEquals(systemVideo(generator), awaitItem())
            }
            assertEquals(1, generator.calls.size)
            assertNull(vm.state.value.preparing)
            assertEquals(ShareHitFormat.Epic, vm.state.value.sheet!!.format)
        }
    }

    // Imágenes (F15.13c): la pantalla dibuja el PNG; aquí va a `files/shared/` o a la galería.

    @Test
    fun `con una imagen cualquier destino pide dibujarla y la hoja sigue abierta sin generar video`() = runTest(dispatcher) {
        ShareHitDestination.entries.forEach { destination ->
            val generator = FakeGenerator()
            val vm = vm(generator = generator)
            vm.share(figmaHit())
            vm.onAction(ShareHitAction.SelectTab(ShareHitTab.Image))
            assertTrue(vm.state.value.sheet!!.canShare)
            vm.events.test {
                vm.onAction(ShareHitAction.ShareTo(destination))
                assertEquals(ShareHitEvent.RenderImage(ShareHitImageFormat.DarkCard), awaitItem())
            }
            val sheet = vm.state.value.sheet!!
            assertEquals(ShareHitImageFormat.DarkCard, sheet.pendingImage)
            assertFalse(sheet.canShare)
            assertNull(vm.state.value.preparing)
            assertTrue(generator.calls.isEmpty())
        }
    }

    @Test
    fun `la imagen dibujada va a files shared con su nombre y sin Instagram a la hoja del sistema`() = runTest(dispatcher) {
        val images = FakeImages()
        val vm = vm(images = images)
        vm.share(figmaHit())
        vm.onAction(ShareHitAction.SelectTab(ShareHitTab.Image))
        vm.onAction(ShareHitAction.SelectPage(2))
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.Stories))
            assertEquals(ShareHitEvent.RenderImage(ShareHitImageFormat.Minimal), awaitItem())
            vm.onImageRendered(ShareHitImageFormat.Minimal, png)
            assertEquals(
                ShareHitEvent.Send(ShareHitMedia.Image(images.uri, ShareHitImageFormat.Minimal), ShareHitTarget.System),
                awaitItem(),
            )
        }
        assertEquals(listOf("hitbosss-hit-812-minimal.png"), images.shared)
        assertNull(vm.state.value.sheet!!.pendingImage)
        assertTrue(vm.state.value.sheet!!.canShare)
    }

    @Test
    fun `cada formato de imagen tiene su fichero`() {
        assertEquals("hitbosss-hit-812-card-dark.png", ShareHitImageFormat.DarkCard.fileName(812))
        assertEquals("hitbosss-hit-812-card-light.png", ShareHitImageFormat.LightCard.fileName(812))
        assertEquals("hitbosss-hit-812-minimal.png", ShareHitImageFormat.Minimal.fileName(812))
    }

    @Test
    fun `si no se pudo dibujar la imagen avisa con el error generico y se puede reintentar`() = runTest(dispatcher) {
        val images = FakeImages()
        val vm = vm(images = images)
        vm.share(figmaHit())
        vm.onAction(ShareHitAction.SelectTab(ShareHitTab.Image))
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.More))
            awaitItem()
            vm.onImageRendered(ShareHitImageFormat.DarkCard, null)
            val failed = awaitItem() as ShareHitEvent.Failed
            assertFalse(failed.error.offline)
        }
        assertTrue(images.shared.isEmpty())
        assertTrue(vm.state.value.sheet!!.canShare)
    }

    @Test
    fun `si no se puede escribir el PNG avisa con el generico, no sin conexion`() = runTest(dispatcher) {
        val images = FakeImages(failure = IOException("disco lleno"))
        val vm = vm(images = images)
        vm.share(figmaHit())
        vm.onAction(ShareHitAction.SelectTab(ShareHitTab.Image))
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.More))
            awaitItem()
            vm.onImageRendered(ShareHitImageFormat.DarkCard, png)
            val failed = awaitItem() as ShareHitEvent.Failed
            assertFalse(failed.error.offline)
        }
        assertNull(vm.state.value.sheet!!.pendingImage)
    }

    @Test
    fun `una imagen que llega con la hoja cerrada o de otro formato no comparte nada`() = runTest(dispatcher) {
        val images = FakeImages()
        val vm = vm(images = images)
        vm.share(figmaHit())
        vm.onAction(ShareHitAction.SelectTab(ShareHitTab.Image))
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.More))
            awaitItem()
            vm.onImageRendered(ShareHitImageFormat.LightCard, png)
            vm.onAction(ShareHitAction.Close)
            vm.onImageRendered(ShareHitImageFormat.DarkCard, png)
            runCurrent()
            expectNoEvents()
        }
        assertTrue(images.shared.isEmpty())
    }

    @Test
    fun `leyendo el Hit los destinos de imagen no hacen nada`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Result<HitDetail>>()
        val vm = vm(hits = object : FakeHits() {
            override suspend fun getHit(hitId: Int, unit: MeasureSystem?): Result<HitDetail> = gate.await()
        })
        vm.share(812)
        vm.onAction(ShareHitAction.SelectTab(ShareHitTab.Image))
        assertFalse(vm.state.value.sheet!!.canShare)
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.Save))
            runCurrent()
            expectNoEvents()
        }
        gate.complete(Result.success(figmaHit()))
    }

    @Test
    fun `copiar enlace manda el enlace del Hit y la hoja sigue abierta`() = runTest(dispatcher) {
        val vm = vm()
        vm.share(figmaHit())
        vm.events.test {
            vm.onAction(ShareHitAction.CopyLink)
            assertEquals(ShareHitEvent.CopyLink("http://10.0.2.2:3001/api/deeplink/hit/812"), awaitItem())
        }
        assertTrue(vm.state.value.sheet != null)
    }

    @Test
    fun `desde el modal se puede copiar el enlace mientras lee el Hit`() = runTest(dispatcher) {
        val vm = vm()
        vm.events.test {
            vm.share(812)
            vm.onAction(ShareHitAction.CopyLink)
            assertEquals(ShareHitEvent.CopyLink("http://10.0.2.2:3001/api/deeplink/hit/812"), awaitItem())
        }
    }

    @Test
    fun `cerrar la hoja no comparte nada`() = runTest(dispatcher) {
        val generator = FakeGenerator()
        val vm = vm(generator = generator)
        vm.share(figmaHit())
        vm.onAction(ShareHitAction.Close)
        assertNull(vm.state.value.sheet)
        runCurrent()
        assertTrue(generator.calls.isEmpty())
    }

    // Limpio A y Limpio B (F15.13b)

    @Test
    fun `con Limpio A y Limpio B cualquier destino genera ese formato sin pedir el total`() = runTest(dispatcher) {
        listOf(1 to ShareHitVideoFormat.CleanA, 2 to ShareHitVideoFormat.CleanB).forEach { (page, format) ->
            SENDING.forEach { destination ->
                val generator = FakeGenerator()
                val vm = vm(generator = generator)
                vm.share(figmaHit())
                vm.onAction(ShareHitAction.SelectPage(page))
                assertTrue(vm.state.value.sheet!!.canShare)
                vm.events.test {
                    vm.onAction(ShareHitAction.ShareTo(destination))
                    assertEquals(systemVideo(generator), awaitItem())
                }
                assertEquals(listOf(format), generator.formats)
                // Los Limpios no llevan tarjeta: sin «de N».
                assertNull(generator.calls.single().second)
            }
        }
    }

    @Test
    fun `Epico genera el formato Epico`() = runTest(dispatcher) {
        val generator = FakeGenerator()
        val vm = vm(generator = generator)
        vm.events.test {
            vm.shareEpic(figmaHit())
            awaitItem()
        }
        assertEquals(listOf(ShareHitVideoFormat.Epic), generator.formats)
    }

    @Test
    fun `al abrir la hoja lee el total una vez para la vista previa y el video`() = runTest(dispatcher) {
        val ranking = FakeRanking()
        val generator = FakeGenerator()
        val vm = vm(ranking = ranking, generator = generator)
        vm.share(figmaHit())
        assertNull(vm.state.value.sheet!!.rankingTotal)
        runCurrent()
        assertEquals(10_482, vm.state.value.sheet!!.rankingTotal)
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.More))
            awaitItem()
        }
        assertEquals(1, ranking.queries.size)
        assertEquals(10_482, generator.calls.single().second)
    }

    @Test
    fun `desde el modal lee el total despues del Hit`() = runTest(dispatcher) {
        val ranking = FakeRanking()
        val vm = vm(ranking = ranking)
        vm.share(812)
        runCurrent()
        assertEquals(10_482, vm.state.value.sheet!!.rankingTotal)
        assertEquals(listOf(RankingQuery(Sport.Powerlifting, ExerciseId.Squat)), ranking.queries)
    }

    @Test
    fun `sin puesto no lee el total al abrir`() = runTest(dispatcher) {
        val ranking = FakeRanking()
        val vm = vm(ranking = ranking)
        vm.share(figmaHit().copy(position = null))
        runCurrent()
        assertNull(vm.state.value.sheet!!.rankingTotal)
        assertTrue(ranking.queries.isEmpty())
    }

    // Destinos de verdad (F15.13d, SHR-15/16, B26)

    @Test
    fun `TikTok y WhatsApp mandan el video directo a su app si esta`() = runTest(dispatcher) {
        val apps = FakeApps(mapOf(ShareApp.TikTok to "com.zhiliaoapp.musically", ShareApp.WhatsApp to "com.whatsapp"))
        listOf(
            ShareHitDestination.TikTok to "com.zhiliaoapp.musically",
            ShareHitDestination.WhatsApp to "com.whatsapp",
        ).forEach { (destination, packageName) ->
            val generator = FakeGenerator()
            val vm = vm(generator = generator, apps = apps)
            vm.share(figmaHit())
            vm.events.test {
                vm.onAction(ShareHitAction.ShareTo(destination))
                assertEquals(
                    ShareHitEvent.Send(ShareHitMedia.Video(generator.file), ShareHitTarget.App(packageName)),
                    awaitItem(),
                )
            }
        }
        // Se pregunta por el tipo que se manda.
        assertEquals(listOf(ShareApp.TikTok to "video/mp4", ShareApp.WhatsApp to "video/mp4"), apps.asked)
    }

    @Test
    fun `Mas va siempre a la hoja del sistema aunque esten las apps`() = runTest(dispatcher) {
        val apps = FakeApps(ShareApp.entries.associateWith { "pkg.${it.name}" }, instagramAppId = "123")
        val generator = FakeGenerator()
        val vm = vm(generator = generator, apps = apps)
        vm.events.test {
            vm.shareEpic(figmaHit())
            assertEquals(systemVideo(generator), awaitItem())
        }
        assertTrue(apps.asked.isEmpty())
    }

    @Test
    fun `Stories sin App ID manda el archivo a Instagram como el cromo y sin Instagram a la hoja del sistema`() = runTest(dispatcher) {
        val generator = FakeGenerator()
        val vm = vm(generator = generator, apps = FakeApps(mapOf(ShareApp.Instagram to "com.instagram.android")))
        vm.share(figmaHit())
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.Stories))
            assertEquals(
                ShareHitEvent.Send(ShareHitMedia.Video(generator.file), ShareHitTarget.App("com.instagram.android")),
                awaitItem(),
            )
        }
        val without = vm(generator = generator)
        without.share(figmaHit())
        without.events.test {
            without.onAction(ShareHitAction.ShareTo(ShareHitDestination.Stories))
            assertEquals(systemVideo(generator), awaitItem())
        }
    }

    @Test
    fun `Stories con App ID abre el editor de Stories con el video y con Minimal como sticker`() = runTest(dispatcher) {
        val apps = FakeApps(mapOf(ShareApp.Instagram to "com.instagram.android"), instagramAppId = "123")
        val story = ShareHitTarget.InstagramStory("com.instagram.android", "123")
        val generator = FakeGenerator()
        val images = FakeImages()
        val vm = vm(generator = generator, images = images, apps = apps)
        vm.share(figmaHit())
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.Stories))
            assertEquals(ShareHitEvent.Send(ShareHitMedia.Video(generator.file), story), awaitItem())
            vm.onAction(ShareHitAction.SelectTab(ShareHitTab.Image))
            vm.onAction(ShareHitAction.SelectPage(2))
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.Stories))
            assertEquals(ShareHitEvent.RenderImage(ShareHitImageFormat.Minimal), awaitItem())
            vm.onImageRendered(ShareHitImageFormat.Minimal, png)
            assertEquals(ShareHitEvent.Send(ShareHitMedia.Image(images.uri, ShareHitImageFormat.Minimal), story), awaitItem())
        }
        assertEquals(ShareApp.Instagram to "image/png", apps.asked.last())
    }

    @Test
    fun `una imagen va directa a WhatsApp si esta`() = runTest(dispatcher) {
        val images = FakeImages()
        val vm = vm(images = images, apps = FakeApps(mapOf(ShareApp.WhatsApp to "com.whatsapp")))
        vm.share(figmaHit())
        vm.onAction(ShareHitAction.SelectTab(ShareHitTab.Image))
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.WhatsApp))
            awaitItem()
            vm.onImageRendered(ShareHitImageFormat.DarkCard, png)
            assertEquals(
                ShareHitEvent.Send(ShareHitMedia.Image(images.uri, ShareHitImageFormat.DarkCard), ShareHitTarget.App("com.whatsapp")),
                awaitItem(),
            )
        }
    }

    @Test
    fun `Guardar un video lo genera con Preparando y lo deja en la galeria con su aviso`() = runTest(dispatcher) {
        val generator = FakeGenerator().apply { gate = CompletableDeferred() }
        val images = FakeImages()
        val vm = vm(generator = generator, images = images)
        vm.share(figmaHit())
        vm.onAction(ShareHitAction.SelectPage(2))
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.Save))
            runCurrent()
            assertEquals(0.4f, vm.state.value.preparing)
            generator.gate!!.complete(Unit)
            assertEquals(ShareHitEvent.Saved(video = true, uri = images.galleryUri), awaitItem())
        }
        assertEquals(listOf(ShareHitVideoFormat.CleanB), generator.formats)
        assertEquals(listOf("hitbosss-hit-812.mp4" to generator.file), images.savedVideos)
        assertTrue(images.shared.isEmpty())
        assertNull(vm.state.value.preparing)
        assertTrue(vm.state.value.sheet != null)
    }

    @Test
    fun `si no se puede guardar el video avisa sin Ajustes`() = runTest(dispatcher) {
        val vm = vm(images = FakeImages(saveFailure = IOException("sin espacio")))
        vm.share(figmaHit())
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.Save))
            assertEquals(ShareHitEvent.SaveFailed(permissionDenied = false), awaitItem())
        }
        assertNull(vm.state.value.preparing)
    }

    @Test
    fun `Guardar una imagen la deja en la galeria con su aviso y no la comparte`() = runTest(dispatcher) {
        val images = FakeImages()
        val vm = vm(images = images)
        vm.share(figmaHit())
        vm.onAction(ShareHitAction.SelectTab(ShareHitTab.Image))
        vm.onAction(ShareHitAction.SelectPage(1))
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.Save))
            assertEquals(ShareHitEvent.RenderImage(ShareHitImageFormat.LightCard), awaitItem())
            vm.onImageRendered(ShareHitImageFormat.LightCard, png)
            assertEquals(ShareHitEvent.Saved(video = false, uri = images.galleryUri), awaitItem())
        }
        assertEquals(listOf("hitbosss-hit-812-card-light.png"), images.saved)
        assertTrue(images.shared.isEmpty())
        assertTrue(vm.state.value.sheet!!.canShare)
    }

    @Test
    fun `si no se puede guardar la imagen avisa y se puede volver a intentar`() = runTest(dispatcher) {
        val vm = vm(images = FakeImages(saveFailure = IOException("sin espacio")))
        vm.share(figmaHit())
        vm.onAction(ShareHitAction.SelectTab(ShareHitTab.Image))
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.Save))
            awaitItem()
            vm.onImageRendered(ShareHitImageFormat.DarkCard, png)
            assertEquals(ShareHitEvent.SaveFailed(permissionDenied = false), awaitItem())
        }
        assertTrue(vm.state.value.sheet!!.canShare)
    }

    @Test
    fun `sin permiso de la galeria avisa con Ajustes y no guarda nada`() = runTest(dispatcher) {
        val generator = FakeGenerator()
        val images = FakeImages()
        val vm = vm(generator = generator, images = images)
        vm.share(figmaHit())
        vm.events.test {
            vm.onAction(ShareHitAction.SavePermissionDenied)
            assertEquals(ShareHitEvent.SaveFailed(permissionDenied = true), awaitItem())
        }
        assertTrue(generator.calls.isEmpty())
        assertTrue(images.saved.isEmpty() && images.savedVideos.isEmpty())
    }

    @Test
    fun `si falla el video vuelve la hoja con el error y Reintentar repite el mismo formato y destino`() = runTest(dispatcher) {
        val generator = FakeGenerator().apply { failures += IOException("Media3") }
        val vm = vm(generator = generator, apps = FakeApps(mapOf(ShareApp.TikTok to "tiktok")))
        vm.share(figmaHit())
        vm.onAction(ShareHitAction.SelectPage(1))
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.TikTok))
            assertTrue(awaitItem() is ShareHitEvent.PrepareFailed)
            assertNull(vm.state.value.preparing)
            assertTrue(vm.state.value.sheet != null)
            // El usuario pasa a otro formato antes de tocar «Reintentar»: se repite el que falló.
            vm.onAction(ShareHitAction.SelectPage(0))
            vm.onAction(ShareHitAction.Retry)
            assertEquals(ShareHitEvent.Send(ShareHitMedia.Video(generator.file), ShareHitTarget.App("tiktok")), awaitItem())
        }
        assertEquals(listOf(ShareHitVideoFormat.CleanA, ShareHitVideoFormat.CleanA), generator.formats)
    }

    @Test
    fun `Reintentar sin un error antes o tras cerrar la hoja no hace nada`() = runTest(dispatcher) {
        val generator = FakeGenerator().apply { failures += IOException("Media3") }
        val vm = vm(generator = generator)
        vm.share(figmaHit())
        vm.onAction(ShareHitAction.Retry)
        runCurrent()
        assertTrue(generator.calls.isEmpty())
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.More))
            awaitItem()
        }
        vm.onAction(ShareHitAction.Close)
        vm.share(figmaHit())
        vm.onAction(ShareHitAction.Retry)
        runCurrent()
        assertEquals(1, generator.calls.size)
    }

    @Test
    fun `mientras se prepara un video los destinos no hacen nada`() = runTest(dispatcher) {
        val generator = FakeGenerator().apply { gate = CompletableDeferred() }
        val vm = vm(generator = generator)
        vm.share(figmaHit())
        vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.More))
        runCurrent()
        vm.onAction(ShareHitAction.SelectTab(ShareHitTab.Image))
        vm.events.test {
            vm.onAction(ShareHitAction.ShareTo(ShareHitDestination.Save))
            runCurrent()
            expectNoEvents()
        }
        assertEquals(1, generator.calls.size)
    }

    @Test
    fun `abrir la hoja limpia lo compartido hace mas de un dia`() = runTest(dispatcher) {
        val images = FakeImages()
        val vm = vm(images = images)
        vm.share(figmaHit())
        runCurrent()
        assertEquals(1, images.pruned)
        vm.onAction(ShareHitAction.Close)
        vm.share(812)
        runCurrent()
        assertEquals(2, images.pruned)
    }

    /** Lo de antes de la hoja: abrirla y pulsar «Más» con Épico. */
    private fun ShareHitViewModel.shareEpic(hit: HitDetail) {
        share(hit)
        onAction(ShareHitAction.ShareTo(ShareHitDestination.More))
    }

    private companion object {
        /** Los destinos que mandan el archivo a otra app (todos menos Guardar). */
        val SENDING = ShareHitDestination.entries - ShareHitDestination.Save
    }
}
