package com.hitbosss.presentation.feature.upload

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.core.format.formatWeight
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.core.format.symbol
import com.hitbosss.domain.model.Sport
import com.hitbosss.presentation.designsystem.components.HbAlert
import com.hitbosss.presentation.designsystem.components.HbAlertType
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbTag
import com.hitbosss.presentation.designsystem.components.HbTagType
import com.hitbosss.presentation.designsystem.components.HbTextField
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.ranking.heroTitleRes
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Hoja «Registro guardado» (upload.md UPL-11.1; también MTS-20.2): «Editar» arriba a la derecha (solo si se conoce el id
 * del registro, B19), el check de éxito sobre su círculo, «Registro guardado», `{ejercicio} · {d MMM yyyy}`, la etiqueta
 * de marca ([RecordMark]; inferior o sin saberla, sin etiqueta), el desglose (discos, barra y el total en rojo de
 * marca), el recuadro «Es un registro, no un Hit», «Ver en mi progreso» (Secondary: el primario negro del Figma) y
 * «Convertir en Hit» (Tertiary, con borde). Arrastrar, el velo y atrás la cierran y queda Subir Hit.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordSavedSheet(
    record: SavedRecord,
    onAction: (UploadHitAction) -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    val scope = rememberCoroutineScope()
    val locale = hbResourceLocale()
    val colors = HbTheme.colors
    val unit = record.total.unit.symbol
    // Cierra animando y después actúa (como las demás hojas de Subir Hit).
    fun closeThen(action: UploadHitAction) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onAction(action) }
    }
    HbModalSheet(
        onDismissRequest = { onAction(UploadHitAction.CloseSheet) },
        title = null,
        sheetState = sheetState,
        showClose = false,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(bottom = HbSpacing.xl)
                .testTag(UPLOAD_RECORD_SAVED_TAG),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().height(EDIT_ROW_HEIGHT), contentAlignment = Alignment.CenterEnd) {
                if (record.trainingId != null) {
                    HbButton(
                        text = stringResource(R.string.common_edit),
                        onClick = { onAction(UploadHitAction.EditRecord) },
                        type = HbButtonType.Link,
                        size = HbButtonSize.M,
                        modifier = Modifier.testTag(UPLOAD_RECORD_EDIT_TAG),
                    )
                }
            }
            Box(
                Modifier
                    .padding(top = HbSpacing.lg)
                    .size(SUCCESS_CIRCLE)
                    .background(colors.bgSuccessSubtle, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(HbIcons.CheckCircle),
                    contentDescription = null,
                    tint = colors.contentSuccess,
                    modifier = Modifier.size(SUCCESS_ICON),
                )
            }
            HbText(
                stringResource(R.string.upload_record_saved_title),
                HbTheme.type.displayM,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = HbSpacing.sm).semantics { heading() },
            )
            HbText(
                stringResource(
                    R.string.upload_record_saved_subtitle,
                    stringResource(heroTitleRes(record.exercise.sport ?: Sport.Powerlifting, record.exercise)),
                    recordDate(record.performedAt, locale),
                ),
                HbTheme.type.bodyL,
                color = colors.contentSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = HbSpacing.xs),
            )
            record.mark?.let { mark ->
                HbTag(
                    text = mark.text(locale),
                    type = if (mark == RecordMark.Equal) HbTagType.Neutral else HbTagType.Success,
                    modifier = Modifier.padding(top = HbSpacing.xs),
                )
            }
            Spacer(Modifier.height(HbSpacing.sm))
            WeightValueRow(
                label = stringResource(R.string.upload_record_plates),
                value = formatWeightValue(record.plates.value, locale),
                unit = unit,
            )
            WeightValueRow(
                label = stringResource(R.string.upload_record_bar),
                value = formatWeightValue(record.bar.value, locale),
                unit = unit,
            )
            WeightValueRow(
                label = stringResource(R.string.upload_total_weight),
                value = formatWeightValue(record.total.value, locale),
                unit = unit,
                valueColor = colors.contentBrand,
            )
            Column(
                Modifier
                    .padding(top = HbSpacing.sm)
                    .fillMaxWidth()
                    .background(colors.bgSubtle, RoundedCornerShape(HbRadius.sm))
                    .padding(horizontal = HbSpacing.md, vertical = HbSpacing.sm),
            ) {
                HbText(stringResource(R.string.upload_record_note_title), HbTheme.type.bodySBold)
                HbText(
                    stringResource(R.string.upload_record_note_text),
                    HbTheme.type.bodyS,
                    color = colors.contentSecondary,
                    modifier = Modifier.padding(top = HbSpacing.xs3),
                )
            }
            HbButton(
                text = stringResource(R.string.upload_record_view_progress),
                onClick = { closeThen(UploadHitAction.ViewRecordProgress) },
                type = HbButtonType.Secondary,
                modifier = Modifier.fillMaxWidth().padding(top = HbSpacing.sm).testTag(UPLOAD_RECORD_PROGRESS_TAG),
            )
            HbButton(
                text = stringResource(R.string.upload_record_convert),
                onClick = { closeThen(UploadHitAction.ConvertRecordToHit) },
                type = HbButtonType.Tertiary,
                modifier = Modifier.fillMaxWidth().padding(top = HbSpacing.xs).testTag(UPLOAD_RECORD_CONVERT_TAG),
            )
        }
    }
}

