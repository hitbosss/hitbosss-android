package com.hitbosss.presentation.feature.metrics

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.runtime.getValue
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.core.network.UiError
import com.hitbosss.domain.model.ExerciseId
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
import com.hitbosss.presentation.designsystem.components.HbPullToRefreshBox
import com.hitbosss.presentation.designsystem.components.HbSegmentedControl
import com.hitbosss.presentation.designsystem.components.HbSkeleton
import com.hitbosss.presentation.designsystem.components.HbSkeletonType
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.upload.SavedRecord
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hitbosss.presentation.feature.share.CameraPermissionState
import com.hitbosss.presentation.feature.share.hasCameraPermission
import com.hitbosss.presentation.feature.share.openAppSettings
import kotlinx.coroutines.launch

/**
 * Pestaña Progreso: conecta [ProgressViewModel] con [ProgressScreen], enseña los avisos de error (Toast con
 * «Reintentar», MTF-01.6), abre el detalle de evolución de una métrica, la cámara y el selector de fotos del sistema
 * (fotos de progreso) y, en Fuerza, [StrengthRoute] (con su propio ViewModel; «Convertir en Hit» de un registro sale por
 * [onConvertToHit]).
 */
@Composable
fun ProgressRoute(
    onOpenEvolution: (GoalMetric) -> Unit,
    onOpenStrengthDetail: (ExerciseId) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onConvertToHit: (SavedRecord) -> Unit,
    viewModel: ProgressViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val errors = rememberHbErrorToasts()
    val scope = rememberCoroutineScope()
    val photoSources = rememberPhotoSources(viewModel::onAction)
    val context = LocalContext.current
    // Al volver al frente (de los ajustes del sistema) con el permiso dado: el ViewModel abre la cámara solo si
    // «Necesitamos tu cámara» sigue a la vista.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && context.hasCameraPermission()) {
                viewModel.onAction(ProgressAction.ResumedWithCameraPermission)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val toasts = LocalHbToastHostState.current
    val replacedMessage = stringResource(R.string.metrics_photos_replaced)
    val deletedMessage = stringResource(R.string.metrics_photos_deleted)
    val weightError = stringResource(R.string.metrics_save_weight_error)
    val compositionError = stringResource(R.string.metrics_save_composition_error)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ProgressEvent.SaveFailed -> scope.launch {
                    // El de un registro no está dibujado (Pregunta 18): el texto del error.
                    val message = when (event.kind) {
                        PhysicalSaveKind.Measures -> weightError
                        PhysicalSaveKind.Composition -> compositionError
                        PhysicalSaveKind.Record -> null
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
                is ProgressEvent.OpenCamera -> photoSources.openCamera(event.target, event.replacing)
                is ProgressEvent.OpenGallery -> photoSources.openGallery(event.replacing)
                ProgressEvent.RequestCameraPermission -> photoSources.requestCameraPermission()
                ProgressEvent.OpenAppSettings -> context.openAppSettings()
                is ProgressEvent.PhotoFailed -> scope.launch {
                    val retry = event.retryPath?.let { path ->
                        { viewModel.onAction(ProgressAction.RetryPhotoUpload(path, event.replacing)) }
                    }
                    errors.show(event.error, onRetry = retry)
                }
                ProgressEvent.PhotoReplaced -> scope.launch { toasts.showHbToast(HbToastType.Success, replacedMessage) }
                ProgressEvent.PhotoDeleted -> scope.launch { toasts.showHbToast(HbToastType.Success, deletedMessage) }
                is ProgressEvent.PhotoDeleteFailed -> scope.launch {
                    errors.show(event.error, onRetry = { viewModel.onAction(ProgressAction.RetryDeletePhoto(event.photoId)) })
                }
            }
        }
    }
    LaunchedEffect(viewModel) { viewModel.onAction(ProgressAction.Appear) }
    ProgressScreen(
        state = state,
        onAction = { action -> if (action is ProgressAction.OpenEvolution) onOpenEvolution(action.metric) else viewModel.onAction(action) },
    ) { tabs ->
        StrengthRoute(
            tabs = tabs,
            onOpenDetail = onOpenStrengthDetail,
            onOpenUserProfile = onOpenUserProfile,
            onConvertToHit = onConvertToHit,
        )
    }
}

