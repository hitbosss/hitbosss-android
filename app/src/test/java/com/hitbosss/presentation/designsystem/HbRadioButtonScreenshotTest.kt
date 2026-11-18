package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbRadioButton
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbRadioButton` con la disposición de sus fichas del Figma, para `/figma-check`:
 * - hoja `Form Controls/Radio`: X 0 Y 0 W 544 H 168; filas de 48 en Y 24 (no seleccionado) y 96 (seleccionado);
 *   columnas Default · Default con foco · Disabled · Disabled con foco en X 24, 154, 284 y 414.
 * - `Ficha · Radio`, sección 04 «Light / Dark» (igual en Android e iOS): tarjetas en X 80 / 812, Y 1819, W 708 H 128;
 *   no seleccionado en (25, 56) y seleccionado en (143, 56).
 * - Un grupo de opciones y letra al 200 %.
 * Disabled con foco no ocurre en Android (lo deshabilitado no recibe foco): se pinta como la hoja.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbRadioButtonScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun sheetLight() = capture(544, 168) { Sheet() }

    @Test @Config(qualifiers = DARK)
    fun sheetDark() = capture(544, 168) { Sheet() }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 128) { Card("Light") }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 128) { Card("Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun groupLight() = capture(390, 180) { Group() }

    @Test @Config(qualifiers = DARK)
    fun groupDark() = capture(390, 180) { Group() }

    @Test @Config(qualifiers = LIGHT)
    fun largeFontLight() = capture(390, 260) { HbFontScale(2f) { Group() } }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h400dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h400dp-night-xxhdpi"
    }
}

private const val LABEL = "Opción"

@Composable
private fun SheetRadio(selected: Boolean, enabled: Boolean = true, focused: Boolean = false) {
    HbRadioButton(
        selected = selected,
        onClick = {},
        label = LABEL,
        enabled = enabled,
        interactionSource = rememberShownInteraction(if (focused) Shown.Focused else Shown.Default),
    )
}

@Composable
private fun Sheet() {
    listOf(false to 24, true to 96).forEach { (selected, y) ->
        At(24, y) { SheetRadio(selected) }
        At(154, y) { SheetRadio(selected, focused = true) }
        At(284, y) { SheetRadio(selected, enabled = false) }
        At(414, y) { SheetRadio(selected, enabled = false, focused = true) }
    }
}

@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 128.dp, label)
        At(25, 56) { SheetRadio(selected = false) }
        At(143, 56) { SheetRadio(selected = true) }
    }
}

/** Grupo de selección única (48 de paso) con una opción deshabilitada. */
@Composable
private fun Group() {
    Column(Modifier.padding(HbSpacing.xs).selectableGroup()) {
        HbRadioButton(selected = true, onClick = {}, label = "Hombre")
        HbRadioButton(selected = false, onClick = {}, label = "Mujer")
        HbRadioButton(selected = false, onClick = {}, label = "Ambos", enabled = false)
    }
}