/**
 * Hoja «Editar registro» (upload.md UPL-12.1) con B20: el API guarda solo el total y no cambia el ejercicio, así que
 * «Ejercicio» se ve desactivado (sin desplegable) y en lugar de Discos y Barra hay un único campo «Peso total (KG)».
 * «Fecha» abre el selector de fecha del sistema (hasta hoy). Recuadro Info «Sigue siendo un registro» y «Guardar
 * cambios» (desactivado sin un total > 0, B45; con spinner mientras guarda). Si falla, el error va en un Alert de la
 * hoja (un Toast quedaría debajo de ella). «Cerrar», el velo y atrás vuelven a Subir Hit sin cambios.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditRecordSheet(
    record: SavedRecord,
    edit: RecordEdit,
    onAction: (UploadHitAction) -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    val dateText = edit.date.format(FIELD_DATE)
    val dateLabel = stringResource(R.string.upload_record_edit_date)
    HbModalSheet(
        onDismissRequest = { onAction(UploadHitAction.CloseSheet) },
        title = stringResource(R.string.upload_record_edit_title),
        sheetState = sheetState,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(bottom = HbSpacing.xl)
                .testTag(UPLOAD_RECORD_EDIT_SHEET_TAG),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.lg),
        ) {
            HbTextField(
                value = stringResource(heroTitleRes(record.exercise.sport ?: Sport.Powerlifting, record.exercise)),
                onValueChange = {},
                label = stringResource(R.string.upload_record_edit_exercise),
                enabled = false,
            )
            HbTextField(
                value = edit.total,
                onValueChange = { onAction(UploadHitAction.ChangeRecordTotal(it)) },
                label = stringResource(R.string.upload_record_edit_total, record.total.unit.symbol.uppercase(hbResourceLocale())),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.testTag(UPLOAD_RECORD_TOTAL_TAG),
            )
            // Campo de solo lectura: tocarlo (también la etiqueta) abre el selector.
            Box {
                HbTextField(value = dateText, onValueChange = {}, label = dateLabel)
                Box(
                    Modifier
                        .matchParentSize()
                        .clickable(role = Role.Button, onClickLabel = dateLabel) { onAction(UploadHitAction.OpenRecordDate) }
                        .testTag(UPLOAD_RECORD_DATE_TAG),
                )
            }
            HbAlert(
                type = HbAlertType.Info,
                title = stringResource(R.string.upload_record_edit_note_title),
                message = stringResource(R.string.upload_record_edit_note_text),
            )
            edit.error?.let { HbAlert(type = HbAlertType.Error, title = it) }
            HbButton(
                text = stringResource(R.string.common_save_changes),
                onClick = { onAction(UploadHitAction.SaveRecordEdit) },
                enabled = edit.totalValue != null,
                loading = edit.saving,
                modifier = Modifier.fillMaxWidth().testTag(UPLOAD_RECORD_SAVE_EDIT_TAG),
            )
        }
        // Dentro de la hoja: su ventana cuelga de la de la hoja y queda encima.
        if (edit.datePicker) RecordDatePickerDialog(edit.date, onAction)
    }
}

/**
 * Selector de fecha del sistema (Material 3) con los colores del tema: días hasta hoy. Las fechas del selector son
 * medianoches UTC.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordDatePickerDialog(date: LocalDate, onAction: (UploadHitAction) -> Unit) {
    val today = remember { LocalDate.now() }
    val todayMillis = today.toUtcMillis()
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = date.toUtcMillis(),
        yearRange = (today.year - PICKER_YEARS)..today.year,
        selectableDates = remember(todayMillis) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
                override fun isSelectableYear(year: Int) = year <= today.year
            }
        },
    )
    DatePickerDialog(
        onDismissRequest = { onAction(UploadHitAction.CloseRecordDate) },
        confirmButton = {
            HbButton(
                text = stringResource(R.string.common_accept),
                onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        onAction(UploadHitAction.SelectRecordDate(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()))
                    }
                },
                type = HbButtonType.Ghost,
                size = HbButtonSize.M,
                enabled = pickerState.selectedDateMillis != null,
            )
        },
        dismissButton = {
            HbButton(
                text = stringResource(R.string.common_cancel),
                onClick = { onAction(UploadHitAction.CloseRecordDate) },
                type = HbButtonType.Ghost,
                size = HbButtonSize.M,
            )
        },
    ) {
        DatePicker(state = pickerState)
    }
}

/** Texto de la etiqueta de marca (la diferencia con su unidad; el estilo del Tag la pasa a mayúsculas). */
@Composable
private fun RecordMark.text(locale: Locale): String = when (this) {
    is RecordMark.NewBest -> stringResource(R.string.upload_record_mark_new, formatWeight(difference, locale))
    RecordMark.Equal -> stringResource(R.string.upload_record_mark_equal)
    RecordMark.First -> stringResource(R.string.upload_record_mark_first)
}

