package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbColors
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTextStyle
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbTypography
import com.hitbosss.presentation.designsystem.theme.SairaCondensed
import com.hitbosss.presentation.designsystem.theme.hbElevation
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/**
 * Láminas de tokens de la 4.0 en claro y oscuro, con la misma disposición que las páginas de Foundations del Figma
 * para compararlas con `/figma-check` (marcos en pt en cada test). La lámina de color va en tres trozos y la de
 * tipografía en otros tres para que cada imagen tenga un tamaño manejable a xxhdpi.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbFoundationsScreenshotTest {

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

    // 02 · Colour, «Tokens semánticos · Light / Dark». Claro: x 80, oscuro: x 812 (ancho 708).
    // Trozo 1: y 2241, alto 1064 · trozo 2: y 3266, alto 1212 · trozo 3: y 4386, alto 1092.
    // Los alias («→ grey/550») son los de la colección «Semantic» de la LIBRARY (design/fig-tokens.md), no los
    // rótulos del PDF.

    @Test @Config(qualifiers = COLOUR)
    fun colourBgLight() = capture { ColourPanel(ColourChunk.Bg) }

    @Test @Config(qualifiers = COLOUR_NIGHT)
    fun colourBgDark() = capture { ColourPanel(ColourChunk.Bg) }

    @Test @Config(qualifiers = COLOUR)
    fun colourContentBorderLight() = capture { ColourPanel(ColourChunk.ContentBorder) }

    @Test @Config(qualifiers = COLOUR_NIGHT)
    fun colourContentBorderDark() = capture { ColourPanel(ColourChunk.ContentBorder) }

    @Test @Config(qualifiers = COLOUR)
    fun colourMetalLight() = capture { ColourPanel(ColourChunk.Metal) }

    @Test @Config(qualifiers = COLOUR_NIGHT)
    fun colourMetalDark() = capture { ColourPanel(ColourChunk.Metal) }

    // 03 · Typography, filas de estilos (x 80, ancho 1440): y 644 alto 634 · y 1278 alto 636 · y 1914 alto 555.

    @Test @Config(qualifiers = TYPE)
    fun typographyDisplayTitleFigureLight() = capture { TypeSheet(TypeChunk.DisplayTitleFigure) }

    @Test @Config(qualifiers = TYPE_NIGHT)
    fun typographyDisplayTitleFigureDark() = capture { TypeSheet(TypeChunk.DisplayTitleFigure) }

    @Test @Config(qualifiers = TYPE)
    fun typographyBodyLight() = capture { TypeSheet(TypeChunk.Body) }

    @Test @Config(qualifiers = TYPE_NIGHT)
    fun typographyBodyDark() = capture { TypeSheet(TypeChunk.Body) }

    @Test @Config(qualifiers = TYPE)
    fun typographyLabelLight() = capture { TypeSheet(TypeChunk.Label) }

    @Test @Config(qualifiers = TYPE_NIGHT)
    fun typographyLabelDark() = capture { TypeSheet(TypeChunk.Label) }

    // 04 · Space & Radius (x 80, y 226, ancho 1010) y 05 · Elevation (x 48, y 285, ancho 1000).

    @Test @Config(qualifiers = SPACE)
    fun spaceRadiusBorderLight() = capture { SpaceRadiusBorderSheet() }

    @Test @Config(qualifiers = SPACE_NIGHT)
    fun spaceRadiusBorderDark() = capture { SpaceRadiusBorderSheet() }

    @Test @Config(qualifiers = SPACE)
    fun elevationLight() = capture { ElevationSheet() }

    @Test @Config(qualifiers = SPACE_NIGHT)
    fun elevationDark() = capture { ElevationSheet() }

    private companion object {
        const val SHEET = "sheet"
        const val COLOUR = "es-rES-w720dp-h1300dp-xxhdpi"
        const val COLOUR_NIGHT = "es-rES-w720dp-h1300dp-night-xxhdpi"
        const val TYPE = "es-rES-w1440dp-h700dp-xxhdpi"
        const val TYPE_NIGHT = "es-rES-w1440dp-h700dp-night-xxhdpi"
        const val SPACE = "es-rES-w1020dp-h1300dp-xxhdpi"
        const val SPACE_NIGHT = "es-rES-w1020dp-h1300dp-night-xxhdpi"
    }
}

// ---------------------------------------------------------------------------------------------------------------
// Color

private class Swatch(val token: String, val lightAlias: String, val darkAlias: String, val color: (HbColors) -> Color)

private class SwatchGroup(val title: String, val swatches: List<Swatch>)

private enum class ColourChunk(val withTitle: Boolean, val groups: List<SwatchGroup>) {
    Bg(
        withTitle = true,
        groups = listOf(
            SwatchGroup(
                "BG",
                listOf(
                    Swatch("bg/canvas", "base/white", "base/black") { it.bgCanvas },
                    Swatch("bg/surface", "base/white", "grey/800") { it.bgSurface },
                    Swatch("bg/subtle", "grey/100", "grey/700") { it.bgSubtle },
                    Swatch("bg/muted", "grey/200", "grey/600") { it.bgMuted },
                    Swatch("bg/inverse", "base/black", "grey/100") { it.bgInverse },
                    Swatch("bg/inverse-pressed", "grey/700", "grey/300") { it.bgInversePressed },
                    Swatch("bg/pressed", "alpha-black/200", "alpha-white/200") { it.bgPressed },
                    Swatch("bg/brand", "red/500", "red/500") { it.bgBrand },
                    Swatch("bg/brand-pressed", "red/600", "red/600") { it.bgBrandPressed },
                    Swatch("bg/brand-subtle", "red/100", "red/800") { it.bgBrandSubtle },
                    Swatch("bg/disabled", "grey/100", "grey/700") { it.bgDisabled },
                    Swatch("bg/overlay", "alpha-black/600", "alpha-black/700") { it.bgOverlay },
                    Swatch("bg/error", "orange/500", "orange/500") { it.bgError },
                    Swatch("bg/error-pressed", "orange/600", "orange/600") { it.bgErrorPressed },
                    Swatch("bg/error-subtle", "orange/100", "orange/800") { it.bgErrorSubtle },
                    Swatch("bg/success-subtle", "green/100", "green/800") { it.bgSuccessSubtle },
                    Swatch("bg/warning-subtle", "amber/100", "amber/800") { it.bgWarningSubtle },
                    Swatch("bg/info-subtle", "blue/100", "blue/800") { it.bgInfoSubtle },
                ),
            ),
        ),
    ),
    ContentBorder(
        withTitle = false,
        groups = listOf(
            SwatchGroup(
                "CONTENT",
                listOf(
                    Swatch("content/primary", "base/black", "base/white") { it.contentPrimary },
                    Swatch("content/secondary", "grey/600", "grey/300") { it.contentSecondary },
                    Swatch("content/tertiary", "grey/550", "grey/400") { it.contentTertiary },
                    Swatch("content/disabled", "grey/300", "grey/600") { it.contentDisabled },
                    Swatch("content/inverse", "base/white", "base/black") { it.contentInverse },
                    Swatch("content/on-brand", "base/white", "base/white") { it.contentOnBrand },
                    Swatch("content/on-color", "base/black", "base/black") { it.contentOnColor },
                    Swatch("content/brand", "red/500", "red/400") { it.contentBrand },
                    Swatch("content/error", "orange/600", "orange/400") { it.contentError },
                    Swatch("content/success", "green/600", "green/400") { it.contentSuccess },
                    Swatch("content/warning", "amber/800", "amber/200") { it.contentWarning },
                    Swatch("content/info", "blue/600", "blue/400") { it.contentInfo },
                ),
            ),
            SwatchGroup(
                "BORDER",
                listOf(
                    Swatch("border/default", "grey/200", "grey/700") { it.borderDefault },
                    Swatch("border/strong", "grey/300", "grey/600") { it.borderStrong },
                    Swatch("border/inverse", "base/black", "base/white") { it.borderInverse },
                    Swatch("border/brand", "red/500", "red/500") { it.borderBrand },
                    Swatch("border/error", "orange/500", "orange/400") { it.borderError },
                    Swatch("border/gold", "gold/500", "gold/400") { it.borderGold },
                    Swatch("border/silver", "silver/500", "silver/400") { it.borderSilver },
                    Swatch("border/bronze", "bronze/500", "bronze/400") { it.borderBronze },
                ),
            ),
        ),
    ),
    Metal(
        withTitle = false,
        groups = listOf(
            SwatchGroup(
                "CONTENT",
                listOf(
                    Swatch("content/inverse-secondary", "grey/300", "grey/600") { it.contentInverseSecondary },
                ),
            ),
            SwatchGroup(
                "METAL",
                listOf(
                    Swatch("metal/gold-surface", "metal/gold-surface", "metal/gold-surface-dark") {
                        it.gold.surface
                    },
                    Swatch("metal/gold-start", "metal/gold-start", "metal/gold-start") { it.gold.start },
                    Swatch("metal/gold-end", "metal/gold-end", "metal/gold-end") { it.gold.end },
                    Swatch("metal/gold-edge", "metal/gold-edge", "metal/gold-edge") { it.gold.edge },
                    Swatch("metal/gold-ink", "metal/gold-ink", "metal/gold-ink") { it.gold.ink },
                    Swatch("metal/silver-surface", "metal/silver-surface", "metal/silver-surface-dark") {
                        it.silver.surface
                    },
                    Swatch("metal/silver-start", "metal/silver-start", "metal/silver-start") { it.silver.start },
                    Swatch("metal/silver-end", "metal/silver-end", "metal/silver-end") { it.silver.end },
                    Swatch("metal/silver-edge", "metal/silver-edge", "metal/silver-edge") { it.silver.edge },
                    Swatch("metal/silver-ink", "metal/silver-ink", "metal/silver-ink") { it.silver.ink },
                    Swatch("metal/bronze-surface", "metal/bronze-surface", "metal/bronze-surface-dark") {
                        it.bronze.surface
                    },
                    Swatch("metal/bronze-start", "metal/bronze-start", "metal/bronze-start") { it.bronze.start },
                    Swatch("metal/bronze-end", "metal/bronze-end", "metal/bronze-end") { it.bronze.end },
                    Swatch("metal/bronze-edge", "metal/bronze-edge", "metal/bronze-edge") { it.bronze.edge },
                    Swatch("metal/bronze-ink", "metal/bronze-ink", "metal/bronze-ink") { it.bronze.ink },
                ),
            ),
            SwatchGroup(
                "BORDER",
                listOf(Swatch("border/focus", "blue/600", "blue/400") { it.borderFocus }),
            ),
        ),
    ),
}

/** Panel «Light»/«Dark» de 02 · Colour: 708 de ancho, 32 de margen, filas de 32 cada 52. */
@Composable
private fun ColourPanel(chunk: ColourChunk) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.md)
    Column(
        Modifier
            .width(708.dp)
            .background(colors.bgCanvas, shape)
            .border(HbBorder.thin, colors.borderDefault, shape)
            .padding(start = HbSpacing.xl2, end = HbSpacing.xl2, top = HbSpacing.xl2, bottom = HbSpacing.xl3),
    ) {
        if (chunk.withTitle) {
            HbText(if (colors.isDark) "Dark" else "Light", HbTheme.type.titleM)
            Spacer(Modifier.height(HbSpacing.xl))
        }
        chunk.groups.forEachIndexed { index, group ->
            if (index > 0) Spacer(Modifier.height(HbSpacing.xl2))
            HbText(group.title, HbTheme.type.labelSSemiBold, color = colors.contentTertiary)
            Spacer(Modifier.height(HbSpacing.sm))
            Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.lg)) {
                group.swatches.forEach { SwatchRow(it) }
            }
        }
    }
}

