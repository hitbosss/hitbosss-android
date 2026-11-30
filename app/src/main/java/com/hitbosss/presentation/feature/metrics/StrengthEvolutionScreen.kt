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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.domain.model.Sport
import com.hitbosss.presentation.designsystem.components.HbChartColor
import com.hitbosss.presentation.designsystem.components.HbChartGlyph
import com.hitbosss.presentation.designsystem.components.HbChartLegend
import com.hitbosss.presentation.designsystem.components.HbChartLegendEntry
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbErrorState
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbSegmentedControl
import com.hitbosss.presentation.designsystem.components.HbSkeleton
import com.hitbosss.presentation.designsystem.components.HbSkeletonType
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.ranking.heroTitleRes
import com.hitbosss.presentation.feature.upload.EditRecordSheet
import com.hitbosss.presentation.feature.upload.RecordEditActions
import com.hitbosss.presentation.feature.upload.weightUnit
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Conecta [StrengthEvolutionViewModel] con [StrengthEvolutionScreen] y enseña sus avisos (Toast de éxito «Registro
 * actualizado» / «Registro eliminado», de error con «Reintentar»); atrás (flecha o sistema) vuelve a Fuerza.
 */
@Composable
fun StrengthEvolutionRoute(onBack: () -> Unit, viewModel: StrengthEvolutionViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toasts = LocalHbToastHostState.current
    val errors = rememberHbErrorToasts()
    val scope = rememberCoroutineScope()
    val updatedMessage = stringResource(R.string.metrics_record_updated)
    val deletedMessage = stringResource(R.string.metrics_record_deleted)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                StrengthEvolutionEvent.RecordUpdated -> scope.launch { toasts.showHbToast(HbToastType.Success, updatedMessage) }
                StrengthEvolutionEvent.RecordDeleted -> scope.launch { toasts.showHbToast(HbToastType.Success, deletedMessage) }
                is StrengthEvolutionEvent.UpdateFailed -> scope.launch {
                    val retry = event.update?.let { update -> { viewModel.onAction(StrengthEvolutionAction.RetryEdit(update)) } }
                    errors.show(event.error, onRetry = retry)
                }
                is StrengthEvolutionEvent.DeleteFailed -> scope.launch {
                    errors.show(event.error, onRetry = { viewModel.onAction(StrengthEvolutionAction.RetryDelete(event.trainingId)) })
                }
            }
        }
    }
    BackHandler(onBack = onBack)
    StrengthEvolutionScreen(
        state = state,
        onAction = { action -> if (action == StrengthEvolutionAction.Back) onBack() else viewModel.onAction(action) },
    )
}

