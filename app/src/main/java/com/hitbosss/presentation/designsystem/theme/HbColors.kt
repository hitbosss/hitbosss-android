package com.hitbosss.presentation.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Un metal de la Ranking Card (foundations.md §1.2): fondo de la fila, paradas del degradado de la medalla, borde
 * (al 70 %) y número.
 */
@Immutable
data class HbMetal(
    val surface: Color,
    val start: Color,
    val end: Color,
    val edge: Color,
    val ink: Color,
) {
    /** Degradado lineal vertical de la medalla: [start] arriba, [end] abajo. */
    val medalBrush: Brush get() = Brush.verticalGradient(listOf(start, end))

    /** Borde de la medalla: [edge] al 70 %. */
    val medalBorder: Color get() = edge.copy(alpha = 0.7f)
}

/**
 * Los tokens semánticos de color (foundations.md §1.3 y la colección «Semantic» de la LIBRARY, `design/fig-tokens.md`),
 * con los nombres del Figma en camelCase (`bg/canvas` → [bgCanvas]). Es lo único que usan componentes y pantallas:
 * `HbTheme.colors.contentPrimary`. `bg/transparent` no tiene token: es `Color.Transparent`.
 */
@Immutable
data class HbColors(
    // bg (19)
    val bgCanvas: Color,
    val bgSurface: Color,
    val bgSubtle: Color,
    val bgMuted: Color,
    val bgInverse: Color,
    val bgInversePressed: Color,
    val bgPressed: Color,
    val bgBrand: Color,
    val bgBrandPressed: Color,
    val bgBrandSubtle: Color,
    val bgDisabled: Color,
    val bgOverlay: Color,
    val bgError: Color,
    val bgErrorPressed: Color,
    val bgErrorSubtle: Color,
    val bgSuccessSubtle: Color,
    val bgWarningSubtle: Color,
    val bgInfoSubtle: Color,

    /** Fondo detrás de vídeos y fotos (reproductor, visor): negro en claro, grey/700 en oscuro. */
    val bgMedia: Color,
    // content (14)
    val contentPrimary: Color,
    val contentSecondary: Color,
    val contentTertiary: Color,
    val contentDisabled: Color,
    val contentInverse: Color,
    val contentInverseSecondary: Color,
    val contentOnBrand: Color,
    val contentOnColor: Color,
    val contentBrand: Color,
    val contentError: Color,
    val contentSuccess: Color,
    val contentWarning: Color,
    val contentInfo: Color,

    /** Texto e iconos sobre vídeo o foto ([bgMedia]): blanco en los dos temas. */
    val contentOnMedia: Color,
    // border (9)
    val borderDefault: Color,
    val borderStrong: Color,
    val borderInverse: Color,
    val borderBrand: Color,
    val borderError: Color,
    val borderGold: Color,
    val borderSilver: Color,
    val borderBronze: Color,
    val borderFocus: Color,
    // metal (15)
    val gold: HbMetal,
    val silver: HbMetal,
    val bronze: HbMetal,
    val isDark: Boolean,
)

private val LightGold = HbMetal(
    surface = HbPalette.GoldSurface,
    start = HbPalette.GoldStart,
    end = HbPalette.GoldEnd,
    edge = HbPalette.GoldEdge,
    ink = HbPalette.GoldInk,
)
private val LightSilver = HbMetal(
    surface = HbPalette.SilverSurface,
    start = HbPalette.SilverStart,
    end = HbPalette.SilverEnd,
    edge = HbPalette.SilverEdge,
    ink = HbPalette.SilverInk,
)
private val LightBronze = HbMetal(
    surface = HbPalette.BronzeSurface,
    start = HbPalette.BronzeStart,
    end = HbPalette.BronzeEnd,
    edge = HbPalette.BronzeEdge,
    ink = HbPalette.BronzeInk,
)

/** Tokens en claro (columna Light de 02 · Colour). */
val LightHbColors = HbColors(
    bgCanvas = HbPalette.White,
    bgSurface = HbPalette.White,
    bgSubtle = HbPalette.Grey100,
    bgMuted = HbPalette.Grey200,
    bgInverse = HbPalette.Black,
    bgInversePressed = HbPalette.Grey700,
    bgPressed = HbPalette.alphaBlack(0.08f),
    bgBrand = HbPalette.Red500,
    bgBrandPressed = HbPalette.Red600,
    bgBrandSubtle = HbPalette.Red100,
    bgDisabled = HbPalette.Grey100,
    bgOverlay = HbPalette.alphaBlack(0.56f),
    bgError = HbPalette.Orange500,
    bgErrorPressed = HbPalette.Orange600,
    bgErrorSubtle = HbPalette.Orange100,
    bgSuccessSubtle = HbPalette.Green100,
    bgWarningSubtle = HbPalette.Amber100,
    bgInfoSubtle = HbPalette.Blue100,
    bgMedia = HbPalette.Black,
    contentPrimary = HbPalette.Black,
    contentSecondary = HbPalette.Grey600,
    contentTertiary = HbPalette.TertiarySample,
    contentDisabled = HbPalette.Grey300,
    contentInverse = HbPalette.White,
    contentInverseSecondary = HbPalette.Grey300,
    contentOnBrand = HbPalette.White,
    contentOnColor = HbPalette.Black,
    contentBrand = HbPalette.Red500,
    contentError = HbPalette.Orange600,
    contentSuccess = HbPalette.Green600,
    contentWarning = HbPalette.Amber800,
    contentInfo = HbPalette.Blue600,
    contentOnMedia = HbPalette.White,
    borderDefault = HbPalette.Grey200,
    borderStrong = HbPalette.Grey300,
    borderInverse = HbPalette.Black,
    borderBrand = HbPalette.Red500,
    borderError = HbPalette.Orange500,
    borderGold = HbPalette.Gold500,
    borderSilver = HbPalette.Silver500,
    borderBronze = HbPalette.Bronze500,
    borderFocus = HbPalette.Blue600,
    gold = LightGold,
    silver = LightSilver,
    bronze = LightBronze,
    isDark = false,
)

