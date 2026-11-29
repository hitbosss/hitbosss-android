package com.hitbosss.presentation.feature.profile

import android.content.Context
import android.net.Uri
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.media.ImageExporter
import com.hitbosss.core.media.PngImage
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
import com.hitbosss.domain.model.Tutorial
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.ProfileRepository
import com.hitbosss.domain.repository.TutorialRepository
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.hit.OwnHitActionsViewModel
import com.hitbosss.presentation.feature.tutorial.TutorialViewModel
import com.hitbosss.presentation.navigation.Routes
import kotlinx.coroutines.CompletableDeferred
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import retrofit2.HttpException
import retrofit2.Response
import java.io.File
import java.io.IOException

/**
 * `ProfileRoute` con `onTabBarHidden` (F15.7, F15.fix-1): la ficha abierta por un enlace pide ir sin barra desde el
 * primer momento y no la vuelve a pedir mientras carga (ni al abrirse ni al «Reintentar» de «Sin conexión»); solo la
 * devuelve cuando la ficha se ve. Desde la app, siempre con barra.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class ProfileRouteTabBarTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val profiles = GatedProfiles()
    private val calls = mutableListOf<Boolean>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(context))

    @After
    fun resetCoil() = Coil.reset()

    private fun show(route: Routes.UserProfile) {
        val handle = SavedStateHandle(
            listOfNotNull(
                route.userId?.let { Routes.UserProfile.USER_ID to it },
                route.username?.let { Routes.UserProfile.USERNAME to it },
                (Routes.UserProfile.FROM_LINK to true).takeIf { route.fromLink },
            ).toMap(),
        )
        val refresh = RefreshCoordinator()
        val viewModel = ProfileViewModel(handle, profiles, Session, refresh, context)
        val ownHits = OwnHitActionsViewModel(profiles, refresh, context)
        val card = ProfileCardViewModel(NoImages)
        val tutorial = TutorialViewModel(AllSeen, SavedStateHandle())
        compose.setContent {
            HbTheme {
                CompositionLocalProvider(LocalHbToastHostState provides remember { SnackbarHostState() }) {
                    ProfileRoute(
                        onEditProfile = {},
                        onOpenSettings = {},
                        onBack = {},
                        onOpenHit = {},
                        onEditHitStart = {},
                        onTabBarHidden = { calls += it },
                        viewModel = viewModel,
                        ownHitActions = ownHits,
                        profileCard = card,
                        tutorial = tutorial,
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    private fun answer(result: Result<UserSummary>) {
        profiles.pending.removeFirst().complete(result)
        compose.waitForIdle()
    }

    @Test
    fun `por enlace la barra no sale ni al cargar ni al Reintentar sin conexion y vuelve con la ficha`() {
        show(Routes.UserProfile(username = "Jorge_Ruiz", fromLink = true))
        // Cargando: sin barra desde el principio.
        assertEquals(listOf(true), calls)

        answer(Result.failure(IOException("sin red")))
        compose.onNodeWithText("Sin conexión", ignoreCase = true).assertExists()
        assertEquals(listOf(true), calls)

        compose.onNodeWithText("Reintentar", ignoreCase = true).performClick()
        compose.waitForIdle()
        // Vuelve a cargar desde «Sin conexión»: la barra sigue fuera.
        assertEquals(listOf(true), calls)

        answer(Result.success(jorge))
        compose.onNodeWithText("Sin conexión", ignoreCase = true).assertDoesNotExist()
        assertEquals(listOf(true, false), calls)
    }

    @Test
    fun `por enlace con Perfil no disponible la barra no llega a salir`() {
        show(Routes.UserProfile(username = "Jorge_Ruiz", fromLink = true))
        answer(Result.failure(httpError(404, "USER_NOT_FOUND")))
        compose.onNodeWithText("Perfil no disponible", ignoreCase = true).assertExists()
        assertEquals(listOf(true), calls)
    }

    @Test
    fun `desde la app la ficha va con barra tambien mientras carga`() {
        show(Routes.UserProfile(userId = "uid-jorge", username = "Jorge_Ruiz"))
        assertEquals(listOf(false), calls)
        answer(Result.success(jorge))
        assertEquals(listOf(false), calls)
    }

    private val jorge = ProfileFixtures.user(isOwn = false, id = "uid-jorge").let {
        it.copy(ref = UserRef("uid-jorge", "Jorge_Ruiz", null, "ES"))
    }

    private fun httpError(code: Int, errorCode: String) = HttpException(
        Response.error<Any>(code, """{"error":"x","errorCode":"$errorCode"}""".toResponseBody("application/json".toMediaType())),
    )

    /** La ficha contesta cuando el test quiere ([pending], una por carga); Hits y progreso, vacíos. */
    private class GatedProfiles : ProfileRepository {
        val pending = ArrayDeque<CompletableDeferred<Result<UserSummary>>>()

        private suspend fun next(): Result<UserSummary> = CompletableDeferred<Result<UserSummary>>().also { pending += it }.await()

        override suspend fun getUser(userId: String, unit: MeasureSystem?) = next()
        override suspend fun getUserByUsername(username: String, unit: MeasureSystem?) = next()
        override suspend fun listUserHits(
            userId: String,
            sport: Sport?,
            status: HitStatusFilter,
            offset: Int,
            limit: Int,
            unit: MeasureSystem?,
        ): Result<Page<HitSummary>> = Result.success(Page(emptyList(), 0, offset, limit))
        override suspend fun countUserHits(userId: String, sport: Sport?, status: HitStatusFilter): Result<Int> = Result.success(0)
        override suspend fun getUserProgress(userId: String, unit: MeasureSystem?): Result<List<ExerciseProgress>> =
            Result.success(emptyList())
        override suspend fun reportUser(userId: String, reason: ReportReason, comment: String?): Result<Unit> = error("no usado")
        override suspend fun getOwnOfficialPosition(sport: Sport): Result<Int?> = Result.success(null)
        override suspend fun listHiddenHits(offset: Int, limit: Int, unit: MeasureSystem?): Result<Page<HitSummary>> =
            Result.success(Page(emptyList(), 0, offset, limit))
        override suspend fun setHitVisibility(hitId: Int, hidden: Boolean): Result<Boolean> = error("no usado")
        override suspend fun editHit(hitId: Int, segments: Segments, unit: MeasureSystem?): Result<HitDetail> = error("no usado")
        override suspend fun deleteHit(hitId: Int): Result<Unit> = error("no usado")
    }

    private object Session : AuthRepository {
        override fun currentUser() = AuthUser("uid-marcos", null, null, null)
        override suspend fun signInWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no usado")
        override suspend fun sendPasswordReset(email: String) = error("no usado")
        override suspend fun verifyPasswordResetCode(code: String) = error("no usado")
        override suspend fun confirmPasswordReset(code: String, newPassword: String) = error("no usado")
        override suspend fun signInWithGoogle(googleIdToken: String) = error("no usado")
        override fun signOut() = Unit
    }

    private object AllSeen : TutorialRepository {
        override fun hasSeen(tutorial: Tutorial) = true
        override fun markSeen(tutorial: Tutorial) = Unit
    }

    private object NoImages : ImageExporter {
        override suspend fun saveToGallery(fileName: String, image: PngImage): Result<Uri?> = error("no usado")
        override suspend fun saveVideoToGallery(fileName: String, file: File): Result<Uri?> = error("no usado")
        override suspend fun pruneShared() = Unit
        override suspend fun shareableUri(fileName: String, image: PngImage): Result<Uri> = error("no usado")
    }
}
