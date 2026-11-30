package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbOptionRow
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbOptionRow` con la disposición de sus fichas del Figma, para `/figma-check`:
 * - hoja `Form Controls/Option Row`: X 0 Y 0 W 424 H 326; Default, Selected, Default con foco y Selected con foco en
 *   X 33, cada 68 desde Y 33.
 * - `Ficha · Option Row`, sección 04 «Light / Dark» (igual en Android e iOS): tarjetas en X 80 / 812, Y 1770, W 708
 *   H 222. La ficha dibuja ahí filas de 64 (Preguntas 9; vale 56): las de 56 van centradas en las suyas, (25, 61) y
 *   (25, 137).
 * - Hoja «Elige el ejercicio» de `Ranking/Flujo 09` (UPL-09.2): X 1540 Y 420 W 390 H 270, filas cada 64 desde (16, 14).
 * - Sin nota, y letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbOptionRowScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun sheetLight() = capture(424, 326) { Sheet() }

    @Test @Config(qualifiers = DARK)
    fun sheetDark() = capture(424, 326) { Sheet() }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 222) { Card("Light") }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 222) { Card("Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun exerciseSheetLight() = capture(390, 270) { ExerciseSheet() }

    @Test @Config(qualifiers = DARK)
    fun exerciseSheetDark() = capture(390, 270) { ExerciseSheet() }

    @Test @Config(qualifiers = LIGHT)
    fun withoutNoteLight() = capture(390, 152) { WithoutNote() }

    @Test @Config(qualifiers = DARK)
    fun withoutNoteDark() = capture(390, 152) { WithoutNote() }

    @Test @Config(qualifiers = LIGHT)
    fun largeFontLight() = capture(390, 400) { HbFontScale(2f) { ExerciseSheet() } }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h844dp-night-xxhdpi"
    }
}

private val ROW_WIDTH = 358.dp

@Composable
private fun SheetRow(selected: Boolean, focused: Boolean = false) {
    HbOptionRow(
        label = "Opción",
        selected = selected,
        onClick = {},
        modifier = Modifier.width(ROW_WIDTH),
        note = "Detalle",
        interactionSource = rememberShownInteraction(if (focused) Shown.Focused else Shown.Default),
    )
}

@Composable
private fun Sheet() {
    At(33, 33) { SheetRow(selected = false) }
    At(33, 101) { SheetRow(selected = true) }
    At(33, 169) { SheetRow(selected = false, focused = true) }
    At(33, 237) { SheetRow(selected = true, focused = true) }
}

@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 222.dp, label)
        At(25, 61) { SheetRow(selected = false) }
        At(25, 137) { SheetRow(selected = true) }
    }
}

/** UPL-09.2: ejercicios de Powerhit, el actual seleccionado. */
@Composable
private fun ExerciseSheet() {
    val exercises = listOf("Sentadilla", "Press de banca", "Peso muerto", "Peso muerto sumo")
    Column(
        Modifier.padding(start = HbSpacing.md, top = 14.dp).width(ROW_WIDTH).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
    ) {
        exercises.forEachIndexed { i, name ->
            HbOptionRow(label = name, selected = i == 0, onClick = {}, note = "Powerhit")
        }
    }
}

@Composable
private fun WithoutNote() {
    Column(
        Modifier.padding(HbSpacing.md).width(ROW_WIDTH).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
    ) {
        HbOptionRow(label = "Hombre", selected = true, onClick = {})
        HbOptionRow(label = "Mujer", selected = false, onClick = {})
    }
}