/**
 * Tokens en oscuro (columna Dark de 02 · Colour). Donde el rótulo y la muestra no coinciden vale la muestra (B7):
 * `content/warning` = #FDDDB6 (amber/200) y el `surface` de cada metal = gris teñido; la medalla no cambia.
 */
val DarkHbColors = HbColors(
    bgCanvas = HbPalette.Black,
    bgSurface = HbPalette.Grey800,
    bgSubtle = HbPalette.Grey700,
    bgMuted = HbPalette.Grey600,
    bgInverse = HbPalette.Grey100,
    bgInversePressed = HbPalette.Grey300,
    bgPressed = HbPalette.alphaWhite(0.08f),
    bgBrand = HbPalette.Red500,
    bgBrandPressed = HbPalette.Red600,
    bgBrandSubtle = HbPalette.Red800,
    bgDisabled = HbPalette.Grey700,
    bgOverlay = HbPalette.alphaBlack(0.72f),
    bgError = HbPalette.Orange500,
    bgErrorPressed = HbPalette.Orange600,
    bgErrorSubtle = HbPalette.Orange800,
    bgSuccessSubtle = HbPalette.Green800,
    bgWarningSubtle = HbPalette.Amber800,
    bgInfoSubtle = HbPalette.Blue800,
    bgMedia = HbPalette.Grey700,
    contentPrimary = HbPalette.White,
    contentSecondary = HbPalette.Grey300,
    contentTertiary = HbPalette.Grey400,
    contentDisabled = HbPalette.Grey600,
    contentInverse = HbPalette.Black,
    contentInverseSecondary = HbPalette.Grey600,
    contentOnBrand = HbPalette.White,
    contentOnColor = HbPalette.Black,
    contentBrand = HbPalette.Red400,
    contentError = HbPalette.Orange400,
    contentSuccess = HbPalette.Green400,
    contentWarning = HbPalette.Amber200,
    contentInfo = HbPalette.Blue400,
    contentOnMedia = HbPalette.White,
    borderDefault = HbPalette.Grey700,
    borderStrong = HbPalette.Grey600,
    borderInverse = HbPalette.White,
    borderBrand = HbPalette.Red500,
    borderError = HbPalette.Orange400,
    borderGold = HbPalette.Gold400,
    borderSilver = HbPalette.Silver400,
    borderBronze = HbPalette.Bronze400,
    borderFocus = HbPalette.Blue400,
    gold = LightGold.copy(surface = HbPalette.GoldSurfaceDark),
    silver = LightSilver.copy(surface = HbPalette.SilverSurfaceDark),
    bronze = LightBronze.copy(surface = HbPalette.BronzeSurfaceDark),
    isDark = true,
)

/**
 * `ColorScheme` de Material 3 derivado de los tokens (foundations.md §7), para los componentes Material que se usen
 * tal cual (hojas, snackbar, selectores de fecha…). Sin tinte rojo por elevación tonal (`surfaceTint` transparente).
 */
fun HbColors.toColorScheme(): ColorScheme = ColorScheme(
    primary = bgBrand,
    onPrimary = contentOnBrand,
    primaryContainer = bgBrandSubtle,
    onPrimaryContainer = contentBrand,
    // content/brand del modo contrario: red/400 en claro, red/500 en oscuro.
    inversePrimary = if (isDark) HbPalette.Red500 else HbPalette.Red400,
    secondary = bgInverse,
    onSecondary = contentInverse,
    secondaryContainer = bgMuted,
    onSecondaryContainer = contentPrimary,
    tertiary = contentInfo,
    onTertiary = contentInverse,
    tertiaryContainer = bgInfoSubtle,
    onTertiaryContainer = contentInfo,
    background = bgCanvas,
    onBackground = contentPrimary,
    surface = bgSurface,
    onSurface = contentPrimary,
    surfaceVariant = bgSubtle,
    onSurfaceVariant = contentSecondary,
    surfaceTint = Color.Transparent,
    inverseSurface = bgInverse,
    inverseOnSurface = contentInverse,
    error = contentError,
    onError = contentInverse,
    errorContainer = bgErrorSubtle,
    onErrorContainer = contentError,
    outline = borderStrong,
    outlineVariant = borderDefault,
    scrim = bgOverlay,
    surfaceBright = bgSubtle,
    surfaceContainer = bgSurface,
    surfaceContainerHigh = bgSurface,
    surfaceContainerHighest = bgMuted,
    surfaceContainerLow = bgSurface,
    surfaceContainerLowest = bgCanvas,
    surfaceDim = bgCanvas,
)
