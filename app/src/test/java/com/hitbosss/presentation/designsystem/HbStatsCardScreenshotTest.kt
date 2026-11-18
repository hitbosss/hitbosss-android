package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbDiscipline
import com.hitbosss.presentation.designsystem.components.HbDisciplineShare
import com.hitbosss.presentation.designsystem.components.HbStatsCard
import com.hitbosss.presentation.designsystem.components.HbStatsUnit
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbStatsCard` (358 × 270) con el contenido de sus fichas del Figma, para `/figma-check`:
 * - `Cards/Ficha de estadísticas` (hoja): KG en X 32 Y 32, HP en X 438 Y 32, W 358 H 270.
 * - `Cards/Ficha · Ficha de estadísticas`, sección 04: Dark KG en X 837 Y 2250, Dark HP en X 837 Y 2532 (Light en
 *   X 105, mismas Y).
 * Sin StreetHIT (B3) ni «Ranking global» (B4): esas partes del Figma no se pintan. Los porcentajes son los del Figma
 * (49 y 26 sin el 25 de StreetHIT): la barra reparte el ancho en proporción.
 * - Sin dibujo: 1 ejercicio (singular), sin marcas (barra vacía), una sola disciplina, libras y nombre largo, ancho de
 *   320; letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbStatsCardScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun kgLight() = capture(358, 270) { Kg() }

    @Test @Config(qualifiers = DARK)
    fun kgDark() = capture(358, 270) { Kg() }

    @Test @Config(qualifiers = LIGHT)
    fun hpLight() = capture(358, 270) { Hp() }

    @Test @Config(qualifiers = DARK)
    fun hpDark() = capture(358, 270) { Hp() }

    @Test @Config(qualifiers = LIGHT)
    fun edgeCasesLight() = capture(390, 1180) { EdgeCases() }

    @Test @Config(qualifiers = DARK)
    fun edgeCasesDark() = capture(390, 1180) { EdgeCases() }

    @Test @Config(qualifiers = LIGHT)
    fun largeFontLight() = capture(390, 520) { HbFontScale(2f) { Column(Modifier.padding(HbSpacing.md)) { Kg() } } }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h1280dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h1280dp-night-xxhdpi"
    }
}

private fun shares(power: Int, cross: Int) =
    listOf(HbDisciplineShare(HbDiscipline.PowerHit, power), HbDisciplineShare(HbDiscipline.CrossHit, cross))

@Composable
private fun Kg() = HbStatsCard(HbStatsUnit.KG, "1.269,8", 9, shares(49, 26), "Peso muerto", "262,5 kg")

@Composable
private fun Hp() = HbStatsCard(HbStatsUnit.HP, "12.000", 9, shares(56, 22), "Peso muerto", "1.980 HP")

@Composable
private fun EdgeCases() {
    Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
        HbStatsCard(HbStatsUnit.KG, "220", 1, shares(100, 0), "Sentadilla", "220 kg")
        HbStatsCard(HbStatsUnit.HP, "0", 0, shares(0, 0), "—", "—")
        HbStatsCard(HbStatsUnit.LBS, "2.099,5", 7, shares(66, 34), "Peso muerto sumo", "573,2 lbs")
        HbStatsCard(
            HbStatsUnit.HP,
            "12.345,6",
            10,
            shares(50, 50),
            "Clean & Jerk",
            "101,6 HP",
            modifier = Modifier.width(320.dp),
        )
    }
}
