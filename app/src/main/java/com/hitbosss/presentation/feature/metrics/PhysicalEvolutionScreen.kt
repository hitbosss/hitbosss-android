package com.hitbosss.presentation.feature.metrics

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.core.format.formatMetricRecord
import com.hitbosss.core.format.formatMetricValue
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbErrorState
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbIconButton
import com.hitbosss.presentation.designsystem.components.HbSegmentedControl
import com.hitbosss.presentation.designsystem.components.HbSkeleton
import com.hitbosss.presentation.designsystem.components.HbSkeletonType
import com.hitbosss.presentation.designsystem.components.HbStat
import com.hitbosss.presentation.designsystem.components.HbStatSize
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import kotlin.math.abs

/** Conecta [PhysicalEvolutionViewModel] con [PhysicalEvolutionScreen]; atrás (flecha o sistema) vuelve a Físico. */
@Composable
fun PhysicalEvolutionRoute(onBack: () -> Unit, viewModel: PhysicalEvolutionViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackHandler(onBack = onBack)
    PhysicalEvolutionScreen(
        state = state,
        onAction = { action -> if (action == PhysicalEvolutionAction.Back) onBack() else viewModel.onAction(action) },
    )
}

/**
 * «Evolución de {métrica}» (metrics-physical.md MTF-10.2–10.4), pasiva: Header Nav fijo y, con el desplazamiento, el
 * selector «Semana | Mes | 6 meses | Año» (Segment sobre el fondo gris), el período con sus flechas (la de atrás, sin
 * registros más antiguos, y la de adelante, en el período de hoy, desactivadas: Pregunta 13), «Media» y «Registros», la
 * tarjeta de la gráfica con su leyenda y la lista «Registros» (más reciente arriba, delta con el anterior). Período sin
 * registros: Empty State en la lista (no dibujado, B6). Cargando: Skeleton; error: Empty State con «Reintentar».
 * El menú ⋮ de cada registro llega con F7.4b.
 */
@Composable
fun PhysicalEvolutionScreen(
    state: PhysicalEvolutionUiState,
    onAction: (PhysicalEvolutionAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    Column(
        modifier
            .fillMaxSize()
            .background(physicalBackground()),
    ) {
        HbHeader(
            title = stringResource(state.metric.evolutionTitle),
            type = HbHeaderType.Nav,
            onBack = { onAction(PhysicalEvolutionAction.Back) },
        )
        when (val content = state.content) {
            EvolutionContent.Loading -> Column(Modifier.padding(HbSpacing.screenHorizontal)) {
                HbSkeleton(HbSkeletonType.Card)
            }
            is EvolutionContent.Error ->
                HbErrorState(content.error, onRetry = { onAction(PhysicalEvolutionAction.Retry) }, modifier = Modifier.weight(1f))
            is EvolutionContent.Loaded -> EvolutionDetail(state, content, onAction)
        }
    }
}

@Composable
private fun EvolutionDetail(
    state: PhysicalEvolutionUiState,
    content: EvolutionContent.Loaded,
    onAction: (PhysicalEvolutionAction) -> Unit,
) {
    val locale = hbResourceLocale()
    val summary = content.summary
    val unit = metricUnit(state.metric, content.system)
    val sides = Modifier.padding(horizontal = HbSpacing.screenHorizontal)
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(top = HbSpacing.md, bottom = HbSpacing.xl),
    ) {
        HbSegmentedControl(
            items = listOf(
                stringResource(R.string.metrics_evolution_range_week),
                stringResource(R.string.metrics_evolution_range_month),
                stringResource(R.string.metrics_evolution_range_half_year),
                stringResource(R.string.metrics_evolution_range_year),
            ),
            selectedIndex = state.range.ordinal,
            onSelect = { onAction(PhysicalEvolutionAction.SelectRange(EvolutionRange.entries[it])) },
            modifier = sides,
            showTrack = false,
        )
        Spacer(Modifier.height(HbSpacing.xs))
        PeriodNavigator(
            label = periodLabel(state.period),
            canGoBack = content.canGoBack,
            canGoForward = content.canGoForward,
            onAction = onAction,
            modifier = Modifier.padding(horizontal = HbSpacing.xs),
        )
        Spacer(Modifier.height(HbSpacing.xs))
        Row(sides, horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
            EvolutionStat(
                label = stringResource(R.string.metrics_evolution_average),
                value = summary.average?.let { formatMetricValue(it, locale) } ?: stringResource(R.string.metrics_no_value),
                unit = unit.takeIf { summary.average != null },
                modifier = Modifier.weight(1f),
            )
            EvolutionStat(
                label = stringResource(R.string.metrics_evolution_records),
                value = summary.count.toString(),
                unit = null,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(HbSpacing.md))
        Column(
            sides
                .fillMaxWidth()
                .hbElevation(HbElevation.Flat, RoundedCornerShape(HbRadius.sm))
                .padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.sm),
        ) {
            // Aire sobre la marca de arriba (MTF-10.2: 34 del borde a la primera línea; el halo sobresale ~6).
            EvolutionChart(
                state.metric, summary, content.goal, content.system, DETAIL_CHART_GRID,
                Modifier.padding(top = CHART_TOP_GAP),
            )
            EvolutionLegend(state.metric, content.goal != null)
        }
        Spacer(Modifier.height(HbSpacing.md))
        MetricsSectionTitle(stringResource(R.string.metrics_evolution_records))
        if (summary.records.isEmpty()) {
            HbEmptyState(
                type = HbEmptyStateType.Empty,
                title = stringResource(R.string.metrics_evolution_empty_title),
                message = stringResource(R.string.metrics_evolution_empty_message),
                modifier = sides.fillMaxWidth(),
            )
        } else {
            Column(sides.fillMaxWidth().hbElevation(HbElevation.Flat, RoundedCornerShape(HbRadius.sm))) {
                summary.records.forEachIndexed { index, record ->
                    if (index > 0) HbDivider()
                    RecordRow(record, unit.uppercase(locale))
                }
            }
        }
    }
}

