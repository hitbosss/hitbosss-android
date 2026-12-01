package com.hitbosss.presentation.feature.metrics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Sport
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbErrorState
import com.hitbosss.presentation.designsystem.components.HbGhostContent
import com.hitbosss.presentation.designsystem.components.HbPullToRefreshBox
import com.hitbosss.presentation.designsystem.components.HbSkeleton
import com.hitbosss.presentation.designsystem.components.HbSkeletonBlock
import com.hitbosss.presentation.designsystem.components.HbSkeletonType
import com.hitbosss.presentation.designsystem.components.hbShimmer
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.ranking.heroTitleRes
import com.hitbosss.presentation.feature.upload.EditRecordSheet
import com.hitbosss.presentation.feature.upload.RecordEditActions
import com.hitbosss.presentation.feature.upload.RecordSavedSheet
import com.hitbosss.presentation.feature.upload.SavedRecord
import com.hitbosss.presentation.feature.upload.UploadExerciseSheet
import kotlinx.coroutines.launch

/**
 * Progreso › Fuerza: conecta [StrengthViewModel] con [StrengthScreen], enseña sus avisos (fallos al recargar, al guardar
 * o borrar un objetivo, con «Reintentar»; al guardar un registro; Toast de éxito «Registro actualizado») y navega a la
 * evolución del ejercicio («Más detalles»), al perfil del rival y a Subir Hit («Convertir en Hit», [onConvertToHit]).
 *
 * @param tabs el selector «Físico | Fuerza» de Progreso, que va dentro del desplazamiento de Fuerza.
 */
@Composable
fun StrengthRoute(
    tabs: @Composable () -> Unit,
    onOpenDetail: (ExerciseId) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onConvertToHit: (SavedRecord) -> Unit,
    viewModel: StrengthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val errors = rememberHbErrorToasts()
    val toasts = LocalHbToastHostState.current
    val scope = rememberCoroutineScope()
    val updatedMessage = stringResource(R.string.upload_record_updated)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is StrengthEvent.RefreshFailed -> scope.launch { errors.show(event.error) }
                is StrengthEvent.GoalSaveFailed -> scope.launch {
                    errors.show(event.error, onRetry = { viewModel.onAction(StrengthAction.RetryGoalSave(event.target)) })
                }
                is StrengthEvent.GoalDeleteFailed -> scope.launch {
                    errors.show(event.error, onRetry = { viewModel.onAction(StrengthAction.RetryDeleteGoal(event.deletion)) })
                }
                is StrengthEvent.RecordSaveFailed -> scope.launch { errors.show(event.error) }
                StrengthEvent.RecordUpdated -> scope.launch { toasts.showHbToast(HbToastType.Success, updatedMessage) }
                is StrengthEvent.ConvertToHit -> onConvertToHit(event.record)
            }
        }
    }
    LaunchedEffect(viewModel) { viewModel.onAction(StrengthAction.Appear) }
    StrengthScreen(
        state = state,
        tabs = tabs,
        onAction = { action ->
            when (action) {
                StrengthAction.OpenDetail -> onOpenDetail(state.exercise)
                is StrengthAction.OpenProfile -> onOpenUserProfile(action.userId)
                else -> viewModel.onAction(action)
            }
        },
    )
}

