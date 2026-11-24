package com.hitbosss.presentation.feature.metrics

import androidx.compose.runtime.getValue
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.core.format.formatMetricValue
import com.hitbosss.core.format.symbol
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.util.BmiCalculator
import com.hitbosss.presentation.designsystem.components.HbAlert
import com.hitbosss.presentation.designsystem.components.HbAlertType
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbIconButton
import com.hitbosss.presentation.designsystem.components.HbPageIndicator
import com.hitbosss.presentation.designsystem.components.HbStat
import com.hitbosss.presentation.designsystem.components.HbStatSize
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Título de sección de Progreso (MTF-01.1: «ESTADO FÍSICO», «OBJETIVOS»…): Label/M/Bold a 16 del borde y una línea
 * `border/default` hasta el margen derecho, en 40 de alto. No es un Section Header del DS (el Figma lo dibuja sin caja).
 */
@Composable
internal fun MetricsSectionTitle(title: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = SECTION_TITLE_HEIGHT)
            .padding(horizontal = HbSpacing.screenHorizontal),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbText(title, HbTheme.type.labelMBold, Modifier.semantics { heading() }, maxLines = 1)
        Spacer(Modifier.width(HbSpacing.sm))
        HbDivider(Modifier.weight(1f))
    }
}

/**
 * Carrusel de tarjetas de Progreso («Convenciones del área»): tarjetas de 340 en una pantalla de 390 (16 a la izquierda,
 * 10 entre ellas y la siguiente asomando 24), con *snap* por tarjeta y el Page Indicator debajo. Las tarjetas pueden
 * medir distinto: el carrusel toma el alto de la que se ve (interpolando al deslizar), así el indicador queda pegado bajo
 * ella (MTF-02.1). TalkBack anuncia «x de n».
 *
 * @param showIndicator sin Page Indicator en Estadísticas (el Figma no lo dibuja en esa sección).
 */
@Composable
internal fun MetricsCarousel(
    pageCount: Int,
    modifier: Modifier = Modifier,
    showIndicator: Boolean = true,
    page: @Composable (Int) -> Unit,
) {
    val pagerState = rememberPagerState { pageCount }
    val heights = remember { mutableStateMapOf<Int, Int>() }
    val height by remember {
        derivedStateOf {
            val current = pagerState.currentPage
            val offset = pagerState.currentPageOffsetFraction
            val from = heights[current] ?: return@derivedStateOf null
            val to = heights[if (offset >= 0f) current + 1 else current - 1] ?: from
            (from + (to - from) * abs(offset)).roundToInt()
        }
    }
    val density = LocalDensity.current
    val position = stringResource(R.string.ds_page_position, pagerState.currentPage + 1, pageCount)
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(start = HbSpacing.screenHorizontal, end = CAROUSEL_END_PADDING),
            pageSpacing = CAROUSEL_GAP,
            verticalAlignment = Alignment.Top,
            beyondViewportPageCount = pageCount,
            modifier = Modifier
                .fillMaxWidth()
                .then(height?.let { Modifier.height(with(density) { it.toDp() }) } ?: Modifier)
                .clipToBounds()
                .semantics { stateDescription = position },
        ) { index ->
            Box(
                Modifier
                    .wrapContentHeight(align = Alignment.Top, unbounded = true)
                    .onSizeChanged { heights[index] = it.height },
            ) { page(index) }
        }
        if (showIndicator) {
            Spacer(Modifier.height(CAROUSEL_TO_INDICATOR))
            HbPageIndicator(pageCount = pageCount, currentPage = pagerState.currentPage)
        }
    }
}

