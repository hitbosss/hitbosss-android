package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbExerciseSelector
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbExerciseSelector` con la disposición de sus fichas del Figma, para `/figma-check`:
 * - hoja `Form Controls/Exercise Selector`, solo Android: X 0 Y 0 W 788 H 184 (Default 24,24 · Default con foco
 *   406,24 · Pressed 24,104 · Pressed con foco 406,104; las filas de iOS, Y 184 y 264, no se hacen).
 * - `Ficha · Exercise Selector`, sección 04 «Android · Light / Dark»: tarjetas en X 80 / 812, Y 1980, W 708 H 206;
 *   Default en (25, 57) y Pressed en (25, 125).
 * - Disposición de Subir Hit (UPL-09.1, B44) en `Ranking/Flujo 09`: X 1030 Y 340 W 390 H 80, selector en (16, 16).
 * - Nombres que saltan a dos líneas en las dos disposiciones, y letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbExerciseSelectorScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = WIDE)
    fun sheetLight() = capture(788, 184) { Sheet() }

    @Test @Config(qualifiers = WIDE_NIGHT)
    fun sheetDark() = capture(788, 184) { Sheet() }

    @Test @Config(qualifiers = WIDE)
    fun androidCardLight() = capture(708, 206) { AndroidCard("Android · Light") }

    @Test @Config(qualifiers = WIDE_NIGHT)
    fun androidCardDark() = capture(708, 206) { AndroidCard("Android · Dark") }

    @Test @Config(qualifiers = WIDE)
    fun subirHitLight() = capture(390, 80) { SubirHit() }

    @Test @Config(qualifiers = WIDE_NIGHT)
    fun subirHitDark() = capture(390, 80) { SubirHit() }

    @Test @Config(qualifiers = WIDE)
    fun twoLinesLight() = capture(390, 220) { TwoLines() }

    @Test @Config(qualifiers = WIDE_NIGHT)
    fun twoLinesDark() = capture(390, 220) { TwoLines() }

    @Test @Config(qualifiers = WIDE)
    fun largeFontLight() = capture(390, 320) { HbFontScale(2f) { TwoLines() } }

    private companion object {
        const val WIDE = "es-rES-w800dp-h600dp-xxhdpi"
        const val WIDE_NIGHT = "es-rES-w800dp-h600dp-night-xxhdpi"
    }
}

private const val EXERCISE = "Press de banca"
private val SELECTOR_WIDTH = 358.dp

@Composable
private fun SheetSelector(pressed: Boolean, focused: Boolean = false) {
    HbExerciseSelector(
        exerciseName = EXERCISE,
        onClick = {},
        modifier = Modifier.width(SELECTOR_WIDTH),
        interactionSource = rememberSelectorInteraction(pressed, focused),
    )
}

/** Como [rememberShownInteraction], pero la hoja también tiene Pressed con foco. */
@Composable
private fun rememberSelectorInteraction(pressed: Boolean, focused: Boolean): MutableInteractionSource {
    val source = remember { MutableInteractionSource() }
    LaunchedEffect(pressed, focused) {
        withFrameNanos { }
        if (pressed) source.emit(PressInteraction.Press(Offset.Zero))
        if (focused) source.emit(FocusInteraction.Focus())
    }
    return source
}

@Composable
private fun Sheet() {
    At(24, 24) { SheetSelector(pressed = false) }
    At(406, 24) { SheetSelector(pressed = false, focused = true) }
    At(24, 104) { SheetSelector(pressed = true) }
    At(406, 104) { SheetSelector(pressed = true, focused = true) }
}

@Composable
private fun AndroidCard(label: String) {
    Box {
        ThemeCard(708.dp, 206.dp, label)
        At(25, 57) { SheetSelector(pressed = false) }
        At(25, 125) { SheetSelector(pressed = true) }
    }
}

/** UPL-09.1: el nombre en el margen de la pantalla (16) y la flecha detrás. */
@Composable
private fun SubirHit() {
    At(16, 16) { HbExerciseSelector(exerciseName = "Sentadilla", onClick = {}, fillWidth = false) }
}

/** Nombres que no caben en una línea: a todo el ancho y en la disposición de Subir Hit. */
@Composable
private fun TwoLines() {
    Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
        HbExerciseSelector(
            exerciseName = "Press de banca inclinado con mancuernas",
            onClick = {},
            modifier = Modifier.width(SELECTOR_WIDTH),
        )
        HbExerciseSelector(
            exerciseName = "Press de banca inclinado con mancuernas",
            onClick = {},
            modifier = Modifier.width(SELECTOR_WIDTH),
            fillWidth = false,
        )
    }
}
