package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbAvatar
import com.hitbosss.presentation.designsystem.components.HbAvatarRing
import com.hitbosss.presentation.designsystem.components.HbAvatarSize
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbAvatar` con la disposición de sus fichas del Figma, para `/figma-check`:
 * - `Lists/Ficha · Avatar`, sección 03 «Variantes»: X 95 Y 1261 W 316 H 116 (XL, L, M y S centrados en Y 1319,2, desde
 *   X 105, 225, 305 y 369).
 * - Misma ficha, sección 04 «Light / Dark»: tarjetas en X 80 / 812, Y 1621, W 708 H 178 (XL, L, M y S cada 12 desde X
 *   105, centrados en Y 1726).
 * - Anillos por puesto sobre las filas de `ranking/Ranking Card`: X 16 Y 16 W 120 H 307 (oro, plata, bronce y gris en
 *   filas de 64 cada 81; avatar M con anillo en X 72). La foto del Figma es el damero de «sin imagen»: aquí, la foto
 *   sintética de [hbTestImageLoader].
 * - Tu posición (`ranking/Tu posición`): X 40 Y 30 W 80 H 80, anillo de marca alrededor de la foto.
 * - Estados de la foto (sin dibujo, P2): con foto, cargando, error, sin foto, nombre vacío; tamaños con anillo.
 * - Letra al 200 %: las iniciales no crecen (el círculo tampoco).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbAvatarScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun variantsLight() = capture(316, 116) { Variants() }

    @Test @Config(qualifiers = DARK)
    fun variantsDark() = capture(316, 116) { Variants() }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 178) { Card("Light") }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 178) { Card("Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun rankingRingsLight() = capture(120, 307) { RankingRings() }

    @Test @Config(qualifiers = DARK)
    fun rankingRingsDark() = capture(120, 307) { RankingRings() }

    @Test @Config(qualifiers = LIGHT)
    fun yourPositionLight() = capture(80, 80) { YourPosition() }

    @Test @Config(qualifiers = DARK)
    fun yourPositionDark() = capture(80, 80) { YourPosition() }

    @Test @Config(qualifiers = LIGHT)
    fun photoStatesLight() = capture(460, 240) { PhotoStates() }

    @Test @Config(qualifiers = DARK)
    fun photoStatesDark() = capture(460, 240) { PhotoStates() }

    @Test @Config(qualifiers = LIGHT)
    fun largeFontLight() = capture(390, 136) { HbFontScale(2f) { LargeFont() } }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h844dp-night-xxhdpi"
    }
}

private const val NAME = "marcos_vidal"

/** Las cuatro tallas centradas en una línea (la «y» de la ficha va con decimales: Y 1319,2 − 1261 = 58,2). */
@Composable
private fun Variants() {
    val centerY = 58.2f
    listOf(10 to HbAvatarSize.XL, 130 to HbAvatarSize.L, 210 to HbAvatarSize.M, 274 to HbAvatarSize.S)
        .forEach { (x, size) ->
            At(x, centerY - size.diameter.value / 2) { HbAvatar(NAME, photoUrl = null, size = size) }
        }
}

@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 178.dp, label)
        var x = 25f
        HbAvatarSize.entries.forEach { size ->
            At(x, 105 - size.diameter.value / 2) { HbAvatar(NAME, photoUrl = null, size = size) }
            x += size.diameter.value + 12
        }
    }
}

/** Filas de metal de `Ranking Card` (64 de alto, cada 81) con el avatar M y su anillo a X 72 − 16. */
@Composable
private fun RankingRings() {
    val colors = HbTheme.colors
    val rows: List<Pair<Color, HbAvatarRing>> = listOf(
        colors.gold.surface to HbAvatarRing.Gold,
        colors.silver.surface to HbAvatarRing.Silver,
        colors.bronze.surface to HbAvatarRing.Bronze,
        colors.bgSurface to HbAvatarRing.Neutral,
    )
    rows.forEachIndexed { i, (surface, ring) ->
        At(0, i * 81) {
            Box(Modifier.size(120.dp, 64.dp).background(surface)) {
                At(56, 8) {
                    HbAvatar(NAME, HbTestImages.PHOTO, HbAvatarSize.M, ring = ring, ringGapColor = Color.White)
                }
            }
        }
    }
}

@Composable
private fun YourPosition() {
    At(9, 16) { HbAvatar(NAME, HbTestImages.PHOTO, HbAvatarSize.M, ring = HbAvatarRing.Brand) }
}

/** Foto que llega (con fundido y desde la caché), cargando, error, sin foto, nombre vacío; tallas con anillo. */
@Composable
private fun PhotoStates() {
    Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
        val states = listOf(
            "Foto" to HbTestImages.PHOTO,
            "Caché" to HbTestImages.PHOTO_CACHED,
            "Cargando" to HbTestImages.LOADING,
            "Error" to HbTestImages.BROKEN,
            "Sin foto" to null,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
            states.forEach { (label, url) -> Labelled(label) { HbAvatar("iker_sola", url, HbAvatarSize.L) } }
            Labelled("Vacío") { HbAvatar("", null, HbAvatarSize.L) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
            HbAvatar("laser", HbTestImages.PHOTO, HbAvatarSize.XL, ring = HbAvatarRing.Gold)
            HbAvatar("laser", null, HbAvatarSize.L, ring = HbAvatarRing.Silver)
            HbAvatar("andrew-jhonson1903", null, HbAvatarSize.M, ring = HbAvatarRing.Bronze)
            HbAvatar("energym fit", null, HbAvatarSize.S, ring = HbAvatarRing.Brand)
        }
    }
}

@Composable
private fun LargeFont() {
    Row(
        Modifier.padding(HbSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbAvatarSize.entries.forEach { size -> HbAvatar(NAME, null, size) }
        HbAvatar("iker_sola", null, HbAvatarSize.S, ring = HbAvatarRing.Brand)
    }
}

@Composable
private fun Labelled(label: String, content: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(HbSpacing.xs2)) {
        content()
        HbText(label, HbTheme.type.labelS, color = HbTheme.colors.contentTertiary)
    }
}
