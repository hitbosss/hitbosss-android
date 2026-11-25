package com.hitbosss.presentation.feature.whatsnew

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.domain.model.WhatsNew
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * LOG-09.1 (Login/Flujo 09, marco 520, 264, 390 × 844): el aviso «Descubre «Progreso»» sobre el shell en la pestaña
 * Ranking (barra y FAB bajo el velo, como el Figma), con los insets del Figma Android (barra de estado de 40 y zona de
 * gestos de 16). El contenido del Ranking va vacío: la pantalla de la 4.0 es de F4.2a (diferencia aceptada; lo que se
 * compara es el diálogo). En claro y en oscuro.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WhatsNewScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture() {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    MainScaffold(
                        selectedTab = HbMainTab.Ranking,
                        onSelectTab = {},
                        showUploadHit = true,
                        onUploadHit = {},
                        toastHostState = remember { SnackbarHostState() },
                    ) {}
                }
                WhatsNewDialog(WhatsNew.Progress, onDismiss = {})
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
        captureScreenRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun progressLight() = capture()

    @Test @Config(qualifiers = DARK)
    fun progressDark() = capture()

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun progress130() = capture()

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}
