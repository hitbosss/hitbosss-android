package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbTag
import com.hitbosss.presentation.designsystem.components.HbTagType
import com.hitbosss.presentation.designsystem.icons.HbIcons
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbTag` con la disposición de su ficha (`Tags and badges/Ficha · Tag`), para `/figma-check`:
 * - sección 03 «Variantes»: X 95 Y 1270 W 490 H 42 (los 8 tipos cada 61 desde X 105, Y 1281).
 * - sección 04 «Light / Dark»: tarjetas en X 80 / 812, Y 1555, W 708 H 102 (6 tipos cada 49; Error e Info no están).
 * - Con icono (P14, sin dibujo) y con textos reales de nivel.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbTagScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun variantsLight() = capture(490, 42) { Variants() }

    @Test @Config(qualifiers = DARK)
    fun variantsDark() = capture(490, 42) { Variants() }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 102) { Card("Light") }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 102) { Card("Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun withIconLight() = capture(560, 64) { WithIcon() }

    @Test @Config(qualifiers = DARK)
    fun withIconDark() = capture(560, 64) { WithIcon() }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h400dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h400dp-night-xxhdpi"
    }
}

private const val LABEL = "Tag"

@Composable
private fun Variants() {
    HbTagType.entries.forEachIndexed { i, type -> At(10 + i * 61, 11) { HbTag(LABEL, type = type) } }
}

@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 102.dp, label)
        HbTagType.entries.take(6).forEachIndexed { i, type -> At(25 + i * 49, 57) { HbTag(LABEL, type = type) } }
    }
}

/** Icono de 12 a 2 del texto (P14) y textos de nivel y estado como los de las pantallas. */
@Composable
private fun WithIcon() {
    val samples = listOf(
        Triple("Élite", HbTagType.Inverse, HbIcons.MilitaryTechFill),
        Triple("En ranking", HbTagType.Success, HbIcons.Check),
        Triple("Superado", HbTagType.Neutral, HbIcons.History),
        Triple("Revisa el peso", HbTagType.Warning, HbIcons.WarningFill),
        Triple("Error", HbTagType.Error, HbIcons.Error),
        Triple("Nuevo", HbTagType.Info, HbIcons.InfoFill),
    )
    samples.forEachIndexed { i, (text, type, icon) ->
        At(16 + (i % 4) * 136, 12 + (i / 4) * 28) { HbTag(text, type = type, icon = painterResource(icon)) }
    }
    // Sin icono, para comparar el ancho.
    At(16 + 2 * 136, 40) { HbTag("Élite", type = HbTagType.BrandSubtle) }
    At(16 + 3 * 136, 40) { HbTag("Élite", type = HbTagType.Brand) }
}