/** «←  JUNIO 2026  →»: flechas (Icon Button Ghost) a los lados y el período en Title/S centrado. */
@Composable
private fun PeriodNavigator(
    label: String,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onAction: (PhysicalEvolutionAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HbIconButton(
            icon = painterResource(HbIcons.ArrowBack),
            contentDescription = stringResource(R.string.metrics_evolution_previous_period),
            onClick = { onAction(PhysicalEvolutionAction.PreviousPeriod) },
            enabled = canGoBack,
        )
        HbText(label, HbTheme.type.titleS, Modifier.weight(1f), textAlign = TextAlign.Center, maxLines = 1)
        HbIconButton(
            icon = painterResource(HbIcons.ArrowForward),
            contentDescription = stringResource(R.string.metrics_evolution_next_period),
            onClick = { onAction(PhysicalEvolutionAction.NextPeriod) },
            enabled = canGoForward,
        )
    }
}

/** «Media» / «Registros»: Stat M en una caja de superficie con borde (radio 12), sobre el fondo gris. */
@Composable
private fun EvolutionStat(label: String, value: String, unit: String?, modifier: Modifier = Modifier) {
    HbStat(
        value = value,
        size = HbStatSize.M,
        label = label,
        unit = unit,
        modifier = modifier
            .hbElevation(HbElevation.Flat, RoundedCornerShape(HbRadius.sm))
            .padding(HbSpacing.sm),
    )
}

/**
 * Fila de «Registros» (MTF-10.2): fecha «30 jun 2026» a la izquierda; a la derecha el delta con el anterior («−0,2 KG»,
 * verde si baja; si sube («+0,2») o no cambia («0», sin signo), no dibujado: `content/secondary`; sin anterior, sin delta) y el valor con 1 decimal
 * («70,4 KG»). TalkBack la lee de una vez.
 */
@Composable
private fun RecordRow(record: EvolutionRecord, unit: String) {
    val locale = hbResourceLocale()
    val months = stringArrayResource(R.array.metrics_month_short)
    val date = record.reading.date
    val dateText = stringResource(R.string.metrics_evolution_record_date, date.dayOfMonth, months[date.monthValue - 1], date.year)
    val value = stringResource(R.string.metrics_goal_value, formatMetricRecord(record.reading.value, locale), unit)
    val delta = record.delta?.let {
        val amount = formatMetricValue(abs(it), locale)
        when {
            it < 0.0 -> stringResource(R.string.metrics_evolution_delta_down, amount, unit)
            it > 0.0 -> stringResource(R.string.metrics_evolution_delta_up, amount, unit)
            else -> stringResource(R.string.metrics_goal_value, amount, unit)
        }
    }
    val spoken = listOfNotNull(dateText, value, delta).joinToString(", ")
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = RECORD_ROW_HEIGHT)
            .clearAndSetSemantics { contentDescription = spoken }
            .padding(horizontal = HbSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbText(dateText, HbTheme.type.bodyM, Modifier.weight(1f), maxLines = 1)
        if (delta != null) {
            val color = if ((record.delta ?: 0.0) < 0.0) HbTheme.colors.contentSuccess else HbTheme.colors.contentSecondary
            HbText(delta, HbTheme.type.labelSBold, color = color, maxLines = 1)
            Spacer(Modifier.width(HbSpacing.sm))
        }
        HbText(value, HbTheme.type.figureS, maxLines = 1)
    }
}

/** Medidas del marco MTF-10.2 (en dp). */
private val DETAIL_CHART_GRID = 165.dp
private val RECORD_ROW_HEIGHT = 44.dp
private val CHART_TOP_GAP = HbSpacing.sm
