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
import com.hitbosss.presentation.designsystem.components.HbProgressBar
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbProgressBar` con la disposición de sus hojas, para `/figma-check`:
 * - `Feedback/Progress Bar` (hoja de variantes, 406 × 164): 0, 25, 50, 75 y 100 % de 358 en X 24, Y 24 + 28·i.
 * - `Feedback/Ficha · Progress Bar`, sección 04: tarjetas Light (X 80) y Dark (X 812), Y 1608, 708 × 150, con las
 *   barras en (25, 57 + 16·i).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbProgressBarScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun sheetLight() = capture(406, 164) { Sheet() }

    @Test @Config(qualifiers = DARK)
    fun sheetDark() = capture(406, 164) { Sheet() }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 150) { Card("Light") }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 150) { Card("Dark") }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h844dp-night-xxhdpi"
    }
}

private val VALUES = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)

@Composable
private fun Sheet() {
    VALUES.forEachIndexed { i, value -> At(24, 24 + 28 * i) { HbProgressBar({ value }, Modifier.width(358.dp)) } }
}

@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 150.dp, label)
        VALUES.forEachIndexed { i, value -> At(25, 57 + 16 * i) { HbProgressBar({ value }, Modifier.width(358.dp)) } }
    }
}
