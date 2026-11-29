package com.hitbosss.presentation.feature.profile

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hitbosss.R
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.ExerciseProgress
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitStatusFilter
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Page
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.ProfileRepository
import com.hitbosss.presentation.feature.link.LinkProblem
import com.hitbosss.presentation.navigation.Routes
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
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
import java.io.IOException

/**
 * Perfil de otro competidor (profile.md PRF-06, 07, 08, 09; H13, H16, H17): por id con la cabecera de reserva del origen,
 * por nombre (el id de Hits y Progreso sale de la respuesta), `USER_NOT_FOUND` de la ficha, sus Hits o su progreso,
 * visor de la foto, opciones, compartir y copiar el enlace, y la denuncia (bien, errores, comentario y
 * `USER_SELF_REPORT` imposible desde la UI).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class OtherProfileViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val refresh = RefreshCoordinator()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val jorge = ProfileFixtures.user(isOwn = false, id = "uid-jorge").let {
        it.copy(ref = UserRef("uid-jorge", "Jorge_Ruiz", "https://cdn.test/jorge.jpg", "ES"))
    }

    private class FakeProfiles(
        var user: Result<UserSummary>,
        var hits: Result<Page<HitSummary>> = Result.success(Page(emptyList(), 0, 0, 50)),
        var progress: Result<List<ExerciseProgress>> = Result.success(ProfileFixtures.progressItems),
        var report: Result<Unit> = Result.success(Unit),
    ) : ProfileRepository {
        val userCalls = mutableListOf<String>()
        val usernameCalls = mutableListOf<String>()
        val hitsUserIds = mutableListOf<String>()
        val progressUserIds = mutableListOf<String>()
        val reports = mutableListOf<Triple<String, ReportReason, String?>>()
        val positionCalls = mutableListOf<Sport>()
        var reportGate: CompletableDeferred<Unit>? = null

        override suspend fun getUser(userId: String, unit: MeasureSystem?): Result<UserSummary> {
            userCalls += userId
            return user
        }

        override suspend fun getUserByUsername(username: String, unit: MeasureSystem?): Result<UserSummary> {
            usernameCalls += username
            return user
        }

        override suspend fun listUserHits(
            userId: String,
            sport: Sport?,
            status: HitStatusFilter,
            offset: Int,
            limit: Int,
            unit: MeasureSystem?,
        ): Result<Page<HitSummary>> {
            hitsUserIds += userId
            return hits
        }

        override suspend fun countUserHits(userId: String, sport: Sport?, status: HitStatusFilter): Result<Int> =
            hits.map { it.total }

        override suspend fun getUserProgress(userId: String, unit: MeasureSystem?): Result<List<ExerciseProgress>> {
            progressUserIds += userId
            return progress
        }

        override suspend fun reportUser(userId: String, reason: ReportReason, comment: String?): Result<Unit> {
            reports += Triple(userId, reason, comment)
            reportGate?.await()
            return report
        }

        override suspend fun getOwnOfficialPosition(sport: Sport): Result<Int?> {
            positionCalls += sport
            return Result.success(3)
        }

        override suspend fun listHiddenHits(offset: Int, limit: Int, unit: MeasureSystem?): Result<Page<HitSummary>> =
            Result.success(Page(emptyList(), 0, offset, limit))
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

    /** La ruta como la monta `openUserProfile` (ranking, Ver Hit) o el enlace (solo el nombre). */
    private fun viewModel(profiles: FakeProfiles, route: Routes.UserProfile) = ProfileViewModel(
        SavedStateHandle(
            listOfNotNull(
                route.userId?.let { Routes.UserProfile.USER_ID to it },
                route.username?.let { Routes.UserProfile.USERNAME to it },
                route.origin?.let { Routes.UserProfile.ORIGIN to it },
                route.profilePic?.let { Routes.UserProfile.PROFILE_PIC to it },
                route.countryCode?.let { Routes.UserProfile.COUNTRY_CODE to it },
                (Routes.UserProfile.FROM_LINK to true).takeIf { route.fromLink },
            ).toMap(),
        ),
        profiles,
        Session("uid-marcos"),
        refresh,
        context,
    )

    private val fromRanking = Routes.UserProfile(
        userId = "uid-jorge",
        username = "Jorge_Ruiz",
        origin = ProfileOrigin.Ranking.name,
        profilePic = "https://cdn.test/jorge.jpg",
        countryCode = "ES",
    )

    private fun httpError(code: Int, errorCode: String) = HttpException(
        Response.error<Any>(code, """{"error":"x","errorCode":"$errorCode"}""".toResponseBody("application/json".toMediaType())),
    )

    private fun ProfileViewModel.loadedUser(): UserSummary = (state.value.content as ProfileContent.Loaded).data.user

    // Carga

    @Test
    fun `por id pide su ficha, sin RK, con el origen y la cabecera de reserva desde el principio`() = runTest(dispatcher) {
        val profiles = FakeProfiles(Result.success(jorge))
        val vm = viewModel(profiles, fromRanking)

        val initial = vm.state.value
        assertFalse(initial.isOwn)
        assertTrue(initial.stacked)
        assertEquals(ProfileOrigin.Ranking, initial.origin)
        assertEquals(UserRef("uid-jorge", "Jorge_Ruiz", "https://cdn.test/jorge.jpg", "ES"), initial.shownUser)
        assertTrue(initial.canOpenOptions)
        advanceUntilIdle()

        assertEquals(listOf("uid-jorge"), profiles.userCalls)
        assertTrue(profiles.usernameCalls.isEmpty())
        assertTrue(profiles.positionCalls.isEmpty())
        assertEquals(jorge, vm.loadedUser())
        assertEquals("https://hitbosss.app/Jorge_Ruiz", vm.state.value.profileLink)
    }

    @Test
    fun `por nombre pide by-username tal cual y sus pestañas usan el id de la respuesta`() = runTest(dispatcher) {
        val profiles = FakeProfiles(Result.success(jorge))
        val vm = viewModel(profiles, Routes.UserProfile(username = "Jorge_Ruiz"))
        // Sin id todavía: ni los tres puntos (no se podría denunciar) ni petición de Hits.
        assertFalse(vm.state.value.canOpenOptions)
        assertNull(vm.state.value.origin)
        vm.onAction(ProfileAction.SelectTab(ProfileTab.Progress))
        advanceUntilIdle()

        assertEquals(listOf("Jorge_Ruiz"), profiles.usernameCalls)
        assertTrue(profiles.userCalls.isEmpty())
        assertEquals(listOf("uid-jorge"), profiles.progressUserIds)
        assertTrue(vm.state.value.progress is ProgressContent.Loaded)
        assertTrue(vm.state.value.canOpenOptions)

        vm.onAction(ProfileAction.SelectTab(ProfileTab.Hits))
        advanceUntilIdle()
        assertTrue(profiles.hitsUserIds.isNotEmpty())
        assertTrue(profiles.hitsUserIds.all { it == "uid-jorge" })

        // Recargar vuelve a pedir por id.
        vm.onAction(ProfileAction.Refresh)
        advanceUntilIdle()
        assertEquals(listOf("uid-jorge"), profiles.userCalls)
    }

    @Test
    fun `mi ficha abierta por nombre es la mía, sin tres puntos y con RK`() = runTest(dispatcher) {
        val profiles = FakeProfiles(Result.success(ProfileFixtures.user()))
        val vm = viewModel(profiles, Routes.UserProfile(username = "marcos_vidal"))
        advanceUntilIdle()

        assertTrue(vm.state.value.isOwn)
        assertFalse(vm.state.value.canOpenOptions)
        assertEquals(Sport.entries.toSet(), profiles.positionCalls.toSet())
    }

    @Test
    fun `USER_NOT_FOUND de la ficha deja el estado ya no existe, sin tres puntos`() = runTest(dispatcher) {
        listOf(fromRanking, Routes.UserProfile(username = "Jorge_Ruiz")).forEach { route ->
            val vm = viewModel(FakeProfiles(Result.failure(httpError(404, "USER_NOT_FOUND"))), route)
            advanceUntilIdle()

            assertEquals("$route", ProfileContent.NotFound, vm.state.value.content)
            assertFalse(vm.state.value.canOpenOptions)
            vm.onAction(ProfileAction.OpenOptions)
            assertNull(vm.state.value.sheet)
        }
    }

    @Test
    fun `USER_NOT_FOUND de sus Hits o su progreso tambien es ya no existe`() = runTest(dispatcher) {
        val profiles = FakeProfiles(Result.success(jorge), hits = Result.failure(httpError(404, "USER_NOT_FOUND")))
        val vm = viewModel(profiles, fromRanking)
        advanceUntilIdle()
        vm.onAction(ProfileAction.SelectTab(ProfileTab.Hits))
        advanceUntilIdle()
        assertEquals(ProfileContent.NotFound, vm.state.value.content)
        assertNull(vm.state.value.hits)

        val progress = FakeProfiles(Result.success(jorge), progress = Result.failure(httpError(404, "USER_NOT_FOUND")))
        val vm2 = viewModel(progress, fromRanking)
        advanceUntilIdle()
        vm2.onAction(ProfileAction.SelectTab(ProfileTab.Progress))
        advanceUntilIdle()
        assertEquals(ProfileContent.NotFound, vm2.state.value.content)
    }

    @Test
    fun `otro error deja el error con la cabecera de reserva y reintentar vuelve a pedir`() = runTest(dispatcher) {
        val profiles = FakeProfiles(Result.failure(httpError(500, "INTERNAL_ERROR")))
        val vm = viewModel(profiles, fromRanking)
        advanceUntilIdle()

        assertTrue(vm.state.value.content is ProfileContent.Error)
        assertEquals("Jorge_Ruiz", vm.state.value.shownUser?.username)
        // Con el id del origen, las opciones siguen a mano (PRF-06.4 dibuja los tres puntos).
        assertTrue(vm.state.value.canOpenOptions)

        profiles.user = Result.success(jorge)
        vm.onAction(ProfileAction.Retry)
        advanceUntilIdle()
        assertEquals(jorge, vm.loadedUser())
    }

    // Abierta por un enlace (F15.7, Perfil · Flujo 04)

    private val fromLink = Routes.UserProfile(username = "Jorge_Ruiz", fromLink = true)

    @Test
    fun `por enlace, USER_NOT_FOUND es Perfil no disponible y desde la app sigue siendo ya no existe`() = runTest(dispatcher) {
        val linked = viewModel(FakeProfiles(Result.failure(httpError(404, "USER_NOT_FOUND"))), fromLink)
        val inApp = viewModel(FakeProfiles(Result.failure(httpError(404, "USER_NOT_FOUND"))), fromRanking)
        assertNull(linked.state.value.linkProblem)
        advanceUntilIdle()

        assertEquals(LinkProblem.Unavailable, linked.state.value.linkProblem)
        assertEquals(ProfileContent.NotFound, inApp.state.value.content)
        assertNull(inApp.state.value.linkProblem)
    }

    @Test
    fun `por enlace, USER_NOT_FOUND de sus Hits tambien es Perfil no disponible`() = runTest(dispatcher) {
        val profiles = FakeProfiles(Result.success(jorge), hits = Result.failure(httpError(404, "USER_NOT_FOUND")))
        val vm = viewModel(profiles, fromLink)
        advanceUntilIdle()
        assertNull(vm.state.value.linkProblem)

        vm.onAction(ProfileAction.SelectTab(ProfileTab.Hits))
        advanceUntilIdle()
        assertEquals(LinkProblem.Unavailable, vm.state.value.linkProblem)
    }

    @Test
    fun `por enlace y sin conexion, Sin conexion y Reintentar vuelve a cargar el perfil`() = runTest(dispatcher) {
        val profiles = FakeProfiles(Result.failure(IOException("sin red")))
        val vm = viewModel(profiles, fromLink)
        advanceUntilIdle()
        assertEquals(LinkProblem.Offline, vm.state.value.linkProblem)

        profiles.user = Result.success(jorge)
        vm.onAction(ProfileAction.Retry)
        assertNull(vm.state.value.linkProblem)
        advanceUntilIdle()
        assertEquals(jorge, vm.loadedUser())
        assertNull(vm.state.value.linkProblem)
        assertEquals(listOf("Jorge_Ruiz", "Jorge_Ruiz"), profiles.usernameCalls)
    }

    @Test
    fun `por enlace, otro error es el de siempre y sin conexion desde la app tambien`() = runTest(dispatcher) {
        val server = viewModel(FakeProfiles(Result.failure(httpError(500, "INTERNAL_ERROR"))), fromLink)
        val offlineInApp = viewModel(FakeProfiles(Result.failure(IOException("sin red"))), fromRanking)
        advanceUntilIdle()

        assertTrue(server.state.value.content is ProfileContent.Error)
        assertNull(server.state.value.linkProblem)
        assertTrue((offlineInApp.state.value.content as ProfileContent.Error).error.offline)
        assertNull(offlineInApp.state.value.linkProblem)
    }

    @Test
    fun `por enlace la barra empieza fuera y vuelve con la ficha o con un error que no es del enlace`() = runTest(dispatcher) {
        val loaded = viewModel(FakeProfiles(Result.success(jorge)), fromLink)
        val server = viewModel(FakeProfiles(Result.failure(httpError(500, "INTERNAL_ERROR"))), fromLink)
        val offline = viewModel(FakeProfiles(Result.failure(IOException("sin red"))), fromLink)
        val inApp = viewModel(FakeProfiles(Result.success(jorge)), fromRanking)
        assertTrue(loaded.tabBarHidden.value)
        assertFalse(inApp.tabBarHidden.value)
        advanceUntilIdle()

        assertFalse(loaded.tabBarHidden.value)
        assertFalse(server.tabBarHidden.value)
        assertTrue(offline.tabBarHidden.value)
        assertFalse(inApp.tabBarHidden.value)
    }

    @Test
    fun `por enlace, sin conexion con el perfil ya a la vista no tapa nada`() = runTest(dispatcher) {
        val profiles = FakeProfiles(Result.success(jorge))
        val vm = viewModel(profiles, fromLink)
        advanceUntilIdle()

        profiles.user = Result.failure(IOException("sin red"))
        vm.onAction(ProfileAction.Refresh)
        advanceUntilIdle()
        assertEquals(jorge, vm.loadedUser())
        assertNull(vm.state.value.linkProblem)
    }

    // Visor de la foto

    @Test
    fun `la foto abre y cierra el visor y sin foto no abre nada`() = runTest(dispatcher) {
        val vm = viewModel(FakeProfiles(Result.success(jorge)), fromRanking)
        advanceUntilIdle()
        vm.onAction(ProfileAction.OpenPhoto)
        assertTrue(vm.state.value.photoOpen)
        assertEquals("https://cdn.test/jorge.jpg", vm.state.value.photoUrl)
        vm.onAction(ProfileAction.ClosePhoto)
        assertFalse(vm.state.value.photoOpen)

        val noPhoto = jorge.copy(ref = jorge.ref.copy(profilePic = null))
        val vm2 = viewModel(FakeProfiles(Result.success(noPhoto)), fromRanking.copy(profilePic = null))
        advanceUntilIdle()
        vm2.onAction(ProfileAction.OpenPhoto)
        assertFalse(vm2.state.value.photoOpen)
    }

    // Opciones y compartir

    @Test
    fun `opciones lleva a compartir, que comparte y copia el enlace exacto sin cerrar la hoja`() = runTest(dispatcher) {
        val vm = viewModel(FakeProfiles(Result.success(jorge)), fromRanking)
        advanceUntilIdle()

        vm.onAction(ProfileAction.OpenOptions)
        assertEquals(ProfileSheet.Options, vm.state.value.sheet)
        vm.onAction(ProfileAction.OpenShare)
        assertEquals(ProfileSheet.Share, vm.state.value.sheet)
        assertFalse(vm.state.value.linkCopied)

        vm.events.test {
            vm.onAction(ProfileAction.ShareLink)
            assertEquals(ProfileEvent.ShareLink("Jorge_Ruiz", "https://hitbosss.app/Jorge_Ruiz"), awaitItem())
            vm.onAction(ProfileAction.CopyLink)
            assertEquals(ProfileEvent.CopyLink("https://hitbosss.app/Jorge_Ruiz"), awaitItem())
        }
        assertTrue(vm.state.value.linkCopied)
        assertEquals(ProfileSheet.Share, vm.state.value.sheet)

        // Al volver a abrirla, el botón vuelve a «Copiar enlace».
        vm.onAction(ProfileAction.CloseSheet)
        assertNull(vm.state.value.sheet)
        vm.onAction(ProfileAction.OpenShare)
        assertFalse(vm.state.value.linkCopied)
    }

    // Denuncia

    @Test
    fun `denunciar manda el motivo al perfil, cierra la hoja y avisa`() = runTest(dispatcher) {
        val profiles = FakeProfiles(Result.success(jorge))
        val vm = viewModel(profiles, fromRanking)
        advanceUntilIdle()

        vm.onAction(ProfileAction.OpenOptions)
        vm.onAction(ProfileAction.OpenReport)
        assertEquals(ProfileSheet.Report, vm.state.value.sheet)
        assertNull(vm.state.value.report.reason)
        // Sin motivo no se envía (botón deshabilitado, Q28).
        vm.onAction(ProfileAction.SendReport)
        advanceUntilIdle()
        assertTrue(profiles.reports.isEmpty())

        vm.onAction(ProfileAction.SelectReportReason(ReportReason.Spam))
        vm.onAction(ProfileAction.ChangeReportComment("  no va  "))
        vm.events.test {
            val gate = CompletableDeferred<Unit>()
            profiles.reportGate = gate
            vm.onAction(ProfileAction.SendReport)
            advanceUntilIdle()
            assertTrue(vm.state.value.report.sending)
            // Mientras se envía no se cambia el motivo ni se repite.
            vm.onAction(ProfileAction.SelectReportReason(ReportReason.Other))
            vm.onAction(ProfileAction.SendReport)
            gate.complete(Unit)
            advanceUntilIdle()

            assertEquals(ProfileEvent.ReportSent, awaitItem())
        }
        // El comentario solo va con «Otro motivo».
        assertEquals(listOf(Triple("uid-jorge", ReportReason.Spam, null)), profiles.reports)
        assertNull(vm.state.value.sheet)
        assertNull(vm.state.value.report.reason)
    }

    @Test
    fun `con otro motivo el comentario va recortado y cortado en el maximo`() = runTest(dispatcher) {
        val profiles = FakeProfiles(Result.success(jorge))
        val vm = viewModel(profiles, fromRanking)
        advanceUntilIdle()
        vm.onAction(ProfileAction.OpenReport)
        vm.onAction(ProfileAction.SelectReportReason(ReportReason.Other))
        vm.onAction(ProfileAction.ChangeReportComment("x".repeat(ReportReason.COMMENT_MAX_LENGTH + 5)))
        assertEquals(ReportReason.COMMENT_MAX_LENGTH, vm.state.value.report.comment.length)
        vm.onAction(ProfileAction.ChangeReportComment("  Suplanta a otra persona  "))
        vm.onAction(ProfileAction.SendReport)
        advanceUntilIdle()

        assertEquals(listOf(Triple("uid-jorge", ReportReason.Other, "Suplanta a otra persona")), profiles.reports)
    }

    @Test
    fun `un error al denunciar deja la hoja abierta con el motivo y avisa con su texto`() = runTest(dispatcher) {
        val profiles = FakeProfiles(Result.success(jorge), report = Result.failure(httpError(400, "RANK_COMMENT_INVALID")))
        val vm = viewModel(profiles, fromRanking)
        advanceUntilIdle()
        vm.onAction(ProfileAction.OpenReport)
        vm.onAction(ProfileAction.SelectReportReason(ReportReason.Other))

        vm.events.test {
            vm.onAction(ProfileAction.SendReport)
            advanceUntilIdle()
            val error = (awaitItem() as ProfileEvent.ShowError).error
            assertEquals(context.getString(R.string.err_comment_invalid), error.message)
        }
        assertEquals(ProfileSheet.Report, vm.state.value.sheet)
        assertEquals(ReportReason.Other, vm.state.value.report.reason)
        assertFalse(vm.state.value.report.sending)

        // Sin red: el Toast de sin conexión y se puede reintentar.
        profiles.report = Result.failure(IOException("sin red"))
        vm.events.test {
            vm.onAction(ProfileAction.SendReport)
            advanceUntilIdle()
            assertTrue((awaitItem() as ProfileEvent.ShowError).error.offline)
        }
        assertEquals(2, profiles.reports.size)
    }

    @Test
    fun `USER_NOT_FOUND al denunciar cierra la hoja y deja ya no existe`() = runTest(dispatcher) {
        val profiles = FakeProfiles(Result.success(jorge), report = Result.failure(httpError(404, "USER_NOT_FOUND")))
        val vm = viewModel(profiles, fromRanking)
        advanceUntilIdle()
        vm.onAction(ProfileAction.OpenReport)
        vm.onAction(ProfileAction.SelectReportReason(ReportReason.Spam))
        vm.onAction(ProfileAction.SendReport)
        advanceUntilIdle()

        assertEquals(ProfileContent.NotFound, vm.state.value.content)
        assertNull(vm.state.value.sheet)
    }

    @Test
    fun `en tu propia ficha no hay opciones ni denuncia posible (USER_SELF_REPORT)`() = runTest(dispatcher) {
        val own = Routes.UserProfile(
            userId = "uid-marcos",
            username = "marcos_vidal",
            origin = ProfileOrigin.Hit.name,
        )
        val profiles = FakeProfiles(Result.success(ProfileFixtures.user()))
        val vm = viewModel(profiles, own)
        // Ya antes de cargar: el id de la ruta es el de la sesión. Apilada: con flecha atrás.
        assertTrue(vm.state.value.isOwn)
        assertTrue(vm.state.value.stacked)
        assertFalse(vm.state.value.canOpenOptions)
        advanceUntilIdle()

        listOf(ProfileAction.OpenOptions, ProfileAction.OpenReport, ProfileAction.OpenShare).forEach { action ->
            vm.onAction(action)
            assertNull("$action", vm.state.value.sheet)
        }
        vm.onAction(ProfileAction.SelectReportReason(ReportReason.Spam))
        vm.onAction(ProfileAction.SendReport)
        advanceUntilIdle()
        assertTrue(profiles.reports.isEmpty())
    }
}
