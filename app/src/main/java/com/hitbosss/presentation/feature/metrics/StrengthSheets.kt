package com.hitbosss.presentation.feature.metrics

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.core.format.formatWeight
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.core.format.symbol
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbAlert
import com.hitbosss.presentation.designsystem.components.HbAlertType
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbTextField
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.ranking.heroTitleRes
import com.hitbosss.presentation.feature.upload.FIELD_DATE
import com.hitbosss.presentation.feature.upload.RecordDatePickerDialog
import com.hitbosss.presentation.feature.upload.UploadExerciseSheet
import com.hitbosss.presentation.feature.upload.WeightField
import com.hitbosss.presentation.feature.upload.WeightValueRow
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Hoja «Objetivo · {ejercicio}» (MTS-18.1) con la de Físico ([PhysicalSheetScaffold]): la ayuda, «Objetivo (KG)» con
 * «Ej. 75» (el texto del Figma, P15) y «Guardar objetivo» (desactivado sin un objetivo > 0, B45). Sin «Fecha límite»: el
 * API no la tiene (B22, H5).
 */
@Composable
internal fun StrengthGoalSheet(
    sheet: StrengthSheet.Goal,
    exerciseName: String,
    system: MeasureSystem,
    onAction: (StrengthAction) -> Unit,
) {
    PhysicalSheetScaffold(
        title = stringResource(R.string.metrics_strength_goal_sheet_title, exerciseName),
        description = stringResource(R.string.metrics_goal_sheet_description),
        canSave = sheet.canSave,
        saving = sheet.saving,
        onSave = { onAction(StrengthAction.SaveGoal) },
        onDismiss = { onAction(StrengthAction.CloseSheet) },
        saveLabel = stringResource(R.string.metrics_goal_sheet_save),
        fields = listOf(
            SheetField(
                value = sheet.target,
                label = stringResource(R.string.metrics_goal_sheet_target, weightSymbol(system)),
                placeholder = stringResource(R.string.metrics_goal_sheet_placeholder),
                onChange = { onAction(StrengthAction.ChangeGoalTarget(it)) },
            ),
        ),
    )
}

/**
 * Hoja «Nuevo registro» (MTS-20.1, la misma que «Guardar como registro» de Subir Hit): «Ejercicio» (campo con flecha que
 * abre «Elige el ejercicio»), la caja «Peso total · Discos + barra» con el total que se recalcula al escribir («—» sin
 * discos), «Discos» («Ej. 160») y «Barra» lado a lado, «Fecha» (abre el selector de fecha del sistema, hasta hoy), el
 * aviso Info «Es un registro, no un Hit» y «Guardar registro» (Primary L; desactivado sin discos, B45; cargando mientras
 * guarda). Por encima del tope del Hit (F15.17), «Discos» en error con «El peso total no puede pasar de 500 kg» y
 * «Guardar registro» desactivado.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NewRecordSheet(form: NewRecordForm, onAction: (StrengthAction) -> Unit) {
    RecordFormSheet(
        form = form,
        total = form.total,
        overMax = form.overMax,
        canSave = form.canSave,
        title = stringResource(R.string.metrics_strength_record_title),
        noteTitle = stringResource(R.string.upload_record_note_title),
        noteText = stringResource(R.string.metrics_strength_record_note),
        saveText = stringResource(R.string.metrics_record_sheet_save),
        tag = STRENGTH_NEW_RECORD_TAG,
        actions = RecordFormActions(
            onWeightChange = { field, text -> onAction(StrengthAction.ChangeRecordWeight(field, text)) },
            onOpenDate = { onAction(StrengthAction.OpenRecordDate) },
            onCloseDate = { onAction(StrengthAction.CloseRecordDate) },
            onSelectDate = { onAction(StrengthAction.SelectRecordDate(it)) },
            onSave = { onAction(StrengthAction.SaveRecord) },
            onDismiss = { onAction(StrengthAction.CloseSheet) },
            onOpenExercises = { onAction(StrengthAction.OpenRecordExercises) },
        ),
    ) {
        if (form.exercisePicker) {
            UploadExerciseSheet(
                selected = form.exercise,
                onSelect = { onAction(StrengthAction.SelectRecordExercise(it)) },
                onDismissRequest = { onAction(StrengthAction.CloseRecordExercises) },
            )
        }
    }
}

/**
 * Hoja «Editar registro» de la lista de registros (MTS-22.1/22.3): [EditRecordFormSheet] con las acciones de la
 * evolución (si falla, la hoja se cierra y sale un Toast).
 */
