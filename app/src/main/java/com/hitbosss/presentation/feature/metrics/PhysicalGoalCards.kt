package com.hitbosss.presentation.feature.metrics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.core.format.formatMetricValue
import com.hitbosss.domain.model.GoalHistoryEntry
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbGhostContent
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbTag
import com.hitbosss.presentation.designsystem.components.HbTagType
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.designsystem.theme.hbShadow
import java.util.Locale

/**
 * Sección Objetivos (M3): carrusel de tres páginas (peso, grasa, masa muscular) con la tarjeta de objetivo y, si está
 * desplegado, su historial debajo (12 entre las dos, MTF-06.2).
 */
@Composable
internal fun GoalsCarousel(data: PhysicalData, goals: PhysicalGoals, onAction: (ProgressAction) -> Unit) {
    MetricsCarousel(pageCount = GoalMetric.entries.size) { page ->
        val metric = GoalMetric.entries[page]
        Column(verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
            GoalCard(metric, data, goals.active[metric], expanded = metric in goals.history, onAction = onAction)
            goals.history[metric]?.let { GoalHistoryCard(metric, data, it, onAction) }
        }
    }
}

/**
 * Tarjeta de objetivo (MTF-03.1/03.4, 04.x, 05.x): cabecera con «+» (abre la hoja de la métrica), la caja del progreso y
 * la fila «Historial de objetivos». Sin objetivo activo, en lugar de la caja, el Empty State «Sin objetivos» con el
 * fantasma de Tarjetas (MTF-03.5: «la sección invita a crear el primero»; el «+» sigue siendo la forma de crearlo).
 */
@Composable
private fun GoalCard(
    metric: GoalMetric,
    data: PhysicalData,
    goal: ActiveGoal?,
    expanded: Boolean,
    onAction: (ProgressAction) -> Unit,
) {
    PhysicalCard(
        title = stringResource(metric.title),
        onEdit = { onAction(ProgressAction.OpenGoal(metric)) },
        actionIcon = HbIcons.Add,
        actionDescription = stringResource(metric.sheetTitle),
    ) {
        if (goal == null) {
            HbEmptyState(
                type = HbEmptyStateType.Empty,
                title = stringResource(R.string.metrics_goal_empty_title),
                message = stringResource(R.string.metrics_goal_empty_message),
                ghost = HbGhostContent.Cards,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            GoalProgressBox(metric, data.system, GoalProgress.of(metric, goal, data))
        }
        GoalHistoryToggle(expanded, onClick = { onAction(ProgressAction.ToggleGoalHistory(metric)) })
    }
}

/**
 * Caja gris del progreso (M3): actual en Figure grande y «/objetivo UNIDAD» en gris; «Progreso» (rojo de marca en
 * músculo) con el %; la barra de 6 del color de la métrica; y «Te faltan…» en verde con el icono «i» (no se pinta si ya
 * se ha alcanzado o faltan datos).
 */
@Composable
private fun GoalProgressBox(metric: GoalMetric, system: MeasureSystem, progress: GoalProgress) {
    val locale = hbResourceLocale()
    GoalBox(
        current = progress.current?.let { formatMetricValue(it, locale) },
        target = progress.target?.let { formatMetricValue(it, locale) },
        unit = goalUnit(metric, system, locale),
        percent = progress.percent,
        progress = progress.progress,
        remaining = progress.remaining?.let { formatMetricValue(it, locale) },
        barColor = goalColor(metric),
        // Texto en content/brand (contraste AA en oscuro); la barra, en bg/brand.
        progressLabelColor = if (metric == GoalMetric.Muscle) HbTheme.colors.contentBrand else HbTheme.colors.contentPrimary,
    )
}

/**
 * Caja gris del progreso de un objetivo (M3 y la tarjeta «Tu objetivo» de Fuerza; medidas del .fig, F15.31): [current]
 * en Figure/XL/ExtraBold y «/[target] [unit]» en Title/S `content/secondary` (`null` = «—»); «Progreso» y el % (Figure/S/
 * ExtraBold); la barra de 8 en [barColor] y, si hay [remaining], «Te faltan…» (Body/S/SemiBold) en verde con el icono
 * «info» de 20 (el nodo del .fig mide 16, pero el PDF pinta el glifo como uno de 24). Las cifras llegan ya formateadas.
 */
@Composable
internal fun GoalBox(
    current: String?,
    target: String?,
    unit: String,
    percent: Int,
    progress: Float,
    remaining: String?,
    barColor: Color,
    progressLabelColor: Color = HbTheme.colors.contentPrimary,
) {
    val colors = HbTheme.colors
    val noValue = stringResource(R.string.metrics_no_value)
    val currentText = current ?: noValue
    val targetText = stringResource(R.string.metrics_goal_target, target ?: noValue, unit)
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.bgSubtle, RoundedCornerShape(HbRadius.sm))
            .padding(HbSpacing.md),
    ) {
        Row(Modifier.clearAndSetSemantics { contentDescription = "$currentText $targetText" }) {
            HbText(currentText, HbTheme.type.figureXlExtraBold, Modifier.alignByBaseline(), maxLines = 1)
            Spacer(Modifier.width(HbSpacing.xs2))
            HbText(targetText, HbTheme.type.titleS, Modifier.alignByBaseline(), color = colors.contentSecondary, maxLines = 1)
        }
        Spacer(Modifier.height(HbSpacing.sm))
        Row(verticalAlignment = Alignment.CenterVertically) {
            HbText(
                stringResource(R.string.metrics_goal_progress),
                HbTheme.type.bodyMSemiBold,
                Modifier.weight(1f),
                color = progressLabelColor,
            )
            HbText(stringResource(R.string.metrics_goal_percent, percent), HbTheme.type.figureSExtraBold, maxLines = 1)
        }
        Spacer(Modifier.height(HbSpacing.sm))
        GoalBar(progress, barColor)
        remaining?.let {
            Spacer(Modifier.height(HbSpacing.sm))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(HbIcons.InfoFill),
                    contentDescription = null,
                    tint = colors.contentSuccess,
                    modifier = Modifier.size(INFO_ICON),
                )
                Spacer(Modifier.width(HbSpacing.xs))
                HbText(
                    stringResource(R.string.metrics_goal_remaining, it, unit),
                    HbTheme.type.bodySSemiBold,
                    color = colors.contentSuccess,
                )
            }
        }
    }
}

