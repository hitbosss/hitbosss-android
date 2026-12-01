package com.hitbosss.presentation.feature.metrics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.core.format.formatMetricValue
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbChartColor
import com.hitbosss.presentation.designsystem.components.HbChartGlyph
import com.hitbosss.presentation.designsystem.components.HbChartLegend
import com.hitbosss.presentation.designsystem.components.HbChartLegendEntry
import com.hitbosss.presentation.designsystem.components.HbChartPoint
import com.hitbosss.presentation.designsystem.components.HbLineChart
import com.hitbosss.presentation.designsystem.components.HbSegmentedControl
import com.hitbosss.presentation.designsystem.components.hbLineChartHeight
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import java.time.LocalDate
import kotlin.math.abs

/**
 * Sección Estadísticas (M4): carrusel de tres tarjetas de evolución (peso, grasa, músculo), sin Page Indicator (el
 * Figma no lo dibuja en esta sección). La línea de objetivo sale del objetivo activo de cada métrica si Objetivos está a
 * la vista.
 */
@Composable
internal fun StatsCarousel(
    data: PhysicalData,
    goals: PhysicalSection<PhysicalGoals>,
    stats: PhysicalStats,
    ranges: Map<GoalMetric, EvolutionRange>,
    onAction: (ProgressAction) -> Unit,
) {
    val active = (goals as? PhysicalSection.Ready)?.value?.active.orEmpty()
    MetricsCarousel(pageCount = GoalMetric.entries.size, showIndicator = false) { page ->
        val metric = GoalMetric.entries[page]
        EvolutionCard(
            metric = metric,
            data = data,
            stats = stats,
            range = ranges[metric] ?: EvolutionRange.Week,
            goal = active[metric]?.let { data.shownValue(metric, it.target) },
            onAction = onAction,
        )
    }
}

/**
 * Tarjeta de evolución (M4, MTF-07.1/10.1): «Evolución de {métrica}» con «Más detalles», «Semana | Mes», el período,
 * la gráfica del período con su leyenda, la media del período y la del anterior, y lo que ha cambiado entre las dos
 * (sin período anterior con datos, no se pinta) y «Añadir registro» (Button Secondary L a todo el ancho: abre la hoja de
 * la métrica, MTF-07.2). El botón «i» de las cifras no está dibujado (no se pinta).
 */
@Composable
private fun EvolutionCard(
    metric: GoalMetric,
    data: PhysicalData,
    stats: PhysicalStats,
    range: EvolutionRange,
    goal: Double?,
    onAction: (ProgressAction) -> Unit,
) {
    val model = remember(metric, data, stats, range, goal) {
        val readings = Evolution.readingsOf(
            metric, stats.history[metric].orEmpty(), stats.history[GoalMetric.Weight].orEmpty(), data.weight, stats.zone,
        )
        EvolutionCardModel.of(readings, range, stats.today, TrendRule.physical(metric, goal))
    }
    val locale = hbResourceLocale()
    val unit = metricUnit(metric, data.system)
    PhysicalCardFrame(
        title = stringResource(metric.evolutionTitle),
        headerHeight = HbButtonSize.S.height,
        action = {
            HbButton(
                text = stringResource(R.string.metrics_evolution_more),
                onClick = { onAction(ProgressAction.OpenEvolution(metric)) },
                type = HbButtonType.Link,
                size = HbButtonSize.S,
            )
        },
    ) {
        HbSegmentedControl(
            items = listOf(stringResource(R.string.metrics_evolution_range_week), stringResource(R.string.metrics_evolution_range_month)),
            selectedIndex = if (range == EvolutionRange.Month) 1 else 0,
            onSelect = { onAction(ProgressAction.SelectStatsRange(metric, if (it == 1) EvolutionRange.Month else EvolutionRange.Week)) },
        )
        HbText(periodLabel(model.current.period), HbTheme.type.labelS, color = HbTheme.colors.contentSecondary)
        Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
            // El .fig deja la gráfica en un marco de 180: la rejilla de 132 baja 6 (primera línea a 14).
            EvolutionChart(
                metric, model.current, goal, data.system, CARD_CHART_GRID,
                Modifier.padding(top = HbSpacing.xs3 + HbSpacing.xs2),
            )
            EvolutionLegend(metric, goal != null)
        }
        val (currentLabel, previousLabel) = when (range) {
            EvolutionRange.Month -> R.string.metrics_evolution_current_month to R.string.metrics_evolution_previous_month
            else -> R.string.metrics_evolution_current_week to R.string.metrics_evolution_previous_week
        }
        Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
            StatBox(stringResource(currentLabel), model.current.average, unit, Modifier.weight(1f), large = true)
            StatBox(stringResource(previousLabel), model.previous.average, unit, Modifier.weight(1f), large = true)
        }
        model.change?.let { EvolutionTrend(it, model.trend ?: TrendTone.Neutral, range, metricUnit(metric, data.system).uppercase(locale)) }
        HbButton(
            text = stringResource(R.string.metrics_evolution_add_record),
            onClick = { onAction(ProgressAction.OpenRecord(metric)) },
            type = HbButtonType.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Línea de tendencia (M4): flecha de 16 y «Has perdido {x} KG esta semana» (Body/S/SemiBold) en el color de [tone]
 * (F15.42: verde si acerca al objetivo, o va en el sentido bueno de la métrica sin objetivo; si no, `content/secondary`).
 */
@Composable
private fun EvolutionTrend(change: Double, tone: TrendTone, range: EvolutionRange, unit: String) {
    val locale = hbResourceLocale()
    val month = range == EvolutionRange.Month
    val amount = formatMetricValue(abs(change), locale)
    val (text, icon) = when {
        change < 0.0 -> stringResource(
            if (month) R.string.metrics_evolution_lost_month else R.string.metrics_evolution_lost_week, amount, unit,
        ) to HbIcons.TrendingDown
        change > 0.0 -> stringResource(
            if (month) R.string.metrics_evolution_gained_month else R.string.metrics_evolution_gained_week, amount, unit,
        ) to HbIcons.TrendingUp
        else -> stringResource(if (month) R.string.metrics_evolution_same_month else R.string.metrics_evolution_same_week) to null
    }
    val color = tone.color()
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.size(TREND_ICON))
            Spacer(Modifier.width(HbSpacing.xs))
        }
        HbText(text, HbTheme.type.bodySSemiBold, color = color)
    }
}