/** M1 · «Medidas corporales» (MTF-01.1, 01.4): altura y peso, IMC con su barra y el aviso de su franja. */
@Composable
internal fun MeasuresCard(data: PhysicalData, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    PhysicalCard(stringResource(R.string.metrics_measures_title), onEdit, modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
            StatBox(stringResource(R.string.metrics_measures_height), data.height, lengthSymbol(data.system), Modifier.weight(1f))
            StatBox(stringResource(R.string.metrics_measures_weight), data.weight, weightSymbol(data.system), Modifier.weight(1f))
        }
        val bmi = data.bmi
        BmiBox(bmi)
        when (bmi?.let(BmiCalculator::band)) {
            BmiCalculator.Band.Low -> HbAlert(
                type = HbAlertType.Info,
                title = stringResource(R.string.metrics_bmi_low_title),
                message = stringResource(R.string.metrics_bmi_low_message),
            )
            BmiCalculator.Band.Normal -> HbAlert(
                type = HbAlertType.Success,
                title = stringResource(R.string.metrics_bmi_healthy_title),
                message = stringResource(R.string.metrics_bmi_healthy_message),
            )
            // Sobrepeso, obesidad y sin IMC: sin dibujo ni texto en el Figma (Pregunta 10): sin aviso.
            BmiCalculator.Band.Overweight, BmiCalculator.Band.Obese, null -> Unit
        }
    }
}

/** M2 · «Composición corporal» (MTF-02.1, 02.4): grasa en % (B21), masa muscular y el reparto del peso. */
@Composable
internal fun CompositionCard(data: PhysicalData, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    PhysicalCard(stringResource(R.string.metrics_composition_title), onEdit, modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
            StatBox(
                stringResource(R.string.metrics_composition_fat),
                data.fatPercent,
                stringResource(R.string.metrics_unit_percent),
                Modifier.weight(1f),
            )
            StatBox(stringResource(R.string.metrics_composition_muscle), data.muscle, weightSymbol(data.system), Modifier.weight(1f))
        }
        WeightSplitBox(data)
    }
}

/**
 * Tarjeta de Físico: superficie con borde (`Flat`, radio 12, padding 16), cabecera de 32 con el título (Title/S) y su
 * botón (Icon Button Tertiary S, zona táctil de 48 sin agrandar la fila: el lápiz en Estado físico, «+» en Objetivos) y,
 * 16 por debajo, su contenido con 16 entre bloques.
 */
@Composable
internal fun PhysicalCard(
    title: String,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    actionIcon: Int = HbIcons.EditFill,
    actionDescription: String = stringResource(R.string.common_edit),
    content: @Composable ColumnScope.() -> Unit,
) {
    PhysicalCardFrame(
        title = title,
        modifier = modifier,
        action = {
            Box(Modifier.size(CARD_HEADER_HEIGHT), contentAlignment = Alignment.Center) {
                Box(Modifier.wrapContentSize(unbounded = true)) {
                    HbIconButton(
                        icon = painterResource(actionIcon),
                        contentDescription = actionDescription,
                        onClick = onEdit,
                        type = HbButtonType.Tertiary,
                        size = HbButtonSize.S,
                    )
                }
            }
        },
        content = content,
    )
}

