package com.hitbosss.presentation.feature.upload

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.core.format.formatWeight
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.core.format.symbol
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.Weight
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbExerciseSelector
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbIconButton
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.ranking.heroTitleRes
import com.hitbosss.presentation.feature.ranking.nameRes
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * Subir Hit conectado a su ViewModel. La navegación la pone el grafo: cerrar (×), «Cómo grabar tu Hit», «Hits
 * pendientes», grabar, «Ver en mi progreso» de un registro y completar el peso corporal (B40). Los Toasts (registro
 * actualizado, error al guardar) van a la cola global del shell.
 */
@Composable
fun UploadHitRoute(
    onClose: () -> Unit,
    onHowToRecord: (ExerciseId) -> Unit,
    onPendingHits: () -> Unit,
    onRecord: (exercise: ExerciseId, total: Weight, load: List<LoadPart>, trainingId: Long?) -> Unit,
    onViewProgress: (ExerciseId) -> Unit,
    onAddBodyWeight: () -> Unit,
    viewModel: UploadHitViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val record by rememberUpdatedState(onRecord)
    val viewProgress by rememberUpdatedState(onViewProgress)
    val addBodyWeight by rememberUpdatedState(onAddBodyWeight)
    val toasts = LocalHbToastHostState.current
    val scope = rememberCoroutineScope()
    val updatedMessage = stringResource(R.string.upload_record_updated)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UploadHitEvent.Record -> record(event.exercise, event.total, event.load, event.trainingId)
                is UploadHitEvent.OpenProgress -> viewProgress(event.exercise)
                UploadHitEvent.RecordUpdated -> scope.launch { toasts.showHbToast(HbToastType.Success, updatedMessage) }
                is UploadHitEvent.Error -> scope.launch { toasts.showHbToast(HbToastType.Error, event.message) }
                UploadHitEvent.AddBodyWeight -> addBodyWeight()
            }
        }
    }
    UploadHitScreen(
        state = state,
        onAction = viewModel::onAction,
        onClose = onClose,
        onHowToRecord = { onHowToRecord(state.exercise) },
        onPendingHits = onPendingHits,
    )
}

