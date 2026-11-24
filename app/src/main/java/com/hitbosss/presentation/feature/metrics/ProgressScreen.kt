package com.hitbosss.presentation.feature.metrics

import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.core.network.UiError
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbEmptyAction
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateDefaults
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbErrorState
import com.hitbosss.presentation.designsystem.components.HbGhostContent
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbSegmentedControl
import com.hitbosss.presentation.designsystem.components.HbSkeleton
import com.hitbosss.presentation.designsystem.components.HbSkeletonType
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbTextField
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlinx.coroutines.launch

/**
 * Pestaña Progreso: conecta [ProgressViewModel] con [ProgressScreen], enseña los avisos de error (Toast con
 * «Reintentar», MTF-01.6), abre el detalle de evolución de una métrica y, en Fuerza, la pantalla de la 3.x hasta F7.6.
 */
@Composable
fun ProgressRoute(
    onOpenEvolution: (GoalMetric) -> Unit,
    onOpenStrengthDetail: (String) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenHit: (Int) -> Unit,
    viewModel: ProgressViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val errors = rememberHbErrorToasts()
    val scope = rememberCoroutineScope()
    val weightError = stringResource(R.string.metrics_save_weight_error)
    val compositionError = stringResource(R.string.metrics_save_composition_error)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ProgressEvent.SaveFailed -> scope.launch {
                    val message = when (event.kind) {
                        PhysicalSaveKind.Measures -> weightError
                        PhysicalSaveKind.Composition -> compositionError
                    }
                    errors.show(event.error, onRetry = { viewModel.onAction(ProgressAction.RetrySave(event.update, event.kind)) }, message = message)
                }
                is ProgressEvent.RefreshFailed -> scope.launch { errors.show(event.error) }
                is ProgressEvent.GoalSaveFailed -> scope.launch {
                    errors.show(event.error, onRetry = { viewModel.onAction(ProgressAction.RetryGoal(event.metric, event.target, event.previous)) })
                }
                is ProgressEvent.GoalDeleteFailed -> scope.launch {
                    errors.show(event.error, onRetry = { viewModel.onAction(ProgressAction.RetryDeleteGoal(event.deletion)) })
                }
            }
        }
    }
    LaunchedEffect(viewModel) { viewModel.onAction(ProgressAction.Appear) }
    ProgressScreen(
        state = state,
        onAction = { action -> if (action is ProgressAction.OpenEvolution) onOpenEvolution(action.metric) else viewModel.onAction(action) },
    ) {
        LegacyStrengthTab(
            onOpenDetail = onOpenStrengthDetail,
            onOpenUserProfile = onOpenUserProfile,
            onOpenHit = onOpenHit,
        )
    }
}

/**
 * Progreso (metrics-physical.md MTF-01.1), pasiva: Header Large «Progreso» fijo y, debajo, el selector «Físico |
 * Fuerza» (Segmented Control en la banda `bg/canvas`, que se va con el contenido al desplazar, Pregunta 19) y la
 * sub-pestaña. Físico, sobre `bg/subtle` (en oscuro, `bg/canvas`: las tarjetas ya son más claras), lleva sus cuatro
 * secciones: Estado físico (carrusel de M1 y M2), Objetivos (carrusel de M3, con su hoja y el diálogo de borrar),
 * Estadísticas (carrusel de M4: «Más detalles» abre el detalle) y, de momento solo con su título, Evolución visual
 * (F7.5). Cargando: Skeleton; error de la primera carga: Empty State «Sin conexión» o «Algo ha fallado» con
 * «Reintentar» (B6); sin ninguna medida: «Empieza a registrar» (MTF-01.5) con «Añadir medidas».
 *
 * @param strength el contenido de Fuerza (la 3.x hasta F7.6).
 */
