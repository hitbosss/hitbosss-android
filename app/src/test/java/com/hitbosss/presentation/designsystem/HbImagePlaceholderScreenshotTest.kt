package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbImagePlaceholder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbImagePlaceholder` como lo dibuja la foto del Event Card (el único sitio del Figma con imagen de contenido sin
 * foto), para `/figma-check`:
 * - claro: `Cards/Event Card`, X 17 Y 17 W 324 H 120 (radio 12; la etiqueta «Activo» de encima es del Event Card).
 * - oscuro: `Cards/Ficha · Event Card`, sección 04, tarjeta Dark: X 854 Y 2180 W 324 H 120.
 * - Otros tamaños (cuadrado de miniatura y franja), sin dibujo.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbImagePlaceholderScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun eventPhotoLight() = capture(324, 120) { EventPhoto() }

    @Test @Config(qualifiers = DARK)
    fun eventPhotoDark() = capture(324, 120) { EventPhoto() }

    @Test @Config(qualifiers = LIGHT)
    fun sizesLight() = capture(390, 120) { Sizes() }

    @Test @Config(qualifiers = DARK)
    fun sizesDark() = capture(390, 120) { Sizes() }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}

@Composable
private fun EventPhoto() {
    HbImagePlaceholder(Modifier.size(324.dp, 120.dp).clip(RoundedCornerShape(HbRadius.sm)))
}

@Composable
private fun Sizes() {
    Row(Modifier.padding(HbSpacing.md), horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
        HbImagePlaceholder(Modifier.size(88.dp).clip(RoundedCornerShape(HbRadius.xs)))
        HbImagePlaceholder(Modifier.size(56.dp))
        HbImagePlaceholder(Modifier.size(180.dp, 88.dp).clip(RoundedCornerShape(HbRadius.md)))
    }
}
