package com.hitbosss.presentation.feature.upload

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.core.format.symbol
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbOptionRow
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.ranking.disciplineRes
import com.hitbosss.presentation.feature.ranking.heroTitleRes
import kotlinx.coroutines.launch

/**
 * Hoja «Elige el ejercicio» (UPL-09.2): los 7 ejercicios del API en el orden del Figma con su disciplina debajo
 * («Powerhit», «Crosshit»), el actual marcado. Sin Streethit (B3: Dominada, Muscle-up y Fondo no existen en el API).
 * Tocar uno cierra la hoja y cambia de ejercicio; «Cerrar», el velo, deslizar y atrás cierran sin cambios.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UploadExerciseSheet(
    selected: ExerciseId,
    onSelect: (ExerciseId) -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    val scope = rememberCoroutineScope()
    HbModalSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.upload_exercise_sheet_title),
        sheetState = sheetState,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(bottom = HbSpacing.xl2)
                .selectableGroup()
                .testTag(UPLOAD_EXERCISES_TAG),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        ) {
            UPLOAD_EXERCISES.forEach { exercise ->
                val sport = exercise.sport ?: Sport.Powerlifting
                HbOptionRow(
                    label = stringResource(heroTitleRes(sport, exercise)),
                    note = stringResource(sport.disciplineRes()),
                    selected = exercise == selected,
                    onClick = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onSelect(exercise) }
                    },
                )
            }
        }
    }
}

/** Los ejercicios que se pueden subir, en el orden de la hoja (el del API). */
internal val UPLOAD_EXERCISES: List<ExerciseId> = ExerciseId.entries.filter { it != ExerciseId.Official }

/**
 * Hoja «Cómo se calcula el peso» (UPL-10.A2), estática: qué es cada parte (miniatura + título + texto), el ejemplo
 * (discos, barra y el total en rojo de marca, con divisores), la nota del redondeo y «Entendido». En libras (P13, sin
 * dibujo) el mismo ejemplo con discos y barra de libras: 2 × (45 + 35 + 25 + 10) + 45 = 275 lbs, redondeo a 5 lbs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WeightHelpSheet(
    unit: WeightUnit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    val scope = rememberCoroutineScope()
    val locale = hbResourceLocale()
    val example = HelpExample.of(unit)
    val unitText = unit.symbol
    fun value(v: Double) = formatWeightValue(v, locale)
    HbModalSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.upload_help_title),
        sheetState = sheetState,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(top = HbSpacing.xs2, bottom = HbSpacing.xl3),
        ) {
            HelpPart(
                image = R.drawable.im_upload_plates,
                imageWidth = HELP_PLATES_WIDTH,
                title = stringResource(R.string.upload_plates),
                text = stringResource(R.string.upload_help_plates_text),
            )
            Spacer(Modifier.height(HbSpacing.md))
            HelpPart(
                image = R.drawable.im_upload_bar,
                imageWidth = HELP_BAR_WIDTH,
                title = stringResource(R.string.upload_bar),
                text = stringResource(R.string.upload_help_bar_text),
            )
            HbText(
                stringResource(R.string.upload_help_example),
                HbTheme.type.labelSSemiBold,
                color = HbTheme.colors.contentSecondary,
                modifier = Modifier.padding(vertical = HbSpacing.md).semantics { heading() },
            )
            WeightValueRow(
                label = stringResource(R.string.upload_help_example_plates, example.plateSide.joinToString(" + ") { value(it) }),
                value = value(example.plates),
                unit = unitText,
            )
            WeightValueRow(label = stringResource(R.string.upload_bar), value = value(example.bar), unit = unitText)
            WeightValueRow(
                label = stringResource(R.string.upload_help_total),
                value = value(example.total),
                unit = unitText,
                valueColor = HbTheme.colors.contentBrand,
            )
            HbText(
                stringResource(R.string.upload_help_rounding, "${value(UploadWeights.step(unit))} ${unitText.uppercase(locale)}"),
                HbTheme.type.bodyS,
                color = HbTheme.colors.contentSecondary,
                modifier = Modifier.padding(top = HbSpacing.md),
            )
            HbButton(
                text = stringResource(R.string.upload_help_ok),
                onClick = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismissRequest() } },
                modifier = Modifier.fillMaxWidth().padding(top = HbSpacing.md),
            )
        }
    }
}

@Composable
private fun HelpPart(image: Int, imageWidth: Dp, title: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(HELP_THUMB_WIDTH, HELP_THUMB_HEIGHT)
                .background(HbTheme.colors.bgMuted, RoundedCornerShape(HbRadius.sm)),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(image), null, contentScale = ContentScale.Fit, modifier = Modifier.width(imageWidth))
        }
        Column(Modifier.padding(start = HbSpacing.sm), verticalArrangement = Arrangement.spacedBy(HbSpacing.xs3)) {
            HbText(title, HbTheme.type.bodyMSemiBold)
            HbText(text, HbTheme.type.bodyS, color = HbTheme.colors.contentSecondary)
        }
    }
}

/**
 * Fila «etiqueta … cifra unidad» con divisor (ejemplo de la ayuda y desglose de «Registro guardado»): Label/M y
 * Figure/M/ExtraBold, 38 + el divisor (.fig «Pesaje»).
 */
@Composable
internal fun WeightValueRow(label: String, value: String, unit: String, valueColor: Color = HbTheme.colors.contentPrimary) {
    Row(Modifier.fillMaxWidth().heightIn(min = EXAMPLE_ROW_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
        HbText(label, HbTheme.type.labelM, color = HbTheme.colors.contentSecondary, modifier = Modifier.weight(1f).alignByBaseline())
        HbText(value, HbTheme.type.figureMExtraBold, color = valueColor, modifier = Modifier.alignByBaseline())
        Spacer(Modifier.width(HbSpacing.xs2))
        HbText(unit, HbTheme.type.labelM, color = HbTheme.colors.contentSecondary, modifier = Modifier.alignByBaseline())
    }
    HbDivider()
}

/** El ejemplo de la hoja: discos de un lado, en la unidad del usuario. */
private class HelpExample(val plateSide: List<Double>, val bar: Double) {
    val plates: Double get() = 2 * plateSide.sum()
    val total: Double get() = plates + bar

    companion object {
        fun of(unit: WeightUnit) = when (unit) {
            WeightUnit.Kg -> HelpExample(listOf(25.0, 20.0, 10.0, 5.0), bar = 20.0)
            WeightUnit.Lbs -> HelpExample(listOf(45.0, 35.0, 25.0, 10.0), bar = 45.0)
        }
    }
}

/** Contenido de la hoja de ejercicios (tests de interacción). */
internal const val UPLOAD_EXERCISES_TAG = "upload_exercises"

/** Medidas de la hoja de ayuda (marco UPL-10.A2 a escala). */
private val HELP_THUMB_WIDTH = 64.dp
private val HELP_THUMB_HEIGHT = 56.dp
private val HELP_PLATES_WIDTH = 38.dp
private val HELP_BAR_WIDTH = 52.dp
private val EXAMPLE_ROW_HEIGHT = 38.dp
