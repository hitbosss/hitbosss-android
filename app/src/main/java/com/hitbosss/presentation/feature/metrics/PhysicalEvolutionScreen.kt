package com.hitbosss.presentation.feature.metrics

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.core.format.formatMetricRecord
import com.hitbosss.core.format.formatMetricValue
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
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
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.components.showHbToast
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
import java.time.LocalDate
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Conecta [PhysicalEvolutionViewModel] con [PhysicalEvolutionScreen] y enseña sus avisos (Toast de éxito «Registro
 * actualizado» / «Registro eliminado», de error con «Reintentar»); atrás (flecha o sistema) vuelve a Físico.
 */
@Composable
fun PhysicalEvolutionRoute(onBack: () -> Unit, viewModel: PhysicalEvolutionViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toasts = LocalHbToastHostState.current
    val errors = rememberHbErrorToasts()
    val scope = rememberCoroutineScope()
    val updatedMessage = stringResource(R.string.metrics_record_updated)
    val deletedMessage = stringResource(R.string.metrics_record_deleted)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                PhysicalEvolutionEvent.RecordUpdated -> scope.launch { toasts.showHbToast(HbToastType.Success, updatedMessage) }
                PhysicalEvolutionEvent.RecordDeleted -> scope.launch { toasts.showHbToast(HbToastType.Success, deletedMessage) }
                is PhysicalEvolutionEvent.UpdateFailed -> scope.launch {
                    val retry = event.update?.let { update -> { viewModel.onAction(PhysicalEvolutionAction.RetryEdit(update)) } }
                    errors.show(event.error, onRetry = retry)
                }
                is PhysicalEvolutionEvent.DeleteFailed -> scope.launch {
                    errors.show(event.error, onRetry = { viewModel.onAction(PhysicalEvolutionAction.RetryDelete(event.reading)) })
                }
            }
        }
    }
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
 * Cada registro lleva su menú ⋮ «Editar» / «Eliminar» (MTF-11.2), la hoja «Editar registro» (MTF-11.3) y el diálogo
 * «¿Eliminar este registro?» (MTF-12.3).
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
    val loaded = state.content as? EvolutionContent.Loaded ?: return
    state.edit?.let { edit ->
        RecordSheet(
            metric = state.metric,
            system = loaded.system,
            value = edit.value,
            date = edit.reading.date,
            editing = true,
            canSave = edit.canSave,
            saving = edit.saving,
            onValueChange = { onAction(PhysicalEvolutionAction.ChangeEditValue(it)) },
            onSave = { onAction(PhysicalEvolutionAction.SaveEdit) },
            onDismiss = { onAction(PhysicalEvolutionAction.CloseEdit) },
        )
    }
    state.deletion?.let { reading ->
        val unit = metricUnit(state.metric, loaded.system).uppercase(hbResourceLocale())
        HbDialog(
            type = HbDialogType.Destructive,
            title = stringResource(R.string.metrics_record_delete_question),
            message = stringResource(R.string.metrics_record_delete_message, recordDate(reading.date), recordValue(reading.value, unit)),
            confirmText = stringResource(R.string.common_delete),
            onConfirm = { onAction(PhysicalEvolutionAction.ConfirmDelete) },
            onDismissRequest = { onAction(PhysicalEvolutionAction.DismissDelete) },
        )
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
        Spacer(Modifier.height(HbSpacing.md))
        PeriodNavigator(
            label = periodLabel(state.period),
            canGoBack = content.canGoBack,
            canGoForward = content.canGoForward,
            onPrevious = { onAction(PhysicalEvolutionAction.PreviousPeriod) },
            onNext = { onAction(PhysicalEvolutionAction.NextPeriod) },
            modifier = sides,
        )
        Spacer(Modifier.height(HbSpacing.md))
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
                .detailSurface()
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
        // El título de sección trae 12 encima del texto: 4 + 12 = los 16 del .fig.
        Spacer(Modifier.height(HbSpacing.xs2))
        MetricsSectionTitle(stringResource(R.string.metrics_evolution_records))
        if (summary.records.isEmpty()) {
            HbEmptyState(
                type = HbEmptyStateType.Empty,
                title = stringResource(R.string.metrics_evolution_empty_title),
                message = stringResource(R.string.metrics_evolution_empty_message),
                modifier = sides.fillMaxWidth(),
            )
        } else {
            Column(sides.fillMaxWidth().detailSurface()) {
                summary.records.forEachIndexed { index, record ->
                    if (index > 0) HbDivider()
                    RecordRow(record, unit.uppercase(locale), menuOpen = state.menu == record.reading.id, onAction = onAction)
                }
            }
        }
    }
}

