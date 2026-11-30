package com.hitbosss.presentation.feature.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Sport
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.profile.disciplineName
import com.hitbosss.presentation.feature.profile.exerciseName

/** Etiqueta de la fila de cada ejercicio en la Guía para grabar un Hit (tests). */
fun recordGuideRowTag(exercise: ExerciseId) = "record_guide_${exercise.apiName}"

/**
 * Guía para grabar un Hit (settings.md SET-07.1), pasiva y sin datos: Header Nav, la introducción y, por disciplina, su
 * título de grupo (como los de Ajustes) y una tarjeta con sus ejercicios, sin icono y con chevron. Sin StreetHit ni
 * entradas «Official» (B3; Pregunta 13). Tocar un ejercicio abre su guía (SET-07.2).
 */
@Composable
fun RecordGuideScreen(onBack: () -> Unit, onOpenExercise: (ExerciseId) -> Unit, modifier: Modifier = Modifier) {
    SettingsSubpage(
        title = stringResource(R.string.settings_record_guide),
        onBack = onBack,
        modifier = modifier,
        bottom = HbSpacing.xl3,
    ) {
        HbText(
            text = stringResource(R.string.settings_guide_intro),
            style = HbTheme.type.bodyM,
            color = HbTheme.colors.contentSecondary,
            modifier = Modifier.fillMaxWidth(),
        )
        Sport.entries.forEach { sport ->
            val rows = ExerciseGuide.all.map { it.exercise }.filter { it.sport == sport }.map { exercise ->
                settingsRow(
                    label = stringResource(exercise.exerciseName()),
                    icon = null,
                    tag = recordGuideRowTag(exercise),
                    onClick = { onOpenExercise(exercise) },
                )
            }
            SettingsGroup(title = stringResource(sport.disciplineName()), rows = rows)
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun RecordGuideScreenPreview() {
    HbTheme { RecordGuideScreen(onBack = {}, onOpenExercise = {}) }
}
