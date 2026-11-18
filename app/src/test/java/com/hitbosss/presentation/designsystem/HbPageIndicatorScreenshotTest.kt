package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbPageIndicator
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbPageIndicator` con la disposición de sus fichas del Figma, para `/figma-check`:
 * - `Navigation/Page Indicator` (hoja): X 0 Y 0 W 450 H 70; 3, 5, 9 y 13 pasos desde X 33, 101, 185 y 301, Y 33.
 * - `Navigation/Ficha · Page Indicator`, sección 04: tarjetas Light X 80 / Dark X 812, Y 1437, W 708 H 86; desde X 25,
 *   73, 137 y 233 de la tarjeta, Y 57.
 * - Sin dibujo: paso activo en medio y al final, sobre foto (`onMedia`, colores del oscuro en los dos temas).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbPageIndicatorScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun variantsLight() = capture(450, 70) { Variants() }

    @Test @Config(qualifiers = DARK)
    fun variantsDark() = capture(450, 70) { Variants() }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 86) { Card("Light") }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 86) { Card("Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun positionsLight() = capture(180, 120) { Positions() }

    @Test @Config(qualifiers = DARK)
    fun positionsDark() = capture(180, 120) { Positions() }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h844dp-night-xxhdpi"
    }
}

@Composable
private fun Variants() {
    listOf(33 to 3, 101 to 5, 185 to 9, 301 to 13).forEach { (x, count) ->
        At(x, 33) { HbPageIndicator(pageCount = count, currentPage = 0) }
    }
}

@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 86.dp, label)
        listOf(25 to 3, 73 to 5, 137 to 9, 233 to 13).forEach { (x, count) ->
            At(x, 57) { HbPageIndicator(pageCount = count, currentPage = 0) }
        }
    }
}

/** Paso activo en medio y al final; sobre la foto del Hero con `onMedia`. */
@Composable
private fun Positions() {
    Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
        HbPageIndicator(pageCount = 9, currentPage = 4)
        HbPageIndicator(pageCount = 9, currentPage = 8)
        Box(Modifier.paint(hbHeroTestPhoto(), contentScale = ContentScale.Crop).padding(HbSpacing.xs)) {
            HbPageIndicator(pageCount = 9, currentPage = 1, onMedia = true)
        }
    }
}
