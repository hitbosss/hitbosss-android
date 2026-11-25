package com.hitbosss.presentation.feature.auth

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.HbFontScale
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.HbToastVisuals
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Acceso (LOG-01.2, Login/Flujo 01 · x1030 y264) y su estado sin conexión (LOG-01.A, x1540 y264), 390 × 844 con los
 * insets del Figma Android (barra de estado de 40 y zona de gestos de 16), con el sistema en claro y en oscuro (Acceso
 * es siempre oscuro; LOG-01.A sigue el tema). También con la letra al 200 %, en una ventana ancha (columna de 480 con los
 * lados del mismo negro, B32) y con el Toast de la sesión caducada en el shell (encima de «Crear cuenta», LOG-02.B).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccessScreenshotTest {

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
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    private fun access(offline: Boolean = false) = capture { AccessScreen(AccessUiState(offline = offline), onAction = {}) }

    @Test @Config(qualifiers = LIGHT)
    fun accessLight() = access()

    @Test @Config(qualifiers = DARK)
    fun accessDark() = access()

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun access130() = access()

    @Test @Config(qualifiers = LIGHT)
    fun offlineLight() = access(offline = true)

    @Test @Config(qualifiers = DARK)
    fun offlineDark() = access(offline = true)

    @Test @Config(qualifiers = LIGHT)
    fun accessLargeFont() = capture { HbFontScale(2f) { AccessScreen(AccessUiState(), onAction = {}) } }

    @Test @Config(qualifiers = LIGHT)
    fun offlineLargeFont() = capture { HbFontScale(2f) { AccessScreen(AccessUiState(offline = true), onAction = {}) } }

    @Test @Config(qualifiers = "es-rES-w840dp-h900dp-xxhdpi")
    fun accessWide() = access()

    @Test @Config(qualifiers = "es-rES-w840dp-h900dp-xxhdpi")
    fun offlineWide() = access(offline = true)

    /** Lo que se ve al volver a Acceso con la sesión caducada (F2.3): el Toast encima de «Crear cuenta». */
    @Test @Config(qualifiers = LIGHT)
    fun sessionExpiredToast() = capture {
        val state = remember { SnackbarHostState() }
        val message = stringResource(R.string.err_session_expired)
        LaunchedEffect(Unit) {
            state.showSnackbar(HbToastVisuals(HbToastType.Info, message, duration = SnackbarDuration.Indefinite))
        }
        MainScaffold(
            selectedTab = null,
            onSelectTab = {},
            showUploadHit = false,
            onUploadHit = {},
            toastHostState = state,
        ) {
            AccessScreen(AccessUiState(), onAction = {})
        }
    }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}