/** Barra del objetivo (M3): 8 de alto, pista `bg/muted` y relleno del color de la métrica, extremos redondos. */
@Composable
private fun GoalBar(progress: Float, color: Color) {
    val track = HbTheme.colors.bgMuted
    Canvas(Modifier.fillMaxWidth().height(GOAL_BAR_HEIGHT).clearAndSetSemantics {}) {
        val corner = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = corner)
        val width = size.width * progress.coerceIn(0f, 1f)
        if (width > 0f) drawRoundRect(color, topLeft = Offset.Zero, size = Size(width, size.height), cornerRadius = corner)
    }
}

/**
 * Fila «Historial de objetivos» con el chevron de 20 (▾ plegado, ▴ desplegado), toda tocable; TalkBack dice si está
 * desplegada. Ocupa 28 en la tarjeta (4 + 20 + 4, el .fig de MTF-03.4) y su zona táctil mide 48: sobresale 10 por arriba
 * y por abajo, dentro del padding de 16 de la tarjeta.
 */
@Composable
internal fun GoalHistoryToggle(expanded: Boolean, onClick: () -> Unit) {
    val state = stringResource(if (expanded) R.string.metrics_goals_history_expanded else R.string.metrics_goals_history_collapsed)
    Row(
        Modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val touch = TOGGLE_TOUCH_HEIGHT.roundToPx()
                val placeable = measurable.measure(constraints.copy(minHeight = touch, maxHeight = touch))
                val height = TOGGLE_HEIGHT.roundToPx()
                layout(placeable.width, height) { placeable.place(0, (height - touch) / 2) }
            }
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { stateDescription = state }
            .padding(horizontal = HbSpacing.xs2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbText(stringResource(R.string.metrics_goals_history), HbTheme.type.bodyMSemiBold, Modifier.weight(1f))
        Icon(
            painter = painterResource(if (expanded) HbIcons.KeyboardArrowUp else HbIcons.KeyboardArrowDown),
            contentDescription = null,
            tint = HbTheme.colors.contentSecondary,
            modifier = Modifier.size(TOGGLE_ICON),
        )
    }
}

/**
 * Historial desplegado (MTF-06.2): tarjeta con una fila por objetivo (más reciente arriba, como llega) separadas por
 * divisor. Cargando: spinner. Sin objetivos en el historial: no se pinta (no dibujado).
 */
@Composable
private fun GoalHistoryCard(
    metric: GoalMetric,
    data: PhysicalData,
    history: GoalHistoryState,
    onAction: (ProgressAction) -> Unit,
) {
    val locale = hbResourceLocale()
    val noValue = stringResource(R.string.metrics_no_value)
    val unit = goalUnit(metric, data.system, locale)
    GoalHistoryList(
        history = history,
        valueText = { entry -> data.shownValue(metric, entry.targetValue)?.let { formatMetricValue(it, locale) } ?: noValue },
        unit = unit,
        onDelete = { entry -> onAction(ProgressAction.AskDeleteGoal(metric, entry)) },
    )
}

/**
 * Historial de objetivos desplegado (MTF-06.2 en Físico, MTS-19.1 en Fuerza): tarjeta con borde y sombra Raised (el
 * .fig) con una fila por objetivo (más reciente arriba, como llega) separadas por divisor. Cargando: spinner. Sin objetivos en el historial: no se pinta (no
 * dibujado). [valueText] da la cifra de cada objetivo ya formateada; [unit], lo que va detrás («KG», «%»).
 */