/**
 * Progreso › Fuerza (metrics-strength.md MTS-15.1), pasiva. Sobre `bg/canvas`, el selector «Físico | Fuerza» ([tabs]) y
 * el del ejercicio (campo con borde, P22), que se van con el desplazamiento; debajo, sobre el gris de Físico, Objetivos
 * («Tu objetivo»), Datos competitivos (rejilla 2 × 2 y «Próximo rival a superar», B33) y Estadísticas («Evolución»).
 * Cada sección carga y falla por separado (Skeleton de tarjeta; error con «Reintentar», B6).
 *
 * Cargando (también al cambiar de ejercicio): el Skeleton de 3 filas de MTS-15.4. Sin ninguna marca: «Sin datos de
 * fuerza» (MTS-15.3, sin botón: P2). Error de la carga: Empty State «Sin conexión» o «Algo ha fallado» (B6). Hojas:
 * «Elige el ejercicio» (MTS-15.2, la de Subir Hit), la de información de cada «i» (MTS-16.1), «Objetivo · {ejercicio}»
 * (MTS-18.1), «Nuevo registro» (MTS-20.1), «Registro guardado» (MTS-20.2) y «Editar registro» (MTS-22.1); diálogo
 * «¿Eliminar este objetivo?» (MTS-19.2).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrengthScreen(
    state: StrengthUiState,
    onAction: (StrengthAction) -> Unit,
    modifier: Modifier = Modifier,
    tabs: @Composable () -> Unit = {},
) {
    val exerciseName = stringResource(heroTitleRes(state.exercise.sport ?: Sport.Powerlifting, state.exercise))
    val top: @Composable () -> Unit = { StrengthTop(tabs, exerciseName, onAction) }
    when (val content = state.content) {
        StrengthContent.Loading -> Column(modifier.fillMaxSize().background(HbTheme.colors.bgCanvas)) {
            top()
            StrengthSkeleton()
        }
        is StrengthContent.Error -> Column(modifier.fillMaxSize().background(HbTheme.colors.bgCanvas)) {
            top()
            HbErrorState(content.error, onRetry = { onAction(StrengthAction.Retry) }, modifier = Modifier.weight(1f))
        }
        is StrengthContent.Loaded -> HbPullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { onAction(StrengthAction.Refresh) },
            modifier = modifier.fillMaxSize(),
        ) {
            if (content.isEmpty) {
                EmptyStrength(top, exerciseName)
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(physicalBackground())
                        .verticalScroll(rememberScrollState()),
                ) {
                    top()
                    StrengthSections(content, state, exerciseName, onAction)
                }
            }
        }
    }
    if (state.exerciseSheet) {
        UploadExerciseSheet(
            selected = state.exercise,
            onSelect = { onAction(StrengthAction.SelectExercise(it)) },
            onDismissRequest = { onAction(StrengthAction.CloseExercises) },
        )
    }
    state.info?.let { info ->
        val topPercent = ((state.content as? StrengthContent.Loaded)?.ranking as? PhysicalSection.Ready)?.value?.topPercent
        StrengthInfoSheet(info, topPercent, onDismiss = { onAction(StrengthAction.CloseInfo) })
    }
    val loaded = state.content as? StrengthContent.Loaded
    when (val sheet = state.sheet) {
        is StrengthSheet.Goal -> loaded?.let { StrengthGoalSheet(sheet, exerciseName, it.system, onAction) }
        is StrengthSheet.NewRecord -> NewRecordSheet(sheet.form, onAction)
        is StrengthSheet.Saved -> RecordSavedSheet(
            record = sheet.record,
            onEdit = { onAction(StrengthAction.EditSavedRecord) },
            onViewProgress = { onAction(StrengthAction.ViewSavedRecordProgress) },
            onConvert = { onAction(StrengthAction.ConvertSavedRecord) },
            onDismiss = { onAction(StrengthAction.CloseSheet) },
        )
        is StrengthSheet.Edit -> EditRecordSheet(
            exercise = sheet.record.exercise,
            unit = sheet.record.total.unit,
            edit = sheet.edit,
            actions = RecordEditActions(
                onTotalChange = { onAction(StrengthAction.ChangeEditTotal(it)) },
                onOpenDate = { onAction(StrengthAction.OpenEditDate) },
                onCloseDate = { onAction(StrengthAction.CloseEditDate) },
                onSelectDate = { onAction(StrengthAction.SelectEditDate(it)) },
                onSave = { onAction(StrengthAction.SaveEdit) },
                onDismiss = { onAction(StrengthAction.CloseSheet) },
            ),
        )
        null -> Unit
    }
    if (state.goalDeletion != null) {
        HbDialog(
            type = HbDialogType.Destructive,
            title = stringResource(R.string.metrics_goal_delete_question),
            message = stringResource(R.string.metrics_goal_delete_question_message),
            confirmText = stringResource(R.string.common_delete),
            onConfirm = { onAction(StrengthAction.ConfirmDeleteGoal) },
            onDismissRequest = { onAction(StrengthAction.DismissDeleteGoal) },
        )
    }
}

/** Banda blanca de arriba: el selector «Físico | Fuerza», el del ejercicio y 44 de aire (MTS-15.1). */
@Composable
private fun StrengthTop(tabs: @Composable () -> Unit, exerciseName: String, onAction: (StrengthAction) -> Unit) {
    Column(Modifier.fillMaxWidth().background(HbTheme.colors.bgCanvas)) {
        tabs()
        StrengthExerciseField(
            exerciseName = exerciseName,
            onClick = { onAction(StrengthAction.OpenExercises) },
            modifier = Modifier.padding(horizontal = HbSpacing.screenHorizontal),
        )
        Spacer(Modifier.height(TOP_BOTTOM_SPACE))
    }
}