/**
 * Gráfica de un período ([HbLineChart]) con el color de la métrica (B52) y el eje X del rango: «L»…«D» en Semana, los
 * días «1 5 10 15 20 25 {último}» en su sitio en Mes (todos no caben), los meses abreviados en 6 meses y sus iniciales
 * en Año. [grid] = alto de la rejilla (132 en la tarjeta, 165 en el detalle). Para TalkBack, un resumen: la métrica, la
 * primera y la última cifra y el objetivo.
 */
@Composable
internal fun EvolutionChart(
    metric: GoalMetric,
    summary: EvolutionSummary,
    goal: Double?,
    system: MeasureSystem,
    grid: Dp,
    modifier: Modifier = Modifier,
) {
    val locale = hbResourceLocale()
    val period = summary.period
    val weekdays = stringArrayResource(R.array.metrics_weekday_initials).toList()
    val monthShort = stringArrayResource(R.array.metrics_month_short).toList()
    val monthInitials = stringArrayResource(R.array.metrics_month_initials).toList()
    val axis: Pair<List<String>, List<Float>?> = when (period.range) {
        EvolutionRange.Week -> weekdays to null
        EvolutionRange.Month -> {
            val last = period.end.dayOfMonth
            val days = MONTH_AXIS_DAYS + last
            days.map { it.toString() } to days.map { (it - 1) / (last - 1f) }
        }
        EvolutionRange.HalfYear ->
            List(HALF_YEAR_MONTHS) { monthShort[(period.start.monthValue - 1 + it) % MONTHS_IN_YEAR] } to null
        EvolutionRange.Year -> monthInitials to null
    }
    val unit = metricUnit(metric, system)
    val name = stringResource(metric.legendLabel)
    val first = summary.points.firstOrNull()?.value?.let { formatMetricValue(it, locale) }
    val last = summary.points.lastOrNull()?.value?.let { formatMetricValue(it, locale) }
    val description = when {
        first == null || last == null -> stringResource(R.string.metrics_evolution_chart_description_empty, name)
        goal != null -> stringResource(
            R.string.metrics_evolution_chart_description_goal, name, first, last, unit, formatMetricValue(goal, locale),
        )
        else -> stringResource(R.string.metrics_evolution_chart_description, name, first, last, unit)
    }
    HbLineChart(
        points = summary.points.map { HbChartPoint(it.x, it.value) },
        xLabels = axis.first,
        xLabelPositions = axis.second,
        color = metric.chartColor,
        goal = goal,
        contentDescription = description,
        // El halo del punto más alto sobresale ~6 por encima: el que llama deja ese aire.
        modifier = modifier.fillMaxWidth().height(hbLineChartHeight(grid)),
    )
}