@Composable
internal fun EditStrengthRecordSheet(editing: StrengthRecordEditing, onAction: (StrengthEvolutionAction) -> Unit) {
    EditRecordFormSheet(
        editing = editing,
        actions = RecordFormActions(
            onWeightChange = { field, text -> onAction(StrengthEvolutionAction.ChangeEditWeight(field, text)) },
            onOpenDate = { onAction(StrengthEvolutionAction.OpenEditDate) },
            onCloseDate = { onAction(StrengthEvolutionAction.CloseEditDate) },
            onSelectDate = { onAction(StrengthEvolutionAction.SelectEditDate(it)) },
            onSave = { onAction(StrengthEvolutionAction.SaveEdit) },
            onDismiss = { onAction(StrengthEvolutionAction.CloseEdit) },
        ),
    )
}

/**
 * Hoja «Editar registro» con discos y barra (MTS-22.3; también la del registro recién guardado, UPL-12.1, F15.52): la de
 * «Nuevo registro» con los discos, la barra y la fecha del registro, el total recalculado al escribir, el aviso «Sigue
 * siendo un registro» y «Guardar cambios» (activo con total > 0, también sin discos: [StrengthRecordEditing.canSave]). El
 * ejercicio se ve desactivado: no se cambia al editar (B20; el API lo ignora). Con [StrengthRecordEditing.error], un
 * Alert de error encima del botón (un Toast quedaría debajo de la hoja).
 */
@Composable
internal fun EditRecordFormSheet(editing: StrengthRecordEditing, actions: RecordFormActions) {
    RecordFormSheet(
        form = editing.form,
        total = editing.shownTotal,
        overMax = editing.overMax,
        canSave = editing.canSave,
        title = stringResource(R.string.upload_record_edit_title),
        noteTitle = stringResource(R.string.upload_record_edit_note_title),
        noteText = stringResource(R.string.upload_record_edit_note_text),
        saveText = stringResource(R.string.common_save_changes),
        tag = STRENGTH_EDIT_RECORD_TAG,
        actions = actions,
        error = editing.error,
    )
}

/** Lo que hace cada control de [RecordFormSheet]; sin [onOpenExercises], el ejercicio no se cambia. */
internal class RecordFormActions(
    val onWeightChange: (WeightField, String) -> Unit,
    val onOpenDate: () -> Unit,
    val onCloseDate: () -> Unit,
    val onSelectDate: (LocalDate) -> Unit,
    val onSave: () -> Unit,
    val onDismiss: () -> Unit,
    val onOpenExercises: (() -> Unit)? = null,
)