/**
 * Subir Hit (upload.md UPL-09.1), pasiva, a pantalla completa sin barra de pestañas: cabecera con × y «Subir Hit»,
 * el ejercicio con su flecha (abre UPL-09.2), «Cómo grabar tu Hit», la tarjeta «Peso total» ([HbTotalWeightCard]) y el
 * desglose ([HbWeightBreakdown]); debajo, el aviso de Hits sin subir si hay alguno (UPL-14.1), «Grabar Hit» (gris con
 * el error de discos, UPL-10.A1, o con el total por encima del tope, F15.17), «Guardar como registro» y el texto de ayuda. Con el teclado abierto el contenido se
 * desplaza para que se vea el campo (UPL-10.1); tocar fuera de los campos cierra el teclado. Hojas: [UploadExerciseSheet]
 * y [WeightHelpSheet], «Registro guardado» ([RecordSavedSheet]) y «Editar registro» ([EditRecordSheet]); aviso de peso
 * corporal (B40) con el Dialog del DS.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadHitScreen(
    state: UploadHitUiState,
    onAction: (UploadHitAction) -> Unit,
    onClose: () -> Unit,
    onHowToRecord: () -> Unit,
    onPendingHits: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    val focusManager = LocalFocusManager.current
    Column(
        modifier
            .fillMaxSize()
            .background(HbTheme.colors.bgCanvas)
            .statusBarsPadding()
            .clearFocusOnTap(focusManager),
    ) {
        UploadTopBar(onClose = onClose)
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(bottom = HbSpacing.xl),
        ) {
            HbExerciseSelector(
                exerciseName = stringResource(heroTitleRes(state.sport, state.exercise)),
                onClick = { onAction(UploadHitAction.OpenExercises) },
                fillWidth = false,
                modifier = Modifier.testTag(UPLOAD_EXERCISE_TAG),
            )
            HowToRecordLink(onClick = onHowToRecord)
            UploadTotalWeightCard(state, Modifier.padding(top = HbSpacing.md))
            HbWeightBreakdown(
                plates = state.plates,
                bar = state.bar,
                unit = state.unit,
                platesError = state.platesError,
                maxError = if (state.overMax) {
                    stringResource(R.string.upload_weight_max, formatWeight(state.maxTotal, hbResourceLocale()))
                } else {
                    null
                },
                onWeightChange = { field, text -> onAction(UploadHitAction.ChangeWeight(field, text)) },
                onFocusChange = { field, focused -> onAction(UploadHitAction.FocusChanged(field, focused)) },
                onInfo = { onAction(UploadHitAction.OpenWeightHelp) },
                onDone = { focusManager.clearFocus() },
                modifier = Modifier.padding(top = HbSpacing.sm),
            )
            if (state.pendingCount > 0) {
                PendingHitsNotice(
                    count = state.pendingCount,
                    onClick = onPendingHits,
                    modifier = Modifier.padding(top = PENDING_TOP),
                )
            }
            HbButton(
                text = stringResource(R.string.upload_record_hit),
                onClick = { onAction(UploadHitAction.Record) },
                enabled = state.canRecord,
                leadingIcon = painterResource(HbIcons.VideocamFill),
                trailingIcon = painterResource(HbIcons.ArrowForward),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (state.pendingCount > 0) HbSpacing.xs2 else RECORD_TOP_NO_PENDING)
                    .testTag(UPLOAD_RECORD_TAG),
            )
            // Link M (.fig): su zona de 48 empieza bajo «Grabar Hit» (sin pisarlo) y sus 8 últimos quedan sobre la ayuda,
            // que va a 4 del enlace.
            HbButton(
                text = stringResource(R.string.upload_save_as_record),
                onClick = { onAction(UploadHitAction.SaveAsRecord) },
                type = HbButtonType.Link,
                size = HbButtonSize.M,
                enabled = state.canSaveRecord,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .overflowBelow(HbSpacing.xs)
                    .testTag(UPLOAD_SAVE_RECORD_TAG),
            )
            Spacer(Modifier.height(HbSpacing.xs2))
            HbText(
                stringResource(R.string.upload_record_help),
                HbTheme.type.bodyS,
                color = HbTheme.colors.contentSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    when (state.sheet) {
        UploadHitSheet.Exercise -> UploadExerciseSheet(
            selected = state.exercise,
            onSelect = { onAction(UploadHitAction.SelectExercise(it)) },
            onDismissRequest = { onAction(UploadHitAction.CloseSheet) },
        )
        UploadHitSheet.WeightHelp -> WeightHelpSheet(
            unit = state.unit,
            onDismissRequest = { onAction(UploadHitAction.CloseSheet) },
        )
        UploadHitSheet.RecordSaved -> state.savedRecord?.let { record ->
            RecordSavedSheet(
                record = record,
                onEdit = { onAction(UploadHitAction.EditRecord) },
                onViewProgress = { onAction(UploadHitAction.ViewRecordProgress) },
                onConvert = { onAction(UploadHitAction.ConvertRecordToHit) },
                onDismiss = { onAction(UploadHitAction.CloseSheet) },
            )
        }
        UploadHitSheet.EditRecord -> {
            val record = state.savedRecord
            val edit = state.recordEdit
            if (record != null && edit != null) {
                EditRecordSheet(
                    exercise = record.exercise,
                    unit = record.total.unit,
                    edit = edit,
                    actions = RecordEditActions(
                        onTotalChange = { onAction(UploadHitAction.ChangeRecordTotal(it)) },
                        onOpenDate = { onAction(UploadHitAction.OpenRecordDate) },
                        onCloseDate = { onAction(UploadHitAction.CloseRecordDate) },
                        onSelectDate = { onAction(UploadHitAction.SelectRecordDate(it)) },
                        onSave = { onAction(UploadHitAction.SaveRecordEdit) },
                        onDismiss = { onAction(UploadHitAction.CloseSheet) },
                    ),
                )
            }
        }
        null -> Unit
    }
    if (state.bodyWeightRequired) {
        HbDialog(
            type = HbDialogType.Default,
            title = stringResource(R.string.err_title_bodyweight_required),
            message = stringResource(R.string.err_bodyweight_required),
            confirmText = stringResource(R.string.upload_bodyweight_add),
            onConfirm = { onAction(UploadHitAction.AddBodyWeight) },
            onDismissRequest = { onAction(UploadHitAction.DismissBodyWeight) },
        )
    }
}

/** La tarjeta «Peso total» con el total, el nivel y el tag del estado (C1–C6). */
@Composable
internal fun UploadTotalWeightCard(state: UploadHitUiState, modifier: Modifier = Modifier) {
    val locale = hbResourceLocale()
    HbTotalWeightCard(
        total = formatWeightValue(state.total.value, locale),
        unit = state.unit.symbol,
        level = state.level?.let { stringResource(it.nameRes()) },
        comparison = state.comparison?.text(locale),
        modifier = modifier,
    )
}

