package com.hitbosss.presentation.feature.metrics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.MetricGoal
import com.hitbosss.domain.model.StrengthStats
import com.hitbosss.presentation.designsystem.components.HbAvatar
import com.hitbosss.presentation.designsystem.components.HbAvatarSize
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbChartColor
import com.hitbosss.presentation.designsystem.components.HbChartGlyph
import com.hitbosss.presentation.designsystem.components.HbChartLegend
import com.hitbosss.presentation.designsystem.components.HbChartLegendEntry
import com.hitbosss.presentation.designsystem.components.HbChartMarker
import com.hitbosss.presentation.designsystem.components.HbChartPoint
import com.hitbosss.presentation.designsystem.components.HbCountryLabel
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbGhostContent
import com.hitbosss.presentation.designsystem.components.HbLineChart
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbSegmentedControl
import com.hitbosss.presentation.designsystem.components.hbLineChartHeight
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * «Tu objetivo» (`HbStrengthGoalCard`, MTS-15.1): cabecera con «+» (la hoja de MTS-18.1), la caja del progreso (actual =
 * mejor marca, barra rojo de marca) y la fila «Historial de objetivos»; desplegado ([history]), el historial va en una
 * segunda tarjeta debajo (12 entre las dos, MTS-19.1), con su papelera (MTS-19.2). Sin objetivo (no dibujado): el Empty
 * State «Sin objetivos» de Físico (MTF-03.5) dentro de la tarjeta. A todo el ancho: la segunda tarjeta que asoma en el
 * Figma no tiene contenido (P3).
 */
@Composable
internal fun StrengthGoalCard(
    goal: MetricGoal?,
    history: GoalHistoryState?,
    exerciseName: String,
    system: MeasureSystem,
    onAction: (StrengthAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = hbResourceLocale()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
        StrengthGoalBox(goal, history != null, exerciseName, system, onAction)
        history?.let {
            GoalHistoryList(
                history = it,
                valueText = { entry -> formatWeightValue(entry.targetValue, locale) },
                unit = weightSymbol(system).uppercase(locale),
                onDelete = { entry -> onAction(StrengthAction.AskDeleteGoal(entry)) },
            )
        }
    }
}