/** Marco de [PhysicalCard] con la acción de la cabecera libre (el link «Más detalles» de Estadísticas). */
@Composable
internal fun PhysicalCardFrame(
    title: String,
    action: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(HbRadius.sm)
    Column(
        modifier
            .fillMaxWidth()
            .hbElevation(HbElevation.Flat, shape)
            .padding(HbSpacing.md),
        verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
    ) {
        Row(Modifier.fillMaxWidth().height(CARD_HEADER_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
            HbText(title, HbTheme.type.titleS, Modifier.weight(1f).semantics { heading() }, maxLines = 1)
            action()
        }
        content()
    }
}

/**
 * Caja con borde (radio 12) con un Stat: etiqueta, cifra y unidad; sin dato, «—» sin unidad. Stat S en Estado físico;
 * [large] = Stat M con 12 arriba y abajo (las medias de la tarjeta de evolución, MTF-07.1: cajas de 78). [format] = cómo se
 * escribe la cifra (Físico: 1 decimal; Fuerza, hasta 2).
 */
@Composable
internal fun StatBox(
    label: String,
    value: Double?,
    unit: String,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    format: (Double, Locale) -> String = ::formatMetricValue,
) {
    val locale = hbResourceLocale()
    HbStat(
        value = value?.let { format(it, locale) } ?: stringResource(R.string.metrics_no_value),
        size = if (large) HbStatSize.M else HbStatSize.S,
        label = label,
        unit = unit.takeIf { value != null },
        modifier = modifier
            .border(HbBorder.thin, HbTheme.colors.borderDefault, RoundedCornerShape(HbRadius.sm))
            .padding(horizontal = HbSpacing.sm, vertical = if (large) HbSpacing.sm else STAT_BOX_VERTICAL_PADDING),
    )
}

/**
 * Caja del IMC (M1): «IMC» y la cifra; el marcador (anillo `border/strong` de 12) sobre la barra de 4 segmentos del
 * mismo ancho (azul, verde, ocre y rojo ladrillo: `content/info`, `content/success`, `content/warning`,
 * `content/error`) y las cifras 16 · 18,5 · 25 · 30 · 35 en los bordes. Sin IMC (falta altura o peso), «—» y sin
 * marcador.
 */
@Composable
private fun BmiBox(bmi: Double?) {
    val colors = HbTheme.colors
    val locale = hbResourceLocale()
    val shape = RoundedCornerShape(HbRadius.sm)
    val value = bmi?.let { formatMetricValue(it, locale) } ?: stringResource(R.string.metrics_no_value)
    val label = stringResource(R.string.metrics_bmi)
    Column(
        Modifier
            .fillMaxWidth()
            .border(HbBorder.thin, colors.borderDefault, shape)
            .padding(HbSpacing.sm),
    ) {
        Row(
            Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "$label: $value" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HbText(label, HbTheme.type.labelSSemiBold, Modifier.weight(1f), color = colors.contentTertiary)
            HbText(value, HbTheme.type.figureM, maxLines = 1)
        }
        Spacer(Modifier.height(HbSpacing.xs2))
        BmiScale(bmi)
        Spacer(Modifier.height(HbSpacing.xs))
        BmiScaleLabels(BmiScalePosition.BOUNDS.map { formatMetricValue(it, locale) })
    }
}

/** Marcador y barra del IMC ([BmiScalePosition]): el anillo no se sale de la barra por los extremos. */
@Composable
private fun BmiScale(bmi: Double?) {
    val colors = HbTheme.colors
    val segments = listOf(colors.contentInfo, colors.contentSuccess, colors.contentWarning, colors.contentError)
    val ring = colors.borderStrong
    val position = bmi?.let(BmiScalePosition::of)
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(BMI_MARKER_SIZE + HbSpacing.xs + BMI_BAR_HEIGHT)
            .clearAndSetSemantics {},
    ) {
        val gap = BMI_SEGMENT_GAP.toPx()
        val segmentWidth = (size.width - gap * (segments.size - 1)) / segments.size
        val barTop = size.height - BMI_BAR_HEIGHT.toPx()
        val radius = BMI_BAR_HEIGHT.toPx() / 2
        segments.forEachIndexed { i, color ->
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (segmentWidth + gap), barTop),
                size = Size(segmentWidth, BMI_BAR_HEIGHT.toPx()),
                cornerRadius = CornerRadius(radius),
            )
        }
        if (position != null) {
            val stroke = BMI_MARKER_STROKE.toPx()
            val markerRadius = BMI_MARKER_SIZE.toPx() / 2
            val x = (position.segment * (segmentWidth + gap) + position.fraction * segmentWidth)
                .coerceIn(markerRadius, size.width - markerRadius)
            drawCircle(ring, radius = markerRadius - stroke / 2, center = Offset(x, markerRadius), style = Stroke(stroke))
        }
    }
}

/** Cifras bajo la barra: la primera al inicio, la última al final y las demás centradas en el hueco entre segmentos. */
@Composable
private fun BmiScaleLabels(labels: List<String>) {
    val color = HbTheme.colors.contentTertiary
    val density = LocalDensity.current
    Layout(
        content = { labels.forEach { HbText(it, HbTheme.type.labelS, color = color, maxLines = 1) } },
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
        val width = constraints.maxWidth
        val gap = with(density) { BMI_SEGMENT_GAP.toPx() }
        val segmentWidth = (width - gap * (labels.size - 2)) / (labels.size - 1)
        val height = placeables.maxOf { it.height }
        layout(width, height) {
            placeables.forEachIndexed { i, placeable ->
                val x = when (i) {
                    0 -> 0
                    placeables.lastIndex -> width - placeable.width
                    else -> (i * (segmentWidth + gap) - gap / 2 - placeable.width / 2f).roundToInt()
                }
                placeable.place(x, 0)
            }
        }
    }
}

