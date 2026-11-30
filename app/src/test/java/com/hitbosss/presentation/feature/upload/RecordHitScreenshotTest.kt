package com.hitbosss.presentation.feature.upload

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Grabar el Hit (Ranking/Flujo 09, marcos de 390 × 844) con los insets del Figma Android (barra de estado de 40 y gestos
 * de 16), en claro y oscuro: la guía (09.3), la cámara en espera (F15.21), los dos pasos grabando (09.4 a 00:09 con 180 kg, 09.5 a 00:21) y
 * «Necesitamos tu cámara» (09.A1). La cámara se sustituye por un fondo fijo (`bg/subtle` oscuro). La grabación va
 * siempre en oscuro: claro y oscuro salen iguales salvo 09.A1, que sigue el tema.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RecordHitScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(state: RecordHitUiState) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    RecordHitScreen(state = state, onAction = {}, camera = { CameraStandIn() })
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
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    // 09.3

    @Test @Config(qualifiers = LIGHT)
    fun guideLight() = capture(figma())

    @Test @Config(qualifiers = DARK)
    fun guideDark() = capture(figma())

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun guide130() = capture(figma())

    // Cámara en espera tras aceptar la guía (F15.21, sin dibujo).

    @Test @Config(qualifiers = LIGHT)
    fun readyLight() = capture(figma(step = RecordStep.Ready))

    @Test @Config(qualifiers = DARK)
    fun readyDark() = capture(figma(step = RecordStep.Ready))

    // 09.4

    @Test @Config(qualifiers = LIGHT)
    fun platesLight() = capture(figma(step = RecordStep.Plates, elapsed = 9))

    @Test @Config(qualifiers = DARK)
    fun platesDark() = capture(figma(step = RecordStep.Plates, elapsed = 9))

    // 09.5

    @Test @Config(qualifiers = LIGHT)
    fun liftLight() = capture(figma(step = RecordStep.Lift, elapsed = 21))

    @Test @Config(qualifiers = DARK)
    fun liftDark() = capture(figma(step = RecordStep.Lift, elapsed = 21))

    // 09.A1

    @Test @Config(qualifiers = LIGHT)
    fun permissionLight() = capture(figma(permission = RecordPermission.Denied))

    @Test @Config(qualifiers = DARK)
    fun permissionDark() = capture(figma(permission = RecordPermission.Denied))

    // Sin dibujo: libras en el paso 1.

    @Test @Config(qualifiers = LIGHT)
    fun platesPoundsLight() =
        capture(figma(step = RecordStep.Plates, elapsed = 75, total = Weight(395.0, WeightUnit.Lbs)))

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"

        fun figma(
            step: RecordStep = RecordStep.Guide,
            elapsed: Long = 0,
            permission: RecordPermission = RecordPermission.Granted,
            total: Weight = Weight(180.0, WeightUnit.Kg),
        ) = RecordHitUiState(
            exercise = ExerciseId.Squat,
            total = total,
            permission = permission,
            step = step,
            elapsedSeconds = elapsed,
        )
    }
}

/** Lo que pinta la cámara en las capturas: un fondo fijo. */
@androidx.compose.runtime.Composable
private fun CameraStandIn() {
    HbTheme(darkTheme = true) { Box(Modifier.fillMaxSize().background(HbTheme.colors.bgSubtle)) }
}
