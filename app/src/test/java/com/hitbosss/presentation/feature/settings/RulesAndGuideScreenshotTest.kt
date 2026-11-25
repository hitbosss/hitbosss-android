package com.hitbosss.presentation.feature.settings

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
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Reglas de HitBosss (Ajustes/Flujo 06: SET-06.1 índice, 06.2 normas, 06.3 errores, 06.4 consejos) y Guía para grabar
 * un Hit (Ajustes/Flujo 07: SET-07.1 lista, SET-07.2 Sentadilla y Snatch, más Femenino en imperial), con los insets del
 * Figma Android (barra de estado de 40 y gestos de 16), en claro y oscuro. Los bloques y la guía son marcos largos en el
 * Figma: se capturan con su alto entero.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RulesAndGuideScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(content: @Composable () -> Unit) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent { HbTheme { HbWindow { content() } } }
        compose.waitForIdle()
        compose.runOnUiThread {
            val density = compose.activity.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
                .build()
            ViewCompat.dispatchApplyWindowInsets(compose.activity.window.decorView, insets)
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    private fun rules() = capture { RulesScreen(onBack = {}, onOpenBlock = {}) }
    private fun block(block: RulesBlock) = capture { RulesBlockScreen(block, onBack = {}) }
    private fun list() = capture { RecordGuideScreen(onBack = {}, onOpenExercise = {}) }
    private fun guide(apiKey: String, system: MeasureSystem = MeasureSystem.Metric, gender: Gender = Gender.Male) =
        capture {
            ExerciseGuideScreen(
                state = ExerciseGuideUiState(guide = ExerciseGuide.of(apiKey), system = system, gender = gender),
                onAction = {},
                onBack = {},
            )
        }

    // SET-06.1

    @Test @Config(qualifiers = LIGHT)
    fun rulesLight() = rules()

    @Test @Config(qualifiers = DARK)
    fun rulesDark() = rules()

    // SET-06.2 / 06.3 / 06.4

    @Test @Config(qualifiers = LIGHT_BLOCK)
    fun rulesNormsLight() = block(RulesBlock.Norms)

    @Test @Config(qualifiers = DARK_BLOCK)
    fun rulesNormsDark() = block(RulesBlock.Norms)

    @Test @Config(qualifiers = LIGHT_BLOCK)
    fun rulesErrorsLight() = block(RulesBlock.Errors)

    @Test @Config(qualifiers = DARK_BLOCK)
    fun rulesErrorsDark() = block(RulesBlock.Errors)

    @Test @Config(qualifiers = LIGHT_BLOCK)
    fun rulesTipsLight() = block(RulesBlock.Tips)

    @Test @Config(qualifiers = DARK_BLOCK)
    fun rulesTipsDark() = block(RulesBlock.Tips)

    // SET-07.1

    @Test @Config(qualifiers = LIGHT)
    fun recordGuideLight() = list()

    @Test @Config(qualifiers = DARK)
    fun recordGuideDark() = list()

    // SET-07.2

    @Test @Config(qualifiers = LIGHT_GUIDE)
    fun guideSquatLight() = guide("squat")

    @Test @Config(qualifiers = DARK_GUIDE)
    fun guideSquatDark() = guide("squat")

    @Test @Config(qualifiers = LIGHT_GUIDE)
    fun guideSnatchLight() = guide("snatch")

    @Test @Config(qualifiers = DARK_GUIDE)
    fun guideSnatchDark() = guide("snatch")

    // Sin dibujo: Femenino y la columna en libras (imperial); el ejercicio con más texto.
    @Test @Config(qualifiers = LIGHT_LONG)
    fun guideCleanJerkFemaleImperialLight() = guide("cleanAndJerk", MeasureSystem.Imperial, Gender.Female)

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
        const val LIGHT_BLOCK = "es-rES-w390dp-h900dp-xxhdpi"
        const val DARK_BLOCK = "es-rES-w390dp-h900dp-night-xxhdpi"
        const val LIGHT_GUIDE = "es-rES-w390dp-h1532dp-xxhdpi"
        const val DARK_GUIDE = "es-rES-w390dp-h1532dp-night-xxhdpi"
        const val LIGHT_LONG = "es-rES-w390dp-h2000dp-xxhdpi"
    }
}
