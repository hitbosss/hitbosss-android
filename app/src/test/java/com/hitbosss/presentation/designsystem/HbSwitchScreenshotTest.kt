package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbSwitch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbSwitch` con la disposición de sus fichas del Figma, para `/figma-check`:
 * - hoja `Form Controls/Switch`: X 0 Y 0 W 382 H 136; Android Off (24, 24) y On (24, 80), con foco en X 231. Las
 *   columnas de iOS (X 100 y 307) quedan vacías.
 * - `Ficha · Switch`, sección 04 «Android · Light / Dark»: tarjetas en X 80 / 812, Y 1734, W 708 H 114; Off en
 *   (25, 58) y On en (89, 58).
 * - Disabled (sin diseño, Preguntas 7): el de M3 con los colores del tema.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbSwitchScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun sheetLight() = capture(382, 136) { Sheet() }

    @Test @Config(qualifiers = DARK)
    fun sheetDark() = capture(382, 136) { Sheet() }

    @Test @Config(qualifiers = LIGHT)
    fun androidCardLight() = capture(708, 114) { AndroidCard("Android · Light") }

    @Test @Config(qualifiers = DARK)
    fun androidCardDark() = capture(708, 114) { AndroidCard("Android · Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun disabledLight() = capture(160, 64) { Disabled() }

    @Test @Config(qualifiers = DARK)
    fun disabledDark() = capture(160, 64) { Disabled() }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h400dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h400dp-night-xxhdpi"
    }
}

@Composable
private fun SheetSwitch(checked: Boolean, focused: Boolean = false, enabled: Boolean = true) {
    HbSwitch(
        checked = checked,
        onCheckedChange = {},
        enabled = enabled,
        interactionSource = rememberShownInteraction(if (focused) Shown.Focused else Shown.Default),
    )
}

@Composable
private fun Sheet() {
    At(24, 24) { SheetSwitch(checked = false) }
    At(24, 80) { SheetSwitch(checked = true) }
    At(231, 24) { SheetSwitch(checked = false, focused = true) }
    At(231, 80) { SheetSwitch(checked = true, focused = true) }
}

@Composable
private fun AndroidCard(label: String) {
    Box {
        ThemeCard(708.dp, 114.dp, label)
        At(25, 58) { SheetSwitch(checked = false) }
        At(89, 58) { SheetSwitch(checked = true) }
    }
}

@Composable
private fun Disabled() {
    At(16, 16) { SheetSwitch(checked = false, enabled = false) }
    At(84, 16) { SheetSwitch(checked = true, enabled = false) }
}
