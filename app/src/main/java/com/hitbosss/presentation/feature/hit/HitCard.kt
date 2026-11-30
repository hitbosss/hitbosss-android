package com.hitbosss.presentation.feature.hit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.core.format.formatHitPoints
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.core.format.symbol
import com.hitbosss.core.network.apiErrorCopy
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.LevelRange
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbStatsUnit
import com.hitbosss.presentation.designsystem.components.hbCoachMarkTarget
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.ranking.RankingRangeUnit
import com.hitbosss.presentation.feature.ranking.disciplineRes
import com.hitbosss.presentation.feature.ranking.heroTitleRes
import com.hitbosss.presentation.feature.ranking.nameRes
import com.hitbosss.presentation.feature.ranking.text
import com.hitbosss.presentation.feature.tutorial.TutorialTarget

/**
 * Tarjeta del Hit (ranking.md RNK-07.1, `HitCard`): 306 de ancho, con el vídeo 9:16 arriba (esquinas `radius/md`), el
 * panel de cifras y el pie del nivel; borde `border/default` y sombra suave.
 *
 * Sobre el vídeo (siempre oscuro, B9): la disciplina en una etiqueta translúcida, el ejercicio (Display/L) y el puesto
 * sin filtros (Display/M; sin puesto, nada), el play en el centro (círculo #111111 con anillo de marca de 3) mientras
 * está parado, la columna de acciones («Peso», «Compartir» —el vídeo de ANI-SH— y, si el Hit no es tuyo, «Denunciar») y la
 * barra de avance. Tocar el vídeo pausa y reanuda. Cargando: Spinner; fallo: Empty State de error con «Reintentar».
 * Sin vídeo (pendiente) solo el fondo.
 *
 * Panel: «Peso levantado» y «HitPoints» con sus cifras y unidades (Body/L); pendiente, sin HitPoints. Los textos se
 * miden en el dibujo un escalón más pequeños que lo que dice la spec (Label/S en vez de Label/M en etiquetas, disciplina
 * y pie) y las cifras más grandes (48: Display/XL, no Figure/XL 40); manda el dibujo. Pie: el nivel por kilos y su umbral («Desde 140 kg»; Principiante, «Hasta 59 kg»); sin nivel, sin pie.
 */
