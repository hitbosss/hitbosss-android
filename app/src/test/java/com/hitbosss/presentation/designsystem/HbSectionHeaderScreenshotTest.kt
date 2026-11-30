package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Box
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
import com.hitbosss.presentation.designsystem.components.HbSectionHeader
import com.hitbosss.presentation.designsystem.components.HbSectionHeaderType
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbSectionHeader` con la disposición de su ficha (`Lists/Ficha · Section Header`), para `/figma-check`:
 * - sección 03 «Variantes»: X 95 Y 1353 W 1166 H 60 (Subtle, Plain y Band de 366 × 40 en X 105, 495 y 885, Y 1363).
 * - sección 04 «Light / Dark»: tarjetas en X 80 / 812, Y 1657, W 708 H 226 (Subtle, Plain y Band en X 105, Y 1714,
 *   1766 y 1818).
 * - Sin meta, título largo y letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbSectionHeaderScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun variantsLight() = capture(1166, 60) { Variants() }

    @Test @Config(qualifiers = DARK)
    fun variantsDark() = capture(1166, 60) { Variants() }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 226) { Card("Light") }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 226) { Card("Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun withoutMetaLight() = capture(390, 180) { WithoutMeta() }

    @Test @Config(qualifiers = DARK)
    fun withoutMetaDark() = capture(390, 180) { WithoutMeta() }

    @Test @Config(qualifiers = LIGHT)
    fun largeFontLight() = capture(390, 260) { HbFontScale(2f) { WithoutMeta() } }

    // Letra al 200 % con el ancho del pie de Ver Hit (306): el título no cabe al lado de la meta sin partirse y la meta
    // va debajo (F15.38); en fila, el que sí cabe.
    @Test @Config(qualifiers = LIGHT)
    fun largeFontStackedLight() = capture(338, 240) { HbFontScale(2f) { Stacked() } }

    @Test @Config(qualifiers = DARK)
    fun largeFontStackedDark() = capture(338, 240) { HbFontScale(2f) { Stacked() } }

    private companion object {
        const val LIGHT = "es-rES-w1200dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w1200dp-h844dp-night-xxhdpi"
    }
}

private val HEADER_WIDTH = 366.dp

@Composable
private fun Header(type: HbSectionHeaderType, title: String = "Élite", meta: String? = "105–109 kg") {
    HbSectionHeader(title = title, modifier = Modifier.width(HEADER_WIDTH), type = type, meta = meta)
}

@Composable
private fun Variants() {
    HbSectionHeaderType.entries.forEachIndexed { i, type -> At(10 + i * 390, 10) { Header(type) } }
}

@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 226.dp, label)
        HbSectionHeaderType.entries.forEachIndexed { i, type -> At(25, 57 + i * 52) { Header(type) } }
    }
}

/** Sin meta y con un título que no cabe junto a la meta (ranking: «Avanzado» · «140–169 kg»). */
@Composable
private fun WithoutMeta() {
    Column(Modifier.padding(HbSpacing.md)) {
        Header(HbSectionHeaderType.Subtle, title = "Cuenta", meta = null)
        Header(HbSectionHeaderType.Plain, title = "Avanzado", meta = "140–169 kg")
        Header(HbSectionHeaderType.Band, title = "Intermedio y principiante de categoría", meta = "100–139 kg")
    }
}

/** El pie de Ver Hit con letra muy grande: «Avanzado» · «Desde 140 kg» (meta debajo) y «Élite» · «170 kg» (en fila). */
@Composable
private fun Stacked() {
    Column(Modifier.padding(HbSpacing.md)) {
        HbSectionHeader("Avanzado", Modifier.width(306.dp), type = HbSectionHeaderType.Band, meta = "Desde 140 kg")
        HbSectionHeader("Élite", Modifier.width(306.dp), type = HbSectionHeaderType.Subtle, meta = "170 kg")
    }
}
