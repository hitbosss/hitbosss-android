package com.hitbosss.presentation.feature.hit.share

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil.request.ImageRequest
import com.hitbosss.R
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.presentation.designsystem.components.HbAsyncImage
import com.hitbosss.presentation.designsystem.components.hbInitials
import com.hitbosss.presentation.designsystem.icons.HbBrand
import com.hitbosss.presentation.designsystem.theme.HbPalette
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTextStyle
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.share.OffscreenCapture
import com.hitbosss.presentation.feature.share.OffscreenImage
import com.hitbosss.presentation.feature.share.ResetFor

/**
 * Una imagen de Compartir Hit (SHR-15, F15.13c) a cualquier tamaño: la vista previa del carrusel y el PNG son el mismo
 * dibujo. Se dibuja sobre el lienzo del formato (tarjeta 480 × 472,5; Minimal 410 × 453: las vistas previas del Figma a
 * 2×, donde salen todas las medidas) escalado al ancho que le den, con la letra sin escalar (es una imagen).
 *
 * - **Tarjeta** (oscura o clara, con su tema): esquinas de 20, fondo en degradado con el isotipo de fondo, la franja de
 *   arriba y el anillo del avatar del metal del puesto (`HbAvatarRing.forRank`: #1–#3 oro, plata o bronce; del #4 en
 *   adelante, rojo de marca; sin puesto, sin franja ni anillo), usuario y fecha, nivel, ejercicio, peso, etiqueta de
 *   récord, HitPoints y Ranking global con la medalla, lema y logo.
 * - **Minimal**: sin fondo (transparente), todo centrado en blanco con sombra: usuario, fecha, ejercicio, peso,
 *   HitPoints, Ranking global y logo; un bloque sin dato no se pinta y el resto se recentra.
 *
 * @param export el PNG: la foto en software (para poder copiarla a un mapa de bits).
 * @param onPhotoSettled la foto ya está pintada, ha fallado o no hay (el PNG la espera).
 */
@Composable
fun ShareHitImage(
    format: ShareHitImageFormat,
    content: ShareHitImageContent,
    modifier: Modifier = Modifier,
    export: Boolean = false,
    onPhotoSettled: () -> Unit = {},
) {
    val canvasWidth = if (format == ShareHitImageFormat.Minimal) MINIMAL_WIDTH else CARD_WIDTH
    BoxWithConstraints(modifier) {
        // Un dp del lienzo = el ancho real / el ancho del lienzo en píxeles.
        val scale = constraints.maxWidth / canvasWidth
        CompositionLocalProvider(LocalDensity provides Density(scale, fontScale = 1f)) {
            when (format) {
                ShareHitImageFormat.DarkCard -> HbTheme(darkTheme = true) { ShareHitCard(content, export, onPhotoSettled) }
                ShareHitImageFormat.LightCard -> HbTheme(darkTheme = false) { ShareHitCard(content, export, onPhotoSettled) }
                ShareHitImageFormat.Minimal -> HbTheme(darkTheme = true) { ShareHitMinimal(content) }
            }
        }
    }
}

/** Los datos de [hit] para [format] en el idioma de la app. */
@Composable
fun rememberShareHitImageContent(format: ShareHitImageFormat, hit: HitDetail, rankingTotal: Int?): ShareHitImageContent {
    val context = LocalContext.current
    val locale = hbResourceLocale()
    return remember(format, hit, rankingTotal, locale) { ShareHitImageContent.from(context, format, hit, rankingTotal, locale) }
}

/** Dibuja [format] a su tamaño de PNG fuera de la pantalla ([OffscreenImage]); espera a la foto del avatar. */
@Composable
fun ShareHitImageOffscreen(format: ShareHitImageFormat, content: ShareHitImageContent, capture: OffscreenCapture) {
    capture.ResetFor(format to content.photoUrl, waitForPhoto = content.photoUrl != null)
    OffscreenImage(capture, format.width, format.height) {
        ShareHitImage(format, content, Modifier.fillMaxSize(), export = true, onPhotoSettled = { capture.ready = true })
    }
}

/**
 * Fondo de cuadrícula de transparencia (casillas de 20 del lienzo de Minimal) bajo la vista previa de Minimal en la
 * hoja: solo en la hoja, el PNG va sin fondo.
 */
