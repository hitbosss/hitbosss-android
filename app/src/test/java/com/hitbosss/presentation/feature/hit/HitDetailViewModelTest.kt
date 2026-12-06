package com.hitbosss.presentation.feature.hit

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.domain.model.CreateUserData
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitStatus
import com.hitbosss.domain.model.HitUser
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.LevelRange
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.OwnerBest
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.HitRepository
import com.hitbosss.domain.repository.UserRepository
import com.hitbosss.presentation.feature.link.LinkProblem
import com.hitbosss.presentation.feature.report.ReportFormState
import com.hitbosss.presentation.navigation.Routes
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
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
import retrofit2.HttpException
import retrofit2.Response
import java.io.File
import java.io.IOException

/**
 * Ver Hit (RNK-07.1, RNK-07.2, H14): carga de un HIT publicado, pendiente propio y oculto propio, `HIT_NOT_FOUND` y otros
 * errores, el umbral de su nivel con el género del dueño, Comprobar peso y la denuncia (motivo, envío, errores y que
 * en lo propio no se ofrece).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class HitDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeHits(var hit: Result<HitDetail>) : HitRepository {
        val gets = mutableListOf<Int>()

        /** Respuesta por id (las páginas del carrusel); sin entrada, [hit]. */
        val byId = mutableMapOf<Int, Result<HitDetail>>()
        val reports = mutableListOf<Pair<Int, ReportReason>>()
        val comments = mutableListOf<String?>()
        var report: Result<Unit> = Result.success(Unit)
        var reportGate: CompletableDeferred<Unit>? = null

        override suspend fun getHit(hitId: Int, unit: MeasureSystem?): Result<HitDetail> {
            gets += hitId
            return byId[hitId] ?: hit
        }

        override suspend fun reportHit(hitId: Int, reason: ReportReason, comment: String?): Result<Unit> {
            reports += hitId to reason
            comments += comment
            reportGate?.await()
            return report
        }

        override suspend fun getLastLoad(exercise: ExerciseId, unit: MeasureSystem?): Result<List<LoadPart>?> = error("no usado")
    }

    private class FakeUsers(var gender: Result<Gender?> = Result.success(Gender.Male)) : UserRepository {
        val genderCalls = mutableListOf<String>()

        override suspend fun getUserGender(userId: String): Result<Gender?> {
            genderCalls += userId
            return gender
        }

        override suspend fun getUser(userId: String, unit: MeasureSystem?): Result<UserSummary> = error("no usado")
        override suspend fun getPersonalInfo(userId: String): Result<PersonalInfo> = error("no usado")
        override suspend fun createUser(userId: String, data: CreateUserData): Result<Unit> = error("no usado")
        override suspend fun deleteAccount(userId: String): Result<Unit> = error("no usado")
        override suspend fun updateProfile(userId: String, fields: Map<String, String>, profilePic: File?, coverPic: File?):
            Result<Unit> = error("no usado")
    }

    private fun hit(
        hitId: Int = 812,
        exercise: ExerciseId = ExerciseId.Squat,
        ownerBests: List<Int> = emptyList(),
        isOwn: Boolean = false,
        status: HitStatus = HitStatus.Published,
        isHidden: Boolean = false,
        levelWeight: Level? = Level.Advanced,
        total: Weight = Weight(152.5, WeightUnit.Kg),
        ownerGender: Gender? = null,
    ) = HitDetail(
        hitId = hitId,
        status = status,
        user = HitUser(UserRef("u-marcos", "marcos_vidal", null, "ES"), hitsCount = 4, gender = ownerGender),
        sport = exercise.sport!!,
        exercise = exercise,
        position = if (status == HitStatus.Published) 16 else null,
        previousPosition = null,
        improvement = null,
        total = total,
        load = listOf(LoadPart(LoadType.Bar, Weight(20.0, total.unit)), LoadPart(LoadType.Plates, Weight(132.5, total.unit))),
        hitPoints = if (status == HitStatus.Published) 90.2 else null,
        levelWeight = if (status == HitStatus.Published) levelWeight else null,
        levelHitPoints = if (status == HitStatus.Published) levelWeight else null,
        videoUrl = if (status == HitStatus.Published) "https://cdn.test/v.mp4" else null,
        segments = Segments(2.0, 8.0, 11.0),
        performedAt = 1_700_000_000,
        publishedAt = if (status == HitStatus.Published) 1_700_000_400 else null,
        isOwn = isOwn,
        isHidden = isHidden,
        ownerBests = ownerBests.map { id -> BESTS_EXERCISES.getValue(id).let { OwnerBest(it.sport!!, it, id) } },
    )

    private fun httpError(code: Int, errorCode: String) = HttpException(
        Response.error<Any>(code, """{"error":"x","errorCode":"$errorCode"}""".toResponseBody("application/json".toMediaType())),
    )

    private fun viewModel(hits: FakeHits, users: FakeUsers = FakeUsers(), refresh: RefreshCoordinator = RefreshCoordinator()) =
        HitDetailViewModel(SavedStateHandle(mapOf("hitId" to 812)), hits, users, refresh, context)

    private val HitDetailViewModel.loaded get() = state.value.content as HitDetailContent.Loaded

    @Test
    fun `carga el HIT de la ruta y el umbral de su nivel con el genero del dueño`() = runTest(dispatcher) {
        val hits = FakeHits(Result.success(hit()))
        val users = FakeUsers(Result.success(Gender.Male))
        val vm = viewModel(hits, users)
        assertEquals(HitDetailContent.Loading, vm.state.value.content)

        advanceUntilIdle()

        assertEquals(listOf(812), hits.gets)
        assertEquals(listOf("u-marcos"), users.genderCalls)
        assertEquals(hit(), vm.loaded.hit)
        // Sentadilla hombre: Avanzado = 140–169 kg («Desde 140 kg» en el pie).
        assertEquals(LevelRange(Level.Advanced, 140, 169), vm.loaded.levelRange)
    }

    @Test
    fun `el umbral sale del genero del dueño, en la unidad del total, y sin genero con los de hombre`() = runTest(dispatcher) {
        val female = viewModel(FakeHits(Result.success(hit())), FakeUsers(Result.success(Gender.Female)))
        val noGender = viewModel(FakeHits(Result.success(hit(levelWeight = Level.Elite))), FakeUsers(Result.success(null)))
        val lbs = viewModel(FakeHits(Result.success(hit(total = Weight(336.2, WeightUnit.Lbs)))), FakeUsers(Result.success(Gender.Male)))
        advanceUntilIdle()

        // Mujer: Avanzado = 90–119 kg.
        assertEquals(LevelRange(Level.Advanced, 90, 119), female.loaded.levelRange)
        assertEquals(LevelRange(Level.Elite, 170, null), noGender.loaded.levelRange)
        // En lbs: floor(139 × 2,20462) + 1 = 307; floor(169 × 2,20462) = 372.
        assertEquals(LevelRange(Level.Advanced, 307, 372), lbs.loaded.levelRange)
    }

    @Test
    fun `con el genero en el HIT el umbral sale a la vez, sin pedir el perfil`() = runTest(dispatcher) {
        val users = FakeUsers(Result.success(Gender.Male))
        val vm = viewModel(FakeHits(Result.success(hit(ownerGender = Gender.Female))), users)
        advanceUntilIdle()

        assertTrue(users.genderCalls.isEmpty())
        // Mujer: Avanzado = 90–119 kg (el del HIT, no el Male del perfil).
        assertEquals(LevelRange(Level.Advanced, 90, 119), vm.loaded.levelRange)
    }

    @Test
    fun `sin el genero en el HIT se pide al perfil`() = runTest(dispatcher) {
        val users = FakeUsers(Result.success(Gender.Female))
        val vm = viewModel(FakeHits(Result.success(hit(ownerGender = null))), users)
        advanceUntilIdle()

        assertEquals(listOf("u-marcos"), users.genderCalls)
        assertEquals(LevelRange(Level.Advanced, 90, 119), vm.loaded.levelRange)
    }

    @Test
    fun `si no se puede leer el genero, el HIT se pinta igual sin umbral`() = runTest(dispatcher) {
        val vm = viewModel(FakeHits(Result.success(hit())), FakeUsers(Result.failure(IOException("sin red"))))
        advanceUntilIdle()

        assertEquals(hit(), vm.loaded.hit)
        assertNull(vm.loaded.levelRange)
    }

    @Test
    fun `HIT pendiente propio se pinta con lo que hay, sin pedir el genero ni ofrecer denunciar`() = runTest(dispatcher) {
        val users = FakeUsers()
        val vm = viewModel(FakeHits(Result.success(hit(isOwn = true, status = HitStatus.Pending))), users)
        advanceUntilIdle()

        assertEquals(HitStatus.Pending, vm.loaded.hit.status)
        assertNull(vm.loaded.hit.videoUrl)
        assertNull(vm.loaded.levelRange)
        assertTrue(users.genderCalls.isEmpty())
        vm.onAction(HitDetailAction.OpenReport)
        assertNull(vm.state.value.sheet)
        vm.onAction(HitDetailAction.OpenCheckWeight)
        assertEquals(HitDetailSheet.CheckWeight, vm.state.value.sheet)
    }

    @Test
    fun `HIT oculto propio se pinta y no se puede denunciar`() = runTest(dispatcher) {
        val hits = FakeHits(Result.success(hit(isOwn = true, isHidden = true)))
        val vm = viewModel(hits)
        advanceUntilIdle()

        assertTrue(vm.loaded.hit.isHidden)
        vm.onAction(HitDetailAction.OpenReport)
        vm.onAction(HitDetailAction.SelectReason(ReportReason.Spam))
        vm.onAction(HitDetailAction.SendReport)
        advanceUntilIdle()

        assertNull(vm.state.value.sheet)
        assertTrue(hits.reports.isEmpty())
    }

    @Test
    fun `HIT_NOT_FOUND avisa y al cerrar el aviso vuelve atras`() = runTest(dispatcher) {
        val vm = viewModel(FakeHits(Result.failure(httpError(404, "HIT_NOT_FOUND"))))
        vm.events.test {
            advanceUntilIdle()
            assertTrue(vm.state.value.notFound)

            vm.onAction(HitDetailAction.DismissNotFound)

            assertEquals(HitDetailEvent.Close, awaitItem())
            assertFalse(vm.state.value.notFound)
        }
    }

    // Abierto por un enlace (F15.7, Compartir · Flujo 18)

    private val linkHandle get() = SavedStateHandle(mapOf("hitId" to 812, Routes.HitDetail.FROM_LINK to true))

    /** F15.18: `hitbosss://hit/abc` llega con el id inválido; no se pide nada, ni al reintentar. */
    @Test
    fun `por enlace, un id que no vale es Hit no disponible sin pedirlo`() = runTest(dispatcher) {
        val hits = FakeHits(Result.success(hit()))
        val handle = SavedStateHandle(
            mapOf("hitId" to Routes.HitDetail.INVALID_HIT_ID, Routes.HitDetail.FROM_LINK to true),
        )
        val vm = carouselViewModel(hits, handle = handle)
        assertEquals(LinkProblem.Unavailable, vm.state.value.linkProblem)

        vm.onAction(HitDetailAction.Retry)
        advanceUntilIdle()

        assertTrue(hits.gets.isEmpty())
        assertEquals(LinkProblem.Unavailable, vm.state.value.linkProblem)
        assertFalse(vm.state.value.notFound)
    }

    @Test
    fun `por enlace, HIT_NOT_FOUND es Hit no disponible, sin el aviso ni volver atras`() = runTest(dispatcher) {
        val vm = carouselViewModel(FakeHits(Result.failure(httpError(404, "HIT_NOT_FOUND"))), handle = linkHandle)
        vm.events.test {
            assertNull(vm.state.value.linkProblem)
            advanceUntilIdle()

            assertEquals(LinkProblem.Unavailable, vm.state.value.linkProblem)
            assertFalse(vm.state.value.notFound)
            expectNoEvents()
        }
        // Desde la app, el de siempre.
        val inApp = viewModel(FakeHits(Result.failure(httpError(404, "HIT_NOT_FOUND"))))
        advanceUntilIdle()
        assertTrue(inApp.state.value.notFound)
        assertNull(inApp.state.value.linkProblem)
    }

    @Test
    fun `por enlace y sin conexion, Sin conexion y Reintentar vuelve a cargar el Hit`() = runTest(dispatcher) {
        val hits = FakeHits(Result.failure(IOException("sin red")))
        val vm = carouselViewModel(hits, handle = linkHandle)
        advanceUntilIdle()
        assertEquals(LinkProblem.Offline, vm.state.value.linkProblem)

        hits.hit = Result.success(hit())
        vm.onAction(HitDetailAction.Retry)
        assertNull(vm.state.value.linkProblem)
        advanceUntilIdle()
        assertEquals(hit(), vm.loaded.hit)
        assertNull(vm.state.value.linkProblem)
        assertEquals(listOf(812, 812), hits.gets)
    }

    @Test
    fun `por enlace, otro error es el de siempre y sin conexion desde la app tambien`() = runTest(dispatcher) {
        val server = carouselViewModel(FakeHits(Result.failure(httpError(500, "INTERNAL_ERROR"))), handle = linkHandle)
        val offlineInApp = viewModel(FakeHits(Result.failure(IOException("sin red"))))
        advanceUntilIdle()

        assertTrue(server.state.value.content is HitDetailContent.Error)
        assertNull(server.state.value.linkProblem)
        assertTrue((offlineInApp.state.value.content as HitDetailContent.Error).error.offline)
        assertNull(offlineInApp.state.value.linkProblem)
    }

    @Test
    fun `por enlace, un Hit ya visto nunca se tapa con Sin conexion a pantalla entera`() = runTest(dispatcher) {
        val hits = FakeHits(Result.success(hit()))
        val vm = carouselViewModel(hits, handle = linkHandle)
        advanceUntilIdle()
        assertFalse(vm.state.value.isCarousel)

        hits.hit = Result.failure(IOException("sin red"))
        vm.onAction(HitDetailAction.Retry)
        advanceUntilIdle()
        assertTrue((vm.state.value.content as HitDetailContent.Error).error.offline)
        assertNull(vm.state.value.linkProblem)
    }

    @Test
    fun `por enlace, ya abierto, un HIT que deja de existir avisa como siempre`() = runTest(dispatcher) {
        val hits = FakeHits(Result.success(hit()))
        val vm = carouselViewModel(hits, handle = linkHandle)
        advanceUntilIdle()

        hits.hit = Result.failure(httpError(404, "HIT_NOT_FOUND"))
        vm.onAction(HitDetailAction.Retry)
        advanceUntilIdle()
        assertTrue(vm.state.value.notFound)
        assertNull(vm.state.value.linkProblem)
    }

    @Test
    fun `por enlace, una vecina que no existe sale del carrusel sin Hit no disponible`() = runTest(dispatcher) {
        val hits = carouselHits()
        hits.byId[805] = Result.failure(httpError(404, "HIT_NOT_FOUND"))
        val vm = carouselViewModel(hits, handle = linkHandle)
        advanceUntilIdle()

        assertEquals(listOf(801, 812, 808, 809), vm.pageIds)
        assertNull(vm.state.value.linkProblem)
    }

    @Test
    fun `otro error deja el estado de error y Reintentar vuelve a cargar`() = runTest(dispatcher) {
        val hits = FakeHits(Result.failure(IOException("sin red")))
        val vm = viewModel(hits)
        advanceUntilIdle()

        val error = (vm.state.value.content as HitDetailContent.Error).error
        assertTrue(error.offline)
        assertFalse(vm.state.value.notFound)

        hits.hit = Result.success(hit())
        vm.onAction(HitDetailAction.Retry)
        assertEquals(HitDetailContent.Loading, vm.state.value.content)
        advanceUntilIdle()
        assertEquals(listOf(812, 812), hits.gets)
        assertEquals(hit(), vm.loaded.hit)
    }

    @Test
    fun `ver perfil abre la ficha del dueño con lo que trae el HIT y mientras carga no hace nada`() = runTest(dispatcher) {
        val vm = viewModel(FakeHits(Result.success(hit())))
        vm.events.test {
            vm.onAction(HitDetailAction.OpenProfile)
            advanceUntilIdle()
            expectNoEvents()

            vm.onAction(HitDetailAction.OpenProfile)
            assertEquals(HitDetailEvent.OpenProfile(UserRef("u-marcos", "marcos_vidal", null, "ES")), awaitItem())
        }
    }

    @Test
    fun `Comprobar peso abre y cierra su hoja`() = runTest(dispatcher) {
        val vm = viewModel(FakeHits(Result.success(hit())))
        vm.onAction(HitDetailAction.OpenCheckWeight)
        assertNull(vm.state.value.sheet) // aún cargando
        advanceUntilIdle()

        vm.onAction(HitDetailAction.OpenCheckWeight)
        assertEquals(HitDetailSheet.CheckWeight, vm.state.value.sheet)
        vm.onAction(HitDetailAction.CloseSheet)
        assertNull(vm.state.value.sheet)
    }

    @Test
    fun `denunciar un HIT ajeno manda el motivo elegido, cierra la hoja y avisa`() = runTest(dispatcher) {
        val hits = FakeHits(Result.success(hit()))
        val vm = viewModel(hits)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(HitDetailAction.OpenReport)
            assertEquals(HitDetailSheet.Report, vm.state.value.sheet)
            assertNull(vm.state.value.report.reason)
            // Sin motivo no se envía.
            vm.onAction(HitDetailAction.SendReport)
            advanceUntilIdle()
            assertTrue(hits.reports.isEmpty())

            hits.reportGate = CompletableDeferred()
            vm.onAction(HitDetailAction.SelectReason(ReportReason.OffensiveLanguage))
            vm.onAction(HitDetailAction.SendReport)
            runCurrent()
            assertTrue(vm.state.value.report.sending)
            // Mientras se envía no cambia el motivo ni se envía otra vez.
            vm.onAction(HitDetailAction.SelectReason(ReportReason.Spam))
            vm.onAction(HitDetailAction.SendReport)
            hits.reportGate!!.complete(Unit)
            advanceUntilIdle()

            assertEquals(listOf(812 to ReportReason.OffensiveLanguage), hits.reports)
            assertEquals(HitDetailEvent.ReportSent, awaitItem())
            assertNull(vm.state.value.sheet)
            assertEquals(ReportFormState(), vm.state.value.report)
        }
    }

    @Test
    fun `un error al denunciar deja la hoja abierta con el motivo y avisa con su texto`() = runTest(dispatcher) {
        val hits = FakeHits(Result.success(hit()))
        val vm = viewModel(hits)
        advanceUntilIdle()

        vm.events.test {
            vm.onAction(HitDetailAction.OpenReport)
            vm.onAction(HitDetailAction.SelectReason(ReportReason.Spam))
            hits.report = Result.failure(httpError(400, "RANK_COMMENT_INVALID"))
            vm.onAction(HitDetailAction.SendReport)
            advanceUntilIdle()

            val event = awaitItem() as HitDetailEvent.ShowError
            assertEquals(context.getString(R.string.err_comment_invalid), event.error.message)
            assertEquals(HitDetailSheet.Report, vm.state.value.sheet)
            assertEquals(ReportFormState(reason = ReportReason.Spam, sending = false), vm.state.value.report)

            hits.report = Result.failure(httpError(404, "HIT_NOT_FOUND"))
            vm.onAction(HitDetailAction.SendReport)
            advanceUntilIdle()
            assertEquals(context.getString(R.string.err_not_found), (awaitItem() as HitDetailEvent.ShowError).error.message)

            hits.report = Result.failure(IOException("sin red"))
            vm.onAction(HitDetailAction.SendReport)
            advanceUntilIdle()
            assertTrue((awaitItem() as HitDetailEvent.ShowError).error.offline)
        }
    }

    @Test
    fun `reabrir la denuncia empieza sin motivo`() = runTest(dispatcher) {
        val vm = viewModel(FakeHits(Result.success(hit())))
        advanceUntilIdle()

        vm.onAction(HitDetailAction.OpenReport)
        vm.onAction(HitDetailAction.SelectReason(ReportReason.Other))
        vm.onAction(HitDetailAction.ChangeReportComment("Vídeo de otra persona"))
        vm.onAction(HitDetailAction.CloseSheet)
        vm.onAction(HitDetailAction.OpenReport)

        assertNull(vm.state.value.report.reason)
        assertEquals("", vm.state.value.report.comment)
    }

    @Test
    fun `con otro motivo el comentario se envia sin espacios en los extremos`() = runTest(dispatcher) {
        val hits = FakeHits(Result.success(hit()))
        val vm = viewModel(hits)
        advanceUntilIdle()

        vm.onAction(HitDetailAction.OpenReport)
        vm.onAction(HitDetailAction.SelectReason(ReportReason.Other))
        vm.onAction(HitDetailAction.ChangeReportComment("  Vídeo de otra persona \n"))
        vm.onAction(HitDetailAction.SendReport)
        advanceUntilIdle()

        assertEquals(listOf(812 to ReportReason.Other), hits.reports)
        assertEquals(listOf<String?>("Vídeo de otra persona"), hits.comments)
    }

    @Test
    fun `sin texto o con otro motivo distinto de otro no se envia comentario`() = runTest(dispatcher) {
        val hits = FakeHits(Result.success(hit()))
        val vm = viewModel(hits)
        advanceUntilIdle()

        // «Otro motivo» con solo espacios: sin comentario.
        vm.onAction(HitDetailAction.OpenReport)
        vm.onAction(HitDetailAction.SelectReason(ReportReason.Other))
        vm.onAction(HitDetailAction.ChangeReportComment("   "))
        vm.onAction(HitDetailAction.SendReport)
        advanceUntilIdle()

        // Escrito con «Otro motivo» y cambiado luego a Spam: el texto se queda en la hoja, pero no se envía.
        vm.onAction(HitDetailAction.OpenReport)
        vm.onAction(HitDetailAction.SelectReason(ReportReason.Other))
        vm.onAction(HitDetailAction.ChangeReportComment("Vídeo de otra persona"))
        vm.onAction(HitDetailAction.SelectReason(ReportReason.Spam))
        assertEquals("Vídeo de otra persona", vm.state.value.report.comment)
        vm.onAction(HitDetailAction.SendReport)
        advanceUntilIdle()

        assertEquals(listOf(812 to ReportReason.Other, 812 to ReportReason.Spam), hits.reports)
        assertEquals(listOf<String?>(null, null), hits.comments)
    }

    @Test
    fun `el comentario se corta en el maximo del API y no cambia mientras se envia`() = runTest(dispatcher) {
        val hits = FakeHits(Result.success(hit()))
        val vm = viewModel(hits)
        advanceUntilIdle()

        vm.onAction(HitDetailAction.OpenReport)
        vm.onAction(HitDetailAction.SelectReason(ReportReason.Other))
        vm.onAction(HitDetailAction.ChangeReportComment("x".repeat(1001)))
        assertEquals(1000, vm.state.value.report.comment.length)

        hits.reportGate = CompletableDeferred()
        vm.onAction(HitDetailAction.SendReport)
        runCurrent()
        vm.onAction(HitDetailAction.ChangeReportComment("otro"))
        assertEquals("x".repeat(1000), vm.state.value.report.comment)
        hits.reportGate!!.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf<String?>("x".repeat(1000)), hits.comments)
    }

    // ── Gestionar tu Hit (F6.4, B5) ────────────────────────────────────────────────────────────────────────────

    @Test
    fun `el menu de gestion solo se ofrece en tu Hit publicado`() {
        assertTrue(hit(isOwn = true).canManage)
        assertTrue(hit(isOwn = true, isHidden = true).canManage)
        assertFalse(hit(isOwn = true, status = HitStatus.Pending).canManage)
        assertFalse(hit(isOwn = false).canManage)
    }

    @Test
    fun `si cambia este HIT se recarga en silencio sin Skeleton y sin volver a pedir el umbral`() = runTest(dispatcher) {
        val hits = FakeHits(Result.success(hit(isOwn = true)))
        val users = FakeUsers()
        val refresh = RefreshCoordinator()
        val vm = viewModel(hits, users, refresh)
        advanceUntilIdle()

        hits.hit = Result.success(hit(isOwn = true, isHidden = true))
        refresh.onHitChanged(812)
        runCurrent()
        // Mientras llega, se sigue viendo el que había (sin Skeleton).
        assertTrue(vm.state.value.content is HitDetailContent.Loaded)
        advanceUntilIdle()

        assertEquals(listOf(812, 812), hits.gets)
        assertTrue(vm.loaded.hit.isHidden)
        assertEquals(LevelRange(Level.Advanced, 140, 169), vm.loaded.levelRange)
        assertEquals(1, users.genderCalls.size)
    }

    @Test
    fun `el cambio de otro HIT no recarga este`() = runTest(dispatcher) {
        val hits = FakeHits(Result.success(hit(isOwn = true)))
        val refresh = RefreshCoordinator()
        viewModel(hits, refresh = refresh)
        advanceUntilIdle()

        refresh.onHitChanged(9)
        advanceUntilIdle()

        assertEquals(listOf(812), hits.gets)
    }

    @Test
    fun `una recarga silenciosa que falla deja el HIT a la vista y HIT_NOT_FOUND avisa`() = runTest(dispatcher) {
        val hits = FakeHits(Result.success(hit(isOwn = true)))
        val refresh = RefreshCoordinator()
        val vm = viewModel(hits, refresh = refresh)
        advanceUntilIdle()

        hits.hit = Result.failure(IOException("sin red"))
        refresh.onHitChanged(812)
        advanceUntilIdle()
        assertEquals(hit(isOwn = true), vm.loaded.hit)
        assertFalse(vm.state.value.notFound)

        hits.hit = Result.failure(httpError(404, "HIT_NOT_FOUND"))
        vm.onAction(HitDetailAction.OpenCheckWeight)
        refresh.onHitChanged(812)
        advanceUntilIdle()
        assertTrue(vm.state.value.notFound)
        assertNull(vm.state.value.sheet)
    }

    // ── Carrusel de los Hits que cuentan del dueño (F13.2) ─────────────────────────────────────────────────────

    /** Marcos con cinco Hits que cuentan; se abre la Sentadilla (812), la tercera. */
    private fun carouselHits(opened: Int = 812, bests: List<Int> = BESTS): FakeHits {
        val hits = FakeHits(Result.success(hit(ownerBests = bests)))
        BESTS.forEach { id -> hits.byId[id] = Result.success(hit(hitId = id, exercise = BESTS_EXERCISES.getValue(id), ownerBests = bests)) }
        hits.hit = hits.byId.getValue(opened)
        return hits
    }

    private fun carouselViewModel(
        hits: FakeHits,
        users: FakeUsers = FakeUsers(),
        refresh: RefreshCoordinator = RefreshCoordinator(),
        handle: SavedStateHandle = SavedStateHandle(mapOf("hitId" to 812)),
    ) = HitDetailViewModel(handle, hits, users, refresh, context)

    private val HitDetailViewModel.pageIds get() = state.value.pages.map { it.hitId }
    private val HitDetailViewModel.visibleHit get() = (state.value.content as HitDetailContent.Loaded).hit

    @Test
    fun `abre el carrusel en el orden de ownerBests, en la pagina del HIT abierto, y pide solo sus vecinas`() = runTest(dispatcher) {
        val hits = carouselHits()
        val vm = carouselViewModel(hits)
        // Antes de la respuesta, solo el abierto (sin carrusel).
        assertFalse(vm.state.value.isCarousel)
        runCurrent()

        assertEquals(BESTS, vm.pageIds)
        assertEquals(2, vm.state.value.currentPage)
        assertEquals(812, vm.visibleHit.hitId)
        advanceUntilIdle()
        // El abierto y las dos que asoman; las demás, al llegar.
        assertEquals(listOf(812, 805, 808), hits.gets)
        assertEquals(HitDetailContent.Loading, vm.state.value.pages[0].content)
        assertEquals(HitDetailContent.Loading, vm.state.value.pages[4].content)
    }

    @Test
    fun `al deslizar cada HIT se pide una sola vez, el de la pagina y su vecina, nunca todos`() = runTest(dispatcher) {
        val hits = carouselHits()
        val vm = carouselViewModel(hits)
        advanceUntilIdle()

        vm.onAction(HitDetailAction.PageChanged(3))
        advanceUntilIdle()
        assertEquals(listOf(812, 805, 808, 809), hits.gets)
        assertEquals(808, vm.visibleHit.hitId)

        vm.onAction(HitDetailAction.PageChanged(4))
        vm.onAction(HitDetailAction.PageChanged(3))
        vm.onAction(HitDetailAction.PageChanged(2))
        advanceUntilIdle()
        // Volver a lo ya visto no pide nada.
        assertEquals(listOf(812, 805, 808, 809), hits.gets)

        vm.onAction(HitDetailAction.PageChanged(1))
        advanceUntilIdle()
        assertEquals(listOf(812, 805, 808, 809, 801), hits.gets)
        // La misma página o una fuera de rango no hacen nada.
        vm.onAction(HitDetailAction.PageChanged(1))
        vm.onAction(HitDetailAction.PageChanged(7))
        advanceUntilIdle()
        assertEquals(5, hits.gets.size)
        assertEquals(1, vm.state.value.currentPage)
    }

    @Test
    fun `con un solo HIT que cuenta o ninguno no hay carrusel`() = runTest(dispatcher) {
        val one = FakeHits(Result.success(hit(ownerBests = listOf(812))))
        val none = FakeHits(Result.success(hit(ownerBests = emptyList())))
        val vmOne = carouselViewModel(one)
        val vmNone = carouselViewModel(none)
        advanceUntilIdle()

        assertFalse(vmOne.state.value.isCarousel)
        assertFalse(vmNone.state.value.isCarousel)
        assertEquals(listOf(812), one.gets)
        assertEquals(listOf(812), none.gets)
    }

    @Test
    fun `el video y las acciones son del HIT de la pagina visible`() = runTest(dispatcher) {
        val hits = carouselHits()
        hits.byId[808] = Result.success(hit(hitId = 808, exercise = ExerciseId.Deadlift).copy(videoUrl = "https://cdn.test/808.mp4"))
        hits.byId[809] = Result.failure(IOException("sin red"))
        val vm = carouselViewModel(hits)
        advanceUntilIdle()
        assertEquals("https://cdn.test/v.mp4", vm.visibleHit.videoUrl)

        vm.onAction(HitDetailAction.PageChanged(3))
        // La vecina ya estaba: se ve al momento, con su vídeo.
        assertEquals("https://cdn.test/808.mp4", vm.visibleHit.videoUrl)

        vm.events.test {
            vm.onAction(HitDetailAction.OpenProfile)
            assertEquals(HitDetailEvent.OpenProfile(UserRef("u-marcos", "marcos_vidal", null, "ES")), awaitItem())
            vm.onAction(HitDetailAction.OpenReport)
            vm.onAction(HitDetailAction.SelectReason(ReportReason.Spam))
            vm.onAction(HitDetailAction.SendReport)
            advanceUntilIdle()
            assertEquals(HitDetailEvent.ReportSent, awaitItem())
            assertEquals(listOf(808 to ReportReason.Spam), hits.reports)
        }

        // En una página que no ha cargado no hay acciones.
        vm.onAction(HitDetailAction.PageChanged(4))
        hits.byId[809] = Result.failure(IOException("sin red"))
        advanceUntilIdle()
        vm.onAction(HitDetailAction.OpenCheckWeight)
        assertNull(vm.state.value.sheet)
    }

    @Test
    fun `cambiar de pagina cierra la hoja abierta`() = runTest(dispatcher) {
        val vm = carouselViewModel(carouselHits())
        advanceUntilIdle()

        vm.onAction(HitDetailAction.OpenReport)
        vm.onAction(HitDetailAction.SelectReason(ReportReason.Spam))
        vm.onAction(HitDetailAction.PageChanged(1))

        assertNull(vm.state.value.sheet)
        assertEquals(ReportFormState(), vm.state.value.report)
    }

    @Test
    fun `el genero del dueño se pide una vez para todas las paginas`() = runTest(dispatcher) {
        val users = FakeUsers(Result.success(Gender.Male))
        val vm = carouselViewModel(carouselHits(), users)
        advanceUntilIdle()
        vm.onAction(HitDetailAction.PageChanged(3))
        vm.onAction(HitDetailAction.PageChanged(4))
        advanceUntilIdle()

        assertEquals(listOf("u-marcos"), users.genderCalls)
        // Hombre, Avanzado: Sentadilla 140–169 kg, Peso muerto 170–209 kg.
        val ranges = vm.state.value.pages.associate { it.hitId to (it.content as? HitDetailContent.Loaded)?.levelRange }
        assertEquals(LevelRange(Level.Advanced, 140, 169), ranges[812])
        assertTrue(ranges.filterKeys { it != 801 }.values.all { it?.level == Level.Advanced })
    }

    @Test
    fun `una vecina que falla queda con su error y al llegar a ella se vuelve a pedir`() = runTest(dispatcher) {
        val hits = carouselHits()
        hits.byId[808] = Result.failure(IOException("sin red"))
        val vm = carouselViewModel(hits)
        advanceUntilIdle()
        assertTrue(vm.state.value.pages[3].content is HitDetailContent.Error)

        hits.byId[808] = Result.success(hit(hitId = 808, exercise = ExerciseId.Deadlift))
        vm.onAction(HitDetailAction.PageChanged(3))
        assertEquals(HitDetailContent.Loading, vm.state.value.content)
        advanceUntilIdle()

        assertEquals(808, vm.visibleHit.hitId)
        assertEquals(listOf(812, 805, 808, 808, 809), hits.gets)
    }

    @Test
    fun `si cambia un HIT cargado del carrusel se recarga solo ese, en silencio`() = runTest(dispatcher) {
        val hits = carouselHits()
        val refresh = RefreshCoordinator()
        val vm = carouselViewModel(hits, refresh = refresh)
        advanceUntilIdle()

        refresh.onHitChanged(805)
        refresh.onHitChanged(809) // aún sin pedir: nada
        advanceUntilIdle()

        assertEquals(listOf(812, 805, 808, 805), hits.gets)
        assertEquals(BESTS, vm.pageIds)
    }

    @Test
    fun `las recargas no rehacen el carrusel aunque cambien los ownerBests`() = runTest(dispatcher) {
        val hits = carouselHits()
        val refresh = RefreshCoordinator()
        val vm = carouselViewModel(hits, refresh = refresh)
        advanceUntilIdle()

        hits.byId[812] = Result.success(hit(ownerBests = listOf(812)))
        refresh.onHitChanged(812)
        advanceUntilIdle()

        assertEquals(BESTS, vm.pageIds)
        assertEquals(2, vm.state.value.currentPage)
    }

    // ── F13.fix-1 ─────────────────────────────────────────────────────────────────────────────────────────────

    @Test
    fun `el HIT abierto fuera de ownerBests ocupa la pagina de su ejercicio`() = runTest(dispatcher) {
        // Oculto propio, superado o pendiente propio: no está entre los que cuentan.
        listOf(
            hit(hitId = 812, isOwn = true, isHidden = true, ownerBests = listOf(801, 805, 820, 808)),
            hit(hitId = 812, ownerBests = listOf(801, 805, 820, 808)),
            hit(hitId = 812, isOwn = true, status = HitStatus.Pending, ownerBests = listOf(801, 805, 820, 808)),
        ).forEach { opened ->
            val hits = FakeHits(Result.success(opened))
            val vm = carouselViewModel(hits)
            advanceUntilIdle()

            // 820 es la Sentadilla que cuenta: la sustituye el abierto, en su sitio.
            assertEquals(listOf(801, 805, 812, 808), vm.pageIds)
            assertEquals(2, vm.state.value.currentPage)
            assertEquals(opened, vm.visibleHit)
            assertEquals(listOf(812, 805, 808), hits.gets)
        }
    }

    @Test
    fun `si su ejercicio no tiene pagina el abierto va en el orden de los ejercicios`() {
        // Sentadilla (812) sin página, con Press de banca (805) y Peso muerto (808): delante de los dos.
        assertEquals(listOf(812, 805, 808), carouselIds(hit(ownerBests = listOf(805, 808))))
        // Arrancada (809, crossfit) va detrás de los de powerlifting.
        assertEquals(listOf(805, 808, 809), carouselIds(hit(hitId = 809, exercise = ExerciseId.Snatch, ownerBests = listOf(805, 808))))
        // Solo: sin carrusel.
        assertEquals(listOf(812), carouselIds(hit(ownerBests = emptyList())))
    }

    @Test
    fun `HIT_NOT_FOUND de una vecina la quita del carrusel sin cerrar Ver Hit`() = runTest(dispatcher) {
        val hits = carouselHits()
        hits.byId[805] = Result.failure(httpError(404, "HIT_NOT_FOUND"))
        val vm = carouselViewModel(hits)
        advanceUntilIdle()

        assertFalse(vm.state.value.notFound)
        assertEquals(listOf(801, 812, 808, 809), vm.pageIds)
        // La visible sigue siendo la abierta (ahora en la 1) y su nueva vecina se pide.
        assertEquals(1, vm.state.value.currentPage)
        assertEquals(812, vm.visibleHit.hitId)
        assertEquals(listOf(812, 805, 808, 801), hits.gets)
    }

    @Test
    fun `HIT_NOT_FOUND de la visible la quita y se queda la siguiente, o la anterior si era la ultima`() = runTest(dispatcher) {
        val hits = carouselHits()
        val vm = carouselViewModel(hits)
        advanceUntilIdle()
        vm.onAction(HitDetailAction.PageChanged(4))
        advanceUntilIdle()
        vm.onAction(HitDetailAction.OpenReport)

        hits.byId[809] = Result.failure(httpError(404, "HIT_NOT_FOUND"))
        vm.onAction(HitDetailAction.Retry)
        advanceUntilIdle()

        assertEquals(listOf(801, 805, 812, 808), vm.pageIds)
        assertEquals(3, vm.state.value.currentPage)
        assertEquals(808, vm.visibleHit.hitId)
        assertNull(vm.state.value.sheet)
        assertFalse(vm.state.value.notFound)
    }

    @Test
    fun `solo se avisa de que no existe cuando no queda ninguna pagina`() = runTest(dispatcher) {
        val hits = FakeHits(Result.success(hit(ownerBests = listOf(805, 812))))
        hits.byId[805] = Result.failure(httpError(404, "HIT_NOT_FOUND"))
        val refresh = RefreshCoordinator()
        val vm = carouselViewModel(hits, refresh = refresh)
        advanceUntilIdle()
        assertEquals(listOf(812), vm.pageIds)
        assertFalse(vm.state.value.notFound)

        hits.hit = Result.failure(httpError(404, "HIT_NOT_FOUND"))
        refresh.onHitChanged(812)
        advanceUntilIdle()

        assertTrue(vm.state.value.notFound)
        // La última se queda debajo del aviso.
        assertEquals(listOf(812), vm.pageIds)
    }

    @Test
    fun `el HIT visible se guarda en el SavedStateHandle y tras matar el proceso se vuelve a el`() = runTest(dispatcher) {
        val handle = SavedStateHandle(mapOf("hitId" to 812))
        val vm = carouselViewModel(carouselHits(), handle = handle)
        advanceUntilIdle()
        assertEquals(812, handle.get<Int>(VISIBLE_HIT_ID))

        vm.onAction(HitDetailAction.PageChanged(3))
        assertEquals(808, handle.get<Int>(VISIBLE_HIT_ID))

        val hits = carouselHits()
        val restored = carouselViewModel(hits, handle = handle)
        advanceUntilIdle()
        assertEquals(3, restored.state.value.currentPage)
        assertEquals(808, restored.visibleHit.hitId)
        // El abierto, la visible guardada y su vecina sin pedir.
        assertEquals(listOf(812, 808, 809), hits.gets)
    }

    @Test
    fun `al cambiar el sistema de medida se recargan en silencio las paginas cargadas, con su umbral en la unidad nueva`() =
        runTest(dispatcher) {
            val hits = carouselHits()
            val refresh = RefreshCoordinator()
            val vm = carouselViewModel(hits, refresh = refresh)
            advanceUntilIdle()
            assertEquals(listOf(812, 805, 808), hits.gets)

            hits.byId[812] = Result.success(hit(ownerBests = BESTS, total = Weight(336.2, WeightUnit.Lbs)))
            refresh.onUnitsChanged()
            runCurrent()
            // Sin Skeleton mientras llega.
            assertTrue(vm.state.value.content is HitDetailContent.Loaded)
            advanceUntilIdle()

            assertEquals(listOf(812, 805, 808, 812, 805, 808).sorted(), hits.gets.sorted())
            assertEquals(WeightUnit.Lbs, vm.visibleHit.total.unit)
            // Avanzado en lbs: 307–372 (no el 140–169 de antes).
            assertEquals(LevelRange(Level.Advanced, 307, 372), (vm.state.value.content as HitDetailContent.Loaded).levelRange)
            assertEquals(BESTS, vm.pageIds)
        }

    private companion object {
        /** Los HITs que cuentan de Marcos, en el orden de su perfil. */
        val BESTS = listOf(801, 805, 812, 808, 809)
        val BESTS_EXERCISES = mapOf(
            801 to ExerciseId.SumoDeadlift,
            805 to ExerciseId.BenchPress,
            812 to ExerciseId.Squat,
            808 to ExerciseId.Deadlift,
            809 to ExerciseId.Snatch,
            820 to ExerciseId.Squat,
        )
    }
}
