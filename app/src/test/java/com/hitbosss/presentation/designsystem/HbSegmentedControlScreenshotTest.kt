package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbSegmentedControl
import com.hitbosss.presentation.designsystem.components.HbSegmentedType
import com.hitbosss.presentation.designsystem.components.HbTabItem
import com.hitbosss.presentation.designsystem.components.hbTabSelection
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbSegmentedControl` (y su `HbTabItem`) con la disposición de sus fichas, para `/figma-check`:
 * - `Ficha · Segmented Control`, sección 03: X 130 Y 1355 W 760 H 230 (Segment en X 138 y Underline en X 520, de 358;
 *   filas de 2, 3 y 4 opciones cada 86).
 * - la misma ficha, sección 04 «Android · Light / Dark»: tarjetas en X 80 / 812, Y 1834, W 708 H 179.
 * - hoja `Tab Item` (826 × 110): Segment y Underline, Default y Selected, sin y con foco, cada 98 desde X 33.
 * - Textos que no caben (sin dibujo): la etiqueta baja su padding de 12 a 4 y luego se corta con «…».
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbSegmentedControlScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun variantsLight() = capture(760, 230) { Variants() }

    @Test @Config(qualifiers = DARK)
    fun variantsDark() = capture(760, 230) { Variants() }

    @Test @Config(qualifiers = LIGHT)
    fun androidCardLight() = capture(708, 179) { AndroidCard("Android · Light") }

    @Test @Config(qualifiers = DARK)
    fun androidCardDark() = capture(708, 179) { AndroidCard("Android · Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun tabItemSheetLight() = capture(826, 110) { TabItemSheet() }

    @Test @Config(qualifiers = DARK)
    fun tabItemSheetDark() = capture(826, 110) { TabItemSheet() }

    @Test @Config(qualifiers = LIGHT)
    fun longLabelsLight() = capture(390, 120) { LongLabels() }

    @Test @Config(qualifiers = DARK)
    fun longLabelsDark() = capture(390, 120) { LongLabels() }

    private companion object {
        const val LIGHT = "es-rES-w1020dp-h400dp-xxhdpi"
        const val DARK = "es-rES-w1020dp-h400dp-night-xxhdpi"
    }
}

private val ROWS = listOf(
    listOf("KG", "HP"),
    listOf("Global", "España", "Amigos"),
    listOf("Resumen", "Hits", "Progreso", "Logros"),
)

@Composable
private fun Control(items: List<String>, type: HbSegmentedType) {
    HbSegmentedControl(items, selectedIndex = 0, onSelect = {}, modifier = Modifier.width(358.dp), type = type)
}

/** Sección 03: el Segment (40) va centrado en vertical con el Underline (45) de su fila. */
@Composable
private fun Variants() {
    ROWS.forEachIndexed { i, items ->
        At(8, 10.67f + i * 86) { Control(items, HbSegmentedType.Segment) }
        At(390, 8 + i * 86) { Control(items, HbSegmentedType.Underline) }
    }
}

@Composable
private fun AndroidCard(label: String) {
    Box {
        ThemeCard(708.dp, 179.dp, label)
        At(25, 57) { Control(ROWS[0], HbSegmentedType.Segment) }
        At(25, 109) { Control(ROWS[0], HbSegmentedType.Underline) }
    }
}

/**
 * Hoja `Tab Item`: la opción suelta. El fondo o el indicador de la seleccionada los pinta la fila del control: aquí se
 * pinta con la misma función para una fila de una opción.
 */
@Composable
private fun TabItemSheet() {
    val cells = listOf(
        Triple(HbSegmentedType.Segment, false, false),
        Triple(HbSegmentedType.Segment, true, false),
        Triple(HbSegmentedType.Underline, false, false),
        Triple(HbSegmentedType.Underline, true, false),
        Triple(HbSegmentedType.Segment, false, true),
        Triple(HbSegmentedType.Segment, true, true),
        Triple(HbSegmentedType.Underline, false, true),
        Triple(HbSegmentedType.Underline, true, true),
    )
    cells.forEachIndexed { i, (type, selected, focused) ->
        At(33 + i * 98, if (type == HbSegmentedType.Segment) 39 else 33) {
            val selection = if (selected) {
                Modifier.hbTabSelection(type, count = 1, color = HbTheme.colors.bgInverse) { 0f }
            } else {
                Modifier
            }
            // La opción abraza su etiqueta con el padding de 12 de la ficha (74 de ancho con «Global»).
            Box(selection) {
                HbTabItem(
                    text = "Global",
                    selected = selected,
                    type = type,
                    onClick = {},
                    interactionSource = rememberShownInteraction(if (focused) Shown.Focused else Shown.Default),
                )
            }
        }
    }
}

/** Cuatro opciones en 358: «Progreso» cabe con menos padding; «Clasificación» y «Estadísticas» se cortan con «…». */
@Composable
private fun LongLabels() {
    val items = listOf("Clasificación", "Hits", "Progreso", "Estadísticas")
    At(16, 16) { Control(items, HbSegmentedType.Segment) }
    At(16, 68) { Control(items, HbSegmentedType.Underline) }
}