/** Cabecera de pantalla modal (UPL-09.1, Header Nav de 52): × con el centro a 28 del borde y «Subir Hit» (Title/M) a 52. */
@Composable
private fun UploadTopBar(onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(HbHeaderType.Nav.height), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.padding(start = HbSpacing.xs2).size(TOUCH_SIZE), contentAlignment = Alignment.Center) {
            HbIconButton(
                icon = painterResource(HbIcons.Close),
                contentDescription = stringResource(R.string.common_close),
                onClick = onClose,
                modifier = Modifier.testTag(UPLOAD_CLOSE_TAG),
            )
        }
        HbText(
            stringResource(R.string.upload_title),
            HbTheme.type.titleM,
            modifier = Modifier.semantics { heading() },
            maxLines = 1,
        )
    }
}

/** «▷ Cómo grabar tu Hit» (UPL-09.1): icono de play en contorno y el texto subrayado (Label/M). */
@Composable
private fun HowToRecordLink(onClick: () -> Unit) {
    Row(
        Modifier
            .touchTarget(visibleHeight = LINK_HEIGHT)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(UPLOAD_HOW_TO_TAG),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(HbIcons.PlayArrow),
            contentDescription = null,
            tint = HbTheme.colors.contentPrimary,
            modifier = Modifier.size(LINK_ICON),
        )
        HbText(stringResource(R.string.upload_how_to_record), HbTheme.type.labelMUnderline)
    }
}

/**
 * «🕘 Tienes {n} Hits sin subir en Hits pendientes» (UPL-14.1): fila de 44 (la del enlace en el .fig), icono de 18 y el
 * enlace Body/S/SemiBold en rojo de marca, subrayado como en el PDF. Solo el enlace navega.
 */
@Composable
private fun PendingHitsNotice(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().height(PENDING_ROW_HEIGHT),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(HbIcons.History),
            contentDescription = null,
            tint = HbTheme.colors.contentSecondary,
            modifier = Modifier.size(PENDING_ICON),
        )
        HbText(
            pluralStringResource(R.plurals.upload_pending_prefix, count, count),
            HbTheme.type.bodyS,
            color = HbTheme.colors.contentSecondary,
            modifier = Modifier.padding(start = HbSpacing.xs2),
        )
        val linkStyle = HbTheme.type.bodySSemiBold.let { it.copy(style = it.style.copy(textDecoration = TextDecoration.Underline)) }
        val linkHeight = with(LocalDensity.current) { linkStyle.style.lineHeight.toDp() }
        HbText(
            stringResource(R.string.upload_pending_link),
            linkStyle,
            color = HbTheme.colors.contentBrand,
            modifier = Modifier
                .padding(start = HbSpacing.xs2)
                .touchTarget(visibleHeight = linkHeight)
                .clickable(role = Role.Button, onClick = onClick)
                .testTag(UPLOAD_PENDING_TAG)
                // El texto, centrado en la zona de 48 (si no, iría arriba y se vería más alto).
                .wrapContentHeight(),
        )
    }
}

/** Texto del tag de comparación (C1–C6): la diferencia con su unidad y el signo del literal. */
@Composable
private fun WeightComparison.text(locale: Locale): String = when (this) {
    is WeightComparison.Beats -> stringResource(R.string.upload_tag_beats, formatWeight(difference, locale))
    WeightComparison.Equals -> stringResource(R.string.upload_tag_equals)
    is WeightComparison.Below -> stringResource(R.string.upload_tag_below, formatWeight(difference, locale))
    WeightComparison.FirstHit -> stringResource(R.string.upload_tag_first)
    is WeightComparison.LevelUp -> stringResource(R.string.upload_tag_level_up, formatWeight(difference, locale))
    is WeightComparison.LevelDown -> stringResource(R.string.upload_tag_level_down, formatWeight(difference, locale))
}