@Composable
internal fun GoalHistoryList(
    history: GoalHistoryState,
    valueText: (GoalHistoryEntry) -> String,
    unit: String,
    onDelete: (GoalHistoryEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = (history as? GoalHistoryState.Loaded)?.entries
    if (entries?.isEmpty() == true) return
    val shape = RoundedCornerShape(HbRadius.sm)
    Column(
        modifier
            .fillMaxWidth()
            .hbShadow(HbElevation.Raised, shape)
            .hbElevation(HbElevation.Flat, shape)
            .padding(HbBorder.thin),
    ) {
        if (entries == null) {
            Box(Modifier.fillMaxWidth().height(HISTORY_ROW_HEIGHT), contentAlignment = Alignment.Center) { HbSpinner() }
        } else {
            entries.forEachIndexed { index, entry ->
                if (index > 0) HbDivider()
                GoalHistoryRow(stringResource(R.string.metrics_goal_value, valueText(entry), unit), entry, onDelete = { onDelete(entry) })
            }
        }
    }
}

/**
 * Fila del historial (el .fig, F15.31: 12/16 de padding, 12 entre partes): objetivo («75 KG», Figure/S/ExtraBold) y,
 * 4 debajo, fechas (Label/S/Medium `content/secondary`; «01/03/26» en curso; «01/11/25 – 15/02/26» archivado); a la
 * derecha, el Tag «En curso» (Info) o «Conseguido» (Success; un archivado no conseguido va sin tag: no dibujado) y la
 * papelera (Ghost S, zona táctil de 48 que no ocupa sitio).
 */
@Composable
private fun GoalHistoryRow(value: String, entry: GoalHistoryEntry, onDelete: () -> Unit) {
    val (start, end) = GoalDates.of(entry)
    val dates = end?.let { stringResource(R.string.metrics_goal_dates, start, it) } ?: start
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = HISTORY_ROW_HEIGHT)
            .padding(horizontal = HbSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = HbSpacing.sm)) {
            HbText(value, HbTheme.type.figureSExtraBold, maxLines = 1)
            Spacer(Modifier.height(HbSpacing.xs2))
            HbText(dates, HbTheme.type.labelS, color = HbTheme.colors.contentSecondary, maxLines = 1)
        }
        when {
            entry.archivedAt == null -> HbTag(stringResource(R.string.metrics_goal_tag_in_progress), type = HbTagType.Info)
            entry.reached == true -> HbTag(stringResource(R.string.metrics_goal_tag_reached), type = HbTagType.Success)
        }
        if (entry.id != null) {
            Spacer(Modifier.width(HbSpacing.sm))
            GhostSmallButton(
                icon = HbIcons.DeleteFill,
                description = stringResource(R.string.common_delete),
                onClick = onDelete,
                contentColor = HbTheme.colors.contentError,
            )
        }
    }
}

internal val GoalMetric.title: Int
    get() = when (this) {
        GoalMetric.Weight -> R.string.metrics_goal_title_weight
        GoalMetric.Fat -> R.string.metrics_goal_title_fat
        GoalMetric.Muscle -> R.string.metrics_goal_title_muscle
    }

internal val GoalMetric.sheetTitle: Int
    get() = when (this) {
        GoalMetric.Weight -> R.string.metrics_goal_sheet_title_weight
        GoalMetric.Fat -> R.string.metrics_goal_sheet_title_fat
        GoalMetric.Muscle -> R.string.metrics_goal_sheet_title_muscle
    }

/** Unidad del objetivo tal como la pinta la tarjeta: «KG»/«LBS» (mayúsculas como en el Figma) o «%». */
@Composable
private fun goalUnit(metric: GoalMetric, system: MeasureSystem, locale: Locale): String = when (metric) {
    GoalMetric.Fat -> stringResource(R.string.metrics_unit_percent)
    GoalMetric.Weight, GoalMetric.Muscle -> weightSymbol(system).uppercase(locale)
}

/**
 * Color de la barra del objetivo («Convenciones del área»): azul, ocre y rojo de marca (músculo unificado en
 * `bg/brand`, F15.42: `content/brand` en oscuro es rosa).
 */
@Composable
private fun goalColor(metric: GoalMetric): Color = when (metric) {
    GoalMetric.Weight -> HbTheme.colors.contentInfo
    GoalMetric.Fat -> HbTheme.colors.contentWarning
    GoalMetric.Muscle -> HbTheme.colors.bgBrand
}

/** Medidas del marco MTF-03.1 / 06.2 (en dp). */
private val GOAL_BAR_HEIGHT = 8.dp
private val INFO_ICON = 20.dp
private val TOGGLE_HEIGHT = 28.dp
private val TOGGLE_TOUCH_HEIGHT = 48.dp
private val TOGGLE_ICON = 20.dp
private val HISTORY_ROW_HEIGHT = 64.dp