/**
 * Progreso (metrics-physical.md MTF-01.1), pasiva: Header Large «Progreso» fijo y, debajo, el selector «Físico |
 * Fuerza» (Segmented Control en la banda `bg/canvas`, que se va con el contenido al desplazar, Pregunta 19) y la
 * sub-pestaña. Físico, sobre `bg/subtle` (en oscuro, `bg/canvas`: las tarjetas ya son más claras), lleva sus cuatro
 * secciones: Estado físico (carrusel de M1 y M2), Objetivos (carrusel de M3, con su hoja y el diálogo de borrar),
 * Estadísticas (carrusel de M4: «Más detalles» abre el detalle; «Añadir registro», su hoja) y Evolución visual (M5, la
 * tarjeta de fotos con su hoja «Añadir foto de progreso» o «Reemplazar foto», el menú de una foto y su diálogo de borrar). Cargando: Skeleton; error de la primera carga: Empty State «Sin conexión» o «Algo ha fallado» con
 * «Reintentar» (B6); sin ninguna medida: «Empieza a registrar» (MTF-01.5) con «Añadir medidas».
 *
 * @param strength el contenido de Fuerza; recibe el selector «Físico | Fuerza» para pintarlo dentro de su
 *   desplazamiento (MTS-15.1).
 */
@Composable
fun ProgressScreen(
    state: ProgressUiState,
    onAction: (ProgressAction) -> Unit,
    modifier: Modifier = Modifier,
    strength: @Composable (tabs: @Composable () -> Unit) -> Unit = { it() },
) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    BackHandler(enabled = state.cameraPermission) { onAction(ProgressAction.DismissCameraPermission) }
    Column(
        modifier
            .fillMaxSize()
            .background(HbTheme.colors.bgCanvas),
    ) {
        HbHeader(title = stringResource(R.string.metrics_title), type = HbHeaderType.Large)
        when (state.tab) {
            ProgressTab.Physical -> PhysicalTab(state, onAction)
            ProgressTab.Strength -> Box(Modifier.weight(1f)) { strength { ProgressTabs(state.tab, onAction) } }
        }
    }
    when (val sheet = state.sheet) {
        is PhysicalSheet.Measures -> MeasuresSheet(sheet, (state.physical as? PhysicalContent.Loaded)?.data, onAction)
        is PhysicalSheet.Composition -> CompositionSheet(sheet, (state.physical as? PhysicalContent.Loaded)?.data, onAction)
        is PhysicalSheet.Goal -> GoalSheet(sheet, (state.physical as? PhysicalContent.Loaded)?.data, onAction)
        PhysicalSheet.AddPhoto -> AddPhotoSheet(onAction)
        is PhysicalSheet.ReplacePhoto -> AddPhotoSheet(onAction, replacing = true)
        is PhysicalSheet.Record -> (state.physical as? PhysicalContent.Loaded)?.data?.system?.let { system ->
            RecordSheet(
                metric = sheet.metric,
                system = system,
                value = sheet.value,
                date = sheet.date,
                editing = false,
                canSave = sheet.canSave,
                saving = sheet.saving,
                onValueChange = { onAction(ProgressAction.ChangeRecordValue(it)) },
                onSave = { onAction(ProgressAction.Save) },
                onDismiss = { onAction(ProgressAction.CloseSheet) },
            )
        }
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
    state.photoMenu?.let { PhotoMenuPopup(it, state.uploadingPhoto, onAction) }
    state.photoDeletion?.let { DeletePhotoDialog(it, onAction) }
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

/** Fondo de Físico y Fuerza: `bg/subtle` con tarjetas `bg/surface`, en los dos temas (F15.39). */
@Composable
internal fun physicalBackground() = HbTheme.colors.bgSubtle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhysicalTab(state: ProgressUiState, onAction: (ProgressAction) -> Unit) {
    if (state.cameraPermission) {
        PhotoCameraPermission(state.tab, onAction)
        return
    }
    when (val content = state.physical) {
        PhysicalContent.Loading -> Column(Modifier.fillMaxSize()) {
            ProgressTabs(state.tab, onAction)
            PhysicalSkeleton()
        }
        is PhysicalContent.Error -> Column(Modifier.fillMaxSize()) {
            ProgressTabs(state.tab, onAction)
            HbErrorState(content.error, onRetry = { onAction(ProgressAction.Retry) }, modifier = Modifier.weight(1f))
        }
        is PhysicalContent.Loaded -> HbPullToRefreshBox(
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
                    PhysicalSections(content, state, onAction)
                }
            }
        }
    }
}