/**
 * Selector de ejercicio de Fuerza (MTS-15.1, P22): una instancia del Text Field del DS, como el campo «Ejercicio» de
 * Nuevo registro (MTS-20.1): fondo `bg/surface` (`input/default/background`), borde `border/strong` (radio 12, 48 de
 * alto, `[16] valor … flecha [12]`), el ejercicio en Body/M y la flecha abajo en `content/secondary`. Abre «Elige el ejercicio». No es el
 * `HbExerciseSelector` (título en Display sin borde, el de Subir Hit).
 */
@Composable
private fun StrengthExerciseField(exerciseName: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(HbRadius.sm)
    val action = stringResource(R.string.ds_exercise_selector_action)
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = FIELD_HEIGHT)
            .clip(shape)
            .background(HbTheme.colors.bgSurface)
            .border(HbBorder.thin, HbTheme.colors.borderStrong, shape)
            .clickable(role = Role.Button, onClickLabel = action, onClick = onClick)
            .padding(start = HbSpacing.md, end = HbSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbText(exerciseName, HbTheme.type.bodyM, Modifier.weight(1f), maxLines = 1)
        Icon(
            painter = painterResource(HbIcons.KeyboardArrowDown),
            contentDescription = null,
            tint = HbTheme.colors.contentSecondary,
            modifier = Modifier.size(FIELD_ICON),
        )
    }
}

