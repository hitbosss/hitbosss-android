package com.hitbosss.presentation.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbSpinnerSize
import com.hitbosss.presentation.designsystem.components.HbSpinnerTone
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbSpinner` con el reloj congelado ([captureFrozenSheet]), con la disposición de sus hojas para `/figma-check`:
 * - `Feedback/Spinner` (hoja de variantes, 264 × 264): filas Brand, Neutral e Inverse (Y 32, 112, 192) y columnas S,
 *   M y L (X 32, 112, 192), en reposo (el Figma dibuja el arco de las 12 a las 9). Inverse es blanco sobre blanco,
 *   como en la hoja (Preguntas 25).
 * - `Feedback/Ficha · Spinner`, sección 04: tarjetas Light (X 80) y Dark (X 812), Y 1631, 708 × 98, con S Brand,
 *   Neutral e Inverse en (25, 57), (53, 57) y (81, 57).
 * - Sin dibujo: a los 200 ms (un cuarto de vuelta), Inverse sobre `bg/brand`, el botón cargando y «Quitar animaciones»
 *   (a los 200 ms sigue en reposo).
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbSpinnerScreenshotTest {

    private val motion = object : MotionDurationScale {
        override var scaleFactor = 1f
    }

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>(effectContext = motion)

    @Test @Config(qualifiers = LIGHT)
    fun sheetLight() = compose.captureFrozenSheet(264, 264, atMillis = 0) { Sheet() }

    @Test @Config(qualifiers = DARK)
    fun sheetDark() = compose.captureFrozenSheet(264, 264, atMillis = 0) { Sheet() }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = compose.captureFrozenSheet(708, 98, atMillis = 0) { Card("Light") }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = compose.captureFrozenSheet(708, 98, atMillis = 0) { Card("Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun quarterTurnLight() = compose.captureFrozenSheet(390, 300, atMillis = 200) { Undrawn() }

    @Test @Config(qualifiers = DARK)
    fun quarterTurnDark() = compose.captureFrozenSheet(390, 300, atMillis = 200) { Undrawn() }

    @Test @Config(qualifiers = LIGHT)
    fun reducedMotionLight() {
        motion.scaleFactor = 0f
        compose.captureFrozenSheet(390, 300, atMillis = 200) { Undrawn() }
    }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h844dp-night-xxhdpi"
    }
}

@Composable
private fun Sheet() {
    HbSpinnerTone.entries.forEachIndexed { row, tone ->
        HbSpinnerSize.entries.forEachIndexed { column, size ->
            At(32 + 80 * column, 32 + 80 * row) { HbSpinner(tone = tone, size = size) }
        }
    }
}

@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 98.dp, label)
        HbSpinnerTone.entries.forEachIndexed { i, tone ->
            At(25 + 28 * i, 57) { HbSpinner(tone = tone, size = HbSpinnerSize.S) }
        }
    }
}

/** Los tres tonos y tamaños (Inverse sobre `bg/brand`) y el botón cargando. */
@Composable
private fun Undrawn() {
    Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
        HbSpinnerTone.entries.forEach { tone ->
            Row(
                modifier = Modifier
                    .background(if (tone == HbSpinnerTone.Inverse) HbTheme.colors.bgBrand else HbTheme.colors.bgCanvas)
                    .padding(HbSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(HbSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HbSpinnerSize.entries.forEach { size -> HbSpinner(tone = tone, size = size) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
            HbButton("Grabar Hit", {}, loading = true)
            HbButton("Grabar Hit", {}, type = HbButtonType.Tertiary, loading = true)
        }
    }
}
