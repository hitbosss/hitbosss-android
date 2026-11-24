package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbChartColor
import com.hitbosss.presentation.designsystem.components.HbChartGlyph
import com.hitbosss.presentation.designsystem.components.HbChartLegend
import com.hitbosss.presentation.designsystem.components.HbChartLegendEntry
import com.hitbosss.presentation.designsystem.components.HbChartMarker
import com.hitbosss.presentation.designsystem.components.HbChartPoint
import com.hitbosss.presentation.designsystem.components.HbLineChart
import com.hitbosss.presentation.designsystem.components.hbLineChartHeight
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbLineChart` + `HbChartLegend` con los datos de ejemplo del Figma, en las coordenadas de su zona del lienzo para
 * `/figma-check` (no hay ficha del DS: se compara con las pantallas):
 * - Semana (M4): `Metricas/Fisico/Flujo 07|08|09`, zona X 545 Y 560, 310 × 225 (peso, grasa, músculo).
 * - Fuerza (tarjeta Evolución): `Metricas/Fuerza/Flujo 17`, zona X 545 Y 565, 310 × 225.
 * - Mes (MTF-10.2): `Metricas/Fisico/Flujo 10`, zona X 1050 Y 590, 340 × 260.
 * Fondo `bg/surface` (la tarjeta). El oscuro se revisa contra los tokens (el Figma solo dibuja claro).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbLineChartScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent {
            HbSheet(width.dp, height.dp) {
                Box(Modifier.fillMaxSize().background(HbTheme.colors.bgSurface)) { content() }
            }
        }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun weekWeightLight() = capture(310, 225) { Week(HbChartColor.Weight, "Peso") }

    @Test @Config(qualifiers = DARK)
    fun weekWeightDark() = capture(310, 225) { Week(HbChartColor.Weight, "Peso") }

    @Test @Config(qualifiers = LIGHT)
    fun weekFatLight() = capture(310, 225) { Week(HbChartColor.Fat, "Grasa") }

    @Test @Config(qualifiers = DARK)
    fun weekFatDark() = capture(310, 225) { Week(HbChartColor.Fat, "Grasa") }

    @Test @Config(qualifiers = LIGHT)
    fun weekMuscleLight() = capture(310, 225) { Week(HbChartColor.Muscle, "Músculo") }

    @Test @Config(qualifiers = DARK)
    fun weekMuscleDark() = capture(310, 225) { Week(HbChartColor.Muscle, "Músculo") }

    @Test @Config(qualifiers = LIGHT)
    fun weekStrengthLight() = capture(310, 225) { Strength() }

    @Test @Config(qualifiers = DARK)
    fun weekStrengthDark() = capture(310, 225) { Strength() }

    @Test @Config(qualifiers = LIGHT)
    fun monthWeightLight() = capture(340, 260) { Month() }

    @Test @Config(qualifiers = DARK)
    fun monthWeightDark() = capture(340, 260) { Month() }

    /** Casos límite sin Figma: un solo punto, todos iguales sin objetivo, valores grandes con un Hit resaltado. */
    @Test @Config(qualifiers = LIGHT)
    fun edgeCasesLight() = capture(310, 600) { EdgeCases() }

    @Test @Config(qualifiers = DARK)
    fun edgeCasesDark() = capture(310, 600) { EdgeCases() }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}

private val WEEK = listOf("L", "M", "X", "J", "V", "S", "D")
private val MONTH = listOf("1", "5", "10", "15", "20", "25", "30")
private const val GOAL = "Objetivo"

private fun day(d: Int, value: Double, marker: HbChartMarker = HbChartMarker.Record) =
    HbChartPoint(d / 6f, value, marker)

@Composable
private fun Week(color: HbChartColor, metric: String) {
    At(8, 8) {
        HbLineChart(
            points = listOf(day(0, 72.5), day(1, 70.6), day(3, 70.6), day(4, 71.0)),
            xLabels = WEEK,
            color = color,
            goal = 75.0,
            modifier = Modifier.size(294.dp, hbLineChartHeight(132.dp)),
        )
    }
    At(8, 199) {
        HbChartLegend(
            listOf(HbChartLegendEntry(HbChartGlyph.Record, metric), HbChartLegendEntry(HbChartGlyph.Goal, GOAL)),
            color,
        )
    }
}

@Composable
private fun Strength() {
    At(8, 7.7) {
        HbLineChart(
            points = listOf(
                day(0, 120.0), day(1, 118.0), day(3, 124.0, HbChartMarker.Hit), day(4, 121.0), day(6, 125.0),
            ),
            xLabels = WEEK,
            color = HbChartColor.Strength,
            goal = 135.0,
            tickCount = 4,
            modifier = Modifier.size(294.dp, hbLineChartHeight(139.3.dp)),
        )
    }
    At(8, 202) {
        HbChartLegend(
            listOf(
                HbChartLegendEntry(HbChartGlyph.Record, "Registro"),
                HbChartLegendEntry(HbChartGlyph.Hit, "Hit"),
                HbChartLegendEntry(HbChartGlyph.Goal, GOAL),
            ),
            HbChartColor.Strength,
        )
    }
}

@Composable
private fun Month() {
    At(13, 6) {
        HbLineChart(
            points = listOf(72.6, 72.1, 71.5, 71.1, 70.9, 70.7, 70.5).mapIndexed { i, v -> day(i, v) },
            xLabels = MONTH,
            color = HbChartColor.Weight,
            goal = 75.0,
            modifier = Modifier.size(326.dp, hbLineChartHeight(164.7.dp)),
        )
    }
    At(13, 229.3) {
        HbChartLegend(
            listOf(HbChartLegendEntry(HbChartGlyph.Record, "Peso"), HbChartLegendEntry(HbChartGlyph.Goal, GOAL)),
            HbChartColor.Weight,
        )
    }
}

@Composable
private fun EdgeCases() {
    val size = Modifier.size(294.dp, hbLineChartHeight(132.dp))
    At(8, 8) { HbLineChart(listOf(day(2, 70.4)), WEEK, HbChartColor.Weight, size) }
    At(8, 200) {
        HbLineChart(listOf(day(0, 18.0), day(2, 18.0), day(5, 18.0)), WEEK, HbChartColor.Fat, size)
    }
    At(8, 392) {
        HbLineChart(
            listOf(day(0, 1180.0), day(2, 1245.0), day(4, 1320.0, HbChartMarker.Hit)),
            WEEK, HbChartColor.Strength, size, goal = 1500.0,
        )
    }
}
