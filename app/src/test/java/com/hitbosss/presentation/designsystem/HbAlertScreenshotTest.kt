package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbAlert
import com.hitbosss.presentation.designsystem.components.HbAlertType
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbAlert` con la disposición de sus hojas, para `/figma-check`:
 * - `Feedback/Alert` (hoja de variantes, 424 × 354): Success, Warning, Error e Info de 358 en X 33, Y 33 + 76·i. La hoja
 *   los dibuja de 60 con la segunda línea del mensaje saliéndose; la ficha (y el componente) mide 74.
 * - `Feedback/Ficha · Alert`, sección 04: tarjetas Light (X 80) y Dark (X 812), Y 1848, 708 × 414, con los avisos en
 *   (25, 57 + 86·i).
 * - Sin dibujo: solo título, título y mensaje sin aspa, solo título con aspa, texto largo y letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbAlertScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun variantsLight() = capture(424, 354) { Variants() }

    @Test @Config(qualifiers = DARK)
    fun variantsDark() = capture(424, 354) { Variants() }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 414) { Card("Light") }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 414) { Card("Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun undrawnLight() = capture(390, 420) { Undrawn() }

    @Test @Config(qualifiers = DARK)
    fun undrawnDark() = capture(390, 420) { Undrawn() }

    @Test @Config(qualifiers = LIGHT)
    fun largeFontLight() = capture(390, 520) {
        HbFontScale(2f) {
            Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
                Example(HbAlertType.Error)
                HbAlert(HbAlertType.Info, "IMC bajo", onClose = {})
            }
        }
    }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h844dp-night-xxhdpi"
    }
}

private val ALERT_WIDTH = 358.dp

/** El aviso de la ficha: «Hit verificado» · «Tu levantamiento ya cuenta en el ranking global.» con aspa. */
@Composable
private fun Example(type: HbAlertType, modifier: Modifier = Modifier) {
    HbAlert(
        type = type,
        title = "Hit verificado",
        modifier = modifier,
        message = "Tu levantamiento ya cuenta en el ranking global.",
        onClose = {},
    )
}

@Composable
private fun Variants() {
    HbAlertType.entries.forEachIndexed { i, type -> At(33, 33 + 76 * i) { Example(type, Modifier.width(ALERT_WIDTH)) } }
}

@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 414.dp, label)
        HbAlertType.entries.forEachIndexed { i, type -> At(25, 57 + 86 * i) { Example(type, Modifier.width(ALERT_WIDTH)) } }
    }
}

/** Lo que el Figma no dibuja (el «IMC bajo» de Metricas/Fisico/Flujo 01 es Info sin aspa). */
@Composable
private fun Undrawn() {
    Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
        HbAlert(HbAlertType.Info, "IMC bajo")
        HbAlert(HbAlertType.Success, "Hit verificado", message = "Tu levantamiento ya cuenta en el ranking global.")
        HbAlert(HbAlertType.Warning, "Revisa el peso", onClose = {})
        HbAlert(
            type = HbAlertType.Error,
            title = "No se ha podido cargar el ranking",
            message = "Revisa tu conexión e inténtalo de nuevo. Si el problema sigue, vuelve a abrir la app más tarde.",
            onClose = {},
        )
    }
}
