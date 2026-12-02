package com.hitbosss.presentation.feature.tutorial

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.domain.model.ProfileStats
import com.hitbosss.domain.model.Tutorial
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.designsystem.components.HbCoachMarkTargets
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.components.LocalHbCoachMarkTargets
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.feature.hit.HitDetailScreen
import com.hitbosss.presentation.feature.hit.StillHitVideo
import com.hitbosss.presentation.feature.hit.carousel
import com.hitbosss.presentation.feature.hit.loaded
import com.hitbosss.presentation.feature.profile.ProfileCardSheet
import com.hitbosss.presentation.feature.profile.ProfileCardUiState
import com.hitbosss.presentation.feature.profile.ProfileContent
import com.hitbosss.presentation.feature.profile.ProfileFixtures
import com.hitbosss.presentation.feature.profile.ProfileScreen
import com.hitbosss.presentation.feature.profile.ProfileUiState
import com.hitbosss.presentation.feature.profile.profileCardContent
import com.hitbosss.presentation.feature.ranking.RankingScreen
import com.hitbosss.presentation.feature.ranking.RankingScreenshotTest
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/**
 * Los tutoriales (Tutoriales/Tutorial 01–03, marcos de 390 × 844 desde x520 cada 510) sobre sus pantallas de la 4.0 en
 * el shell, con los insets del Figma Android (barra de estado de 40 y zona de gestos de 16), en claro y en oscuro, con
 * los datos de ejemplo de cada pantalla: TUT-01.1–01.5 sobre el Ranking del Figma; TUT-02.1, 02.2 y 02.4 (03 aquí: sin
 * «Ranking global», B4) sobre tu ficha, el último con la hoja «Compartir perfil» abierta; TUT-03.1 «Desliza entre Hits»
 * sobre el carrusel de Ver Hit y TUT-03.3 y 03.4 (sin cambiar de usuario, B4) con un solo Hit, con un fotograma fijo.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TutorialScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private fun capture(tutorial: Tutorial, step: Int, carousel: Boolean = false) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            CompositionLocalProvider(LocalHbCoachMarkTargets provides remember { HbCoachMarkTargets() }) {
                HbTheme {
                    HbWindow {
                        when (tutorial) {
                            Tutorial.Ranking -> RankingBehind()
                            Tutorial.Profile -> ProfileBehind(withCard = tutorial.steps()[step].let {
                                it is TutorialStep.CoachMark && it.showsProfileCard
                            })
                            Tutorial.Hit -> HitBehind(carousel)
                        }
                        TutorialOverlay(TutorialUiState(tutorial, step, carousel), visible = true, onNext = {}, onSkip = {})
                    }
                }
            }
        }
        compose.runOnUiThread { figmaInsets(compose.activity.window.decorView) }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        // Las ventanas de la hoja y del velo, con los mismos insets (el velo de TUT-02.4 sale cuando la hoja se queda
        // quieta, ya con los suyos: otra vuelta).
        repeat(2) {
            compose.runOnUiThread {
                ShadowDialog.getShownDialogs().filter { it.isShowing }.forEach { dialog -> dialog.window?.decorView?.let(::figmaInsets) }
            }
            compose.mainClock.advanceTimeBy(1_000)
            compose.waitForIdle()
        }
        captureScreenRoboImage()
    }

    private fun figmaInsets(decor: android.view.View) {
        val density = decor.resources.displayMetrics.density
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
            .build()
        ViewCompat.dispatchApplyWindowInsets(decor, insets)
    }

    @Composable
    private fun Shell(tab: HbMainTab?, fab: Boolean, content: @Composable () -> Unit) {
        MainScaffold(
            selectedTab = tab,
            onSelectTab = {},
            showUploadHit = fab,
            onUploadHit = {},
            toastHostState = remember { SnackbarHostState() },
        ) { content() }
    }

    @Composable
    private fun RankingBehind() = Shell(HbMainTab.Ranking, fab = true) {
        RankingScreen(state = RankingScreenshotTest.initial(), onAction = {})
    }

    @Composable
    private fun ProfileBehind(withCard: Boolean) {
        val user = ProfileFixtures.user().let { it.copy(ref = it.ref.copy(profilePic = HbTestImages.PHOTO)) }
        Shell(HbMainTab.Profile, fab = false) {
            ProfileScreen(state = ProfileUiState(content = ProfileContent.Loaded(ProfileFixtures.data(user))), onAction = {})
        }
        if (withCard) {
            ProfileCardSheet(
                state = ProfileCardUiState(username = user.ref.username),
                card = profileCardContent(user, ProfileStats.totals(user.bests, WeightUnit.Kg)),
                toasts = remember { SnackbarHostState() },
                onAction = {},
                scrim = false,
            )
        }
    }

    @Composable
    private fun HitBehind(withCarousel: Boolean) = Shell(tab = null, fab = false) {
        HitDetailScreen(
            state = if (withCarousel) carousel() else loaded(),
            onAction = {},
            onBack = {},
            video = { _, start, _ -> remember(start) { StillHitVideo(progress = 0.33f) } },
        )
    }

    // TUT-01 · Ranking

    @Test @Config(qualifiers = LIGHT)
    fun ranking1WelcomeLight() = capture(Tutorial.Ranking, 0)

    @Test @Config(qualifiers = DARK)
    fun ranking1WelcomeDark() = capture(Tutorial.Ranking, 0)

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun ranking1Welcome130() = capture(Tutorial.Ranking, 0)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun ranking2Exercises130() = capture(Tutorial.Ranking, 1)

    @Test @Config(qualifiers = LIGHT)
    fun ranking2ExercisesLight() = capture(Tutorial.Ranking, 1)

    @Test @Config(qualifiers = DARK)
    fun ranking2ExercisesDark() = capture(Tutorial.Ranking, 1)

    @Test @Config(qualifiers = LIGHT)
    fun ranking3UploadLight() = capture(Tutorial.Ranking, 2)

    @Test @Config(qualifiers = DARK)
    fun ranking3UploadDark() = capture(Tutorial.Ranking, 2)

    @Test @Config(qualifiers = LIGHT)
    fun ranking4ListLight() = capture(Tutorial.Ranking, 3)

    @Test @Config(qualifiers = DARK)
    fun ranking4ListDark() = capture(Tutorial.Ranking, 3)

    @Test @Config(qualifiers = LIGHT)
    fun ranking5FiltersLight() = capture(Tutorial.Ranking, 4)

    @Test @Config(qualifiers = DARK)
    fun ranking5FiltersDark() = capture(Tutorial.Ranking, 4)

    // TUT-02 · Perfil

    @Test @Config(qualifiers = LIGHT)
    fun profile1TotalLight() = capture(Tutorial.Profile, 0)

    @Test @Config(qualifiers = DARK)
    fun profile1TotalDark() = capture(Tutorial.Profile, 0)

    @Test @Config(qualifiers = LIGHT)
    fun profile2StarLight() = capture(Tutorial.Profile, 1)

    @Test @Config(qualifiers = DARK)
    fun profile2StarDark() = capture(Tutorial.Profile, 1)

    @Test @Config(qualifiers = LIGHT)
    fun profile3ShareLight() = capture(Tutorial.Profile, 2)

    @Test @Config(qualifiers = DARK)
    fun profile3ShareDark() = capture(Tutorial.Profile, 2)

    // TUT-03 · Comprobar hit

    @Test @Config(qualifiers = LIGHT)
    fun hit0SwipeLight() = capture(Tutorial.Hit, 0, carousel = true)

    @Test @Config(qualifiers = DARK)
    fun hit0SwipeDark() = capture(Tutorial.Hit, 0, carousel = true)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun hit0Swipe130() = capture(Tutorial.Hit, 0, carousel = true)

    @Test @Config(qualifiers = LIGHT)
    fun hit1WeightLight() = capture(Tutorial.Hit, 0)

    @Test @Config(qualifiers = DARK)
    fun hit1WeightDark() = capture(Tutorial.Hit, 0)

    @Test @Config(qualifiers = LIGHT)
    fun hit2ShareLight() = capture(Tutorial.Hit, 1)

    @Test @Config(qualifiers = DARK)
    fun hit2ShareDark() = capture(Tutorial.Hit, 1)

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}
