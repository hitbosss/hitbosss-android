package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbHero
import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.feature.ranking.OFFICIAL_LIFTS
import com.hitbosss.presentation.feature.ranking.RankingCarousel
import com.hitbosss.presentation.feature.ranking.competitorsText
import com.hitbosss.presentation.feature.ranking.heroOverlineRes
import com.hitbosss.presentation.feature.ranking.heroPhoto
import com.hitbosss.presentation.feature.ranking.heroTitleRes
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
 * - Los 9 ejercicios del carrusel con sus textos reales (F15.36), en es y en y con la letra al 130 %: el título parte
 *   en la columna de 183 de `Ranking/Hero · Los 12 ejercicios` («Peso muerto / sumo», «Sumo / deadlift»).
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

    @Test @Config(qualifiers = ALL_LIGHT)
    fun allExercisesLight() = capture(390, ALL_HEIGHT) { AllExercises() }

    @Test @Config(qualifiers = ALL_DARK)
    fun allExercisesDark() = capture(390, ALL_HEIGHT) { AllExercises() }

    @Test @Config(qualifiers = ALL_EN_LIGHT)
    fun allExercisesEnLight() = capture(390, ALL_HEIGHT) { AllExercises() }

    @Test @Config(qualifiers = ALL_LIGHT)
    fun allExercisesFont130Light() = capture(390, ALL_HEIGHT) { HbFontScale(1.3f) { AllExercises() } }

    @Test @Config(qualifiers = ALL_EN_LIGHT)
    fun allExercisesFont130EnLight() = capture(390, ALL_HEIGHT) { HbFontScale(1.3f) { AllExercises() } }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
        const val TALL_LIGHT = "es-rES-w390dp-h900dp-xxhdpi"
        const val TALL_DARK = "es-rES-w390dp-h900dp-night-xxhdpi"
        const val ALL_LIGHT = "es-rES-w390dp-h1960dp-xxhdpi"
        const val ALL_DARK = "es-rES-w390dp-h1960dp-night-xxhdpi"
        const val ALL_EN_LIGHT = "en-rUS-w390dp-h1960dp-xxhdpi"

        /** 9 Hero de 200 con 16 entre ellos. */
        const val ALL_HEIGHT = 9 * 200 + 8 * 16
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

/** Los 9 Hero del carrusel de Ranking, con los textos y fotos que pinta `RankingHeader` (1.412 competidores). */
@Composable
private fun AllExercises() {
    Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
        RankingCarousel.pages.forEachIndexed { index, page ->
            val count = competitorsText(1412).orEmpty()
            val subtitle = if (page.exercise == ExerciseId.Official) {
                stringResource(
                    R.string.ranking_dot_join,
                    count,
                    pluralStringResource(R.plurals.ranking_official_lifts, OFFICIAL_LIFTS, OFFICIAL_LIFTS),
                )
            } else {
                count
            }
            HbHero(
                overline = stringResource(heroOverlineRes(page.sport, page.exercise)),
                title = stringResource(heroTitleRes(page.sport, page.exercise)),
                subtitle = subtitle,
                onSeeAll = {},
                photo = painterResource(page.heroPhoto()),
                pageCount = RankingCarousel.pages.size,
                currentPage = index,
            )
        }
    }
}