/**
 * Caja «Reparto del peso» (M2): barra de grasa (ocre), músculo (azul) y el resto (gris), de ancho proporcional al peso,
 * con 4 entre partes, y la leyenda con los valores actuales («Grasa 17,8 %», «Músculo 38,9 kg», «Otros»).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeightSplitBox(data: PhysicalData) {
    val colors = HbTheme.colors
    val locale = hbResourceLocale()
    val shape = RoundedCornerShape(HbRadius.sm)
    val noValue = stringResource(R.string.metrics_no_value)
    val percent = stringResource(R.string.metrics_unit_percent)
    val fat = data.fatPercent?.let { "${formatMetricValue(it, locale)} $percent" } ?: noValue
    val muscle = data.muscle?.let { "${formatMetricValue(it, locale)} ${weightSymbol(data.system)}" } ?: noValue
    val split = data.weightSplit
    Column(
        Modifier
            .fillMaxWidth()
            .border(HbBorder.thin, colors.borderDefault, shape)
            .padding(HbSpacing.sm),
    ) {
        HbText(stringResource(R.string.metrics_split_title), HbTheme.type.labelSSemiBold, color = colors.contentTertiary)
        Spacer(Modifier.height(HbSpacing.xs))
        Row(
            Modifier.fillMaxWidth().height(SPLIT_BAR_HEIGHT).clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs2),
        ) {
            listOf(split.fat to colors.contentWarning, split.muscle to colors.contentInfo, split.other to colors.borderStrong)
                .filter { it.first > 0f }
                .forEach { (weight, color) ->
                    Box(Modifier.weight(weight).height(SPLIT_BAR_HEIGHT).background(color, CircleShape))
                }
        }
        Spacer(Modifier.height(HbSpacing.xs))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
            LegendItem(colors.contentWarning, stringResource(R.string.metrics_split_fat, fat))
            LegendItem(colors.contentInfo, stringResource(R.string.metrics_split_muscle, muscle))
            LegendItem(colors.borderStrong, stringResource(R.string.metrics_split_other))
        }
    }
}

@Composable
private fun LegendItem(color: androidx.compose.ui.graphics.Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(LEGEND_DOT).background(color, CircleShape))
        Spacer(Modifier.width(HbSpacing.xs))
        HbText(text, HbTheme.type.labelS, color = HbTheme.colors.contentSecondary, maxLines = 1)
    }
}

/** Unidad de longitud del sistema (no es un texto traducible, como [WeightUnit.symbol]). */
internal fun lengthSymbol(system: MeasureSystem): String = when (system) {
    MeasureSystem.Metric -> "cm"
    MeasureSystem.Imperial -> "in"
}

internal fun weightSymbol(system: MeasureSystem): String = when (system) {
    MeasureSystem.Metric -> WeightUnit.Kg.symbol
    MeasureSystem.Imperial -> WeightUnit.Lbs.symbol
}

/** Medidas del marco MTF-01.1 / 02.1 (en dp). */
private val SECTION_TITLE_HEIGHT = 40.dp
private val CAROUSEL_GAP = 10.dp
private val CAROUSEL_END_PADDING: Dp = CAROUSEL_GAP + 24.dp
private val CAROUSEL_TO_INDICATOR = 14.dp
internal val CARD_HEADER_HEIGHT = 32.dp
private val STAT_BOX_VERTICAL_PADDING = 9.dp
private val BMI_MARKER_SIZE = 12.dp
private val BMI_MARKER_STROKE = 2.dp
private val BMI_BAR_HEIGHT = 6.dp
private val BMI_SEGMENT_GAP = 4.dp
private val SPLIT_BAR_HEIGHT = 8.dp
private val LEGEND_DOT = 8.dp