@Composable
private fun SwatchRow(swatch: Swatch) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.xs)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 40.dp, height = 32.dp)
                .background(swatch.color(colors), shape)
                .border(HbBorder.thin, colors.borderDefault, shape),
        )
        Spacer(Modifier.width(HbSpacing.md))
        HbText(swatch.token, HbTheme.type.bodySBold)
        Spacer(Modifier.weight(1f))
        HbText(
            "→ " + if (colors.isDark) swatch.darkAlias else swatch.lightAlias,
            HbTheme.type.bodyS,
            color = colors.contentTertiary,
        )
    }
}

// ---------------------------------------------------------------------------------------------------------------
// Tipografía

private class TypeRow(val name: String, val sample: String, val style: (HbTypography) -> HbTextStyle)

private const val DISPLAY = "Sentadilla"
private const val TITLE = "Marcos Vidal"
private const val FIGURE = "162,5"
private const val BODY = "Sube tu Hit y compite en el ranking global."
private const val LABEL = "Subir Hit"

private enum class TypeChunk(val rows: List<TypeRow>) {
    DisplayTitleFigure(
        listOf(
            TypeRow("Display/XL", DISPLAY) { it.displayXl },
            TypeRow("Display/L", DISPLAY) { it.displayL },
            TypeRow("Display/M", DISPLAY) { it.displayM },
            TypeRow("Title/L", TITLE) { it.titleL },
            TypeRow("Title/M", TITLE) { it.titleM },
            TypeRow("Title/S", TITLE) { it.titleS },
            TypeRow("Figure/XL", FIGURE) { it.figureXl },
            TypeRow("Figure/L", FIGURE) { it.figureL },
            TypeRow("Figure/M", FIGURE) { it.figureM },
            TypeRow("Figure/S", FIGURE) { it.figureS },
        ),
    ),
    Body(
        listOf(
            TypeRow("Body/L/Regular", BODY) { it.bodyL },
            TypeRow("Body/L/SemiBold", BODY) { it.bodyLSemiBold },
            TypeRow("Body/L/Bold", BODY) { it.bodyLBold },
            TypeRow("Body/L/Underline", BODY) { it.bodyLUnderline },
            TypeRow("Body/M/Regular", BODY) { it.bodyM },
            TypeRow("Body/M/SemiBold", BODY) { it.bodyMSemiBold },
            TypeRow("Body/M/Bold", BODY) { it.bodyMBold },
            TypeRow("Body/M/Underline", BODY) { it.bodyMUnderline },
            TypeRow("Body/S/Regular", BODY) { it.bodyS },
            TypeRow("Body/S/SemiBold", BODY) { it.bodySSemiBold },
            TypeRow("Body/S/Bold", BODY) { it.bodySBold },
            TypeRow("Body/S/Underline", BODY) { it.bodySUnderline },
        ),
    ),
    Label(
        listOf(
            TypeRow("Label/L/Medium", LABEL) { it.labelL },
            TypeRow("Label/L/SemiBold", LABEL) { it.labelLSemiBold },
            TypeRow("Label/L/Bold", LABEL) { it.labelLBold },
            TypeRow("Label/L/Underline", LABEL) { it.labelLUnderline },
            TypeRow("Label/M/Medium", LABEL) { it.labelM },
            TypeRow("Label/M/SemiBold", LABEL) { it.labelMSemiBold },
            TypeRow("Label/M/Bold", LABEL) { it.labelMBold },
            TypeRow("Label/M/Underline", LABEL) { it.labelMUnderline },
            TypeRow("Label/S/Medium", LABEL) { it.labelS },
            TypeRow("Label/S/SemiBold", LABEL) { it.labelSSemiBold },
            TypeRow("Label/S/Bold", LABEL) { it.labelSBold },
        ),
    ),
}

