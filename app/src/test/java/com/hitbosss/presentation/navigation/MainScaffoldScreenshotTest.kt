package com.hitbosss.presentation.navigation

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * El shell (`MainScaffold` dentro de `HbWindow`, sin contenido) con cada pestaña activa, para `/figma-check` de la barra
 * y del FAB: Ranking contra Ranking/Flujo 01 (marco 520, 264, 390 × 844: FAB 56 a 16 del borde derecho y sobre la
 * barra), Perfil contra el pie de Perfil/Flujo 01 y las tres contra la Tab Bar del DS (Light · Dark). Con los insets
 * del Figma Android: barra de estado de 40 y zona de gestos de 16 (la barra mide 80 + 16). En ancho (≥ 600 dp) el
 * shell va centrado con 480 de ancho (B32).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainScaffoldScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(tab: HbMainTab) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    MainScaffold(
                        selectedTab = tab,
                        onSelectTab = {},
                        showUploadHit = tab == HbMainTab.Ranking,
                        onUploadHit = {},
                        toastHostState = remember { SnackbarHostState() },
                    ) {}
                }
            }
        }
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            val density = decor.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
                .build()
            ViewCompat.dispatchApplyWindowInsets(decor, insets)
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun rankingLight() = capture(HbMainTab.Ranking)

    @Test @Config(qualifiers = DARK)
    fun rankingDark() = capture(HbMainTab.Ranking)

    @Test @Config(qualifiers = LIGHT)
    fun progressLight() = capture(HbMainTab.Progress)

    @Test @Config(qualifiers = DARK)
    fun progressDark() = capture(HbMainTab.Progress)

    @Test @Config(qualifiers = LIGHT)
    fun profileLight() = capture(HbMainTab.Profile)

    @Test @Config(qualifiers = DARK)
    fun profileDark() = capture(HbMainTab.Profile)

    @Test @Config(qualifiers = "es-rES-w840dp-h900dp-xxhdpi")
    fun rankingWideLight() = capture(HbMainTab.Ranking)

    @Test @Config(qualifiers = "es-rES-w840dp-h900dp-night-xxhdpi")
    fun rankingWideDark() = capture(HbMainTab.Ranking)

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}
