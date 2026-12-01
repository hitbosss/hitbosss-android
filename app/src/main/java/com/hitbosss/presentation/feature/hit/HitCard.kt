package com.hitbosss.presentation.feature.hit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.core.format.formatHitPointsFixed2
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.core.format.symbol
import com.hitbosss.core.network.apiErrorCopy
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.LevelRange
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbSectionHeader
import com.hitbosss.presentation.designsystem.components.HbSectionHeaderType
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbStatsUnit
import com.hitbosss.presentation.designsystem.components.hbCoachMarkTarget
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbPalette
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTextStyle
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.ranking.RankingRangeUnit
import com.hitbosss.presentation.feature.ranking.disciplineRes
import com.hitbosss.presentation.feature.ranking.heroTitleRes
import com.hitbosss.presentation.feature.ranking.nameRes
import com.hitbosss.presentation.feature.ranking.text
import com.hitbosss.presentation.feature.tutorial.TutorialTarget

/**
 * Tarjeta del Hit (ranking.md RNK-07.1, `HitCard`; medidas del .fig, F15.29): 306 de ancho, con el vídeo 9:16 arriba
 * (esquinas `radius/md`, de borde a borde) y el «Resultado» debajo: panel de cifras y pie del nivel, con el borde
 * `border/default` a los lados y abajo. Sin sombra (el .fig no la lleva).
 *
 * Sobre el vídeo (siempre oscuro, B9): degradados arriba y abajo, la disciplina en una etiqueta translúcida, el ejercicio
 * (Display/L) y el puesto sin filtros (Display/M; sin puesto, nada), el play en el centro (círculo `bg/overlay` con
 * anillo de marca de 2) mientras está parado, la columna de acciones («Peso», «Compartir» —el vídeo de ANI-SH— y, si el
 * Hit no es tuyo, «Denunciar») y la barra de avance. Tocar el vídeo pausa y reanuda. Cargando: Spinner; fallo: Empty
 * State de error con «Reintentar». Sin vídeo (pendiente) solo el fondo.
 *
 * Panel: «Peso levantado» y «HitPoints» (Label/S/SemiBold) con sus cifras (Display/XL) y unidades (Label/L/SemiBold);
 * pendiente, sin HitPoints. Pie: el Section Header Band con el nivel por kilos y su umbral («Desde 140 kg»;
 * Principiante, «Hasta 59 kg»); sin nivel, sin pie.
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
    Column(
        modifier
            .width(width)
            .clip(RoundedCornerShape(HbRadius.md))
            .testTag("hit_card"),
    ) {
        HitVideoArea(hit, video, onCheckWeight, onShare, onReport)
        Column(Modifier.resultBorder()) {
            HitFigures(hit)
            hit.levelWeight?.let { level ->
                HbSectionHeader(
                    title = stringResource(level.nameRes()),
                    type = HbSectionHeaderType.Band,
                    meta = levelRange?.lowerBoundText(hit.total),
                )
            }
        }
    }
}

/**
 * El borde del «Resultado» (.fig: `border/default` de 1 dentro, a los lados y abajo, sin línea arriba: el vídeo llega
 * al borde), por encima de su contenido y con las esquinas de abajo de la tarjeta (`radius/md`).
 */
@Composable
private fun Modifier.resultBorder(): Modifier {
    val color = HbTheme.colors.borderDefault
    return drawWithContent {
        drawContent()
        val line = HbBorder.thin.toPx()
        val radius = HbRadius.md.toPx()
        // Rectángulo redondeado que empieza por encima de la caja: arriba no se ve ni su línea ni sus esquinas.
        clipRect {
            drawRoundRect(
                color = color,
                topLeft = Offset(line / 2, -radius),
                size = Size(size.width - line, size.height + radius - line / 2),
                cornerRadius = CornerRadius(radius - line / 2),
                style = Stroke(line),
            )
        }
    }
}

/**
 * La tarjeta del Hit sin datos (F13.fix-1): el fondo del vídeo, el panel y el pie vacíos, con el borde de [HitCard]. Una vecina del carrusel que carga o falló.
 */
@Composable
internal fun HitCardEmpty(modifier: Modifier = Modifier, width: Dp = HIT_CARD_WIDTH) {
    Column(modifier.width(width).clip(RoundedCornerShape(HbRadius.md))) {
        Box(Modifier.fillMaxWidth().aspectRatio(VIDEO_ASPECT).background(HbTheme.colors.bgMedia))
        Column(Modifier.resultBorder()) {
            Box(Modifier.fillMaxWidth().height(FIGURES_HEIGHT).background(HbTheme.colors.bgSurface))
            Box(Modifier.fillMaxWidth().height(FOOTER_HEIGHT).background(HbTheme.colors.bgSubtle))
        }
    }
}