/**
 * Formulario de un registro con su desglose (MTS-20.1 y 22.3): «Ejercicio», caja «Peso total» ([total]; «—» sin él),
 * «Discos» (en error si [overMax]) y «Barra», «Fecha», el aviso Info ([noteTitle], [noteText]) y el botón [saveText]
 * (activo si [canSave]), con [error] en un Alert encima. [overlays] = las ventanas que cuelgan de la hoja (además del
 * selector de fecha). Bajo el botón, los 8 del `Contenido` del .fig más 8: los 32 de la hoja los pone, casi enteros, el
 * inset de la barra de navegación (24 con gestos; Robolectric no lo tiene, F5.8).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordFormSheet(
    form: NewRecordForm,
    total: Double?,
    overMax: Boolean,
    canSave: Boolean,
    title: String,
    noteTitle: String,
    noteText: String,
    saveText: String,
    tag: String,
    actions: RecordFormActions,
    error: String? = null,
    overlays: @Composable () -> Unit = {},
) {
    val locale = hbResourceLocale()
    val unit = form.unit.symbol.uppercase(locale)
    val exerciseLabel = stringResource(R.string.upload_record_edit_exercise)
    val dateLabel = stringResource(R.string.upload_record_edit_date)
    val exerciseName = stringResource(heroTitleRes(form.exercise.sport ?: Sport.Powerlifting, form.exercise))
    HbModalSheet(
        onDismissRequest = actions.onDismiss,
        title = title,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(bottom = HbSpacing.md)
                .testTag(tag),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            val onOpenExercises = actions.onOpenExercises
            if (onOpenExercises != null) {
                ClickableField(
                    value = exerciseName,
                    label = exerciseLabel,
                    enabled = !form.saving,
                    trailingArrow = true,
                    onClick = onOpenExercises,
                )
            } else {
                HbTextField(value = exerciseName, onValueChange = {}, label = exerciseLabel, enabled = false)
            }
            RecordTotalBox(total?.let { formatWeightValue(it, locale) }, unit)
            Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
                HbTextField(
                    value = form.plates,
                    onValueChange = { actions.onWeightChange(WeightField.Plates, it) },
                    label = stringResource(R.string.metrics_strength_record_plates, unit),
                    placeholder = stringResource(R.string.metrics_strength_record_plates_placeholder),
                    errorText = if (overMax) stringResource(R.string.upload_weight_max, formatWeight(form.maxTotal, locale)) else null,
                    enabled = !form.saving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    modifier = Modifier.weight(1f).testTag(STRENGTH_RECORD_PLATES_TAG),
                )
                HbTextField(
                    value = form.bar,
                    onValueChange = { actions.onWeightChange(WeightField.Bar, it) },
                    label = stringResource(R.string.metrics_strength_record_bar, unit),
                    enabled = !form.saving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    modifier = Modifier.weight(1f).testTag(STRENGTH_RECORD_BAR_TAG),
                )
            }
            ClickableField(
                value = form.date.format(FIELD_DATE),
                label = dateLabel,
                enabled = !form.saving,
                onClick = actions.onOpenDate,
            )
            HbAlert(type = HbAlertType.Info, title = noteTitle, message = noteText)
            error?.let { HbAlert(type = HbAlertType.Error, title = it) }
            HbButton(
                text = saveText,
                onClick = actions.onSave,
                enabled = canSave,
                loading = form.saving,
                modifier = Modifier.fillMaxWidth().testTag(STRENGTH_RECORD_SAVE_TAG),
            )
        }
        // Dentro de la hoja: sus ventanas cuelgan de la de la hoja y quedan encima.
        if (form.datePicker) {
            RecordDatePickerDialog(form.date, onSelect = actions.onSelectDate, onDismiss = actions.onCloseDate)
        }
        overlays()
    }
}

/** Campo de solo lectura que actúa al tocarlo (también la etiqueta): el ejercicio (con flecha) y la fecha. */
@Composable
private fun ClickableField(value: String, label: String, enabled: Boolean, onClick: () -> Unit, trailingArrow: Boolean = false) {
    Box {
        HbTextField(
            value = value,
            onValueChange = {},
            label = label,
            readOnly = true,
            trailingIcon = if (trailingArrow) painterResource(HbIcons.KeyboardArrowDown) else null,
        )
        Box(
            Modifier
                .matchParentSize()
                .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick),
        )
    }
}

/**
 * Caja «Peso total» de la hoja (MTS-20.1; el .fig, F15.31): `bg/subtle`, radio 12, padding 12/16; a la izquierda «Peso
 * total» (Label/S/Medium) y, 2 debajo, «Discos + barra» (Body/S); a la derecha el total (Figure/L/Bold) y la unidad
 * (Label/M/Medium) centrados, o «—» sin discos.
 */
@Composable
private fun RecordTotalBox(total: String?, unit: String) {
    val colors = HbTheme.colors
    val label = stringResource(R.string.upload_total_weight)
    val shown = total ?: stringResource(R.string.metrics_no_value)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = TOTAL_BOX_HEIGHT)
            .background(colors.bgSubtle, RoundedCornerShape(HbRadius.sm))
            .padding(horizontal = HbSpacing.md, vertical = HbSpacing.sm)
            .clearAndSetSemantics { contentDescription = "$label, $shown ${if (total != null) unit else ""}".trim() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            HbText(label, HbTheme.type.labelS, color = colors.contentSecondary)
            Spacer(Modifier.height(HbSpacing.xs3))
            HbText(stringResource(R.string.metrics_strength_record_total_hint), HbTheme.type.bodyS, color = colors.contentSecondary)
        }
        HbText(shown, HbTheme.type.figureL)
        Spacer(Modifier.width(HbSpacing.xs2))
        HbText(unit, HbTheme.type.labelM, color = colors.contentSecondary)
    }
}

