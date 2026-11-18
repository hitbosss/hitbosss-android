package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbDividerOrientation
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbDivider` con la disposición de su ficha (`Lists/Ficha · Divider`), para `/figma-check`:
 * - sección 03 «Variantes»: X 95 Y 1236 W 403 H 60 (horizontal de 358 en (105, 1265,6); vertical de 40 en (487, 1246)).
 * - sección 04 «Light / Dark»: tarjetas en X 80 / 812, Y 1540, W 708 H 122 (horizontal en (105, 1616,6); vertical en
 *   (475, 1597)).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbDividerScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun variantsLight() = capture(403, 60) { Variants() }

    @Test @Config(qualifiers = DARK)
    fun variantsDark() = capture(403, 60) { Variants() }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 122) { Card("Light") }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 122) { Card("Dark") }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h400dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h400dp-night-xxhdpi"
    }
}

private val HORIZONTAL_LENGTH = 358.dp
private val VERTICAL_LENGTH = 40.dp

@Composable
private fun Lines(horizontalX: Number, horizontalY: Number, verticalX: Number, verticalY: Number) {
    At(horizontalX, horizontalY) { HbDivider(Modifier.width(HORIZONTAL_LENGTH)) }
    At(verticalX, verticalY) { HbDivider(Modifier.height(VERTICAL_LENGTH), HbDividerOrientation.Vertical) }
}

@Composable
private fun Variants() = Lines(10, 29.6f, 392, 10)

@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 122.dp, label)
        Lines(25, 76.6f, 395, 57)
    }
}