/**
 * Zona táctil de al menos 48 de alto (accesibilidad) para un enlace bajo, sin cambiar el diseño: el contenido se mide
 * con ese mínimo y centrado, pero cuenta en la maqueta solo [visibleHeight]; lo que sobra sobresale por arriba y por
 * abajo (recibe toques, no ocupa sitio).
 */
private fun Modifier.touchTarget(visibleHeight: Dp): Modifier = layout { measurable, constraints ->
    val minTouch = MIN_TOUCH.roundToPx()
    val placeable = measurable.measure(
        // Aunque la fila sea más baja (el aviso de pendientes mide 44): la zona sobresale, no ocupa sitio.
        constraints.copy(minHeight = minTouch, maxHeight = Constraints.Infinity),
    )
    val visible = visibleHeight.roundToPx().coerceAtMost(placeable.height)
    layout(placeable.width, visible) { placeable.place(0, (visible - placeable.height) / 2) }
}

/**
 * Zona táctil de al menos 48 × 48 sin cambiar el diseño, en los dos ejes: el contenido ocupa en la maqueta su tamaño
 * natural («Peso» con su icono, la «i» de 20) y la zona sobresale sin ocupar sitio. Por defecto, centrada; con [top] y
 * [bottom], lo que sobresale por cada lado (la «i» del desglose: 20 por arriba y 8 por abajo, hasta los tiles). Quien la
 * usa con [top] ≠ [bottom] desplaza su contenido (`(top − bottom) / 2`), que se pinta centrado en la zona. La zona ya
 * mide 48: Compose no la amplía.
 */
internal fun Modifier.touchTargetOverflow(top: Dp = Dp.Unspecified, bottom: Dp = Dp.Unspecified): Modifier =
    layout { measurable, constraints ->
        val minTouch = MIN_TOUCH.roundToPx()
        val width = measurable.maxIntrinsicWidth(constraints.maxHeight).coerceAtMost(constraints.maxWidth)
        val height = measurable.maxIntrinsicHeight(width).coerceAtMost(constraints.maxHeight)
        val zoneWidth = maxOf(width, minTouch)
        val centered = (minTouch - height).coerceAtLeast(0) / 2
        val above = if (top.isSpecified) top.roundToPx() else centered
        val below = if (bottom.isSpecified) bottom.roundToPx() else centered
        val placeable = measurable.measure(Constraints.fixed(zoneWidth, height + above + below))
        layout(width, height) { placeable.place((width - zoneWidth) / 2, -above) }
    }

/**
 * Para un enlace con su zona de 48 (Button Link M): la zona empieza donde lo pone la columna (sin pisar lo de encima)
 * y sus últimos [overflow] sobresalen por debajo sin ocupar sitio (encima de un texto que no se toca).
 */
private fun Modifier.overflowBelow(overflow: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, (placeable.height - overflow.roundToPx()).coerceAtLeast(0)) { placeable.place(0, 0) }
}

/** Tocar fuera de un campo quita el foco (cierra el teclado y redondea, UPL-10). */
private fun Modifier.clearFocusOnTap(focusManager: FocusManager): Modifier =
    pointerInput(focusManager) { detectTapGestures(onTap = { focusManager.clearFocus() }) }

/** Etiquetas de prueba (tests de interacción y `emu.py`). */
internal const val UPLOAD_CLOSE_TAG = "upload_close"
internal const val UPLOAD_EXERCISE_TAG = "upload_exercise"
internal const val UPLOAD_HOW_TO_TAG = "upload_how_to_record"
internal const val UPLOAD_PENDING_TAG = "upload_pending_hits"
internal const val UPLOAD_RECORD_TAG = "upload_record_hit"
internal const val UPLOAD_SAVE_RECORD_TAG = "upload_save_as_record"

/**
 * Medidas del marco UPL-09.1 (.fig): enlace y aviso de pendientes. El bloque de acciones del .fig empieza 10 bajo el
 * contenido con 12 de margen (22 hasta la fila del aviso, de 44) y 4 entre la fila y «Grabar Hit».
 */
private val TOUCH_SIZE = 48.dp
private val MIN_TOUCH = 48.dp
private val LINK_HEIGHT = 20.dp
private val LINK_ICON = 16.dp
private val PENDING_TOP = 22.dp
private val PENDING_ROW_HEIGHT = 44.dp
private val PENDING_ICON = 18.dp
private val RECORD_TOP_NO_PENDING = 32.dp