@Composable
fun ProgressScreen(
    state: ProgressUiState,
    onAction: (ProgressAction) -> Unit,
    modifier: Modifier = Modifier,
    strength: @Composable () -> Unit = {},
) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    Column(
        modifier
            .fillMaxSize()
            .background(HbTheme.colors.bgCanvas),
    ) {
        HbHeader(title = stringResource(R.string.metrics_title), type = HbHeaderType.Large)
        when (state.tab) {
            ProgressTab.Physical -> PhysicalTab(state, onAction)
            ProgressTab.Strength -> {
                ProgressTabs(state.tab, onAction)
                Box(Modifier.weight(1f)) { strength() }
            }
        }
    }
    when (val sheet = state.sheet) {
        is PhysicalSheet.Measures -> MeasuresSheet(sheet, (state.physical as? PhysicalContent.Loaded)?.data, onAction)
        is PhysicalSheet.Composition -> CompositionSheet(sheet, (state.physical as? PhysicalContent.Loaded)?.data, onAction)
        is PhysicalSheet.Goal -> GoalSheet(sheet, (state.physical as? PhysicalContent.Loaded)?.data, onAction)
        null -> Unit
    }
    if (state.goalDeletion != null) {
        HbDialog(
            type = HbDialogType.Destructive,
            title = stringResource(R.string.metrics_goal_delete_question),
            message = stringResource(R.string.metrics_goal_delete_question_message),
            confirmText = stringResource(R.string.common_delete),
            onConfirm = { onAction(ProgressAction.ConfirmDeleteGoal) },
            onDismissRequest = { onAction(ProgressAction.DismissDeleteGoal) },
        )
    }
}

/** Banda del selector «Físico | Fuerza» (16 a los lados y 12 debajo, sobre `bg/canvas`). */
@Composable
private fun ProgressTabs(tab: ProgressTab, onAction: (ProgressAction) -> Unit) {
    HbSegmentedControl(
        items = listOf(stringResource(R.string.metrics_segment_physical), stringResource(R.string.metrics_segment_strength)),
        selectedIndex = tab.ordinal,
        onSelect = { onAction(ProgressAction.SelectTab(ProgressTab.entries[it])) },
        modifier = Modifier
            .background(HbTheme.colors.bgCanvas)
            .padding(start = HbSpacing.screenHorizontal, end = HbSpacing.screenHorizontal, bottom = HbSpacing.sm),
    )
}

/** Fondo de Físico: gris en claro; en oscuro, el lienzo (las tarjetas `bg/surface` ya son más claras). */
@Composable
internal fun physicalBackground() = if (HbTheme.colors.isDark) HbTheme.colors.bgCanvas else HbTheme.colors.bgSubtle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhysicalTab(state: ProgressUiState, onAction: (ProgressAction) -> Unit) {
    when (val content = state.physical) {
        PhysicalContent.Loading -> Column(Modifier.fillMaxSize()) {
            ProgressTabs(state.tab, onAction)
            PhysicalSkeleton()
        }
        is PhysicalContent.Error -> Column(Modifier.fillMaxSize()) {
            ProgressTabs(state.tab, onAction)
            HbErrorState(content.error, onRetry = { onAction(ProgressAction.Retry) }, modifier = Modifier.weight(1f))
        }
        is PhysicalContent.Loaded -> PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { onAction(ProgressAction.Refresh) },
            modifier = Modifier.fillMaxSize(),
        ) {
            if (content.data.isEmpty) {
                EmptyPhysical(state.tab, onAction)
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(physicalBackground())
                        .verticalScroll(rememberScrollState()),
                ) {
                    ProgressTabs(state.tab, onAction)
                    PhysicalSections(content, state.statsRanges, onAction)
                }
            }
        }
    }
}

/**
 * Las secciones de Físico en el orden del Figma. Objetivos y Estadísticas cargan y fallan por separado (Skeleton de
 * tarjeta; error con «Reintentar» de esa sección). Evolución visual (M5, F7.5) lleva por ahora solo su título.
 */
