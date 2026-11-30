package com.hitbosss.presentation.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.hitbosss.R

/** Saira Condensed (OFL): display, títulos y cifras (foundations.md §2.1). */
internal val SairaCondensed = FontFamily(
    Font(R.font.saira_condensed_bold, FontWeight.Bold),
    Font(R.font.saira_condensed_extrabold, FontWeight.ExtraBold),
)

/** Barlow (OFL): texto, etiquetas, botones y meta-datos (foundations.md §2.1). */
internal val Barlow = FontFamily(
    Font(R.font.barlow_regular, FontWeight.Normal),
    Font(R.font.barlow_medium, FontWeight.Medium),
    Font(R.font.barlow_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_bold, FontWeight.Bold),
)

/**
 * Estilo de texto del DS. Compose no tiene `textTransform`: [allCaps] lo aplica [HbText] al pintar, con el idioma de
 * los recursos. Los strings van siempre en caja normal.
 */
@Immutable
data class HbTextStyle(val style: TextStyle, val allCaps: Boolean = false)

/**
 * Los 40 estilos de texto de la LIBRARY (03 · Typography, foundations.md §2.2 y `design/fig-tokens.md`), con su nombre
 * del Figma en camelCase («Figure/2XS/ExtraBold» → [figure2xsExtraBold]).
 */
@Immutable
data class HbTypography(
    val display2xl: HbTextStyle,
    val displayXl: HbTextStyle,
    val displayL: HbTextStyle,
    val displayM: HbTextStyle,
    val titleL: HbTextStyle,
    val titleM: HbTextStyle,
    val titleS: HbTextStyle,
    val figureXl: HbTextStyle,
    val figureL: HbTextStyle,
    val figureM: HbTextStyle,
    val figureS: HbTextStyle,
    val figureXlExtraBold: HbTextStyle,
    val figureLExtraBold: HbTextStyle,
    val figureMExtraBold: HbTextStyle,
    val figureSExtraBold: HbTextStyle,
    val figureXsExtraBold: HbTextStyle,
    val figure2xsExtraBold: HbTextStyle,
    val bodyL: HbTextStyle,
    val bodyLSemiBold: HbTextStyle,
    val bodyLBold: HbTextStyle,
    val bodyLUnderline: HbTextStyle,
    val bodyM: HbTextStyle,
    val bodyMSemiBold: HbTextStyle,
    val bodyMBold: HbTextStyle,
    val bodyMUnderline: HbTextStyle,
    val bodyS: HbTextStyle,
    val bodySSemiBold: HbTextStyle,
    val bodySBold: HbTextStyle,
    val bodySUnderline: HbTextStyle,
    val labelL: HbTextStyle,
    val labelLSemiBold: HbTextStyle,
    val labelLBold: HbTextStyle,
    val labelLUnderline: HbTextStyle,
    val labelM: HbTextStyle,
    val labelMSemiBold: HbTextStyle,
    val labelMBold: HbTextStyle,
    val labelMUnderline: HbTextStyle,
    val labelS: HbTextStyle,
    val labelSSemiBold: HbTextStyle,
    val labelSBold: HbTextStyle,
)

/**
 * Tamaño e interlineado en sp, tracking en em (−1 % del Figma = −0.01em), texto centrado en la línea sin recortes
 * (como el Figma) y sin el padding de fuente de Android (§2.3).
 */
private fun hb(
    family: FontFamily,
    weight: FontWeight,
    size: Int,
    lineHeight: Int,
    trackingEm: Float = 0f,
    caps: Boolean = false,
    underline: Boolean = false,
) = HbTextStyle(
    style = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = trackingEm.em,
        textDecoration = if (underline) TextDecoration.Underline else null,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    ),
    allCaps = caps,
)

private const val LABEL_TRACKING = 0.04f
private const val LABEL_S_TRACKING = 0.06f