/** Fecha corta del registro en el idioma de la app («30 jun 2026»), sin el punto que pone CLDR en algunas abreviaturas. */
private fun recordDate(epochSeconds: Long, locale: Locale): String =
    Instant.ofEpochSecond(epochSeconds).atZone(ZoneId.systemDefault()).toLocalDate()
        .format(DateTimeFormatter.ofPattern(RECORD_DATE_PATTERN, locale))
        .replace(".", "")

private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

/** Etiquetas de prueba (tests de interacción y `emu.py`). */
internal const val UPLOAD_RECORD_SAVED_TAG = "upload_record_saved"
internal const val UPLOAD_RECORD_EDIT_TAG = "upload_record_edit"
internal const val UPLOAD_RECORD_PROGRESS_TAG = "upload_record_progress"
internal const val UPLOAD_RECORD_CONVERT_TAG = "upload_record_convert"
internal const val UPLOAD_RECORD_EDIT_SHEET_TAG = "upload_record_edit_sheet"
internal const val UPLOAD_RECORD_TOTAL_TAG = "upload_record_total"
internal const val UPLOAD_RECORD_DATE_TAG = "upload_record_date"
internal const val UPLOAD_RECORD_SAVE_EDIT_TAG = "upload_record_save_edit"

private const val RECORD_DATE_PATTERN = "d MMM yyyy"
private val FIELD_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private const val PICKER_YEARS = 10

/** Medidas del marco UPL-11.1 (a escala): fila de «Editar», círculo de éxito y su check. */
private val EDIT_ROW_HEIGHT = 36.dp
private val SUCCESS_CIRCLE = 56.dp
private val SUCCESS_ICON = 32.dp