/**
 * «Evolución · {ejercicio}» (metrics-strength.md MTS-17.1, P4: el título de F17), pasiva, con la estructura del detalle
 * de Físico: Header Nav fijo y, con el desplazamiento, «Semana | Mes | 6 meses | Año» (P7: los cuatro, como Físico), el
 * período con sus flechas (sin marcas más antiguas o en el período de hoy, desactivadas), «Mejor marca» y «Registros»
 * (P5: todas las marcas del período, también los Hits), la gráfica de fuerza con su leyenda (Registro · Hit · Objetivo,
 * B52) y la lista «Registros» (más reciente arriba, variación con la anterior). Cada fila lleva su ⋯ (MTS-21.1): «Ver
 * registro» y, en los registros, «Editar» y «Eliminar»; hojas «Registro» (MTS-21.2) y «Editar registro» (MTS-22.1) y
 * diálogo «¿Eliminar este registro?» (MTS-23.1). Período sin marcas: Empty State en la lista (no dibujado, B6).
 * Cargando: Skeleton; error: Empty State con «Reintentar».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrengthEvolutionScreen(
    state: StrengthEvolutionUiState,
    onAction: (StrengthEvolutionAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val exerciseName = stringResource(heroTitleRes(state.exercise.sport ?: Sport.Powerlifting, state.exercise))
    HbSystemBars(style = HbStatusBarStyle.Default)
    Column(
        modifier
            .fillMaxSize()
            .background(physicalBackground()),
    ) {
        HbHeader(
            title = stringResource(R.string.metrics_strength_evolution_detail_title, exerciseName),
            type = HbHeaderType.Nav,
            onBack = { onAction(StrengthEvolutionAction.Back) },
        )
        when (val content = state.content) {
            StrengthDetailContent.Loading -> Column(Modifier.padding(HbSpacing.screenHorizontal)) {
                HbSkeleton(HbSkeletonType.Card)
            }
            is StrengthDetailContent.Error ->
                HbErrorState(content.error, onRetry = { onAction(StrengthEvolutionAction.Retry) }, modifier = Modifier.weight(1f))
            is StrengthDetailContent.Loaded -> StrengthDetail(state, content, exerciseName, onAction)
        }
    }
    val loaded = state.content as? StrengthDetailContent.Loaded ?: return
    val unit = loaded.system.weightUnit
    state.viewing?.let { record ->
        StrengthRecordSheet(record, state.exercise, unit, onDismiss = { onAction(StrengthEvolutionAction.CloseView) })
    }
    state.editing?.let { editing ->
        EditRecordSheet(
            exercise = state.exercise,
            unit = unit,
            edit = editing.edit,
            actions = RecordEditActions(
                onTotalChange = { onAction(StrengthEvolutionAction.ChangeEditTotal(it)) },
                onOpenDate = { onAction(StrengthEvolutionAction.OpenEditDate) },
                onCloseDate = { onAction(StrengthEvolutionAction.CloseEditDate) },
                onSelectDate = { onAction(StrengthEvolutionAction.SelectEditDate(it)) },
                onSave = { onAction(StrengthEvolutionAction.SaveEdit) },
                onDismiss = { onAction(StrengthEvolutionAction.CloseEdit) },
            ),
        )
    }
    state.deletion?.let { record ->
        val unitText = weightSymbol(loaded.system).uppercase(hbResourceLocale())
        HbDialog(
            type = HbDialogType.Destructive,
            title = stringResource(R.string.metrics_record_delete_question),
            message = stringResource(
                R.string.metrics_record_delete_message,
                recordDate(record.date),
                stringResource(R.string.metrics_goal_value, formatWeightValue(record.mark.weightKg, hbResourceLocale()), unitText),
            ),
            confirmText = stringResource(R.string.common_delete),
            onConfirm = { onAction(StrengthEvolutionAction.ConfirmDelete) },
            onDismissRequest = { onAction(StrengthEvolutionAction.DismissDelete) },
        )
    }
}

@Composable
private fun StrengthDetail(
    state: StrengthEvolutionUiState,
    content: StrengthDetailContent.Loaded,
    exerciseName: String,
    onAction: (StrengthEvolutionAction) -> Unit,
) {
    val locale = hbResourceLocale()
    val summary = content.summary
    val unit = weightSymbol(content.system)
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
            onSelect = { onAction(StrengthEvolutionAction.SelectRange(EvolutionRange.entries[it])) },
            modifier = sides,
            showTrack = false,
        )
        Spacer(Modifier.height(HbSpacing.md))
        PeriodNavigator(
            label = periodLabel(state.period),
            canGoBack = content.canGoBack,
            canGoForward = content.canGoForward,
            onPrevious = { onAction(StrengthEvolutionAction.PreviousPeriod) },
            onNext = { onAction(StrengthEvolutionAction.NextPeriod) },
            modifier = sides,
        )
        Spacer(Modifier.height(HbSpacing.md))
        Row(sides, horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
            EvolutionStat(
                label = stringResource(R.string.metrics_strength_best),
                value = summary.best?.let { formatWeightValue(it, locale) } ?: stringResource(R.string.metrics_no_value),
                unit = unit.takeIf { summary.best != null },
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
            StrengthChart(
                period = summary.period,
                points = summary.points,
                goal = content.goal,
                unit = unit,
                exerciseName = exerciseName,
                grid = DETAIL_CHART_GRID,
                modifier = Modifier.padding(top = HbSpacing.sm),
            )
            HbChartLegend(
                buildList {
                    add(HbChartLegendEntry(HbChartGlyph.Record, stringResource(R.string.metrics_strength_legend_record)))
                    add(HbChartLegendEntry(HbChartGlyph.Hit, stringResource(R.string.metrics_strength_legend_hit)))
                    if (content.goal != null) add(HbChartLegendEntry(HbChartGlyph.Goal, stringResource(R.string.metrics_evolution_legend_goal)))
                },
                HbChartColor.Strength,
            )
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
                    StrengthRecordRow(record, unit.uppercase(locale), menuOpen = state.menu == record.key, onAction = onAction)
                }
            }
        }
    }
}

/**
 * Fila de «Registros» (`HbStrengthRecordRow`, MTS-17.1): fecha «30 jun 2026» a la izquierda; a la derecha la variación
 * con la marca anterior («+5 KG» en verde; bajada, no dibujada en Fuerza: en `content/error`, P27; sin cambio, «0 KG» en
 * `content/secondary`; la primera de todas, sin variación), el peso («180 KG») y el ⋯ con su menú. TalkBack lee la fila
 * de una vez y el ⋯ aparte.
 */
@Composable
private fun StrengthRecordRow(record: StrengthRecord, unit: String, menuOpen: Boolean, onAction: (StrengthEvolutionAction) -> Unit) {
    val locale = hbResourceLocale()
    val colors = HbTheme.colors
    val dateText = recordDate(record.date)
    val value = stringResource(R.string.metrics_goal_value, formatWeightValue(record.mark.weightKg, locale), unit)
    val delta = record.delta?.let {
        val amount = formatWeightValue(abs(it), locale)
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
                val change = record.delta ?: 0.0
                val color = when {
                    change > 0.0 -> colors.contentSuccess
                    change < 0.0 -> colors.contentError
                    else -> colors.contentSecondary
                }
                HbText(delta, HbTheme.type.labelSSemiBold, color = color, maxLines = 1)
                Spacer(Modifier.width(HbSpacing.sm))
            }
            HbText(value, HbTheme.type.figureSExtraBold, maxLines = 1)
        }
        Spacer(Modifier.width(HbSpacing.sm))
        val key = record.key
        RecordMenu(
            dateText = dateText,
            open = menuOpen,
            onOpen = { onAction(StrengthEvolutionAction.OpenMenu(key)) },
            onDismiss = { onAction(StrengthEvolutionAction.CloseMenu) },
            entries = buildList {
                add(RecordMenuEntry.View { onAction(StrengthEvolutionAction.ViewRecord(key)) })
                // Un Hit cuenta en el ranking: no se edita ni se borra desde aquí (P18).
                if (record.mark.trainingId != null) {
                    add(RecordMenuEntry.Edit { onAction(StrengthEvolutionAction.EditRecord(key)) })
                    add(RecordMenuEntry.Delete { onAction(StrengthEvolutionAction.AskDelete(key)) })
                }
            },
        )
    }
}

/** Medidas del marco MTS-17.1 y F21 (en dp; filas de 44 medidas en F21, como el detalle de Físico). */
private val DETAIL_CHART_GRID = 165.dp
private val RECORD_ROW_HEIGHT = 44.dp