@Composable
internal fun HitCard(
    hit: HitDetail,
    levelRange: LevelRange?,
    video: HitVideo?,
    onCheckWeight: () -> Unit,
    onShare: () -> Unit,
    onReport: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = HIT_CARD_WIDTH,
) {
    val shape = RoundedCornerShape(HbRadius.md)
    Column(
        modifier
            .width(width)
            .hbElevation(HbElevation.Raised, shape)
            .border(HbBorder.thin, HbTheme.colors.borderDefault, shape)
            .clip(shape)
            .testTag("hit_card"),
    ) {
        HitVideoArea(hit, video, onCheckWeight, onShare, onReport)
        HitFigures(hit)
        hit.levelWeight?.let { level ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(FOOTER_HEIGHT)
                    .background(HbTheme.colors.bgSubtle)
                    .padding(horizontal = HbSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HbText(stringResource(level.nameRes()), HbTheme.type.labelSBold, Modifier.weight(1f), maxLines = 1)
                levelRange?.let { range ->
                    HbText(
                        range.lowerBoundText(hit.total),
                        HbTheme.type.labelSSemiBold,
                        color = HbTheme.colors.contentTertiary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * La tarjeta del Hit sin datos (F13.fix-1): el fondo del vídeo, el panel y el pie vacíos, con el borde y la sombra de
 * [HitCard]. Una vecina del carrusel que carga o falló.
 */
@Composable
internal fun HitCardEmpty(modifier: Modifier = Modifier, width: Dp = HIT_CARD_WIDTH) {
    val shape = RoundedCornerShape(HbRadius.md)
    Column(
        modifier
            .width(width)
            .hbElevation(HbElevation.Raised, shape)
            .border(HbBorder.thin, HbTheme.colors.borderDefault, shape)
            .clip(shape),
    ) {
        HbTheme(darkTheme = true) {
            Box(Modifier.fillMaxWidth().aspectRatio(VIDEO_ASPECT).background(HbTheme.colors.bgCanvas))
        }
        Box(Modifier.fillMaxWidth().height(FIGURES_HEIGHT).background(HbTheme.colors.bgSurface))
        Box(Modifier.fillMaxWidth().height(FOOTER_HEIGHT).background(HbTheme.colors.bgSubtle))
    }
}

/** El vídeo con lo que lleva encima, siempre en oscuro. */
@Composable
private fun HitVideoArea(hit: HitDetail, video: HitVideo?, onCheckWeight: () -> Unit, onShare: () -> Unit, onReport: () -> Unit) {
    HbTheme(darkTheme = true) {
        val colors = HbTheme.colors
        val playLabel = stringResource(if (video?.isPlaying == true) R.string.hit_detail_pause else R.string.hit_detail_play)
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(VIDEO_ASPECT)
                .background(colors.bgCanvas)
                .then(
                    if (video != null && !video.isLoading && !video.failed) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClickLabel = playLabel,
                            onClick = video::toggle,
                        )
                    } else {
                        Modifier
                    },
                ),
        ) {
            video?.Frame(Modifier.matchParentSize())
            // Capa oscura del tercio inferior (bajo las acciones y la barra).
            Box(
                Modifier
                    .matchParentSize()
                    .background(Brush.verticalGradient(SCRIM_START to Color.Transparent, 1f to colors.bgCanvas.copy(alpha = SCRIM_ALPHA))),
            )
            HitVideoTitle(hit)
            when {
                video == null -> Unit
                video.failed -> VideoError(video)
                video.isLoading -> HbSpinner(Modifier.align(Alignment.Center))
                !video.isPlaying -> PlayButton(playLabel, video::toggle, Modifier.align(Alignment.Center))
            }
            Column(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = HbSpacing.md, bottom = ACTIONS_BOTTOM),
                verticalArrangement = Arrangement.spacedBy(ACTIONS_SPACING),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HitAction(
                    HbIcons.WeightCheck,
                    stringResource(R.string.hit_detail_action_weight),
                    onCheckWeight,
                    "hit_action_weight",
                    Modifier.hbCoachMarkTarget(TutorialTarget.HitWeight),
                )
                // Solo un Hit publicado tiene vídeo que compartir.
                if (hit.videoUrl != null) {
                    HitAction(
                        HbIcons.ShareFill,
                        stringResource(R.string.hit_detail_action_share),
                        onShare,
                        "hit_action_share",
                        Modifier.hbCoachMarkTarget(TutorialTarget.HitShare),
                    )
                }
                if (!hit.isOwn) {
                    HitAction(HbIcons.FlagFill, stringResource(R.string.hit_detail_action_report), onReport, "hit_action_report")
                }
            }
            if (video != null) {
                VideoProgress(video::progress, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

/** Disciplina, ejercicio y puesto, arriba a la izquierda. */
@Composable
private fun BoxScope.HitVideoTitle(hit: HitDetail) {
    val colors = HbTheme.colors
    Column(Modifier.align(Alignment.TopStart).padding(HbSpacing.md)) {
        Box(
            Modifier
                .height(TAG_HEIGHT)
                .background(colors.contentPrimary.copy(alpha = TAG_ALPHA), RoundedCornerShape(HbRadius.xs2))
                .padding(horizontal = HbSpacing.xs),
            contentAlignment = Alignment.Center,
        ) {
            HbText(stringResource(hit.sport.disciplineRes()), HbTheme.type.labelSSemiBold, maxLines = 1)
        }
        Spacer(Modifier.height(HbSpacing.xs))
        HbText(stringResource(heroTitleRes(hit.sport, hit.exercise)), HbTheme.type.displayL, maxLines = 2)
        hit.position?.let { position ->
            HbText(stringResource(R.string.hit_detail_position, position.toString()), HbTheme.type.displayM, maxLines = 1)
        }
    }
}

/** Play de Ver Hit: círculo `bg/canvas` oscuro (#111111) con anillo de marca de 3 y triángulo blanco. */
@Composable
private fun PlayButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = HbTheme.colors
    Box(
        modifier
            .size(PLAY_SIZE)
            .clip(CircleShape)
            .background(colors.bgCanvas)
            .border(PLAY_RING, colors.borderBrand, CircleShape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label }
            .testTag("hit_play"),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(HbIcons.PlayArrowFill),
            contentDescription = null,
            modifier = Modifier.size(PLAY_ICON),
            tint = colors.contentPrimary,
        )
    }
}

/** Una acción de la columna derecha: icono de 24 y etiqueta (Label/S/Bold), con zona táctil de 48 de ancho. */
@Composable
private fun HitAction(icon: Int, label: String, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .widthIn(min = TOUCH_SIZE)
            .heightIn(min = TOUCH_SIZE)
            .clip(RoundedCornerShape(HbRadius.xs))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag)
            .clearAndSetSemantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(ACTION_ICON), tint = HbTheme.colors.contentPrimary)
        Spacer(Modifier.height(HbSpacing.xs2))
        HbText(label, HbTheme.type.labelSBold, maxLines = 1)
    }
}

/** Barra de avance del vídeo: 3 de alto a 16 de los lados y del borde inferior; pista blanca al 30 %, avance de marca. */
@Composable
private fun VideoProgress(progress: () -> Float, modifier: Modifier = Modifier) {
    val colors = HbTheme.colors
    Canvas(
        modifier
            .padding(start = HbSpacing.md, end = HbSpacing.md, bottom = HbSpacing.sm)
            .fillMaxWidth()
            .height(PROGRESS_HEIGHT),
    ) {
        val corner = CornerRadius(size.height / 2)
        drawRoundRect(colors.contentPrimary.copy(alpha = TRACK_ALPHA), cornerRadius = corner)
        val width = size.width * progress().coerceIn(0f, 1f)
        if (width > 0f) drawRoundRect(colors.bgBrand, size = Size(width, size.height), cornerRadius = corner)
    }
}

/**
 * Fallo del vídeo (sin dibujo, B6): icono de error, el texto genérico y «Reintentar» (Button M), en el hueco entre el
 * título y la columna de acciones (el Empty State del DS no cabe ahí sin taparlas).
 */
@Composable
private fun BoxScope.VideoError(video: HitVideo) {
    Column(
        Modifier
            .matchParentSize()
            .padding(start = HbSpacing.xl, end = HbSpacing.xl, top = ERROR_TOP, bottom = ERROR_BOTTOM),
        verticalArrangement = Arrangement.spacedBy(HbSpacing.sm, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(HbIcons.Error), contentDescription = null, tint = HbTheme.colors.contentError)
        HbText(
            stringResource(apiErrorCopy(null).message),
            HbTheme.type.bodyM,
            color = HbTheme.colors.contentPrimary,
            textAlign = TextAlign.Center,
        )
        HbButton(
            text = stringResource(R.string.ds_empty_retry),
            onClick = video::retry,
            size = HbButtonSize.M,
            modifier = Modifier.testTag("hit_video_retry"),
        )
    }
}

/** Panel de cifras: peso levantado y HitPoints. */
@Composable
private fun HitFigures(hit: HitDetail) {
    val locale = hbResourceLocale()
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = FIGURES_HEIGHT)
            .background(HbTheme.colors.bgSurface)
            .padding(horizontal = HbSpacing.md, vertical = HbSpacing.sm),
        verticalAlignment = Alignment.Top,
    ) {
        HitFigure(
            label = stringResource(R.string.hit_detail_lifted),
            value = formatWeightValue(hit.total.value, locale),
            unit = hit.total.unit.symbol.uppercase(locale),
            modifier = Modifier.weight(1f),
        )
        hit.hitPoints?.let { points ->
            HitFigure(
                label = stringResource(R.string.hit_detail_hitpoints),
                value = formatHitPoints(points, locale),
                unit = HbStatsUnit.HP.symbol,
                horizontalAlignment = Alignment.End,
            )
        }
    }
}