/** Filas de 03 · Typography: nombre, muestra en x 224, ficha del estilo (sacada del propio token) a la derecha. */
@Composable
private fun TypeSheet(chunk: TypeChunk) {
    val colors = HbTheme.colors
    Column(Modifier.width(1440.dp)) {
        chunk.rows.forEach { row ->
            val style = row.style(HbTheme.type)
            Row(
                Modifier.fillMaxWidth().padding(vertical = HbSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HbText(row.name, HbTheme.type.bodySBold, Modifier.width(224.dp))
                HbText(row.sample, style)
                Spacer(Modifier.weight(1f))
                HbText(describe(style), HbTheme.type.bodyS, color = colors.contentTertiary)
            }
            Box(Modifier.fillMaxWidth().height(HbBorder.thin).background(colors.borderDefault))
        }
    }
}

/** «Saira Condensed ExtraBold · 48/48 · -1% · MAYÚS», como la columna derecha del Figma. */
private fun describe(hb: HbTextStyle): String {
    val style = hb.style
    val family = if (style.fontFamily == SairaCondensed) "Saira Condensed" else "Barlow"
    val weight = when (style.fontWeight) {
        FontWeight.ExtraBold -> "ExtraBold"
        FontWeight.Bold -> "Bold"
        FontWeight.SemiBold -> "SemiBold"
        FontWeight.Medium -> "Medium"
        else -> "Regular"
    }
    val tracking = style.letterSpacing.value * 100f
    val trackingText = if (tracking % 1f == 0f) "${tracking.toInt()}%" else String.format(Locale.ROOT, "%.1f%%", tracking)
    val parts = mutableListOf(
        "$family $weight",
        "${style.fontSize.value.toInt()}/${style.lineHeight.value.toInt()}",
        trackingText,
    )
    if (hb.allCaps) parts += "MAYÚS"
    if (style.textDecoration != null) parts += "subrayado"
    return parts.joinToString(" · ")
}

// ---------------------------------------------------------------------------------------------------------------
// Espacio, radio, borde y elevación

private val spaceScale = listOf(
    Triple("space/none", "0px", HbSpacing.none),
    Triple("space/3xs", "2px · excepción", HbSpacing.xs3),
    Triple("space/2xs", "4px", HbSpacing.xs2),
    Triple("space/xs", "8px", HbSpacing.xs),
    Triple("space/sm", "12px", HbSpacing.sm),
    Triple("space/md", "16px", HbSpacing.md),
    Triple("space/lg", "20px", HbSpacing.lg),
    Triple("space/xl", "24px", HbSpacing.xl),
    Triple("space/2xl", "32px", HbSpacing.xl2),
    Triple("space/3xl", "40px", HbSpacing.xl3),
    Triple("space/4xl", "48px", HbSpacing.xl4),
    Triple("space/5xl", "64px", HbSpacing.xl5),
    Triple("space/6xl", "80px", HbSpacing.xl6),
)

private val radiusScale: List<Triple<String, String, Shape>> = listOf(
    Triple("radius/none", "Imágenes a sangre", RectangleShape),
    Triple("radius/2xs", "Tags, badges", RoundedCornerShape(HbRadius.xs2)),
    Triple("radius/xs", "Chips, inputs, botones S", RoundedCornerShape(HbRadius.xs)),
    Triple("radius/sm", "Botones, cards", RoundedCornerShape(HbRadius.sm)),
    Triple("radius/md", "Cards grandes, sheets", RoundedCornerShape(HbRadius.md)),
    Triple("radius/xl", "Bottom sheet", RoundedCornerShape(HbRadius.xl)),
    Triple("radius/full", "Avatar, pills", HbRadius.full),
)

/** 04 · Space & Radius: barras a escala ×4 (como el Figma), cuadros de 120 con su radio y sus bordes. */
@Composable
private fun SpaceRadiusBorderSheet() {
    val colors = HbTheme.colors
    Column(Modifier.width(1010.dp)) {
        HbText("Space · Escala de 4 px", HbTheme.type.titleL)
        Spacer(Modifier.height(HbSpacing.md))
        HbText(
            "Todo espacio interno (padding) y entre elementos (gap) sale de esta escala, siempre por su nombre " +
                "(xs, md, xl…) y no por el número. 3xs (2 px) existe solo como excepción para detalles muy " +
                "pequeños (p. ej. badge, separación icono-texto en tags).",
            HbTheme.type.bodyM,
            Modifier.widthIn(max = 900.dp),
            color = colors.contentSecondary,
        )
        Spacer(Modifier.height(HbSpacing.lg))
        Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.xl)) {
            spaceScale.forEach { (name, value, space) ->
                Row(Modifier.height(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    HbText(name, HbTheme.type.bodySBold, Modifier.width(144.dp))
                    HbText(value, HbTheme.type.bodyS, Modifier.width(144.dp), color = colors.contentTertiary)
                    // space/none se ve como una raya de 1 dp.
                    val width = if (space == 0.dp) HbBorder.thin else space * SPACE_BAR_SCALE
                    Box(Modifier.size(width = width, height = 24.dp).background(colors.bgBrand))
                }
            }
        }
        Spacer(Modifier.height(52.dp))
        HbText("Radius", HbTheme.type.titleL)
        Spacer(Modifier.height(15.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.xl)) {
            radiusScale.forEach { (name, use, shape) -> TokenSquare(name, use, shape, HbBorder.thin) }
        }
        Spacer(Modifier.height(48.dp))
        HbText("Border", HbTheme.type.titleL)
        Spacer(Modifier.height(15.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.xl)) {
            TokenSquare("border/thin", "Contornos y divisores · 1px", RectangleShape, HbBorder.thin)
            TokenSquare("border/thick", "Foco y selección · 2px", RectangleShape, HbBorder.thick)
        }
    }
}