/** «←  JUNIO 2026  →»: flechas (Icon Button Ghost) a los lados y el período en Title/S centrado (Físico y Fuerza). */
@Composable
internal fun PeriodNavigator(
    label: String,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        GhostSmallButton(HbIcons.ArrowBack, stringResource(R.string.metrics_evolution_previous_period), onPrevious, canGoBack)
        HbText(label, HbTheme.type.titleS, Modifier.weight(1f), textAlign = TextAlign.Center, maxLines = 1)
        GhostSmallButton(HbIcons.ArrowForward, stringResource(R.string.metrics_evolution_next_period), onNext, canGoForward)
    }
}

/**
 * Icon Button Ghost S (32, icono de 20; el .fig) cuya zona táctil de 48 sobresale sin ocupar sitio (flechas del período,
 * ⋮ de los registros, papelera del historial de objetivos). [contentColor] = el del icono (`Unspecified`: el del DS).
 */
@Composable
internal fun GhostSmallButton(
    icon: Int,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    contentColor: Color = Color.Unspecified,
) {
    Box(Modifier.size(HbButtonSize.S.iconOnlyDiameter), contentAlignment = Alignment.Center) {
        Box(Modifier.wrapContentSize(unbounded = true)) {
            HbIconButton(
                icon = painterResource(icon),
                contentDescription = description,
                onClick = onClick,
                enabled = enabled,
                type = HbButtonType.Ghost,
                size = HbButtonSize.S,
                contentColor = contentColor,
            )
        }
    }
}

/**
 * «Media» (o «Mejor marca») / «Registros» (el .fig, F15.31): caja de superficie con borde (radio 12, contenido a 1 + 12;
 * 78 de alto) con la etiqueta (Label/S/SemiBold `content/secondary`), 4 y la cifra (Figure/L/ExtraBold) con su unidad.
 */
@Composable
internal fun EvolutionStat(label: String, value: String, unit: String?, modifier: Modifier = Modifier) {
    val description = "$label: " + listOfNotNull(value, unit).joinToString(" ")
    Column(
        modifier
            .hbElevation(HbElevation.Flat, RoundedCornerShape(HbRadius.sm))
            .padding(HbBorder.thin + HbSpacing.sm)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        HbText(label, HbTheme.type.labelSSemiBold, color = HbTheme.colors.contentSecondary, maxLines = 1)
        Spacer(Modifier.height(HbSpacing.xs2))
        MetricFigure(value, unit, HbTheme.type.figureLExtraBold)
    }
}

/** Tarjeta de la gráfica y lista de registros del detalle: `bg/surface` con borde y sombra Raised (el .fig). */
internal fun Modifier.detailSurface(): Modifier {
    val shape = RoundedCornerShape(HbRadius.sm)
    return hbShadow(HbElevation.Raised, shape).hbElevation(HbElevation.Flat, shape).padding(HbBorder.thin)
}

/**
 * Fila de «Registros» (MTF-10.2): fecha «30 jun 2026» a la izquierda; a la derecha el delta con el anterior («−0,2 KG»,
 * verde si baja; si sube («+0,2») o no cambia («0», sin signo), no dibujado: `content/secondary`; sin anterior, sin delta),
 * el valor con 1 decimal («70,4 KG») y el ⋮ con su menú (MTF-11.2). TalkBack lee el registro de una vez y el ⋮ aparte.
 */
@Composable
private fun RecordRow(record: EvolutionRecord, unit: String, menuOpen: Boolean, onAction: (PhysicalEvolutionAction) -> Unit) {
    val locale = hbResourceLocale()
    val dateText = recordDate(record.reading.date)
    val value = recordValue(record.reading.value, unit)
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
            .padding(start = HbSpacing.md, end = HbSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .clearAndSetSemantics { contentDescription = spoken },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HbText(dateText, HbTheme.type.bodyM, Modifier.weight(1f), maxLines = 1)
            if (delta != null) {
                val color = if ((record.delta ?: 0.0) < 0.0) HbTheme.colors.contentSuccess else HbTheme.colors.contentSecondary
                HbText(delta, HbTheme.type.labelSSemiBold, color = color, maxLines = 1)
                Spacer(Modifier.width(HbSpacing.sm))
            }
            HbText(value, HbTheme.type.figureSExtraBold, maxLines = 1)
        }
        Spacer(Modifier.width(HbSpacing.sm))
        RecordMenu(
            dateText = dateText,
            open = menuOpen,
            onOpen = { onAction(PhysicalEvolutionAction.OpenMenu(record.reading.id)) },
            onDismiss = { onAction(PhysicalEvolutionAction.CloseMenu) },
            entries = listOf(
                RecordMenuEntry.Edit { onAction(PhysicalEvolutionAction.EditRecord(record.reading.id)) },
                RecordMenuEntry.Delete { onAction(PhysicalEvolutionAction.AskDelete(record.reading.id)) },
            ),
        )
    }
}