@Composable
private fun HitFigure(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
) {
    val colors = HbTheme.colors
    Column(
        modifier.clearAndSetSemantics { contentDescription = "$label: $value $unit" },
        horizontalAlignment = horizontalAlignment,
    ) {
        HbText(label, HbTheme.type.labelSSemiBold, color = colors.contentSecondary, maxLines = 1)
        Row {
            HbText(value, HbTheme.type.displayXl, Modifier.alignByBaseline(), maxLines = 1)
            Spacer(Modifier.width(HbSpacing.xs2))
            HbText(unit, HbTheme.type.bodyL, Modifier.alignByBaseline(), color = colors.contentSecondary, maxLines = 1)
        }
    }
}

/** El umbral del pie: «Desde {min}» (Principiante no tiene mínimo: «Hasta {max}»), en la unidad del total. */
@Composable
private fun LevelRange.lowerBoundText(total: Weight): String {
    val unit = if (total.unit == WeightUnit.Lbs) RankingRangeUnit.Lbs else RankingRangeUnit.Kg
    return copy(max = if (min == null) max else null).text(unit)
}

/** Medidas de la tarjeta (ranking.md RNK-07.1): 306 de ancho y el vídeo 9:16 (306 × 544) en el marco del Figma. */
internal val HIT_CARD_WIDTH: Dp = 306.dp
internal const val VIDEO_ASPECT = 9f / 16f
private val FIGURES_HEIGHT = 84.dp
private val FOOTER_HEIGHT = 40.dp