@Composable
private fun StrengthGoalBox(
    goal: MetricGoal?,
    expanded: Boolean,
    exerciseName: String,
    system: MeasureSystem,
    onAction: (StrengthAction) -> Unit,
) {
    val locale = hbResourceLocale()
    PhysicalCard(
        title = stringResource(R.string.metrics_strength_goal_title),
        onEdit = { onAction(StrengthAction.AddGoal) },
        actionIcon = HbIcons.Add,
        actionDescription = stringResource(R.string.metrics_strength_goal_sheet_title, exerciseName),
    ) {
        if (goal == null) {
            HbEmptyState(
                type = HbEmptyStateType.Empty,
                title = stringResource(R.string.metrics_goal_empty_title),
                message = stringResource(R.string.metrics_strength_goal_empty_message),
                ghost = HbGhostContent.Cards,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            val progress = StrengthGoalProgress.of(goal)
            GoalBox(
                current = formatWeightValue(progress.current, locale),
                target = formatWeightValue(progress.target, locale),
                unit = weightSymbol(system).uppercase(locale),
                percent = progress.percent,
                progress = progress.progress,
                remaining = progress.remaining?.let { formatWeightValue(it, locale) },
                barColor = HbTheme.colors.bgBrand,
            )
        }
        GoalHistoryToggle(expanded = expanded, onClick = { onAction(StrengthAction.ToggleGoalHistory) })
    }
}

/**
 * Rejilla 2 × 2 de datos competitivos (MTS-15.1): Mejora acumulada, Ritmo de progreso, Ventaja comunidad (con signo) y
 * Porcentaje de ranking (el top % de B33, de [ranking]; sin Hit o sin el ranking, «—»). Sin dato, «—» sin unidad.
 */
@Composable
internal fun StrengthStatsGrid(
    stats: StrengthStats,
    topPercent: Int?,
    system: MeasureSystem,
    onAction: (StrengthAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = hbResourceLocale()
    val unit = weightSymbol(system)
    fun weight(value: Double?) = value?.let { formatWeightValue(it, locale) }
    val advantage = stats.communityAdvantageKg?.let { value ->
        val text = formatWeightValue(value, locale)
        if (value > 0.0) stringResource(R.string.metrics_strength_signed, text) else text
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(TILE_GAP)) {
            StrengthStatTile(
                label = stringResource(R.string.metrics_strength_improvement),
                value = weight(stats.accumulatedImprovementKg),
                unit = unit,
                onInfo = { onAction(StrengthAction.OpenInfo(StrengthInfo.Improvement)) },
                modifier = Modifier.weight(1f),
            )
            StrengthStatTile(
                label = stringResource(R.string.metrics_strength_rate),
                value = weight(stats.progressRateKgPerMonth),
                unit = stringResource(R.string.metrics_strength_per_month, unit),
                onInfo = { onAction(StrengthAction.OpenInfo(StrengthInfo.Rate)) },
                modifier = Modifier.weight(1f),
            )
        }
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(TILE_GAP)) {
            StrengthStatTile(
                label = stringResource(R.string.metrics_strength_advantage),
                value = advantage,
                unit = unit,
                onInfo = { onAction(StrengthAction.OpenInfo(StrengthInfo.Advantage)) },
                modifier = Modifier.weight(1f),
            )
            StrengthStatTile(
                label = stringResource(R.string.metrics_strength_ranking),
                value = topPercent?.toString(),
                unit = stringResource(R.string.metrics_unit_percent),
                onInfo = { onAction(StrengthAction.OpenInfo(StrengthInfo.Ranking)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Dato competitivo (`HbStrengthStatTile`; el .fig, F15.31): caja con borde (radio 12, contenido a 1 + 12, al menos 94 de
 * alto) con la etiqueta (Label/S/SemiBold `content/secondary`) y el botón «i» a 4 en la misma fila (centrado con la
 * etiqueta, que puede ocupar dos líneas) y, 4 debajo, la cifra (Figure/L/ExtraBold) con su unidad.
 */
@Composable
private fun StrengthStatTile(label: String, value: String?, unit: String, onInfo: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(HbRadius.sm)
    val text = value ?: stringResource(R.string.metrics_no_value)
    val shownUnit = unit.takeIf { value != null }
    val description = "$label: " + listOfNotNull(text, shownUnit).joinToString(" ")
    Column(
        modifier
            .fillMaxHeight()
            .heightIn(min = TILE_MIN_HEIGHT)
            .background(HbTheme.colors.bgSurface, shape)
            .border(HbBorder.thin, HbTheme.colors.borderDefault, shape)
            .padding(HbBorder.thin + HbSpacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HbText(
                label,
                HbTheme.type.labelSSemiBold,
                Modifier.weight(1f).clearAndSetSemantics {},
                color = HbTheme.colors.contentSecondary,
            )
            Spacer(Modifier.width(HbSpacing.xs2))
            StrengthInfoButton(label, onInfo)
        }
        Spacer(Modifier.height(HbSpacing.xs2))
        Box(Modifier.clearAndSetSemantics { contentDescription = description }) {
            MetricFigure(text, shownUnit, HbTheme.type.figureLExtraBold)
        }
    }
}

/**
 * «i» de un módulo: círculo de 18 con borde de 1 `border/strong` y la «i» en `content/secondary`; zona táctil de 48 sin
 * agrandar la fila. Abre la hoja de información (MTS-16.1).
 */
@Composable
internal fun StrengthInfoButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ring = HbTheme.colors.borderStrong
    val glyph = HbTheme.colors.contentSecondary
    val description = stringResource(R.string.metrics_strength_info_action, label)
    Box(modifier.size(INFO_SIZE), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .wrapContentSize(unbounded = true)
                .size(INFO_TOUCH)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(INFO_SIZE)) {
                val stroke = HbBorder.thin.toPx()
                drawCircle(ring, radius = (size.minDimension - stroke) / 2, style = Stroke(stroke))
                val barWidth = INFO_BAR_WIDTH.toPx()
                val barHeight = INFO_BAR_HEIGHT.toPx()
                drawRoundRect(
                    glyph,
                    topLeft = Offset((size.width - barWidth) / 2, (size.height - barHeight) / 2),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 4),
                )
            }
        }
    }
}

/**
 * «Próximo rival a superar» (`HbNextRivalCard`, MTS-15.1, B33): la fila gris con el avatar (iniciales sin foto, B8), el
 * nombre, el país, sus kilos y su puesto (toca → su perfil, no dibujado, como la 3.x), y «Te saca una ventaja de {n}» en
 * azul (sin ventaja en kilos, no sale). Siendo el #1 (no dibujado): el texto de la 3.x en lugar de la fila.
 */
@Composable
internal fun StrengthRivalCard(
    ranking: StrengthRanking,
    system: MeasureSystem,
    onAction: (StrengthAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = hbResourceLocale()
    val colors = HbTheme.colors
    val title = stringResource(R.string.metrics_strength_rival)
    val unit = weightSymbol(system).uppercase(locale)
    PhysicalCardFrame(
        title = title,
        action = { StrengthInfoButton(title, { onAction(StrengthAction.OpenInfo(StrengthInfo.Rival)) }) },
        modifier = modifier,
        headerHeight = INFO_SIZE,
    ) {
        val rival = ranking.rival
        if (rival == null) {
            HbText(stringResource(R.string.metrics_strength_no_rival), HbTheme.type.bodyM, color = colors.contentSecondary)
            return@PhysicalCardFrame
        }
        val shape = RoundedCornerShape(HbRadius.sm)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = RIVAL_ROW_HEIGHT)
                .clip(shape)
                .background(colors.bgSubtle, shape)
                .clickable(role = Role.Button) { onAction(StrengthAction.OpenProfile(rival.user.id)) }
                .padding(horizontal = HbSpacing.sm, vertical = HbSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HbAvatar(username = rival.user.username, photoUrl = rival.user.profilePic, size = HbAvatarSize.M)
            Spacer(Modifier.width(HbSpacing.sm))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(HbSpacing.xs2)) {
                HbText(rival.user.username, HbTheme.type.labelLBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                HbCountryLabel(rival.user.countryCode)
            }
            Spacer(Modifier.width(HbSpacing.sm))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(HbSpacing.xs2)) {
                HbText(
                    stringResource(R.string.metrics_goal_value, formatWeightValue(rival.total.value, locale), unit),
                    HbTheme.type.figureSExtraBold,
                    maxLines = 1,
                )
                HbText(
                    stringResource(R.string.metrics_strength_rival_position, rival.position),
                    HbTheme.type.labelSSemiBold,
                    color = colors.contentSecondary,
                    maxLines = 1,
                )
            }
        }
        ranking.gap?.let { gap ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(HbIcons.TrendingUp),
                    contentDescription = null,
                    tint = colors.contentInfo,
                    modifier = Modifier.size(TREND_ICON),
                )
                Spacer(Modifier.width(HbSpacing.xs))
                HbText(
                    stringResource(R.string.metrics_strength_rival_gap, formatWeightValue(gap, locale), unit),
                    HbTheme.type.bodySSemiBold,
                    color = colors.contentInfo,
                )
            }
        }
    }
}