/**
 * Hoja «Registro» de solo consulta (MTS-21.2/21.3): «Cerrar» arriba a la derecha (Link S, a 16 del borde de la hoja, sin
 * la fila del Sheet Header), «Registro» (Title/L), `{ejercicio} · {d MMM yyyy}` (Body/M) y el desglose: «Peso discos»,
 * «Peso barra» y «Peso total» (en rojo de marca), a 12 entre bloques (el `Contenido` del .fig). Sin desglose conocido
 * (un Hit, o si no se pudo leer la lista de registros), solo «Peso total». Debajo, 32: los 24 del `Contenido` más los
 * 32 de la hoja, de los que el inset de la barra de navegación pone 24 (con gestos; Robolectric no lo tiene, F5.8).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StrengthRecordSheet(
    record: StrengthRecord,
    exercise: ExerciseId,
    unit: WeightUnit,
    onDismiss: () -> Unit,
) {
    val locale = hbResourceLocale()
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    HbModalSheet(
        onDismissRequest = onDismiss,
        title = null,
        sheetState = sheetState,
        showClose = false,
    ) {
        Box(Modifier.fillMaxWidth().testTag(STRENGTH_RECORD_VIEW_TAG)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HbSpacing.screenHorizontal)
                    .padding(top = VIEW_TITLE_TOP, bottom = HbSpacing.xl2),
                verticalArrangement = Arrangement.spacedBy(HbSpacing.sm),
            ) {
                HbText(
                    stringResource(R.string.metrics_strength_record_view_title),
                    HbTheme.type.titleL,
                    modifier = Modifier.semantics { heading() },
                )
                HbText(
                    stringResource(
                        R.string.upload_record_saved_subtitle,
                        stringResource(heroTitleRes(exercise.sport ?: Sport.Powerlifting, exercise)),
                        recordDate(record.date),
                    ),
                    HbTheme.type.bodyM,
                    color = HbTheme.colors.contentSecondary,
                )
                Column {
                    record.mark.knownBreakdown?.let { breakdown ->
                        WeightValueRow(
                            label = stringResource(R.string.upload_record_plates),
                            value = formatWeightValue(breakdown.plates, locale),
                            unit = unit.symbol,
                        )
                        WeightValueRow(
                            label = stringResource(R.string.upload_record_bar),
                            value = formatWeightValue(breakdown.bar, locale),
                            unit = unit.symbol,
                        )
                    }
                    WeightValueRow(
                        label = stringResource(R.string.upload_total_weight),
                        value = formatWeightValue(record.mark.weightKg, locale),
                        unit = unit.symbol,
                        valueColor = HbTheme.colors.contentBrand,
                    )
                }
            }
            HbButton(
                text = stringResource(R.string.common_close),
                onClick = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) onDismiss() }
                },
                type = HbButtonType.Link,
                size = HbButtonSize.S,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = HbSpacing.screenHorizontal)
                    .offset(y = VIEW_CLOSE_OFFSET),
            )
        }
    }
}

/** Etiquetas de prueba (tests de interacción y `emu.py`). */
internal const val STRENGTH_NEW_RECORD_TAG = "strength_new_record"
internal const val STRENGTH_EDIT_RECORD_TAG = "strength_edit_record"
internal const val STRENGTH_RECORD_PLATES_TAG = "strength_record_plates"
internal const val STRENGTH_RECORD_BAR_TAG = "strength_record_bar"
internal const val STRENGTH_RECORD_SAVE_TAG = "strength_record_save"
internal const val STRENGTH_RECORD_VIEW_TAG = "strength_record_view"

/** Medidas del marco MTS-20.1 (en dp). */
private val TOTAL_BOX_HEIGHT = 58.dp

/**
 * Medidas del marco MTS-21.3 (`fig dump`), desde donde empieza el contenido de la hoja (a 12 del borde, bajo el asa):
 * «Registro» a 88 del borde (60 del Sheet Header + 28 del `Contenido`) y «Cerrar» (28 de alto, a 16 del borde: centro a
 * 30) con su zona táctil de 48 centrada (empieza 6 por encima).
 */
private val VIEW_TITLE_TOP = 76.dp
private val VIEW_CLOSE_OFFSET = (-6).dp