@Composable
private fun PhysicalSections(
    content: PhysicalContent.Loaded,
    statsRanges: Map<GoalMetric, EvolutionRange>,
    onAction: (ProgressAction) -> Unit,
) {
    val data = content.data
    val goals = content.goals
    Column(Modifier.fillMaxWidth().padding(top = HbSpacing.xs, bottom = HbSpacing.xl)) {
        MetricsSectionTitle(stringResource(R.string.metrics_physical_section_state))
        MetricsCarousel(pageCount = 2) { page ->
            when (page) {
                0 -> MeasuresCard(data, onEdit = { onAction(ProgressAction.OpenMeasures) })
                else -> CompositionCard(data, onEdit = { onAction(ProgressAction.OpenComposition) })
            }
        }
        Spacer(Modifier.height(HbSpacing.lg))
        MetricsSectionTitle(stringResource(R.string.metrics_physical_section_goals))
        when (goals) {
            is PhysicalSection.Ready -> GoalsCarousel(data, goals.value, onAction)
            PhysicalSection.Loading ->
                HbSkeleton(HbSkeletonType.Card, Modifier.padding(horizontal = HbSpacing.screenHorizontal))
            is PhysicalSection.Error -> SectionError(goals.error, onRetry = { onAction(ProgressAction.RetryGoals) })
        }
        Spacer(Modifier.height(HbSpacing.lg))
        MetricsSectionTitle(stringResource(R.string.metrics_physical_section_stats))
        when (val stats = content.stats) {
            is PhysicalSection.Ready -> StatsCarousel(data, goals, stats.value, statsRanges, onAction)
            PhysicalSection.Loading ->
                HbSkeleton(HbSkeletonType.Card, Modifier.padding(horizontal = HbSpacing.screenHorizontal))
            is PhysicalSection.Error -> SectionError(stats.error, onRetry = { onAction(ProgressAction.RetryStats) })
        }
        Spacer(Modifier.height(HbSpacing.lg))
        MetricsSectionTitle(stringResource(R.string.metrics_physical_section_visual))
    }
}

/**
 * Error de una sección secundaria (B6): Empty State «Sin conexión» o «Algo ha fallado» con «Reintentar», que vuelve a
 * pedir solo esa sección. Sin desplazamiento propio (va dentro del de Físico).
 */
@Composable
private fun SectionError(error: UiError, onRetry: () -> Unit) {
    val modifier = Modifier.fillMaxWidth().padding(horizontal = HbSpacing.screenHorizontal)
    if (error.offline) {
        HbEmptyStateDefaults.Offline(onRetry, modifier)
    } else {
        HbEmptyStateDefaults.Error(error.message, onRetry, modifier)
    }
}

/** Cargando (B6): el título de Estado físico y la tarjeta en Skeleton. */
@Composable
private fun PhysicalSkeleton() {
    Column(
        Modifier
            .fillMaxSize()
            .background(physicalBackground())
            .padding(top = HbSpacing.xs),
    ) {
        MetricsSectionTitle(stringResource(R.string.metrics_physical_section_state))
        HbSkeleton(HbSkeletonType.Card, Modifier.padding(horizontal = HbSpacing.screenHorizontal))
    }
}

/**
 * MTF-01.5: sin ninguna medida, en lugar de las secciones, Empty State Vacío con el fantasma de Tarjetas centrado en el
 * hueco bajo el selector, sobre `bg/canvas`. «Añadir medidas» abre la hoja de Medidas corporales: el Figma no dibuja
 * botón, pero su nota dice «un único punto de partida, añadir medidas» (A20, punto 3).
 */
@Composable
private fun EmptyPhysical(tab: ProgressTab, onAction: (ProgressAction) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
        ) {
            ProgressTabs(tab, onAction)
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = HbSpacing.screenHorizontal),
                contentAlignment = Alignment.Center,
            ) {
                HbEmptyState(
                    type = HbEmptyStateType.Empty,
                    title = stringResource(R.string.metrics_empty_title),
                    message = stringResource(R.string.metrics_empty_message),
                    modifier = Modifier.fillMaxWidth(),
                    ghost = HbGhostContent.Cards,
                    primaryAction = HbEmptyAction(stringResource(R.string.metrics_empty_action)) {
                        onAction(ProgressAction.OpenMeasures)
                    },
                )
            }
        }
    }
}

/** MTF-01.2, 01.3: «Medidas corporales» con altura y peso en la unidad del usuario. */
@Composable
private fun MeasuresSheet(sheet: PhysicalSheet.Measures, data: PhysicalData?, onAction: (ProgressAction) -> Unit) {
    val system = data?.system ?: return
    PhysicalSheetScaffold(
        title = stringResource(R.string.metrics_measures_title),
        description = stringResource(R.string.metrics_measures_sheet_description),
        sheet = sheet,
        onAction = onAction,
        fields = listOf(
            SheetField(
                value = sheet.height,
                label = stringResource(R.string.metrics_measures_sheet_height, lengthSymbol(system)),
                onChange = { onAction(ProgressAction.ChangeHeight(it)) },
            ),
            SheetField(
                value = sheet.weight,
                label = stringResource(R.string.metrics_measures_sheet_weight, weightSymbol(system)),
                onChange = { onAction(ProgressAction.ChangeWeight(it)) },
            ),
        ),
    )
}