@Composable
fun ShareHitCheckerboard(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val cell = size.width / MINIMAL_WIDTH * CHECKER_CELL
        drawRect(HbPalette.ShareCheckerDark)
        var y = 0
        while (y * cell < size.height) {
            var x = 0
            while (x * cell < size.width) {
                if ((x + y) % 2 == 1) drawRect(HbPalette.ShareCheckerLight, Offset(x * cell, y * cell), Size(cell, cell))
                x++
            }
            y++
        }
    }
}

// --- Tarjeta ---

@Composable
private fun ShareHitCard(content: ShareHitImageContent, export: Boolean, onPhotoSettled: () -> Unit) {
    val colors = HbTheme.colors
    val dark = colors.isDark
    val metal = metalOf(content.position)
    Box(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(CARD_RADIUS))
            .drawBehind {
                if (dark) {
                    // De arriba abajo y un brillo elíptico (más ancho que alto) desde la esquina de arriba a la derecha.
                    drawRect(Brush.verticalGradient(listOf(HbPalette.ShareCardDarkTop, HbPalette.ShareCardDarkBottom)))
                    val corner = Offset(size.width, 0f)
                    val radius = size.height * DARK_GLOW_RADIUS_Y
                    scale(DARK_GLOW_RADIUS_X * size.width / radius, 1f, pivot = corner) {
                        drawCircle(
                            Brush.radialGradient(
                                listOf(HbPalette.ShareCardDarkGlow, HbPalette.ShareCardDarkGlow.copy(alpha = 0f)),
                                center = corner,
                                radius = radius,
                            ),
                            radius = radius,
                            center = corner,
                        )
                    }
                } else {
                    drawRect(
                        Brush.radialGradient(
                            0f to HbPalette.ShareCardLightTop,
                            1f to HbPalette.ShareCardLightBottom,
                            center = Offset(size.width * LIGHT_CENTER_X, 0f),
                            radius = size.width * LIGHT_RADIUS,
                        ),
                    )
                }
            },
    ) {
        Box(Modifier.requiredSize(CARD_WIDTH.dp, CARD_HEIGHT.dp).align(Alignment.TopStart)) {
            // El isotipo de fondo, a sangre por la derecha.
            Image(
                painter = painterResource(R.drawable.ic_brand_logo_isotipo),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.contentPrimary.copy(alpha = WATERMARK_ALPHA)),
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .offset(WATERMARK_X, WATERMARK_Y)
                    .requiredSize(WATERMARK_WIDTH, WATERMARK_HEIGHT),
            )
            metal?.let { Box(Modifier.fillMaxWidth().height(STRIP_HEIGHT).background(it.strip)) }
            CardHeader(content, metal, export, onPhotoSettled)
            HbText(
                content.exercise,
                labelStyle(HbTheme.type.labelL, EXERCISE_SIZE),
                Modifier.padding(start = MARGIN).paddingFromBaseline(top = EXERCISE_BASELINE),
                maxLines = 1,
                softWrap = false,
            )
            WeightRow(
                content,
                numberStyle = display(HbTheme.type.displayXl, CARD_WEIGHT_SIZE, CARD_WEIGHT_TRACKING),
                unitStyle = display(HbTheme.type.titleL, CARD_UNIT_SIZE, CARD_UNIT_TRACKING),
                gap = CARD_UNIT_GAP,
                maxWidth = CARD_WIDTH.dp - MARGIN * 2,
                unitDrop = CARD_UNIT_DROP,
                modifier = Modifier.padding(start = CARD_WEIGHT_X).paddingFromBaseline(top = CARD_WEIGHT_BASELINE),
            )
            content.tag?.let { tag ->
                Box(
                    Modifier
                        .padding(start = MARGIN, top = RECORD_TOP)
                        .height(RECORD_HEIGHT)
                        .background(colors.bgBrand)
                        .padding(horizontal = RECORD_PADDING),
                ) {
                    HbText(
                        tag,
                        labelStyle(HbTheme.type.labelLBold, RECORD_SIZE, RECORD_TRACKING),
                        Modifier.paddingFromBaseline(top = RECORD_BASELINE),
                        color = colors.contentOnBrand,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Divider(STATS_TOP)
            CardStats(content)
            Divider(FOOTER_TOP)
            Motto(content.motto, Modifier.padding(start = MARGIN).paddingFromBaseline(top = MOTTO_BASELINE))
            BrandLogo(
                isotypeHeight = CARD_ISOTYPE_HEIGHT,
                gap = CARD_LOGO_GAP,
                wordmarkHeight = CARD_WORDMARK_HEIGHT,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = CARD_LOGO_TOP, end = MARGIN),
            )
        }
    }
}

