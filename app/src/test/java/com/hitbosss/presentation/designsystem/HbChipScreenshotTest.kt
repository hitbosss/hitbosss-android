package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbChip
import com.hitbosss.presentation.designsystem.icons.HbIcons
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbChip` con la disposición de su ficha (`Chips and tabs/Ficha · Chip`), para `/figma-check`:
 * - sección 03 «Variantes y estados»: X 180 Y 1320 W 560 H 145 (Focus Off en Y 1335 y Focus On en Y 1412; columnas
 *   Default · Pressed · Selected · Disabled cada 137). La hoja `Chip` exporta mal los colores: manda la ficha.
 * - sección 04 «Android · Light / Dark»: tarjetas en X 80 / 812, Y 1702, W 708 H 118.
 * - Combinaciones de contenido sin dibujo propio (sin icono, sin flecha, solo texto) como en PRF-01.3.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbChipScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun variantsLight() = capture(560, 145) { Variants() }

    @Test @Config(qualifiers = DARK)
    fun variantsDark() = capture(560, 145) { Variants() }

    @Test @Config(qualifiers = LIGHT)
    fun androidCardLight() = capture(708, 118) { AndroidCard("Android · Light") }

    @Test @Config(qualifiers = DARK)
    fun androidCardDark() = capture(708, 118) { AndroidCard("Android · Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun contentLight() = capture(560, 140) { Content() }

    @Test @Config(qualifiers = DARK)
    fun contentDark() = capture(560, 140) { Content() }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h400dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h400dp-night-xxhdpi"
    }
}

private const val LABEL = "Orden"

/** Columnas de estado de la ficha (Selected es una columna más, no un estado de interacción). */
private enum class ChipState { Default, Pressed, Selected, Disabled }

@Composable
private fun SheetChip(state: ChipState, focused: Boolean = false) {
    HbChip(
        text = LABEL,
        onClick = {},
        selected = state == ChipState.Selected,
        enabled = state != ChipState.Disabled,
        leadingIcon = painterResource(HbIcons.SwapVert),
        dropdown = true,
        interactionSource = rememberChipInteraction(pressed = state == ChipState.Pressed, focused = focused),
    )
}

/** Como [rememberShownInteraction], pero la fila Focus On de la ficha también tiene Pressed con foco. */
@Composable
private fun rememberChipInteraction(pressed: Boolean, focused: Boolean): MutableInteractionSource {
    val source = remember { MutableInteractionSource() }
    LaunchedEffect(pressed, focused) {
        withFrameNanos { }
        if (pressed) source.emit(PressInteraction.Press(Offset.Zero))
        if (focused) source.emit(FocusInteraction.Focus())
    }
    return source
}

/** Sección 03: fila Focus Off y fila Focus On (posiciones medidas en el PDF, relativas a X 180 Y 1320). */
@Composable
private fun Variants() {
    ChipState.entries.forEachIndexed { i, state ->
        At(13 + i * STATE_STEP, 15) { SheetChip(state) }
        // Disabled con foco no ocurre en Android (lo deshabilitado no recibe foco): se pinta como la ficha.
        At(9 + i * STATE_STEP, 92) { SheetChip(state, focused = true) }
    }
}

private const val STATE_STEP = 137

/** Sección 04: una muestra de cada estado, cada 125 (posiciones medidas en el PDF). */
@Composable
private fun AndroidCard(label: String) {
    Box {
        ThemeCard(708.dp, 118.dp, label)
        ChipState.entries.forEachIndexed { i, state -> At(25 + i * 125, 57) { SheetChip(state) } }
    }
}

/** Piezas opcionales: sin icono ni flecha (filtros de PRF-01.3), solo flecha, solo icono; en cada estado. */
@Composable
private fun Content() {
    val rows = listOf(
        Triple("Todos", false, false),
        Triple("Nivel", false, true),
        Triple("Orden", true, false),
    )
    rows.forEachIndexed { r, (text, icon, dropdown) ->
        ChipState.entries.forEachIndexed { i, state ->
            At(16 + i * STATE_STEP, 8 + r * 44) {
                HbChip(
                    text = text,
                    onClick = {},
                    selected = state == ChipState.Selected,
                    enabled = state != ChipState.Disabled,
                    leadingIcon = if (icon) painterResource(HbIcons.SwapVert) else null,
                    dropdown = dropdown,
                    interactionSource = rememberShownInteraction(
                        if (state == ChipState.Pressed) Shown.Pressed else Shown.Default,
                    ),
                )
            }
        }
    }
}
