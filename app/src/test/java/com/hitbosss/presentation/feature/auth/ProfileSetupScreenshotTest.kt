package com.hitbosss.presentation.feature.auth

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.presentation.designsystem.HbFontScale
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Ficha de competición (Login/Flujo 06, y264): bienvenida (LOG-06.1, x520), nombre vacío (06.2, x1030), ya existe
 * (06.3, x1540) y disponible (06.4, x2050); y sin dibujo: comprobando, formato no válido, no se pudo comprobar y la hoja
 * de términos sobre el nombre (LOG-07.3, Flujo 07 x1540, en frío). 390 × 844 con los insets del Figma Android (barra de
 * estado de 40 y zona de gestos de 16), en claro y en oscuro, con los datos del Figma. El foco está en el nombre (el
 * reloj se para para fijar el parpadeo del cursor). También 06.4 con la letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProfileSetupScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** [screen]: la pantalla entera, para el modal y la hoja (viven en otra ventana). */
    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(screen: Boolean = false, content: @Composable () -> Unit) {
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
        compose.mainClock.autoAdvance = false
        if (screen) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    private fun setup(state: ProfileSetupUiState, screen: Boolean = false) =
        capture(screen) { ProfileSetupScreen(state, onAction = {}) }

    @Test @Config(qualifiers = LIGHT)
    fun welcomeLight() = setup(ProfileSetupUiState(welcome = true), screen = true)

    @Test @Config(qualifiers = DARK)
    fun welcomeDark() = setup(ProfileSetupUiState(welcome = true), screen = true)

    @Test @Config(qualifiers = LIGHT)
    fun emptyLight() = setup(ProfileSetupUiState())

    @Test @Config(qualifiers = DARK)
    fun emptyDark() = setup(ProfileSetupUiState())

    @Test @Config(qualifiers = LIGHT)
    fun takenLight() = setup(TAKEN)

    @Test @Config(qualifiers = DARK)
    fun takenDark() = setup(TAKEN)

    @Test @Config(qualifiers = LIGHT)
    fun availableLight() = setup(AVAILABLE)

    @Test @Config(qualifiers = DARK)
    fun availableDark() = setup(AVAILABLE)

    /** Sin dibujo: comprobando (la ayuda, «Continuar» deshabilitado). */
    @Test @Config(qualifiers = LIGHT)
    fun checkingLight() = setup(AVAILABLE.copy(status = UsernameStatus.Checking))

    @Test @Config(qualifiers = DARK)
    fun checkingDark() = setup(AVAILABLE.copy(status = UsernameStatus.Checking))

    /** Sin dibujo: formato no válido con el copy del contrato (dos líneas). */
    @Test @Config(qualifiers = LIGHT)
    fun invalidLight() = setup(INVALID)

    @Test @Config(qualifiers = DARK)
    fun invalidDark() = setup(INVALID)

    /** Sin dibujo: no se pudo comprobar (sin conexión). */
    @Test @Config(qualifiers = LIGHT)
    fun failedLight() = setup(FAILED)

    @Test @Config(qualifiers = DARK)
    fun failedDark() = setup(FAILED)

    /** LOG-07.3 sobre 06.2 sin el modal (arranque en frío sin haber aceptado los términos). */
    @Test @Config(qualifiers = LIGHT)
    fun termsSheetLight() = setup(ProfileSetupUiState(termsSheet = true), screen = true)

    @Test @Config(qualifiers = DARK)
    fun termsSheetDark() = setup(ProfileSetupUiState(termsSheet = true), screen = true)

    @Test @Config(qualifiers = LIGHT)
    fun availableLargeFont() = capture { HbFontScale(2f) { ProfileSetupScreen(AVAILABLE, onAction = {}) } }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"

        /** 06.3/06.4: el Figma escribe «marcos_82» (se pinta MARCOS_82). */
        val TAKEN = ProfileSetupUiState(username = "marcos_82", status = UsernameStatus.Taken)
        val AVAILABLE = ProfileSetupUiState(username = "marcos_82", status = UsernameStatus.Available)
        val INVALID = ProfileSetupUiState(username = "ma", status = UsernameStatus.Invalid)
        val FAILED = ProfileSetupUiState(
            username = "marcos_82",
            status = UsernameStatus.Failed,
            failureMessage = "No hay conexión. Comprueba tu internet e inténtalo de nuevo.",
        )
    }
}
