package com.hitbosss.presentation.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * Primitivas de la 4.0 (foundations.md §1.1: 9 escalas 100–800 en OKLCH, base y alfas). Ocultas: los componentes y
 * las pantallas usan siempre los tokens semánticos de [HbColors] (§1.4).
 */
internal object HbPalette {
    val White = Color(0xFFFFFFFF)

    /** El «negro» de toda la app es #111111, no #000000. */
    val Black = Color(0xFF111111)

    /**
     * Negro puro (#000000) de los velos sobre fotos y vídeos (degradados del Hero y de la tarjeta del Hit, medidos en el
     * .fig): no es token, el negro de la app es [Black]. Solo con opacidad.
     */
    val ScrimBlack = Color(0xFF000000)

    val Grey100 = Color(0xFFF4F4F4)
    val Grey200 = Color(0xFFE6E6E6)
    val Grey300 = Color(0xFFCCCCCC)
    val Grey400 = Color(0xFF949494)
    val Grey500 = Color(0xFF737373)
    val Grey600 = Color(0xFF4D4D4D)
    val Grey700 = Color(0xFF2B2B2B)
    val Grey800 = Color(0xFF1C1C1C)

    // Red · Marca
    val Red100 = Color(0xFFFEF0EF)
    val Red200 = Color(0xFFFFD8D7)
    val Red300 = Color(0xFFFEB4B3)
    val Red400 = Color(0xFFFF7D7F)
    val Red500 = Color(0xFFE00038)
    val Red600 = Color(0xFFB2032B)
    val Red700 = Color(0xFF82001C)
    val Red800 = Color(0xFF55000F)

    // Orange · Error
    val Orange100 = Color(0xFFFEF0EC)
    val Orange200 = Color(0xFFFED9D0)
    val Orange300 = Color(0xFFFFB6A4)
    val Orange400 = Color(0xFFFF8063)
    val Orange500 = Color(0xFFD63A10)
    val Orange600 = Color(0xFFAD2800)
    val Orange700 = Color(0xFF7F1B00)
    val Orange800 = Color(0xFF530E00)

    // Green · Success
    val Green100 = Color(0xFFE8F8EC)
    val Green200 = Color(0xFFCBEDD3)
    val Green300 = Color(0xFFA2DBB2)
    val Green400 = Color(0xFF6EC088)
    val Green500 = Color(0xFF108246)
    val Green600 = Color(0xFF016533)
    val Green700 = Color(0xFF004521)
    val Green800 = Color(0xFF012811)

    // Amber · Warning
    val Amber100 = Color(0xFFFEF1E1)
    val Amber200 = Color(0xFFFDDDB6)
    val Amber300 = Color(0xFFF3C07E)
    val Amber400 = Color(0xFFF6B04A)
    val Amber500 = Color(0xFFF2A100)
    val Amber600 = Color(0xFFCD8805)
    val Amber700 = Color(0xFFA66D01)
    val Amber800 = Color(0xFF805300)

    // Blue · Info
    val Blue100 = Color(0xFFEEF4FE)
    val Blue200 = Color(0xFFD5E4FE)
    val Blue300 = Color(0xFFB0CBFE)
    val Blue400 = Color(0xFF7EA9FF)
    val Blue500 = Color(0xFF2563EB)
    val Blue600 = Color(0xFF0E47C6)
    val Blue700 = Color(0xFF002D96)
    val Blue800 = Color(0xFF00195F)

    // Gold · Medalla
    val Gold100 = Color(0xFFFAF3E1)
    val Gold200 = Color(0xFFF1E2BC)
    val Gold300 = Color(0xFFE0C989)
    val Gold400 = Color(0xFFD6B558)
    val Gold500 = Color(0xFFC9A227)
    val Gold600 = Color(0xFFAA8706)
    val Gold700 = Color(0xFF876A02)
    val Gold800 = Color(0xFF654F00)

    // Silver · Medalla
    val Silver100 = Color(0xFFF2F4F6)
    val Silver200 = Color(0xFFE0E3E8)
    val Silver300 = Color(0xFFC5CBD2)
    val Silver400 = Color(0xFFAFB7C1)
    val Silver500 = Color(0xFF9AA3AE)
    val Silver600 = Color(0xFF7F8892)
    val Silver700 = Color(0xFF636A73)
    val Silver800 = Color(0xFF484E55)

    // Bronze · Medalla
    val Bronze100 = Color(0xFFFEF1E8)
    val Bronze200 = Color(0xFFF8DDCC)
    val Bronze300 = Color(0xFFEBC1A5)
    val Bronze400 = Color(0xFFD59D77)
    val Bronze500 = Color(0xFFB5764A)
    val Bronze600 = Color(0xFF965D33)
    val Bronze700 = Color(0xFF74431E)
    val Bronze800 = Color(0xFF522B0C)