/** El vídeo con lo que lleva encima, siempre en oscuro; el fondo, `bg/media` del tema de la app. */
@Composable
private fun HitVideoArea(hit: HitDetail, video: HitVideo?, onCheckWeight: () -> Unit, onShare: () -> Unit, onReport: () -> Unit) {
    val media = HbTheme.colors.bgMedia
    HbTheme(darkTheme = true) {
        val colors = HbTheme.colors
        val playLabel = stringResource(if (video?.isPlaying == true) R.string.hit_detail_pause else R.string.hit_detail_play)
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(VIDEO_ASPECT)
                .background(media)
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
            // Degradados de arriba (bajo el título) y de abajo (bajo las acciones y la barra).
            Box(Modifier.matchParentSize().background(VideoScrim))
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
                .background(colors.contentOnMedia.copy(alpha = TAG_ALPHA), RoundedCornerShape(HbRadius.xs2))
                .padding(horizontal = HbSpacing.xs),
            contentAlignment = Alignment.Center,
        ) {
            HbText(stringResource(hit.sport.disciplineRes()), HbTheme.type.labelSSemiBold, color = colors.contentOnMedia, maxLines = 1)
        }
        Spacer(Modifier.height(HbSpacing.xs))
        HbText(stringResource(heroTitleRes(hit.sport, hit.exercise)), HbTheme.type.displayL, color = colors.contentOnMedia, maxLines = 2)
        hit.position?.let { position ->
            // .fig: 8 bajo el título y caja de 20 (28/20, sin estilo); con Display/M (28/32) el texto queda en el mismo
            // sitio a 2 del título.
            Spacer(Modifier.height(HbSpacing.xs3))
            HbText(
                stringResource(R.string.hit_detail_position, position.toString()),
                HbTheme.type.displayM,
                color = colors.contentOnMedia,
                maxLines = 1,
            )
        }
    }
}

/**
 * Play de Ver Hit (.fig): círculo de 72 `bg/overlay` (oscuro: #111111 al 72 %) con anillo `border/brand` de 2 y
 * triángulo blanco (glifo de 34 de alto). El desenfoque de fondo del .fig no se pinta.
 */
@Composable
private fun PlayButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = HbTheme.colors
    Box(
        modifier
            .size(PLAY_SIZE)
            .clip(CircleShape)
            .background(colors.bgOverlay)
            .border(HbBorder.thick, colors.borderBrand, CircleShape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label }
            .testTag("hit_play"),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(HbIcons.PlayArrowFill),
            contentDescription = null,
            modifier = Modifier.size(PLAY_ICON),
            tint = colors.contentOnMedia,
        )
    }
}

/**
 * Una acción de la columna derecha (.fig): icono de 24, 2 y la etiqueta (Label/S/SemiBold), 42 de alto; la zona táctil
 * llega a 48 (3 por arriba y por abajo, que se descuentan de la separación de la columna).
 */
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
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(ACTION_ICON), tint = HbTheme.colors.contentOnMedia)
        Spacer(Modifier.height(HbSpacing.xs3))
        HbText(label, HbTheme.type.labelSSemiBold, color = HbTheme.colors.contentOnMedia, maxLines = 1)
    }
}

/** Barra de avance del vídeo: 3 de alto a 16 de los lados y 12 del borde inferior; pista `alpha-white/400` (24 %), avance de marca. */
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
        drawRoundRect(colors.contentOnMedia.copy(alpha = TRACK_ALPHA), cornerRadius = corner)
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

/**
 * Panel de cifras (.fig «Cifras»: 12 arriba, etiqueta 16 + cifra 48, y 8 hasta el pie): peso levantado y HitPoints.
 * Cada columna mide lo que la mayor de su etiqueta y su «cifra + 4 + unidad». Si las dos columnas no caben con
 * [FIGURES_MIN_GAP] entre ellas (letra grande, HitPoints de 4 cifras con 2 decimales: F15.37), las dos cifras bajan de
 * tamaño en la misma proporción, como mucho hasta [FIGURES_MIN_SCALE]; las etiquetas y las unidades no cambian. Si ni
 * así caben con las etiquetas en una línea (letra muy grande), las etiquetas se parten por palabras (hasta 2 líneas)
 * antes que cortarse, y las cifras encogen lo que haga falta para eso; si solo parte una, las dos ocupan 2 líneas y las
 * cifras quedan a la misma altura (F15.38).
 */
