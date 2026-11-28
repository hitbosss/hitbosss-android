package com.hitbosss.presentation.feature.link

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.core.network.UiError
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.feature.hit.HitDetailPage
import com.hitbosss.presentation.feature.hit.HitDetailScreen
import com.hitbosss.presentation.feature.hit.HitDetailUiState
import com.hitbosss.presentation.feature.profile.ProfileContent
import com.hitbosss.presentation.feature.profile.ProfileScreen
import com.hitbosss.presentation.feature.profile.ProfileUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * «Pantalla / Enlace no disponible» (F15.7) a través de Perfil y Ver Hit, con los insets del Figma Android (barra de
 * estado de 40 y gestos de 16), en claro y oscuro: Perfil no disponible (04.2), Sin conexión (04.7 = 18.4) y Hit no
 * disponible (18.2).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LinkUnavailableScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(content: @Composable () -> Unit) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent { HbTheme { HbWindow { content() } } }
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            val density = decor.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
                .build()
            ViewCompat.dispatchApplyWindowInsets(decor, insets)
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    private fun profile(content: ProfileContent) = capture {
        ProfileScreen(ProfileUiState(ownRoute = false, stacked = true, fromLink = true, content = content), onAction = {})
    }

    private fun hitUnavailable() = capture {
        HitDetailScreen(
            state = HitDetailUiState(pages = listOf(HitDetailPage(812)), fromLink = true, linkUnavailable = true),
            onAction = {},
            onBack = {},
        )
    }

    private val offline = UiError("Sin conexión", "Sin red", offline = true)

    // 04.2

    @Test @Config(qualifiers = LIGHT)
    fun profileUnavailableLight() = profile(ProfileContent.NotFound)

    @Test @Config(qualifiers = DARK)
    fun profileUnavailableDark() = profile(ProfileContent.NotFound)

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = LIGHT, fontScale = 1.3f)
    fun profileUnavailable130() = profile(ProfileContent.NotFound)

    // 04.7 (18.4 es igual)

    @Test @Config(qualifiers = LIGHT)
    fun offlineLight() = profile(ProfileContent.Error(offline))

    @Test @Config(qualifiers = DARK)
    fun offlineDark() = profile(ProfileContent.Error(offline))

    // 18.2

    @Test @Config(qualifiers = LIGHT)
    fun hitUnavailableLight() = hitUnavailable()

    @Test @Config(qualifiers = DARK)
    fun hitUnavailableDark() = hitUnavailable()

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}