/**
 * «Evolución» (`HbStrengthEvolutionCard`, MTS-15.1): «Más detalles» (la evolución del ejercicio), «Semana | Mes», el
 * período, la gráfica (4 marcas, Registro = anillo, Hit = rombo, objetivo discontinuo) con su leyenda, la mejor marca del
 * período y la del anterior, la variación y «Añadir registro» (Button Secondary L, MTS-20.1). Los «i» de «Semana
 * actual / pasada» no se pintan: no tienen texto en el Figma (P9).
 */
@Composable
internal fun StrengthEvolutionCard(
    content: StrengthContent.Loaded,
    range: StrengthRange,
    goal: Double?,
    exerciseName: String,
    onAction: (StrengthAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val model = remember(content.marks, range, content.today, content.zone, goal) {
        StrengthEvolutionModel.of(content.marks, range, content.today, content.zone, TrendRule.strength(goal))
    }
    val unit = weightSymbol(content.system)
    PhysicalCardFrame(
        title = stringResource(R.string.metrics_strength_evolution_title),
        modifier = modifier,
        headerHeight = HbButtonSize.S.height,
        action = {
            HbButton(
                text = stringResource(R.string.metrics_evolution_more),
                onClick = { onAction(StrengthAction.OpenDetail) },
                type = HbButtonType.Link,
                size = HbButtonSize.S,
            )
        },
    ) {
        HbSegmentedControl(
            items = listOf(stringResource(R.string.metrics_evolution_range_week), stringResource(R.string.metrics_evolution_range_month)),
            selectedIndex = range.ordinal,
            onSelect = { onAction(StrengthAction.SelectRange(StrengthRange.entries[it])) },
        )
        HbText(periodLabel(model.current.period), HbTheme.type.labelS, color = HbTheme.colors.contentSecondary)
        Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
            StrengthChart(model.current.period, model.current.points, goal, unit, exerciseName, CHART_GRID)
            HbChartLegend(
                buildList {
                    add(HbChartLegendEntry(HbChartGlyph.Record, stringResource(R.string.metrics_strength_legend_record)))
                    add(HbChartLegendEntry(HbChartGlyph.Hit, stringResource(R.string.metrics_strength_legend_hit)))
                    if (goal != null) add(HbChartLegendEntry(HbChartGlyph.Goal, stringResource(R.string.metrics_evolution_legend_goal)))
                },
                HbChartColor.Strength,
            )
        }
        val (currentLabel, previousLabel) = when (range) {
            StrengthRange.Month -> R.string.metrics_evolution_current_month to R.string.metrics_evolution_previous_month
            StrengthRange.Week -> R.string.metrics_evolution_current_week to R.string.metrics_evolution_previous_week
        }
        Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
            StatBox(stringResource(currentLabel), model.current.best, unit, Modifier.weight(1f), large = true, format = ::formatWeightValue)
            StatBox(stringResource(previousLabel), model.previous.best, unit, Modifier.weight(1f), large = true, format = ::formatWeightValue)
        }
        model.change?.let { StrengthTrend(it, model.trend ?: TrendTone.Neutral, range, unit) }
        HbButton(
            text = stringResource(R.string.metrics_evolution_add_record),
            onClick = { onAction(StrengthAction.AddRecord) },
            type = HbButtonType.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Variación entre los dos períodos: «Has subido {n} KG respecto a la semana pasada» en el color de [tone] (F15.42:
 * verde si acerca al objetivo, o sube sin objetivo; si no, `content/secondary`).
 */
@Composable
private fun StrengthTrend(change: Double, tone: TrendTone, range: StrengthRange, unit: String) {
    val locale = hbResourceLocale()
    val month = range == StrengthRange.Month
    val amount = formatWeightValue(abs(change), locale)
    val symbol = unit.uppercase(locale)
    val (text, icon) = when {
        change > 0.0 -> stringResource(
            if (month) R.string.metrics_strength_gained_month else R.string.metrics_strength_gained_week, amount, symbol,
        ) to HbIcons.TrendingUp
        change < 0.0 -> stringResource(
            if (month) R.string.metrics_strength_lost_month else R.string.metrics_strength_lost_week, amount, symbol,
        ) to HbIcons.TrendingDown
        else -> stringResource(if (month) R.string.metrics_strength_same_month else R.string.metrics_strength_same_week) to null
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
 * Gráfica de fuerza ([HbLineChart]) de un período: 4 marcas en el eje Y (lo que dibuja Fuerza), Registro = anillo y Hit =
 * rombo, «L»…«D» en Semana, los días «1 5 10 15 20 25 {último}» en Mes, los meses abreviados en 6 meses y sus iniciales
 * en Año (como Físico). [grid] = alto de la rejilla. Para TalkBack, el resumen del ejercicio (primera y última cifra y
 * objetivo).
 */
@Composable
internal fun StrengthChart(
    period: EvolutionPeriod,
    points: List<StrengthChartPoint>,
    goal: Double?,
    unit: String,
    exerciseName: String,
    grid: Dp,
    modifier: Modifier = Modifier,
) {
    val locale = hbResourceLocale()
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
    val first = points.firstOrNull()?.value?.let { formatWeightValue(it, locale) }
    val last = points.lastOrNull()?.value?.let { formatWeightValue(it, locale) }
    val description = when {
        first == null || last == null -> stringResource(R.string.metrics_evolution_chart_description_empty, exerciseName)
        goal != null -> stringResource(
            R.string.metrics_evolution_chart_description_goal, exerciseName, first, last, unit, formatWeightValue(goal, locale),
        )
        else -> stringResource(R.string.metrics_evolution_chart_description, exerciseName, first, last, unit)
    }
    HbLineChart(
        points = points.map { HbChartPoint(it.x, it.value, if (it.isHit) HbChartMarker.Hit else HbChartMarker.Record) },
        xLabels = axis.first,
        xLabelPositions = axis.second,
        color = HbChartColor.Strength,
        goal = goal,
        tickCount = STRENGTH_TICKS,
        contentDescription = description,
        modifier = modifier.fillMaxWidth().height(hbLineChartHeight(grid)),
    )
}

/**
 * Hoja de información de un módulo (MTS-16.1): el nombre del módulo como título, la explicación (textos del Figma, B53:
 * no cuadran del todo con el cálculo del servidor, H2–H4) y «Entendido» (Button Primary L). En «Porcentaje de ranking»,
 * `{p}` = 100 − top % (H2); sin top %, solo la primera frase.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StrengthInfoSheet(info: StrengthInfo, topPercent: Int?, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val (title, body) = when (info) {
        StrengthInfo.Improvement -> R.string.metrics_strength_improvement to stringResource(R.string.metrics_strength_info_improvement)
        StrengthInfo.Rate -> R.string.metrics_strength_rate to stringResource(R.string.metrics_strength_info_rate)
        StrengthInfo.Advantage -> R.string.metrics_strength_advantage to stringResource(R.string.metrics_strength_info_advantage)
        StrengthInfo.Ranking -> R.string.metrics_strength_ranking to (
            topPercent?.let { stringResource(R.string.metrics_strength_info_ranking, 100 - it) }
                ?: stringResource(R.string.metrics_strength_info_ranking_unknown)
            )
        StrengthInfo.Rival -> R.string.metrics_strength_rival to stringResource(R.string.metrics_strength_info_rival)
    }
    HbModalSheet(onDismissRequest = onDismiss, title = stringResource(title), sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(bottom = HbSpacing.xl),
        ) {
            HbText(body, HbTheme.type.bodyM, color = HbTheme.colors.contentSecondary)
            Spacer(Modifier.height(HbSpacing.md))
            HbButton(
                text = stringResource(R.string.metrics_strength_info_ok),
                onClick = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Medidas de MTS-15.1 / 16.1 (en dp). */
private val TILE_GAP = HbSpacing.xs
private val TILE_MIN_HEIGHT = 94.dp
private val INFO_SIZE = 18.dp
private val INFO_TOUCH = 48.dp
private val INFO_BAR_WIDTH = 2.dp
private val INFO_BAR_HEIGHT = 8.dp
private val RIVAL_ROW_HEIGHT = 64.dp
private val TREND_ICON = 16.dp
private val CHART_GRID = 140.dp
private const val STRENGTH_TICKS = 4

/** Días con etiqueta en el eje del mes (el último día del mes se añade al final). */
private val MONTH_AXIS_DAYS = listOf(1, 5, 10, 15, 20, 25)
private const val HALF_YEAR_MONTHS = 6
private const val MONTHS_IN_YEAR = 12