/** Una opción del menú ⋮ de un registro: icono, texto y si va en rojo (`content/error`). */
internal sealed class RecordMenuEntry(val icon: Int, val text: Int, val destructive: Boolean, val onClick: () -> Unit) {
    /** Ojo + «Ver registro» (Fuerza, MTS-21.1). */
    class View(onClick: () -> Unit) : RecordMenuEntry(HbIcons.VisibilityFill, R.string.metrics_record_view, false, onClick)
    class Edit(onClick: () -> Unit) : RecordMenuEntry(HbIcons.EditFill, R.string.common_edit, false, onClick)
    class Delete(onClick: () -> Unit) : RecordMenuEntry(HbIcons.DeleteFill, R.string.common_delete, true, onClick)
}

/**
 * ⋮ de un registro (Icon Button Ghost S, el .fig) y su menú (MTF-11.2, MTS-21.1): `DropdownMenu` de Material con la superficie
 * del DS (`bg/surface` con borde `border/default`, radio 12, sombra), anclado bajo el ⋮ y pegado a la derecha, con
 * [entries] (la papelera y «Eliminar» en `content/error`). Tocar fuera lo cierra.
 */
@Composable
internal fun RecordMenu(
    dateText: String,
    open: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    entries: List<RecordMenuEntry>,
) {
    val colors = HbTheme.colors
    Box {
        GhostSmallButton(HbIcons.MoreVert, stringResource(R.string.metrics_record_options, dateText), onOpen)
        DropdownMenu(
            expanded = open,
            onDismissRequest = onDismiss,
            modifier = Modifier.widthIn(min = MENU_MIN_WIDTH),
            // MTF-11.2: el borde derecho del menú queda 8 dentro del de la lista.
            offset = DpOffset(-HbSpacing.xs, HbSpacing.none),
            shape = RoundedCornerShape(HbRadius.sm),
            containerColor = colors.bgSurface,
            tonalElevation = 0.dp,
            shadowElevation = HbSpacing.xs,
            border = BorderStroke(HbBorder.thin, colors.borderDefault),
        ) {
            entries.forEach { entry ->
                RecordMenuItem(
                    icon = entry.icon,
                    text = stringResource(entry.text),
                    color = if (entry.destructive) colors.contentError else colors.contentPrimary,
                    onClick = entry.onClick,
                )
            }
        }
    }
}

@Composable
private fun RecordMenuItem(icon: Int, text: String, color: Color, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { HbText(text, HbTheme.type.bodyMSemiBold, color = color, maxLines = 1) },
        onClick = onClick,
        leadingIcon = { Icon(painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.size(MENU_ICON)) },
        contentPadding = PaddingValues(horizontal = HbSpacing.md),
        modifier = Modifier.heightIn(min = MENU_ITEM_HEIGHT),
    )
}

/** «30 jun 2026». */
@Composable
internal fun recordDate(date: LocalDate): String {
    val months = stringArrayResource(R.array.metrics_month_short)
    return stringResource(R.string.metrics_evolution_record_date, date.dayOfMonth, months[date.monthValue - 1], date.year)
}

/** «70,4 KG»: siempre con 1 decimal. */
@Composable
private fun recordValue(value: Double, unit: String): String =
    stringResource(R.string.metrics_goal_value, formatMetricRecord(value, hbResourceLocale()), unit)

/** Medidas del marco MTF-10.2 (en dp). */
private val DETAIL_CHART_GRID = 165.dp
private val RECORD_ROW_HEIGHT = 44.dp
private val MENU_MIN_WIDTH = 218.dp
private val MENU_ITEM_HEIGHT = 56.dp
private val MENU_ICON = 24.dp
private val CHART_TOP_GAP = HbSpacing.sm