/**
 * Las secciones de Físico en el orden del Figma. Objetivos, Estadísticas y Evolución visual cargan y fallan por separado
 * (Skeleton de tarjeta; error con «Reintentar» de esa sección).
 */
@Composable
private fun PhysicalSections(
    content: PhysicalContent.Loaded,
    state: ProgressUiState,
    onAction: (ProgressAction) -> Unit,
) {
    val statsRanges = state.statsRanges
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
        when (val photos = content.photos) {
            is PhysicalSection.Ready -> PhotosCard(
                photos = photos.value,
                system = data.system,
                view = state.photoView,
                uploading = state.uploadingPhoto,
                onAction = onAction,
                modifier = Modifier.padding(horizontal = HbSpacing.screenHorizontal),
            )
            PhysicalSection.Loading ->
                HbSkeleton(HbSkeletonType.Card, Modifier.padding(horizontal = HbSpacing.screenHorizontal))
            is PhysicalSection.Error -> SectionError(photos.error, onRetry = { onAction(ProgressAction.RetryPhotos) })
        }
    }
}

/**
 * Error de una sección secundaria (B6): Empty State «Sin conexión» o «Algo ha fallado» con «Reintentar», que vuelve a
 * pedir solo esa sección. Sin desplazamiento propio (va dentro del de Físico).
 */
@Composable
internal fun SectionError(error: UiError, onRetry: () -> Unit) {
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

/**
 * MTF-13.6 con la cámara (B23: la galería no pide permiso): bajo el selector, «Necesitamos tu cámara» centrado sobre
 * `bg/canvas` con 16 de margen, el mismo aviso que Editar perfil. «Dar permiso» vuelve a preguntar o abre los ajustes
 * de la app; «Ahora no», a Físico.
 */
@Composable
private fun PhotoCameraPermission(tab: ProgressTab, onAction: (ProgressAction) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
        ) {
            ProgressTabs(tab, onAction)
            val pane = stringResource(R.string.upload_camera_permission_title)
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .semantics { paneTitle = pane }
                    .padding(HbSpacing.md),
                contentAlignment = Alignment.Center,
            ) {
                CameraPermissionState(
                    onGrant = { onAction(ProgressAction.GrantCameraPermission) },
                    onDismiss = { onAction(ProgressAction.DismissCameraPermission) },
                    modifier = Modifier.fillMaxWidth(),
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
        canSave = sheet.canSave,
        saving = sheet.saving,
        onSave = { onAction(ProgressAction.Save) },
        onDismiss = { onAction(ProgressAction.CloseSheet) },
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
        canSave = sheet.canSave,
        saving = sheet.saving,
        onSave = { onAction(ProgressAction.Save) },
        onDismiss = { onAction(ProgressAction.CloseSheet) },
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
        canSave = sheet.canSave,
        saving = sheet.saving,
        onSave = { onAction(ProgressAction.Save) },
        onDismiss = { onAction(ProgressAction.CloseSheet) },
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