/**
 * Reparto del alto de Ver Hit (F15.24; Flujo 07, marco Android de 390 × 844): sobre la tarjeta 8
 * («Hit · actual» @8), bajo ella el Page Indicator (28 con su relleno 12/12) y al final 32 (lo que el marco deja
 * libre sobre la zona de gestos).
 */
internal val HIT_LAYOUT_TOP: Dp = HbSpacing.xs
internal val HIT_LAYOUT_INDICATOR: Dp = HbSpacing.sm
internal val HIT_LAYOUT_BOTTOM: Dp = HbSpacing.xl2

/** Las vecinas asoman 34 y se separan 8 de la tarjeta (en el Figma, 42 a cada lado de la de 306). */
private val NEIGHBOR_PEEK = 34.dp

/**
 * Lo que no es vídeo en el alto de Ver Hit: huecos de arriba y abajo, cifras y pie (84 + 40 = 124, lo que mide la
 * tarjeta; el «Resultado» del Figma mide 125 porque suma fuera su borde inferior de 1, que aquí va dentro) e
 * indicador (4 + 12 + 12).
 */
private val HIT_LAYOUT_CHROME: Dp =
    HIT_LAYOUT_TOP + FIGURES_HEIGHT + FOOTER_HEIGHT + HbSpacing.xs2 + HIT_LAYOUT_INDICATOR * 2 + HIT_LAYOUT_BOTTOM

/**
 * Ancho de la tarjeta del Hit para el hueco bajo la barra ([maxWidth] × [maxHeight]) (F15.24): «el vídeo
 * manda» (Pantallas Especiales · 02 Ver Hit), así que el vídeo 9:16 crece con el alto que sobra, hasta que las
 * vecinas asomen lo que en el Figma (34 + 8 a cada lado). Nunca baja de los 306 del Figma (en pantallas bajas,
 * scroll) ni pasa del ancho.
 */
internal fun hitCardWidth(maxWidth: Dp, maxHeight: Dp): Dp {
    val fit = (maxHeight - HIT_LAYOUT_CHROME) * VIDEO_ASPECT
    val cap = maxWidth - (NEIGHBOR_PEEK + HbSpacing.xs) * 2
    return fit.coerceAtMost(cap).coerceAtLeast(HIT_CARD_WIDTH).coerceAtMost(maxWidth)
}
private val TAG_HEIGHT = 24.dp
private const val TAG_ALPHA = 0.2f
private const val SCRIM_START = 2f / 3f
private const val SCRIM_ALPHA = 0.6f
private val PLAY_SIZE = 70.dp
private val PLAY_RING = 3.dp
private val PLAY_ICON = 56.dp
private val ACTION_ICON = 24.dp
private val ACTIONS_SPACING = 14.dp
private val ACTIONS_BOTTOM = 32.dp
private val TOUCH_SIZE = 48.dp
private val PROGRESS_HEIGHT = 3.dp
private const val TRACK_ALPHA = 0.3f

/** Hueco del error del vídeo: bajo el título (disciplina, ejercicio y puesto) y sobre la columna de acciones. */
private val ERROR_TOP = 128.dp
private val ERROR_BOTTOM = 140.dp