/** Avatar con el anillo del metal, usuario y fecha; el nivel arriba a la derecha. */
@Composable
private fun CardHeader(content: ShareHitImageContent, metal: Metal?, export: Boolean, onPhotoSettled: () -> Unit) {
    val colors = HbTheme.colors
    Box(
        Modifier
            .padding(start = MARGIN, top = AVATAR_TOP)
            .size(AVATAR_OUTER)
            .then(if (metal != null) Modifier.border(AVATAR_RING, metal.ring, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        CardPhoto(content, export, onPhotoSettled)
    }
    FittedText(
        content.username,
        HbTheme.type.titleM.let { it.copy(style = it.style.copy(fontSize = NAME_SIZE, lineHeight = NAME_SIZE)) },
        maxWidth = LEVEL_RIGHT - NAME_X - NAME_LEVEL_RESERVE,
        modifier = Modifier.padding(start = NAME_X).paddingFromBaseline(top = NAME_BASELINE),
    )
    HbText(
        content.date,
        labelStyle(HbTheme.type.labelLSemiBold, LABEL_SIZE),
        Modifier.padding(start = NAME_X).paddingFromBaseline(top = DATE_BASELINE),
        color = colors.contentTertiary,
        maxLines = 1,
        softWrap = false,
    )
    content.level?.let { level ->
        Box(Modifier.fillMaxWidth().padding(top = LEVEL_TOP, end = MARGIN), contentAlignment = Alignment.TopEnd) {
            Box(Modifier.height(LEVEL_HEIGHT).background(colors.bgInverse).padding(horizontal = LEVEL_PADDING)) {
                HbText(
                    level,
                    labelStyle(HbTheme.type.labelLSemiBold, LABEL_SIZE),
                    Modifier.paddingFromBaseline(top = LEVEL_BASELINE),
                    color = colors.contentInverse,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** La foto del avatar (44) o, sin foto, las iniciales sobre `bg/inverse` (B8). */
@Composable
private fun CardPhoto(content: ShareHitImageContent, export: Boolean, onPhotoSettled: () -> Unit) {
    val colors = HbTheme.colors
    Box(Modifier.size(AVATAR_PHOTO).clip(CircleShape).background(colors.bgInverse), contentAlignment = Alignment.Center) {
        val base = HbTheme.type.displayM
        HbText(
            hbInitials(content.username, hbResourceLocale()),
            base.copy(style = base.style.copy(fontSize = AVATAR_INITIALS, lineHeight = AVATAR_INITIALS)),
            color = colors.contentInverse,
            maxLines = 1,
            softWrap = false,
        )
        val url = content.photoUrl ?: return@Box
        val context = LocalContext.current
        val request = remember(url, export) {
            // El PNG se copia a un mapa de bits en software: una foto en memoria de vídeo no se podría leer. Sin fundido
            // al exportar: el PNG no puede salir con la foto a medias.
            ImageRequest.Builder(context).data(url).allowHardware(!export).apply { if (export) crossfade(false) }.build()
        }
        HbAsyncImage(
            model = request,
            contentScale = ContentScale.Crop,
            onSuccess = { onPhotoSettled() },
            onError = { onPhotoSettled() },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** HitPoints y Ranking global en dos columnas con un divisor; la que no tiene dato no se pinta. */
@Composable
private fun CardStats(content: ShareHitImageContent) {
    val colors = HbTheme.colors
    val hitPoints = content.hitPoints
    val ranked = content.positionText != null
    Row(Modifier.padding(start = MARGIN, top = STATS_TOP + DIVIDER).height(STATS_HEIGHT)) {
        if (hitPoints != null) {
            Box(Modifier.width(STATS_COLUMN).fillMaxHeight()) {
                HbText(
                    hitPoints,
                    display(HbTheme.type.displayXl, CARD_HITPOINTS_SIZE, CARD_HITPOINTS_TRACKING),
                    Modifier.paddingFromBaseline(top = HITPOINTS_BASELINE),
                    maxLines = 1,
                    softWrap = false,
                )
                HbText(
                    stringResource(R.string.hit_detail_hitpoints),
                    labelStyle(HbTheme.type.labelLSemiBold, LABEL_SIZE),
                    Modifier.paddingFromBaseline(top = HITPOINTS_LABEL_BASELINE),
                    color = colors.contentTertiary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            if (ranked) {
                Box(Modifier.width(DIVIDER).height(STATS_DIVIDER_HEIGHT).background(colors.contentPrimary.copy(alpha = DIVIDER_ALPHA)))
                Spacer(Modifier.width(STATS_RIGHT_INSET))
            }
        }
        if (ranked) {
            Box(Modifier.fillMaxHeight()) {
                CardPosition(content, Modifier.paddingFromBaseline(top = POSITION_BASELINE))
                HbText(
                    stringResource(R.string.hit_share_video_ranking),
                    labelStyle(HbTheme.type.labelLSemiBold, LABEL_SIZE),
                    Modifier.paddingFromBaseline(top = RANKING_LABEL_BASELINE),
                    color = colors.contentTertiary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** «#3» en la medalla (#1–#3) o en blanco, y «de 10.482» con la cifra en negrita. */
@Composable
private fun CardPosition(content: ShareHitImageContent, modifier: Modifier) {
    val colors = HbTheme.colors
    val positionText = content.positionText ?: return
    val numberStyle = display(HbTheme.type.displayXl, CARD_MEDAL_SIZE, CARD_MEDAL_TRACKING)
    Row(modifier) {
        val medal = content.medal
        if (medal != null) {
            val (start, end, ink) = medalColors(medal)
            Box(
                Modifier
                    .alignByBaseline()
                    .height(MEDAL_HEIGHT)
                    .background(Brush.verticalGradient(listOf(start, end)), RoundedCornerShape(MEDAL_RADIUS))
                    .padding(horizontal = MEDAL_PADDING),
            ) {
                HbText(
                    positionText,
                    numberStyle,
                    Modifier.paddingFromBaseline(top = MEDAL_HEIGHT - MEDAL_TEXT_BOTTOM),
                    color = ink,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        } else {
            HbText(positionText, numberStyle, Modifier.alignByBaseline(), maxLines = 1, softWrap = false)
        }
        OfTotal(
            content,
            before = labelBody(HbTheme.type.bodyLSemiBold, CARD_TOTAL_SIZE),
            number = labelBody(HbTheme.type.bodyLBold, CARD_TOTAL_SIZE),
            beforeColor = colors.contentTertiary,
            numberColor = colors.contentPrimary,
            gap = CARD_TOTAL_GAP,
            drop = CARD_TOTAL_DROP,
        )
    }
}

/** Línea divisoria a [top] del lienzo, de margen a margen. */
@Composable
private fun Divider(top: Dp) {
    Box(
        Modifier
            .padding(start = MARGIN, top = top, end = MARGIN)
            .fillMaxWidth()
            .height(DIVIDER)
            .background(HbTheme.colors.contentPrimary.copy(alpha = DIVIDER_ALPHA)),
    )
}

/** «DEMUESTRA ■ COMPITE ■ MEJORA»: el lema con cuadrados rojos de marca. */
@Composable
private fun Motto(motto: List<String>, modifier: Modifier) {
    val style = labelStyle(HbTheme.type.labelL, MOTTO_SIZE, MOTTO_TRACKING)
    val color = HbTheme.colors.contentPrimary.copy(alpha = MOTTO_ALPHA)
    Row(modifier) {
        motto.forEachIndexed { index, word ->
            if (index > 0) {
                Spacer(Modifier.width(MOTTO_GAP_BEFORE))
                // El cuadrado, con su centro 3,75 por encima de la línea base: se alinea por el borde de abajo de su caja.
                Box(
                    Modifier
                        .alignBy { it.measuredHeight }
                        .padding(bottom = MOTTO_SQUARE_DROP)
                        .size(MOTTO_SQUARE)
                        .background(HbTheme.colors.bgBrand),
                )
                Spacer(Modifier.width(MOTTO_GAP_AFTER))
            }
            HbText(word, style, Modifier.alignByBaseline(), color = color, maxLines = 1, softWrap = false)
        }
    }
}

// --- Minimal ---

@Composable
private fun ShareHitMinimal(content: ShareHitImageContent) {
    val density = LocalDensity.current
    val shadow = remember(density) {
        with(density) { Shadow(HbPalette.ShareMinimalShadow, Offset(0f, SHADOW_OFFSET.toPx()), SHADOW_BLUR.toPx()) }
    }
    val secondary = HbPalette.ShareMinimalSecondary
    val white = HbPalette.White
    val label = labelStyle(HbTheme.type.labelLSemiBold, MINIMAL_LABEL_SIZE, shadow = shadow)
    // Con todos los bloques mide el lienzo entero (como el Figma); sin alguno, se recentra.
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.width(MINIMAL_WIDTH.dp).padding(bottom = MINIMAL_BOTTOM),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val name = HbTheme.type.titleM
            FittedText(
                content.username,
                name.copy(style = name.style.copy(fontSize = MINIMAL_NAME_SIZE, lineHeight = MINIMAL_NAME_SIZE, shadow = shadow)),
                maxWidth = MINIMAL_WIDTH.dp - MINIMAL_MARGIN * 2,
                modifier = Modifier.baselineAt(MINIMAL_NAME_BASELINE),
                color = white,
            )
            MinimalText(content.date, labelStyle(HbTheme.type.labelLSemiBold, LABEL_SIZE, shadow = shadow), MINIMAL_DATE_GAP, secondary)
            MinimalText(content.exercise, label, MINIMAL_EXERCISE_GAP, secondary)
            WeightRow(
                content,
                numberStyle = display(HbTheme.type.displayXl, MINIMAL_WEIGHT_SIZE, MINIMAL_WEIGHT_TRACKING, shadow),
                unitStyle = display(HbTheme.type.titleL, CARD_UNIT_SIZE, CARD_UNIT_TRACKING, shadow),
                gap = MINIMAL_UNIT_GAP,
                maxWidth = MINIMAL_WIDTH.dp - MINIMAL_MARGIN * 2,
                modifier = Modifier.baselineAt(MINIMAL_WEIGHT_GAP),
                color = white,
            )
            content.hitPoints?.let { hitPoints ->
                MinimalText(stringResource(R.string.hit_detail_hitpoints), label, MINIMAL_LABEL_GAP, secondary)
                MinimalText(
                    hitPoints,
                    display(HbTheme.type.displayXl, MINIMAL_HITPOINTS_SIZE, 0f, shadow),
                    MINIMAL_HITPOINTS_GAP,
                    white,
                )
            }
            content.positionText?.let { position ->
                MinimalText(stringResource(R.string.hit_share_video_ranking), label, MINIMAL_RANKING_LABEL_GAP, secondary)
                Row(Modifier.baselineAt(MINIMAL_POSITION_GAP)) {
                    HbText(
                        position,
                        display(HbTheme.type.displayXl, MINIMAL_POSITION_SIZE, MINIMAL_POSITION_TRACKING, shadow),
                        Modifier.alignByBaseline(),
                        color = white,
                        maxLines = 1,
                        softWrap = false,
                    )
                    OfTotal(
                        content,
                        before = labelBody(HbTheme.type.bodyLSemiBold, MINIMAL_TOTAL_SIZE, shadow),
                        number = labelBody(HbTheme.type.bodyLBold, MINIMAL_TOTAL_SIZE, shadow),
                        beforeColor = secondary,
                        numberColor = white,
                        gap = MINIMAL_TOTAL_GAP,
                    )
                }
            }
            BrandLogo(
                isotypeHeight = CARD_ISOTYPE_HEIGHT,
                gap = MINIMAL_LOGO_GAP,
                wordmarkHeight = MINIMAL_WORDMARK_HEIGHT,
                modifier = Modifier.padding(top = MINIMAL_LOGO_TOP),
                wordmarkColor = white,
            )
        }
    }
}

/** Una línea centrada de Minimal con su línea base a [gap] de la línea base anterior. */
@Composable
private fun MinimalText(text: String, style: HbTextStyle, gap: Dp, color: Color) {
    HbText(
        text,
        style,
        Modifier.baselineAt(gap),
        color = color,
        maxLines = 1,
        softWrap = false,
    )
}

// --- Piezas comunes ---

/** Ocupa de la línea base anterior a la suya: su primera línea base queda a [gap] del borde de arriba. */
private fun Modifier.baselineAt(gap: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    val baseline = placeable[FirstBaseline].takeIf { it != AlignmentLine.Unspecified } ?: placeable.height
    val height = gap.roundToPx()
    layout(placeable.width, height) { placeable.place(0, height - baseline) }
}

/** La cifra del peso y su unidad en la misma línea base; una cifra larga se encoge para dejar sitio a la unidad. */
@Composable
private fun WeightRow(
    content: ShareHitImageContent,
    numberStyle: HbTextStyle,
    unitStyle: HbTextStyle,
    gap: Dp,
    maxWidth: Dp,
    modifier: Modifier,
    color: Color = HbTheme.colors.contentPrimary,
    unitDrop: Dp = 0.dp,
) {
    Row(modifier) {
        FittedText(content.weight, numberStyle, maxWidth - UNIT_RESERVE - gap, Modifier.alignByBaseline(), color)
        Spacer(Modifier.width(gap))
        HbText(
            content.unit,
            unitStyle,
            Modifier.alignByBaseline().graphicsLayer { translationY = unitDrop.toPx() },
            color = color,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** «de 10.482»: el texto en [before] y la cifra en [number] (con su espacio), en la línea base del puesto. */
@Composable
private fun RowScope.OfTotal(
    content: ShareHitImageContent,
    before: HbTextStyle,
    number: HbTextStyle,
    beforeColor: Color,
    numberColor: Color,
    gap: Dp,
    drop: Dp = 0.dp,
) {
    val ofTotal = content.ofTotal ?: return
    val total = content.totalNumber ?: return
    val at = ofTotal.indexOf(total).takeIf { it >= 0 } ?: return
    Spacer(Modifier.width(gap))
    val head = ofTotal.substring(0, at)
    val tail = ofTotal.substring(at + total.length)
    // Se baja al pintar: un `offset` movería también su línea base y la fila lo volvería a alinear.
    val text = Modifier.alignByBaseline().graphicsLayer { translationY = drop.toPx() }
    if (head.isNotEmpty()) HbText(head, before, text, color = beforeColor, maxLines = 1, softWrap = false)
    HbText(total, number, text, color = numberColor, maxLines = 1, softWrap = false)
    if (tail.isNotEmpty()) HbText(tail, before, text, color = beforeColor, maxLines = 1, softWrap = false)
}

/** Logo de la imagen: isotipo rojo y la palabra «HitBosss» (sus proporciones en las tarjetas, no las del logo del DS). */
@Composable
private fun BrandLogo(
    isotypeHeight: Dp,
    gap: Dp,
    wordmarkHeight: Dp,
    modifier: Modifier,
    wordmarkColor: Color = HbTheme.colors.contentPrimary,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap)) {
        Image(
            painterResource(R.drawable.ic_brand_logo_isotipo),
            contentDescription = null,
            modifier = Modifier.size(isotypeHeight * ISOTYPE_RATIO, isotypeHeight),
        )
        Image(
            painterResource(HbBrand.Wordmark),
            contentDescription = null,
            colorFilter = ColorFilter.tint(wordmarkColor),
            modifier = Modifier.size(wordmarkHeight * WORDMARK_RATIO, wordmarkHeight),
        )
    }
}

/** Texto de una línea que se encoge (letra y su interlínea) si no cabe en [maxWidth]. */
@Composable
private fun FittedText(
    text: String,
    style: HbTextStyle,
    maxWidth: Dp,
    modifier: Modifier = Modifier,
    color: Color = HbTheme.colors.contentPrimary,
) {
    val measurer = rememberTextMeasurer()
    val locale = hbResourceLocale()
    val density = LocalDensity.current
    val fitted = remember(text, style, maxWidth, density, locale) {
        val shown = if (style.allCaps) text.uppercase(locale) else text
        val width = measurer.measure(shown, style.style, maxLines = 1, softWrap = false).size.width
        val max = with(density) { maxWidth.toPx() }
        if (width <= max) {
            style
        } else {
            val factor = max / width
            style.copy(style = style.style.copy(fontSize = style.style.fontSize * factor, lineHeight = style.style.lineHeight * factor))
        }
    }
    HbText(text, fitted, modifier, color = color, maxLines = 1, softWrap = false)
}

/** Metal del puesto: franja de arriba y anillo del avatar (la regla de `HbAvatarRing.forRank`). */
private class Metal(val strip: Brush, val ring: Brush)

@Composable
private fun metalOf(position: Int?): Metal? {
    position ?: return null
    val brand = HbTheme.colors.bgBrand
    return when (ShareHitStoryboard.medal(position)) {
        ShareHitMedal.Gold -> Metal(
            Brush.horizontalGradient(listOf(HbPalette.GoldStart, HbPalette.GoldEdge)),
            Brush.verticalGradient(listOf(HbPalette.GoldStart, HbPalette.GoldEnd)),
        )
        ShareHitMedal.Silver -> Metal(
            Brush.horizontalGradient(listOf(HbPalette.SilverStart, HbPalette.SilverEdge)),
            Brush.verticalGradient(listOf(HbPalette.SilverStart, HbPalette.SilverEnd)),
        )
        ShareHitMedal.Bronze -> Metal(
            Brush.horizontalGradient(listOf(HbPalette.BronzeStart, HbPalette.BronzeEdge)),
            Brush.verticalGradient(listOf(HbPalette.BronzeStart, HbPalette.BronzeEnd)),
        )
        null -> Metal(SolidColor(brand), SolidColor(brand))
    }
}

/** Degradado y número de la medalla (los del vídeo). */
private fun medalColors(medal: ShareHitMedal): Triple<Color, Color, Color> = when (medal) {
    ShareHitMedal.Gold -> Triple(HbPalette.GoldStart, HbPalette.GoldEnd, HbPalette.GoldInk)
    ShareHitMedal.Silver -> Triple(HbPalette.SilverStart, HbPalette.SilverEnd, HbPalette.SilverInk)
    ShareHitMedal.Bronze -> Triple(HbPalette.BronzeStart, HbPalette.BronzeEnd, HbPalette.BronzeInk)
}

/** [base] (Saira Condensed) a [size] con [tracking] en em; interlínea = tamaño. */
private fun display(base: HbTextStyle, size: Float, tracking: Float, shadow: Shadow? = null) = base.copy(
    style = base.style.copy(fontSize = size.sp, lineHeight = size.sp, letterSpacing = tracking.em, shadow = shadow),
)

/** [base] (Barlow en mayúsculas) a [size] con el tracking ancho de las imágenes. */
private fun labelStyle(base: HbTextStyle, size: Float, tracking: Float = LABEL_TRACKING, shadow: Shadow? = null) = base.copy(
    style = base.style.copy(fontSize = size.sp, lineHeight = size.sp, letterSpacing = tracking.em, shadow = shadow),
)

/** [base] (Barlow sin mayúsculas) a [size]. */
private fun labelBody(base: HbTextStyle, size: Float, shadow: Shadow? = null) = base.copy(
    style = base.style.copy(fontSize = size.sp, lineHeight = size.sp, letterSpacing = 0.em, shadow = shadow),
)

// Lienzos (las vistas previas del Figma a 2×).
private const val CARD_WIDTH = 480f
private const val CARD_HEIGHT = 472.5f
private const val MINIMAL_WIDTH = 410f

// Tarjeta.
private val CARD_RADIUS = 20.dp
private val MARGIN = 30.dp
private val STRIP_HEIGHT = 4.dp
/** Brillo de la tarjeta oscura: elipse de 1,18 × 0,66 del lienzo con centro en la esquina de arriba a la derecha. */
private const val DARK_GLOW_RADIUS_X = 1.18f
private const val DARK_GLOW_RADIUS_Y = 0.656f
private const val LIGHT_CENTER_X = 0.667f
private const val LIGHT_RADIUS = 0.94f
private val WATERMARK_X = 229.dp
private val WATERMARK_Y = (-24.5).dp
private val WATERMARK_WIDTH = 321.5.dp
private val WATERMARK_HEIGHT = 342.5.dp
private const val WATERMARK_ALPHA = 0.04f

private val AVATAR_TOP = 26.dp
private val AVATAR_OUTER = 52.dp
private val AVATAR_RING = 2.5.dp
private val AVATAR_PHOTO = 44.dp
private val AVATAR_INITIALS = 18.sp
private val NAME_X = 93.dp
private val NAME_BASELINE = 51.dp
private val NAME_SIZE = 20.sp
private val NAME_LEVEL_RESERVE = 96.dp
private val DATE_BASELINE = 67.5.dp
private val LEVEL_TOP = 41.dp
private val LEVEL_HEIGHT = 22.dp
private val LEVEL_PADDING = 8.dp
private val LEVEL_BASELINE = 15.dp
private val LEVEL_RIGHT = 450.dp

private const val EXERCISE_SIZE = 15f
private val EXERCISE_BASELINE = 116.dp
private const val CARD_WEIGHT_SIZE = 160f
private const val CARD_WEIGHT_TRACKING = -0.03f
private val CARD_WEIGHT_X = 30.dp
private val CARD_WEIGHT_BASELINE = 246.5.dp
private const val CARD_UNIT_SIZE = 41f
private const val CARD_UNIT_TRACKING = -0.04f
private val CARD_UNIT_GAP = 12.dp
/** «KG» va 1 por debajo de la línea base de la cifra. */
private val CARD_UNIT_DROP = 1.dp
private val UNIT_RESERVE = 48.dp

private val RECORD_TOP = 271.dp
private val RECORD_HEIGHT = 25.dp
private val RECORD_PADDING = 9.5.dp
private val RECORD_BASELINE = 16.5.dp
private const val RECORD_SIZE = 11f
private const val RECORD_TRACKING = 0.14f

private val DIVIDER = 1.dp

/** Divisores: el color del texto al 12 % (medido: #303030 en la oscura, #D5D5D5 en la clara). */
private const val DIVIDER_ALPHA = 0.12f
private val STATS_TOP = 318.dp
private val STATS_HEIGHT = 76.dp
private val STATS_COLUMN = 186.5.dp
private val STATS_DIVIDER_HEIGHT = 75.dp
private val STATS_RIGHT_INSET = 22.dp
private const val CARD_HITPOINTS_SIZE = 48f
private const val CARD_HITPOINTS_TRACKING = -0.05f
private val HITPOINTS_BASELINE = 51.dp
private val HITPOINTS_LABEL_BASELINE = 67.5.dp
private val POSITION_BASELINE = 53.dp
private val RANKING_LABEL_BASELINE = 73.5.dp
private const val CARD_MEDAL_SIZE = 45f
private const val CARD_MEDAL_TRACKING = -0.035f
private val MEDAL_HEIGHT = 42.5.dp
private val MEDAL_TEXT_BOTTOM = 4.5.dp
private val MEDAL_PADDING = 7.dp
private val MEDAL_RADIUS = 3.dp
private const val CARD_TOTAL_SIZE = 14f
private val CARD_TOTAL_GAP = 7.5.dp
/** «de N» va 1 por debajo de la línea base del puesto. */
private val CARD_TOTAL_DROP = 1.dp

private val FOOTER_TOP = 416.5.dp
private val MOTTO_BASELINE = 443.dp
private const val MOTTO_SIZE = 9.5f
private const val MOTTO_TRACKING = 0.24f
private const val MOTTO_ALPHA = 0.42f
private val MOTTO_SQUARE = 3.5.dp
private val MOTTO_SQUARE_DROP = 2.dp
private val MOTTO_GAP_BEFORE = 7.5.dp
private val MOTTO_GAP_AFTER = 7.dp
private val CARD_LOGO_TOP = 431.5.dp
private val CARD_ISOTYPE_HEIGHT = 15.5.dp
private val CARD_LOGO_GAP = 6.5.dp
private val CARD_WORDMARK_HEIGHT = 13.6.dp

private const val LABEL_SIZE = 10f
private const val LABEL_TRACKING = 0.205f

/** Proporciones del isotipo (92 × 98) y de la palabra (255 × 38). */
private const val ISOTYPE_RATIO = 92f / 98f
private const val WORDMARK_RATIO = 255f / 38f

// Minimal: líneas base relativas a la anterior.
/** Lo que queda bajo el logo con todos los bloques: 453 − 432,5. */
private val MINIMAL_BOTTOM = 20.5.dp
private val MINIMAL_MARGIN = 20.dp
private val MINIMAL_NAME_SIZE = 22.sp
private val MINIMAL_NAME_BASELINE = 38.dp
private val MINIMAL_DATE_GAP = 19.dp
private val MINIMAL_EXERCISE_GAP = 35.5.dp
private const val MINIMAL_LABEL_SIZE = 11f
private const val MINIMAL_WEIGHT_SIZE = 130f
private const val MINIMAL_WEIGHT_TRACKING = -0.02f
private val MINIMAL_WEIGHT_GAP = 105.5.dp
private val MINIMAL_UNIT_GAP = 7.dp
private val MINIMAL_LABEL_GAP = 42.dp
private const val MINIMAL_HITPOINTS_SIZE = 58f
private val MINIMAL_HITPOINTS_GAP = 53.5.dp
private val MINIMAL_RANKING_LABEL_GAP = 38.dp
private const val MINIMAL_POSITION_SIZE = 61f
private const val MINIMAL_POSITION_TRACKING = -0.028f
private val MINIMAL_POSITION_GAP = 54.dp
private const val MINIMAL_TOTAL_SIZE = 17f
private val MINIMAL_TOTAL_GAP = 9.dp
private val MINIMAL_LOGO_TOP = 31.5.dp
private val MINIMAL_LOGO_GAP = 7.dp
private val MINIMAL_WORDMARK_HEIGHT = 12.5.dp
private val SHADOW_OFFSET = 2.dp
private val SHADOW_BLUR = 6.dp

/** Casilla de la cuadrícula de transparencia, en el lienzo de Minimal. */
private const val CHECKER_CELL = 20f
