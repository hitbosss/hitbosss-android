package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbStat
import com.hitbosss.presentation.designsystem.components.HbStatSize
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbStat` con la disposición de sus fichas del Figma, para `/figma-check`:
 * - `Cards/Stat` (hoja de variantes): X 0 Y 0 W 453 H 126; L, M y S alineados por abajo (y 93) desde X 33, 178 y 323.
 * - `Cards/Ficha · Stat`, sección 04: tarjetas Light X 80 / Dark X 812, Y 1573, W 708 H 142; L, M y S
 *   centrados (y 87) desde X 25, 134 y 243 de la tarjeta.
 * - Sin dibujo: sin etiqueta, sin unidad, cifras largas, etiqueta en dos líneas; letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbStatScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun variantsLight() = capture(453, 126) { Variants() }

    @Test @Config(qualifiers = DARK)
    fun variantsDark() = capture(453, 126) { Variants() }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 142) { Card("Light") }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 142) { Card("Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun optionalPartsLight() = capture(390, 220) { OptionalParts() }

    @Test @Config(qualifiers = DARK)
    fun optionalPartsDark() = capture(390, 220) { OptionalParts() }

    @Test @Config(qualifiers = LIGHT)
    fun largeFontLight() = capture(390, 260) { HbFontScale(2f) { OptionalParts() } }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h844dp-night-xxhdpi"
    }
}

private const val LABEL = "Peso levantado"

/** Hoja de variantes: los tres tamaños alineados por abajo (60, 52 y 44 de alto, base en y 93). */
@Composable
private fun Variants() {
    listOf(Triple(33, 33, HbStatSize.L), Triple(178, 41, HbStatSize.M), Triple(323, 49, HbStatSize.S))
        .forEach { (x, y, size) -> At(x, y) { HbStat("180", size = size, label = LABEL, unit = "kg") } }
}

/** Sección 04: tarjeta Light/Dark con los tres tamaños centrados en vertical (y 87). */
@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 142.dp, label)
        listOf(Triple(25, 57, HbStatSize.L), Triple(134, 61, HbStatSize.M), Triple(243, 65, HbStatSize.S))
            .forEach { (x, y, size) -> At(x, y) { HbStat("180", size = size, label = LABEL, unit = "kg") } }
    }
}

/** Sin dibujo en el Figma: partes opcionales y textos largos. */
@Composable
private fun OptionalParts() {
    Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
        Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.lg), verticalAlignment = Alignment.Bottom) {
            HbStat("#7", size = HbStatSize.L)
            HbStat("152,5", size = HbStatSize.M, unit = "kg")
            HbStat("90,2", size = HbStatSize.S, label = "HitPoints", unit = "HP")
            HbStat("24,1", size = HbStatSize.S, label = "IMC")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.lg), verticalAlignment = Alignment.Bottom) {
            HbStat("1.269,8", size = HbStatSize.L, label = "Peso total", unit = "lbs")
            HbStat("336,18", modifier = Modifier.width(100.dp), size = HbStatSize.M, label = "Peso levantado en el Hit", unit = "lbs")
        }
    }
}