/** MTF-02.2, 02.3: «Composición corporal» con la grasa en % (B21) y la masa muscular. */
@Composable
private fun CompositionSheet(sheet: PhysicalSheet.Composition, data: PhysicalData?, onAction: (ProgressAction) -> Unit) {
    val system = data?.system ?: return
    PhysicalSheetScaffold(
        title = stringResource(R.string.metrics_composition_title),
        description = stringResource(R.string.metrics_composition_sheet_description),
        sheet = sheet,
        onAction = onAction,
        fields = listOf(
            SheetField(
                value = sheet.fat,
                label = stringResource(R.string.metrics_composition_sheet_fat),
                onChange = { onAction(ProgressAction.ChangeFat(it)) },
            ),
            SheetField(
                value = sheet.muscle,
                label = stringResource(R.string.metrics_composition_sheet_muscle, weightSymbol(system)),
                onChange = { onAction(ProgressAction.ChangeMuscle(it)) },
            ),
        ),
    )
}

/**
 * MTF-03.2, 03.3 (y 04.x, 05.x): «Añadir objetivo de {métrica}» con un campo a todo el ancho, en kg/lbs o en % la
 * grasa (B21). Sin «Fecha límite (opcional)»: el API no la guarda (B22, H3).
 */
@Composable
private fun GoalSheet(sheet: PhysicalSheet.Goal, data: PhysicalData?, onAction: (ProgressAction) -> Unit) {
    val system = data?.system ?: return
    val unit = when (sheet.metric) {
        GoalMetric.Fat -> stringResource(R.string.metrics_unit_percent)
        GoalMetric.Weight, GoalMetric.Muscle -> weightSymbol(system)
    }
    PhysicalSheetScaffold(
        title = stringResource(sheet.metric.sheetTitle),
        description = stringResource(R.string.metrics_goal_sheet_description),
        sheet = sheet,
        onAction = onAction,
        saveLabel = stringResource(R.string.metrics_goal_sheet_save),
        fields = listOf(
            SheetField(
                value = sheet.target,
                label = stringResource(R.string.metrics_goal_sheet_target, unit),
                placeholder = stringResource(R.string.metrics_goal_sheet_placeholder),
                onChange = { onAction(ProgressAction.ChangeGoalTarget(it)) },
            ),
        ),
    )
}

private data class SheetField(
    val value: String,
    val label: String,
    val onChange: (String) -> Unit,
    val placeholder: String? = null,
)

/**
 * Hoja de Físico («Convenciones del área»): Sheet Header con «Cerrar», descripción, los campos lado a lado (12 entre
 * ellos, teclado decimal; uno solo va a todo el ancho) y el botón Primary a ancho completo (desactivado si los campos no
 * valen, B45; cargando mientras guarda). Cerrar, el velo o atrás descartan (no mientras guarda).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhysicalSheetScaffold(
    title: String,
    description: String,
    sheet: PhysicalSheet,
    onAction: (ProgressAction) -> Unit,
    fields: List<SheetField>,
    saveLabel: String = stringResource(R.string.metrics_sheet_save),
) {
    val save = { if (sheet.canSave) onAction(ProgressAction.Save) }
    HbModalSheet(
        onDismissRequest = { onAction(ProgressAction.CloseSheet) },
        title = title,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(bottom = HbSpacing.xl),
        ) {
            HbText(description, HbTheme.type.bodyM, color = HbTheme.colors.contentSecondary)
            Spacer(Modifier.height(HbSpacing.md))
            Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
                fields.forEachIndexed { index, field ->
                    HbTextField(
                        value = field.value,
                        onValueChange = field.onChange,
                        label = field.label,
                        placeholder = field.placeholder,
                        enabled = !sheet.saving,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = if (index < fields.lastIndex) ImeAction.Next else ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { save() }),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(HbSpacing.lg))
            HbButton(
                text = saveLabel,
                onClick = save,
                enabled = sheet.canSave,
                loading = sheet.saving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
