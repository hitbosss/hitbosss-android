package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbSheetHandle
import com.hitbosss.presentation.designsystem.components.HbSheetHeader
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbSheetHandle` + `HbSheetHeader` (lo que dibuja la ficha «Sheet Header»: asa y fila) con la disposición de sus fichas
 * del Figma, para `/figma-check`:
 * - `Navigation/Sheet Header` (hoja, Android): X 0 Y 0 W 422 H 100; la hoja de 390 en (16, 16) con «Ordenar por».
 * - `Navigation/Ficha · Sheet Header`, sección 04: tarjetas Light X 80 / Dark X 812, Y 1654, W 708 H 142; la hoja en
 *   (25, 57) de la tarjeta.
 * - Sin dibujo: sin «Cerrar» (Show close = false), título largo en dos líneas y «Cerrar» en otro texto.
 * Fondo `bg/canvas` como las fichas (en una hoja real, `bg/surface`: ver `HbModalSheetScreenshotTest`).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbSheetHeaderScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun variantsLight() = capture(422, 100) { At(16, 16) { Header("Ordenar por") } }

    @Test @Config(qualifiers = DARK)
    fun variantsDark() = capture(422, 100) { At(16, 16) { Header("Ordenar por") } }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 142) { Box { ThemeCard(708.dp, 142.dp, "Android · Light"); At(25, 57) { Header("Ordenar por") } } }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 142) { Box { ThemeCard(708.dp, 142.dp, "Android · Dark"); At(25, 57) { Header("Ordenar por") } } }

    @Test @Config(qualifiers = LIGHT)
    fun undrawnLight() = capture(422, 260) { Undrawn() }

    @Test @Config(qualifiers = DARK)
    fun undrawnDark() = capture(422, 260) { Undrawn() }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h844dp-night-xxhdpi"
    }
}

/** Asa y fila, como la ficha: 390 de ancho, la fila desde 12. */
@Composable
private fun Header(title: String, showClose: Boolean = true, closeLabel: String? = null) {
    Column(Modifier.width(390.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        HbSheetHandle()
        if (closeLabel == null) {
            HbSheetHeader(title = title, showClose = showClose)
        } else {
            HbSheetHeader(title = title, showClose = showClose, closeLabel = closeLabel)
        }
    }
}

@Composable
private fun Undrawn() {
    At(16, 16) {
        Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
            Header("Nivel del levantamiento", showClose = false)
            Header("Categoría de edad del competidor en el momento del levantamiento")
            Header("Elige el ejercicio", closeLabel = "Listo")
        }
    }
}
