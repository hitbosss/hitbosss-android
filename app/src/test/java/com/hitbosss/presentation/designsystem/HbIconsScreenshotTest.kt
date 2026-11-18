package com.hitbosss.presentation.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.icons.equivalenceColumns
import com.hitbosss.presentation.designsystem.icons.mostUsedIcons
import com.hitbosss.presentation.designsystem.icons.outlineOnlyIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Láminas de `HbIcons` en claro y oscuro con la disposición de las páginas del Figma, para `/figma-check`:
 * 06 · Icons (los 40 más usados) y las tres columnas de «Iconos · Equivalencias Android / iOS» (los 85 conceptos;
 * la columna iOS queda vacía). Aparte, las variantes de contorno que el Figma no dibuja (P9).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbIconsScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(content: @Composable () -> Unit) {
        compose.setContent {
            HbTheme {
                Box(Modifier.testTag(SHEET).background(HbTheme.colors.bgCanvas)) { content() }
            }
        }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    // 06 · Icons: rejilla de 8 × 5 tarjetas (x 80, y 333, 1392 × 514).

    @Test @Config(qualifiers = MOST_USED)
    fun mostUsedLight() = capture { MostUsedSheet() }

    @Test @Config(qualifiers = MOST_USED_NIGHT)
    fun mostUsedDark() = capture { MostUsedSheet() }

    // Iconos · Equivalencias Android / iOS: columnas en x 40, 550 y 1060, desde y 150 (cabecera), 500 de ancho.

    @Test @Config(qualifiers = EQUIVALENCES)
    fun equivalences1Light() = capture { EquivalenceColumn(0) }

    @Test @Config(qualifiers = EQUIVALENCES_NIGHT)
    fun equivalences1Dark() = capture { EquivalenceColumn(0) }

    @Test @Config(qualifiers = EQUIVALENCES)
    fun equivalences2Light() = capture { EquivalenceColumn(1) }

    @Test @Config(qualifiers = EQUIVALENCES_NIGHT)
    fun equivalences2Dark() = capture { EquivalenceColumn(1) }

    @Test @Config(qualifiers = EQUIVALENCES)
    fun equivalences3Light() = capture { EquivalenceColumn(2) }

    @Test @Config(qualifiers = EQUIVALENCES_NIGHT)
    fun equivalences3Dark() = capture { EquivalenceColumn(2) }

    @Test @Config(qualifiers = EQUIVALENCES)
    fun outlineVariantsLight() = capture { OutlineVariants() }

    @Test @Config(qualifiers = EQUIVALENCES_NIGHT)
    fun outlineVariantsDark() = capture { OutlineVariants() }

    private companion object {
        const val SHEET = "sheet"
        const val MOST_USED = "es-rES-w1440dp-h700dp-xxhdpi"
        const val MOST_USED_NIGHT = "es-rES-w1440dp-h700dp-night-xxhdpi"
        const val EQUIVALENCES = "es-rES-w520dp-h1200dp-xxhdpi"
        const val EQUIVALENCES_NIGHT = "es-rES-w520dp-h1200dp-night-xxhdpi"
    }
}

@Composable
private fun HbIconGlyph(@DrawableRes icon: Int) {
    Icon(painterResource(icon), contentDescription = null, tint = HbTheme.colors.contentPrimary)
}

/** Tarjetas de 160 × 90 (radio sm, borde border/default) cada 176 × 106; icono arriba y rótulo Body/S debajo. */
@Composable
private fun MostUsedSheet() {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.sm)
    Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
        mostUsedIcons.chunked(MOST_USED_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
                row.forEach { (label, icon) ->
                    Column(
                        Modifier
                            .size(width = 160.dp, height = 90.dp)
                            .background(colors.bgCanvas, shape)
                            .border(HbBorder.thin, colors.borderDefault, shape)
                            .padding(top = 21.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        HbIconGlyph(icon)
                        Spacer(Modifier.height(HbSpacing.sm))
                        HbText(label, HbTheme.type.bodyS, color = colors.contentSecondary)
                    }
                }
            }
        }
    }
}

private const val MOST_USED_PER_ROW = 8

/**
 * Una columna de Equivalencias: cabecera Label/S (AND · iOS · MATERIAL SYMBOLS · SF SYMBOLS) y filas cada 36 con el
 * glifo de Android en x 0, el nombre en x 80 (caja de 146: «check_indeterminate_small» parte en dos líneas, como en el
 * Figma) y el SF Symbol en x 242, todo Body/S centrado con el glifo.
 */
@Composable
private fun EquivalenceColumn(index: Int) {
    val colors = HbTheme.colors
    Column(Modifier.width(500.dp).padding(top = 2.dp)) {
        Box {
            EQUIVALENCE_HEADERS.forEach { (x, text) ->
                HbText(text, HbTheme.type.labelSSemiBold, Modifier.padding(start = x.dp), color = colors.contentTertiary)
            }
        }
        Spacer(Modifier.height(HbSpacing.xs))
        Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
            equivalenceColumns[index].forEach { row ->
                Box(contentAlignment = Alignment.CenterStart) {
                    HbIconGlyph(row.icon)
                    HbText(row.concept, HbTheme.type.bodyS, Modifier.padding(start = 80.dp).width(146.dp))
                    HbText(row.sfSymbol, HbTheme.type.bodyS, Modifier.padding(start = 242.dp))
                }
            }
        }
    }
}

private val EQUIVALENCE_HEADERS = listOf(0 to "And", 40 to "iOS", 80 to "Material Symbols", 242 to "SF Symbols")

/** Las variantes de contorno sin dibujo en el Figma (P9), con el mismo formato de fila. */
@Composable
private fun OutlineVariants() {
    val colors = HbTheme.colors
    Column(Modifier.width(500.dp).padding(top = 2.dp)) {
        HbText("Contorno · sin dibujo en el Figma (P9, P16) o solo en una pantalla (LOG-06.4)", HbTheme.type.labelSSemiBold, color = colors.contentTertiary)
        Spacer(Modifier.height(HbSpacing.xs))
        Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
            outlineOnlyIcons.forEach { (name, icon) ->
                Box(contentAlignment = Alignment.CenterStart) {
                    HbIconGlyph(icon)
                    HbText("HbIcons.$name", HbTheme.type.bodyS, Modifier.padding(start = 80.dp))
                }
            }
        }
    }
}
