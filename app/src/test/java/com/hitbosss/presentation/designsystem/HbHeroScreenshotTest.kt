package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbHero
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbHero` (390 × 200) con el contenido de sus fichas del Figma, para `/figma-check`:
 * - `Cards/Hero` (hoja): X 0 Y 0 W 390 H 200, con la foto de la ficha ([hbHeroTestPhoto]) y 13 pasos.
 * - `Cards/Ficha · Hero`, sección 04: Light X 105 / Dark X 837, Y 2057, W 390 H 200 (iguales: modo oscuro fijo).
 * - Título en dos líneas: `Ranking/Flujo 02` RNK-02.3, X 1540 Y 360 W 390 H 200 («Press / de banca»: el Figma parte
 *   la línea a mano; aquí, con el salto en el texto).
 * - Sin dibujo: sin foto, sin indicador, título que no cabe en dos líneas (elipsis), foco de «Ver todos», paso activo
 *   en medio; letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbHeroScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun photoLight() = capture(390, 200) { Squat() }

    @Test @Config(qualifiers = DARK)
    fun photoDark() = capture(390, 200) { Squat() }

    @Test @Config(qualifiers = LIGHT)
    fun twoLineTitleLight() = capture(390, 200) { BenchPress() }

    @Test @Config(qualifiers = DARK)
    fun twoLineTitleDark() = capture(390, 200) { BenchPress() }

    @Test @Config(qualifiers = TALL_LIGHT)
    fun statesLight() = capture(390, 848) { States() }

    @Test @Config(qualifiers = TALL_DARK)
    fun statesDark() = capture(390, 848) { States() }

    @Test @Config(qualifiers = LIGHT)
    fun largeFontLight() = capture(390, 200) { HbFontScale(2f) { Squat() } }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
        const val TALL_LIGHT = "es-rES-w390dp-h900dp-xxhdpi"
        const val TALL_DARK = "es-rES-w390dp-h900dp-night-xxhdpi"
    }
}

@Composable
private fun Squat() =
    HbHero("PowerHit", "Sentadilla", "1.412 competidores", onSeeAll = {}, photo = hbHeroTestPhoto(), pageCount = 13)

@Composable
private fun BenchPress() =
    HbHero("Powerhit", "Press\nde banca", "1.248 competidores", onSeeAll = {}, photo = hbHeroTestPhoto(), pageCount = 9, currentPage = 2)

/** Sin foto (sumatorio), sin indicador, título largo con elipsis y foco del botón. */
@Composable
private fun States() {
    Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
        HbHero("Sumatorio", "Powerhit", "874 competidores · 3 ejercicios", onSeeAll = {}, pageCount = 9)
        HbHero("Crosshit", "Snatch", "1.586 competidores", onSeeAll = {}, photo = hbHeroTestPhoto())
        HbHero(
            "Powerhit",
            "Peso muerto sumo con déficit y pausa",
            "1.248 competidores",
            onSeeAll = {},
            photo = hbHeroTestPhoto(),
            pageCount = 9,
            currentPage = 4,
        )
        HbHero(
            "Powerhit",
            "Peso muerto",
            "2.003 competidores",
            onSeeAll = {},
            pageCount = 9,
            currentPage = 8,
            interactionSource = rememberShownInteraction(Shown.Focused),
        )
    }
}
