package com.hitbosss.presentation.feature.metrics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.hitbosss.R
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbTextField
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import java.time.LocalDate

/** Un campo de una hoja de Físico; [readOnly] = se ve pero no se escribe (la fecha de un registro, B22). */
internal data class SheetField(
    val value: String,
    val label: String,
    val onChange: (String) -> Unit,
    val placeholder: String? = null,
    val readOnly: Boolean = false,
)

/**
 * Hoja de Físico («Convenciones del área»): Sheet Header con «Cerrar», descripción, los campos lado a lado (12 entre
 * ellos, teclado decimal; uno solo va a todo el ancho) y el botón Primary a ancho completo (desactivado si los campos no
 * valen, B45; cargando mientras guarda). Cerrar, el velo o atrás llaman a [onDismiss] (quien la abre decide si se
 * cierra mientras guarda).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhysicalSheetScaffold(
    title: String,
    description: String,
    fields: List<SheetField>,
    canSave: Boolean,
    saving: Boolean,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    saveLabel: String = stringResource(R.string.metrics_sheet_save),
) {
    val save = { if (canSave) onSave() }
    val lastEditable = fields.indexOfLast { !it.readOnly }
    HbModalSheet(
        onDismissRequest = onDismiss,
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
                        enabled = !saving,
                        readOnly = field.readOnly,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = if (index < lastEditable) ImeAction.Next else ImeAction.Done,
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
                enabled = canSave,
                loading = saving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Hoja de un registro de Físico: «Añadir registro de {métrica}» (MTF-07.2, 07.3; [editing] = `false`) o «Editar registro
 * de {métrica}» (MTF-11.3). Dos campos lado a lado: el valor (kg/lbs; la grasa en %, B21) y «Fecha», de solo lectura
 * (alta: hoy; edición: la del registro; el API no la cambia, B22, H2).
 */
@Composable
internal fun RecordSheet(
    metric: GoalMetric,
    system: MeasureSystem,
    value: String,
    date: LocalDate,
    editing: Boolean,
    canSave: Boolean,
    saving: Boolean,
    onValueChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val label = when (metric) {
        GoalMetric.Weight -> stringResource(R.string.metrics_record_sheet_weight, weightSymbol(system))
        GoalMetric.Fat -> stringResource(R.string.metrics_record_sheet_fat)
        GoalMetric.Muscle -> stringResource(R.string.metrics_record_sheet_muscle, weightSymbol(system))
    }
    PhysicalSheetScaffold(
        title = stringResource(if (editing) metric.editRecordTitle else metric.addRecordTitle),
        description = stringResource(if (editing) metric.editRecordDescription else R.string.metrics_record_sheet_description),
        fields = listOf(
            SheetField(
                value = value,
                label = label,
                placeholder = stringResource(R.string.metrics_record_sheet_placeholder),
                onChange = onValueChange,
            ),
            SheetField(
                value = recordFieldDate(date),
                label = stringResource(R.string.metrics_record_sheet_date),
                onChange = {},
                readOnly = true,
            ),
        ),
        canSave = canSave,
        saving = saving,
        onSave = onSave,
        onDismiss = onDismiss,
        saveLabel = stringResource(if (editing) R.string.metrics_record_edit_save else R.string.metrics_record_sheet_save),
    )
}

private val GoalMetric.addRecordTitle: Int
    get() = when (this) {
        GoalMetric.Weight -> R.string.metrics_record_sheet_title_weight
        GoalMetric.Fat -> R.string.metrics_record_sheet_title_fat
        GoalMetric.Muscle -> R.string.metrics_record_sheet_title_muscle
    }

private val GoalMetric.editRecordTitle: Int
    get() = when (this) {
        GoalMetric.Weight -> R.string.metrics_record_edit_title_weight
        GoalMetric.Fat -> R.string.metrics_record_edit_title_fat
        GoalMetric.Muscle -> R.string.metrics_record_edit_title_muscle
    }

private val GoalMetric.editRecordDescription: Int
    get() = when (this) {
        GoalMetric.Weight -> R.string.metrics_record_edit_description_weight
        GoalMetric.Fat -> R.string.metrics_record_edit_description_fat
        GoalMetric.Muscle -> R.string.metrics_record_edit_description_muscle
    }