/** Leyenda de la gráfica: anillo de la métrica («Peso», «Grasa», «Músculo») y, con objetivo activo, «Objetivo». */
@Composable
internal fun EvolutionLegend(metric: GoalMetric, hasGoal: Boolean) {
    val entries = buildList {
        add(HbChartLegendEntry(HbChartGlyph.Record, stringResource(metric.legendLabel)))
        if (hasGoal) add(HbChartLegendEntry(HbChartGlyph.Goal, stringResource(R.string.metrics_evolution_legend_goal)))
    }
    HbChartLegend(entries, metric.chartColor)
}

/**
 * Etiqueta de un período: «Semana del 8 al 14 de junio» (si cruza de mes, con los dos), «Junio 2026», «Febrero – julio
 * 2026» (si cruza de año, «Octubre 2025 – marzo 2026») y «2026». Las mayúsculas las pone el estilo.
 */
@Composable
internal fun periodLabel(period: EvolutionPeriod): String {
    val locale = hbResourceLocale()
    val months = stringArrayResource(R.array.metrics_month_names)
    fun month(date: LocalDate) = months[date.monthValue - 1]
    fun capitalized(text: String) = text.replaceFirstChar { it.titlecase(locale) }
    val start = period.start
    val end = period.end
    return when (period.range) {
        EvolutionRange.Week -> if (start.month == end.month) {
            stringResource(R.string.metrics_evolution_week_label, start.dayOfMonth, end.dayOfMonth, month(start))
        } else {
            stringResource(R.string.metrics_evolution_week_label_cross, start.dayOfMonth, month(start), end.dayOfMonth, month(end))
        }
        EvolutionRange.Month -> stringResource(R.string.metrics_evolution_month_label, capitalized(month(start)), start.year)
        EvolutionRange.HalfYear -> if (start.year == end.year) {
            stringResource(R.string.metrics_evolution_half_year_label, capitalized(month(start)), month(end), start.year)
        } else {
            stringResource(
                R.string.metrics_evolution_half_year_label_cross, capitalized(month(start)), start.year, month(end), end.year,
            )
        }
        EvolutionRange.Year -> start.year.toString()
    }
}

/** Unidad de una métrica tal como se escribe tras la cifra: «kg»/«lbs» o «%» (la grasa, B21). */
@Composable
internal fun metricUnit(metric: GoalMetric, system: MeasureSystem): String = when (metric) {
    GoalMetric.Fat -> stringResource(R.string.metrics_unit_percent)
    GoalMetric.Weight, GoalMetric.Muscle -> weightSymbol(system)
}

internal val GoalMetric.evolutionTitle: Int
    get() = when (this) {
        GoalMetric.Weight -> R.string.metrics_evolution_title_weight
        GoalMetric.Fat -> R.string.metrics_evolution_title_fat
        GoalMetric.Muscle -> R.string.metrics_evolution_title_muscle
    }

internal val GoalMetric.legendLabel: Int
    get() = when (this) {
        GoalMetric.Weight -> R.string.metrics_evolution_legend_weight
        GoalMetric.Fat -> R.string.metrics_evolution_legend_fat
        GoalMetric.Muscle -> R.string.metrics_evolution_legend_muscle
    }

/** Color de la gráfica de cada métrica (B52: el de su tarjeta de evolución). */
internal val GoalMetric.chartColor: HbChartColor
    get() = when (this) {
        GoalMetric.Weight -> HbChartColor.Weight
        GoalMetric.Fat -> HbChartColor.Fat
        GoalMetric.Muscle -> HbChartColor.Muscle
    }

/** Medidas del marco MTF-07.1 (en dp). */
private val CARD_CHART_GRID = 132.dp
private val TREND_ICON = 16.dp

/** Días con etiqueta en el eje del mes (el último día del mes se añade al final). */
private val MONTH_AXIS_DAYS = listOf(1, 5, 10, 15, 20, 25)
private const val HALF_YEAR_MONTHS = 6
private const val MONTHS_IN_YEAR = 12