@Composable
private fun HitFigures(hit: HitDetail) {
    val locale = hbResourceLocale()
    val weight = formatWeightValue(hit.total.value, locale)
    val weightUnit = hit.total.unit.symbol.uppercase(locale)
    val points = hit.hitPoints?.let { formatHitPointsFixed2(it, locale) }
    val weightLabel = stringResource(R.string.hit_detail_lifted)
    val pointsLabel = stringResource(R.string.hit_detail_hitpoints)
    val full = HbTheme.type.displayXl
    val unitStyle = HbTheme.type.labelLSemiBold
    val labelStyle = HbTheme.type.labelSSemiBold
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .heightIn(min = FIGURES_HEIGHT)
            .background(HbTheme.colors.bgSurface)
            .padding(start = HbSpacing.md, end = HbSpacing.md, top = HbSpacing.sm, bottom = HbSpacing.xs),
    ) {
        val (valueStyle, labelLines) = remember(
            weight, weightUnit, points, weightLabel, pointsLabel, full, unitStyle, labelStyle, locale, maxWidth, density,
        ) {
            fun width(text: String, style: HbTextStyle): Float {
                val shown = if (style.allCaps) text.uppercase(locale) else text
                return measurer.measure(AnnotatedString(shown), style.style, maxLines = 1, softWrap = false).size.width.toFloat()
            }
            val unitGap = with(density) { HbSpacing.xs2.toPx() }
            // La etiqueta en una línea, o (si no hay sitio) partida por palabras: lo que mide su palabra más ancha.
            fun label(text: String) = width(text, labelStyle) to text.split(' ').maxOf { width(it, labelStyle) }
            // Columna: etiqueta, y cifra (que encoge con la escala) + 4 + unidad.
            val columns = listOfNotNull(
                Triple(label(weightLabel), width(weight, full), width(weightUnit, unitStyle) + unitGap),
                points?.let { Triple(label(pointsLabel), width(it, full), width(HbStatsUnit.HP.symbol, unitStyle) + unitGap) },
            )
            val gap = if (points != null) with(density) { FIGURES_MIN_GAP.toPx() } else 0f
            // Con un margen: el ancho medido y el que reparte la fila difieren en unos píxeles (redondeos).
            val available = with(density) { maxWidth.toPx() } * FIGURES_FIT_SLACK
            fun needed(scale: Float, wrapLabels: Boolean) = gap + columns.sumOf { (label, value, unit) ->
                maxOf(if (wrapLabels) label.second else label.first, value * scale + unit).toDouble()
            }.toFloat()
            // La mayor escala que cabe (el ancho crece con la escala: búsqueda binaria), primero con las etiquetas en una
            // línea y, si ni con las cifras al mínimo caben, con las etiquetas partidas; si tampoco, el mínimo.
            val scale = listOf(false, true).firstNotNullOfOrNull { wrap ->
                when {
                    needed(1f, wrap) <= available -> 1f
                    needed(FIGURES_MIN_SCALE, wrap) > available -> null
                    else -> {
                        var low = FIGURES_MIN_SCALE
                        var high = 1f
                        repeat(FIT_STEPS) {
                            val mid = (low + high) / 2
                            if (needed(mid, wrap) <= available) low = mid else high = mid
                        }
                        low
                    }
                }
            } ?: FIGURES_MIN_SCALE
            val style = if (scale >= 1f) {
                full
            } else {
                // En píxeles: con el escalado no lineal de la letra (Android 14) «sp × factor» no encoge en proporción.
                val size = with(density) { (full.style.fontSize.toPx() * scale).toSp() }
                full.copy(style = full.style.copy(fontSize = size))
            }
            // Si una etiqueta parte en 2 líneas, las dos ocupan 2 para que las cifras queden a la misma altura (F15.38):
            // la fila da a los HitPoints su ancho y al peso lo que queda.
            val lines = points?.let {
                val room = with(density) { maxWidth.toPx() } - gap
                val pointsColumn = maxOf(
                    columns[1].first.first,
                    width(it, style) + width(HbStatsUnit.HP.symbol, unitStyle) + unitGap,
                ).coerceAtMost(room)
                val wraps = columns[0].first.first > room - pointsColumn || columns[1].first.first > room
                if (wraps) FIGURE_LABEL_MAX_LINES else 1
            } ?: 1
            style to lines
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            HitFigure(
                label = weightLabel,
                value = weight,
                unit = weightUnit,
                valueStyle = valueStyle,
                labelMinLines = labelLines,
                modifier = Modifier.weight(1f).testTag(HIT_FIGURE_WEIGHT_TAG),
            )
            points?.let {
                Spacer(Modifier.width(FIGURES_MIN_GAP))
                HitFigure(
                    label = pointsLabel,
                    value = it,
                    unit = HbStatsUnit.HP.symbol,
                    valueStyle = valueStyle,
                    labelMinLines = labelLines,
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.testTag(HIT_FIGURE_POINTS_TAG),
                )
            }
        }
    }
}