val DefaultHbTypography = HbTypography(
    display2xl = hb(SairaCondensed, FontWeight.ExtraBold, 96, 96, trackingEm = -0.01f, caps = true),
    displayXl = hb(SairaCondensed, FontWeight.ExtraBold, 48, 48, trackingEm = -0.01f, caps = true),
    displayL = hb(SairaCondensed, FontWeight.ExtraBold, 36, 40, trackingEm = -0.005f, caps = true),
    displayM = hb(SairaCondensed, FontWeight.ExtraBold, 28, 32, caps = true),
    titleL = hb(SairaCondensed, FontWeight.Bold, 24, 28, caps = true),
    titleM = hb(SairaCondensed, FontWeight.Bold, 20, 24, caps = true),
    titleS = hb(SairaCondensed, FontWeight.Bold, 16, 20, trackingEm = 0.005f, caps = true),
    figureXl = hb(SairaCondensed, FontWeight.Bold, 40, 40),
    figureL = hb(SairaCondensed, FontWeight.Bold, 28, 32),
    figureM = hb(SairaCondensed, FontWeight.Bold, 20, 24),
    figureS = hb(SairaCondensed, FontWeight.Bold, 16, 20),
    figureXlExtraBold = hb(SairaCondensed, FontWeight.ExtraBold, 40, 40),
    figureLExtraBold = hb(SairaCondensed, FontWeight.ExtraBold, 28, 32),
    figureMExtraBold = hb(SairaCondensed, FontWeight.ExtraBold, 20, 24),
    figureSExtraBold = hb(SairaCondensed, FontWeight.ExtraBold, 16, 20),
    figureXsExtraBold = hb(SairaCondensed, FontWeight.ExtraBold, 14, 20),
    figure2xsExtraBold = hb(SairaCondensed, FontWeight.ExtraBold, 12, 16),
    bodyL = hb(Barlow, FontWeight.Normal, 17, 24),
    bodyLSemiBold = hb(Barlow, FontWeight.SemiBold, 17, 24),
    bodyLBold = hb(Barlow, FontWeight.Bold, 17, 24),
    bodyLUnderline = hb(Barlow, FontWeight.Normal, 17, 24, underline = true),
    bodyM = hb(Barlow, FontWeight.Normal, 15, 20),
    bodyMSemiBold = hb(Barlow, FontWeight.SemiBold, 15, 20),
    bodyMBold = hb(Barlow, FontWeight.Bold, 15, 20),
    bodyMUnderline = hb(Barlow, FontWeight.Normal, 15, 20, underline = true),
    bodyS = hb(Barlow, FontWeight.Normal, 13, 16),
    bodySSemiBold = hb(Barlow, FontWeight.SemiBold, 13, 16),
    bodySBold = hb(Barlow, FontWeight.Bold, 13, 16),
    bodySUnderline = hb(Barlow, FontWeight.Normal, 13, 16, underline = true),
    labelL = hb(Barlow, FontWeight.Medium, 15, 20, trackingEm = LABEL_TRACKING, caps = true),
    labelLSemiBold = hb(Barlow, FontWeight.SemiBold, 15, 20, trackingEm = LABEL_TRACKING, caps = true),
    labelLBold = hb(Barlow, FontWeight.Bold, 15, 20, trackingEm = LABEL_TRACKING, caps = true),
    // Los Underline de Label son SemiBold (los de Body, Regular), como en el Figma.
    labelLUnderline = hb(Barlow, FontWeight.SemiBold, 15, 20, trackingEm = LABEL_TRACKING, caps = true, underline = true),
    labelM = hb(Barlow, FontWeight.Medium, 13, 16, trackingEm = LABEL_TRACKING, caps = true),
    labelMSemiBold = hb(Barlow, FontWeight.SemiBold, 13, 16, trackingEm = LABEL_TRACKING, caps = true),
    labelMBold = hb(Barlow, FontWeight.Bold, 13, 16, trackingEm = LABEL_TRACKING, caps = true),
    labelMUnderline = hb(Barlow, FontWeight.SemiBold, 13, 16, trackingEm = LABEL_TRACKING, caps = true, underline = true),
    labelS = hb(Barlow, FontWeight.Medium, 11, 16, trackingEm = LABEL_S_TRACKING, caps = true),
    labelSSemiBold = hb(Barlow, FontWeight.SemiBold, 11, 16, trackingEm = LABEL_S_TRACKING, caps = true),
    labelSBold = hb(Barlow, FontWeight.Bold, 11, 16, trackingEm = LABEL_S_TRACKING, caps = true),
)

/**
 * Texto del botón social de Google (ds-actions.md 2.05): el de la guía de marca de Google, Roboto Medium 14/20 (la
 * fuente sans-serif del sistema), sin mayúsculas. No es un estilo del DS: solo lo usa HbSocialButton.
 */
internal val GoogleButtonTextStyle = hb(FontFamily.SansSerif, FontWeight.Medium, 14, 20)

/**
 * Tipografía de Material 3 derivada (foundations.md §7), solo como red de seguridad para los componentes Material
 * que se usen tal cual: no pone mayúsculas (eso lo hacen los `Hb*` con [HbText]).
 */
fun HbTypography.toMaterial(): Typography = Typography(
    displayLarge = displayXl.style,
    displayMedium = displayL.style,
    displaySmall = displayM.style,
    headlineLarge = titleL.style,
    headlineMedium = titleM.style,
    headlineSmall = titleS.style,
    titleLarge = bodyLSemiBold.style,
    titleMedium = bodyMSemiBold.style,
    titleSmall = bodySSemiBold.style,
    bodyLarge = bodyL.style,
    bodyMedium = bodyM.style,
    bodySmall = bodyS.style,
    labelLarge = labelLBold.style,
    labelMedium = labelMSemiBold.style,
    labelSmall = labelS.style,
)