/** Las secciones en el orden del Figma, con 20 entre una y el título de la siguiente (como Físico). */
@Composable
private fun StrengthSections(
    content: StrengthContent.Loaded,
    state: StrengthUiState,
    exerciseName: String,
    onAction: (StrengthAction) -> Unit,
) {
    val cardModifier = Modifier.padding(horizontal = HbSpacing.screenHorizontal)
    val ranking = (content.ranking as? PhysicalSection.Ready)?.value
    val goal = (content.goal as? PhysicalSection.Ready)?.value
    Column(Modifier.fillMaxWidth().padding(top = HbSpacing.xs, bottom = HbSpacing.xl)) {
        MetricsSectionTitle(stringResource(R.string.metrics_physical_section_goals))
        when (val section = content.goal) {
            is PhysicalSection.Ready ->
                StrengthGoalCard(section.value, state.goalHistory, exerciseName, content.system, onAction, cardModifier)
            PhysicalSection.Loading -> HbSkeleton(HbSkeletonType.Card, cardModifier)
            is PhysicalSection.Error -> SectionError(section.error, onRetry = { onAction(StrengthAction.RetryGoal) })
        }
        Spacer(Modifier.height(HbSpacing.lg))
        MetricsSectionTitle(stringResource(R.string.metrics_strength_section_competitive))
        when (val section = content.stats) {
            is PhysicalSection.Ready ->
                StrengthStatsGrid(section.value, ranking?.topPercent, content.system, onAction, cardModifier)
            PhysicalSection.Loading -> HbSkeleton(HbSkeletonType.Card, cardModifier)
            is PhysicalSection.Error -> SectionError(section.error, onRetry = { onAction(StrengthAction.RetryStats) })
        }
        when (val section = content.ranking) {
            // Sin Hit en el ejercicio no hay rival (no dibujado): sin tarjeta.
            is PhysicalSection.Ready -> if (section.value.me != null) {
                Spacer(Modifier.height(HbSpacing.sm))
                StrengthRivalCard(section.value, content.system, onAction, cardModifier)
            }
            PhysicalSection.Loading -> {
                Spacer(Modifier.height(HbSpacing.sm))
                HbSkeleton(HbSkeletonType.Card, cardModifier)
            }
            is PhysicalSection.Error -> {
                Spacer(Modifier.height(HbSpacing.sm))
                SectionError(section.error, onRetry = { onAction(StrengthAction.RetryRanking) })
            }
        }
        Spacer(Modifier.height(HbSpacing.lg))
        MetricsSectionTitle(stringResource(R.string.metrics_physical_section_stats))
        StrengthEvolutionCard(content, state.range, goal?.targetValue, exerciseName, onAction, cardModifier)
    }
}

/** MTS-15.4: 3 filas con borde (radio 12, 34 de alto) y una píldora de 80 × 8, a 56 del selector. */
@Composable
private fun StrengthSkeleton() {
    val label = stringResource(R.string.ds_loading)
    val shape = RoundedCornerShape(HbRadius.sm)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = SKELETON_TOP, start = HbSpacing.screenHorizontal, end = HbSpacing.screenHorizontal)
            .clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(SKELETON_GAP),
    ) {
        repeat(SKELETON_ROWS) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(SKELETON_ROW_HEIGHT)
                    .border(HbBorder.thin, HbTheme.colors.borderDefault, shape)
                    .hbShimmer()
                    .padding(horizontal = HbSpacing.md),
                contentAlignment = Alignment.CenterStart,
            ) {
                HbSkeletonBlock(SKELETON_PILL_WIDTH, SKELETON_PILL_HEIGHT, shape = RoundedCornerShape(HbRadius.xs2))
            }
        }
    }
}

/**
 * MTS-15.3: sin ninguna marca del ejercicio, en lugar de las secciones, Empty State Vacío con el fantasma de Tarjetas
 * centrado en el hueco bajo el selector, sobre `bg/canvas`. Sin botón: el Figma no lo dibuja (P2).
 */
@Composable
private fun EmptyStrength(top: @Composable () -> Unit, exerciseName: String) {
    BoxWithConstraints(Modifier.fillMaxSize().background(HbTheme.colors.bgCanvas)) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
        ) {
            top()
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = HbSpacing.screenHorizontal),
                contentAlignment = Alignment.Center,
            ) {
                HbEmptyState(
                    type = HbEmptyStateType.Empty,
                    title = stringResource(R.string.metrics_strength_empty_title),
                    message = stringResource(R.string.metrics_strength_empty_message, exerciseName),
                    modifier = Modifier.fillMaxWidth(),
                    ghost = HbGhostContent.Cards,
                )
            }
        }
    }
}

/** Medidas de MTS-15.1 / 15.4 (en dp). */
private val TOP_BOTTOM_SPACE = 44.dp
private val FIELD_HEIGHT = 48.dp
private val FIELD_ICON = 20.dp
private val SKELETON_TOP = 12.dp
private val SKELETON_GAP = 16.dp
private val SKELETON_ROW_HEIGHT = 34.dp
private val SKELETON_PILL_WIDTH = 80.dp
private val SKELETON_PILL_HEIGHT = 8.dp
private const val SKELETON_ROWS = 3