    // Metal (§1.2): medidos en la muestra de la Ranking Card; no son primitivas de las escalas.
    val GoldSurface = Color(0xFFF7EDD4)
    val GoldSurfaceDark = Color(0xFF4E4731)
    val GoldStart = Color(0xFFF2D992)
    val GoldEnd = Color(0xFFDEC16B)
    val GoldEdge = Color(0xFFC7A653)
    val GoldInk = Color(0xFF2B1F00)
    val SilverSurface = Color(0xFFEEF2F7)
    val SilverSurfaceDark = Color(0xFF484B4E)
    val SilverStart = Color(0xFFE7ECF1)
    val SilverEnd = Color(0xFFC7D0DC)
    val SilverEdge = Color(0xFFA9B4C3)
    val SilverInk = Color(0xFF111827)
    val BronzeSurface = Color(0xFFF7E4D4)
    val BronzeSurfaceDark = Color(0xFF4B4137)
    val BronzeStart = Color(0xFFE6C7A7)
    val BronzeEnd = Color(0xFFD1AA83)
    val BronzeEdge = Color(0xFFBD9773)

    /** Número del bronce: negro puro, no #111111 (§1.2). */
    val BronzeInk = Color(0xFF000000)

    /** grey/550 de la LIBRARY (#6B6B6B): content/tertiary en claro (P1, B7; `design/fig-tokens.md`). */
    val TertiarySample = Color(0xFF6B6B6B)

    // Botón social · Google (ds-actions.md 2.05): colores de la guía de marca de Google, no tokens del DS. Solo los
    // usa HbSocialButton; el fondo del estilo claro es White.
    val GoogleLightStroke = Color(0xFF747775)
    val GoogleLightText = Color(0xFF1F1F1F)
    val GoogleDarkFill = Color(0xFF131314)
    val GoogleDarkStroke = Color(0xFF8E918F)
    val GoogleDarkText = Color(0xFFE3E3E3)

    // Cromo de compartir el perfil (profile.md C8, Perfil/Flujo 03): medidos en el Figma; no son tokens del DS. Solo los
    // usa HbProfileCard. Marco: degradado cónico desde las 3 en punto en sentido horario (rojo a la derecha, coral abajo a
    // la derecha, rosa claro abajo a la izquierda, rojo oscuro a la izquierda, naranja arriba a la derecha).
    val ProfileCardFrame = listOf(
        0f to Color(0xFFE5002B),
        0.17f to Color(0xFFF54A38),
        0.25f to Color(0xFFFF8E69),
        0.33f to Color(0xFFFFBDB0),
        0.39f to Color(0xFFE26978),
        0.54f to Color(0xFFC00033),
        0.68f to Color(0xFFE61E59),
        0.74f to Color(0xFFFF3670),
        0.83f to Color(0xFFFF8A4B),
        0.92f to Color(0xFFEF3637),
        1f to Color(0xFFE5002B),
    )

    /** Fondo bajo el nombre del cromo, al que funde la foto (un punto más oscuro que [Black]). */
    val ProfileCardShade = Color(0xFF0A0A0A)

    // Imágenes de Compartir Hit (profile.md SHR-15, F15.13c): medidos en las vistas previas del Figma
    // (`compartir-tarjeta-*`, `compartir-*minimal*`); no son tokens del DS. Solo los usa ShareHitImage.
    /** Tarjeta oscura: degradado de arriba abajo y un brillo blanco desde la esquina de arriba a la derecha. */
    val ShareCardDarkTop = Color(0xFF131313)
    val ShareCardDarkBottom = Color(0xFF0C0C0C)
    val ShareCardDarkGlow = Color(0x1CFFFFFF)

    /** Tarjeta clara: degradado radial desde arriba, algo a la derecha del centro. */
    val ShareCardLightTop = Color(0xFFFBFBFB)
    val ShareCardLightBottom = Color(0xFFECECEC)

    /** Minimal (PNG transparente): textos secundarios en blanco al 82 % y sombra de todos los textos. */
    val ShareMinimalSecondary = Color(0xD1FFFFFF)
    val ShareMinimalShadow = Color(0x59000000)

    /** Cuadrícula de transparencia bajo la vista previa de Minimal en la hoja (casillas de 20 del lienzo). */
    val ShareCheckerDark = Color(0xFF3A3A3A)
    val ShareCheckerLight = Color(0xFF525252)

    /** alpha-black/100…800: 0.04, 0.08, 0.16, 0.24, 0.40, 0.56, 0.72, 0.88 (§1.1). */
    fun alphaBlack(alpha: Float): Color = Black.copy(alpha = alpha)

    /** alpha-white/100…800: mismas opacidades que [alphaBlack]. */
    fun alphaWhite(alpha: Float): Color = White.copy(alpha = alpha)
}
