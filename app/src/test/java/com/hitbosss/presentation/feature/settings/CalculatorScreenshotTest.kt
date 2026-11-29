package com.hitbosss.presentation.feature.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextRange
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Calculadora de HitPoints (Ajustes/Flujo 08, SET-08.1) con los datos del Figma (perfil 60,45 kg, levantado 120 kg),
 * en claro y oscuro: inicial (x 1030), escribiendo (x 1540, foco en «Peso levantado»; sin teclado: lo pinta el
 * sistema), resultado (x 2050) y Validación (x 2560, interruptor apagado y 1200 kg con foco). El marcador es el valor
 * real de la fórmula (101,65), no el «412» de ejemplo; con Sentadilla (el ejercicio inicial) es Avanzado, el `Tag` del
 * Figma (F15.11). Arriba, el selector de ejercicio (sin dibujo) y, aparte, su hoja «Elige el ejercicio» encima.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CalculatorScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(state: CalculatorUiState, focusTag: String? = null, caret: Int = 0) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent { HbTheme { HbWindow { CalculatorScreen(state = state, onAction = {}, onBack = {}) } } }
        compose.waitForIdle()
        compose.runOnUiThread {
            val density = compose.activity.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
                .build()
            ViewCompat.dispatchApplyWindowInsets(compose.activity.window.decorView, insets)
        }
        // Foco con el cursor al final de la cifra, como tras escribirla.
        focusTag?.let { compose.onNodeWithTag(it).requestFocus().performTextInputSelection(TextRange(caret)) }
        // El cursor parpadea: se para el reloj en un instante con el cursor visible.
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(100)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    private val profile = CalculatorUiState(profileWeight = 60.45, profileLoading = false)

    private fun initial() = capture(profile)
    private fun writing() = capture(profile.copy(liftedWeight = "120"), focusTag = CALCULATOR_LIFTED_TAG, caret = 3)
    private fun result() = capture(profile.copy(liftedWeight = "120"))
    private fun validation() = capture(
        profile.copy(useProfileWeight = false, manualBodyWeight = "1200"),
        focusTag = CALCULATOR_BODY_TAG,
        caret = 4,
    )

    @Test @Config(qualifiers = LIGHT)
    fun initialLight() = initial()

    @Test @Config(qualifiers = DARK)
    fun initialDark() = initial()

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun initial130() = initial()

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun result130() = result()

    @Test @Config(qualifiers = LIGHT)
    fun writingLight() = writing()

    @Test @Config(qualifiers = DARK)
    fun writingDark() = writing()

    @Test @Config(qualifiers = LIGHT)
    fun resultLight() = result()

    @Test @Config(qualifiers = DARK)
    fun resultDark() = result()

    @Test @Config(qualifiers = LIGHT)
    fun exerciseSheetLight() = capture(profile.copy(liftedWeight = "120", exerciseSheet = true))

    @Test @Config(qualifiers = DARK)
    fun exerciseSheetDark() = capture(profile.copy(liftedWeight = "120", exerciseSheet = true))

    @Test @Config(qualifiers = LIGHT)
    fun validationLight() = validation()

    @Test @Config(qualifiers = DARK)
    fun validationDark() = validation()

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}