@Composable
private fun HitFigure(
    label: String,
    value: String,
    unit: String,
    valueStyle: HbTextStyle,
    labelMinLines: Int,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
) {
    val colors = HbTheme.colors
    var labelFits by remember(label) { mutableStateOf(true) }
    Column(
        modifier.clearAndSetSemantics {
            contentDescription = "$label: $value $unit"
            this[HitFigureLabelFits] = labelFits
        },
        horizontalAlignment = horizontalAlignment,
    ) {
        HbText(
            label,
            HbTheme.type.labelSSemiBold,
            color = colors.contentSecondary,
            maxLines = FIGURE_LABEL_MAX_LINES,
            minLines = labelMinLines,
            onTextLayout = { labelFits = it.showsWholeWords() },
        )
        Row {
            HbText(value, valueStyle, Modifier.alignByBaseline(), maxLines = 1, softWrap = false)
            Spacer(Modifier.width(HbSpacing.xs2))
            HbText(unit, HbTheme.type.labelLSemiBold, Modifier.alignByBaseline(), color = colors.contentSecondary, maxLines = 1)
        }
    }
}

/** Se ve el texto entero y sin palabras partidas: nada fuera de la caja y cada línea acaba en un espacio o al final. */
private fun TextLayoutResult.showsWholeWords(): Boolean {
    val text = layoutInput.text.text
    return !hasVisualOverflow && (0 until lineCount).all { line ->
        val end = getLineEnd(line)
        end >= text.length || text[end - 1] == ' ' || text[end] == ' '
    }
}

/** Si la etiqueta de una cifra de Ver Hit se ve entera (para los tests: la lectura de TalkBack tapa el texto). */
internal val HitFigureLabelFits = SemanticsPropertyKey<Boolean>("HitFigureLabelFits")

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
/** Separación mínima entre el peso y los HitPoints antes de reducir las cifras (F15.37). */
private val FIGURES_MIN_GAP = HbSpacing.md
private const val FIGURES_FIT_SLACK = 0.97f
/** Lo más que encogen las cifras: «1.024,50» al lado de «Peso levantado» partido con la letra al 200 % pide 0,48. */
private const val FIGURES_MIN_SCALE = 0.4f
private const val FIT_STEPS = 12
/** La etiqueta pasa a dos líneas antes que cortarse si ni con las cifras al mínimo caben las dos columnas. */
private const val FIGURE_LABEL_MAX_LINES = 2
internal const val HIT_FIGURE_WEIGHT_TAG = "hit_figure_weight"
internal const val HIT_FIGURE_POINTS_TAG = "hit_figure_points"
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

/** Relleno de la etiqueta de disciplina: `alpha-white/300`. */
private const val TAG_ALPHA = 0.16f

/**
 * Degradados del vídeo (.fig «Degradado superior» e «inferior», 240 de 544 cada uno; negro puro, [HbPalette.ScrimBlack],
 * como el Hero): arriba del 85 % al 50 % a mitad y a nada; abajo de nada al 55 % a mitad y al 92 %.
 */
private val VideoScrim = Brush.verticalGradient(
    0f to HbPalette.ScrimBlack.copy(alpha = 0.85f),
    (120f / 544f) to HbPalette.ScrimBlack.copy(alpha = 0.5f),
    (240f / 544f) to Color.Transparent,
    (304f / 544f) to Color.Transparent,
    (424f / 544f) to HbPalette.ScrimBlack.copy(alpha = 0.55f),
    1f to HbPalette.ScrimBlack.copy(alpha = 0.92f),
)
private val PLAY_SIZE = 72.dp
private val PLAY_ICON = 58.dp
private val ACTION_ICON = 24.dp
private val TOUCH_SIZE = 48.dp

/**
 * Alto de la línea de la etiqueta: el interlineado de Label/S (`HbTypography.labelS`, 11/16 en sp). Va en dp a
 * propósito: con letra grande la etiqueta crece y la zona táctil también, y la separación sigue siendo la del .fig.
 */
private val LABEL_S_LINE = 16.dp

/** Lo que la zona táctil de 48 de cada acción sobresale de su contenido de 42 (icono 24 + 2 + etiqueta 16), por lado. */
private val ACTION_TOUCH_INSET = (TOUCH_SIZE - (ACTION_ICON + HbSpacing.xs3 + LABEL_S_LINE)) / 2

/** .fig: 16 entre acciones y la columna a 32 del borde inferior del vídeo, contando el contenido de 42 de cada una. */
private val ACTIONS_SPACING = HbSpacing.md - ACTION_TOUCH_INSET * 2
private val ACTIONS_BOTTOM = HbSpacing.xl2 - ACTION_TOUCH_INSET
private val PROGRESS_HEIGHT = 3.dp

/** Pista de la barra de avance: `alpha-white/400`. */
private const val TRACK_ALPHA = 0.24f

/** Hueco del error del vídeo: bajo el título (disciplina, ejercicio y puesto) y sobre la columna de acciones. */
private val ERROR_TOP = 128.dp
private val ERROR_BOTTOM = 140.dp