private const val SPACE_BAR_SCALE = 4

@Composable
private fun TokenSquare(name: String, use: String, shape: Shape, borderWidth: Dp) {
    val colors = HbTheme.colors
    Column {
        Box(
            Modifier
                .size(120.dp)
                .background(colors.bgSubtle, shape)
                .border(borderWidth, colors.borderStrong, shape),
        )
        Spacer(Modifier.height(HbSpacing.xs))
        HbText(name, HbTheme.type.bodySBold)
        Spacer(Modifier.height(HbSpacing.xs))
        HbText(use, HbTheme.type.bodyS, color = colors.contentTertiary)
    }
}

/** 05 · Elevation: tres cards de 280 × 160 (radio md) con 32 de margen para que se vea la sombra entera. */
@Composable
private fun ElevationSheet() {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.md)
    Row(Modifier.padding(HbSpacing.xl2), horizontalArrangement = Arrangement.spacedBy(HbSpacing.xl4)) {
        listOf(
            Triple(HbElevation.Flat, "Flat · sin sombra", "Cards en listas: borde border/default"),
            Triple(HbElevation.Raised, "Shadow/Raised", "Cards destacadas, sticky bars"),
            Triple(HbElevation.Floating, "Shadow/Floating", "FAB, bottom sheet, tab bar flotante"),
        ).forEach { (level, name, use) ->
            Column {
                Box(Modifier.size(width = 280.dp, height = 160.dp).hbElevation(level, shape))
                Spacer(Modifier.height(HbSpacing.md))
                HbText(name, HbTheme.type.bodySSemiBold)
                Spacer(Modifier.height(HbSpacing.md))
                HbText(use, HbTheme.type.bodyS, color = colors.contentTertiary)
            }
        }
    }
}
