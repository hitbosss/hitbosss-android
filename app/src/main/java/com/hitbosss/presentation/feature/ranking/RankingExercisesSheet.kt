package com.hitbosss.presentation.feature.ranking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.hitbosss.R
import com.hitbosss.domain.model.Sport
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbOptionRow
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlinx.coroutines.launch

/**
 * Hoja «Todos los ejercicios» (ranking.md RNK-03.2): las páginas del carrusel agrupadas por disciplina (PowerHIT y
 * CrossHIT; sin StreetHIT, B3), cada una con sus competidores sin filtros y la activa marcada. Tocar una opción cierra
 * la hoja y después la cabecera salta a ese ejercicio (RNK-03.3); «Cerrar», el velo, deslizar y atrás cierran sin
 * cambios.
 *
 * Medidas del Figma (Flujo 03 r0c1): cabecera de sección Label/S/SemiBold (medida; la spec decía Label/M) en `content/secondary` a 12 del contenido (20 entre
 * secciones) y a 8 de su primera opción; opciones ([HbOptionRow]) separadas 8.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RankingExercisesSheet(
    state: RankingUiState,
    onAction: (RankingAction) -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    val scope = rememberCoroutineScope()
    val colors = HbTheme.colors
    HbModalSheet(
        onDismissRequest = { onAction(RankingAction.DismissSheet) },
        title = stringResource(R.string.ranking_exercises_title),
        sheetState = sheetState,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(bottom = HbSpacing.md)
                .testTag(RANKING_EXERCISES_TAG),
        ) {
            Sport.entries.forEachIndexed { index, sport ->
                HbText(
                    text = stringResource(sport.disciplineRes()),
                    style = HbTheme.type.labelSSemiBold,
                    color = colors.contentSecondary,
                    modifier = Modifier
                        .padding(top = if (index == 0) HbSpacing.sm else HbSpacing.lg, bottom = HbSpacing.xs)
                        .semantics { heading() },
                )
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
                    RankingCarousel.pages.filter { it.sport == sport }.forEach { exercise ->
                        HbOptionRow(
                            label = exercise.optionLabel(),
                            selected = exercise == state.exercise,
                            note = competitorsText(state.competitorCounts[exercise]),
                            onClick = {
                                scope.launch { sheetState.hide() }.invokeOnCompletion {
                                    onAction(RankingAction.SelectExercise(exercise))
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

/** Contenido de la hoja (tests de interacción). */
internal const val RANKING_EXERCISES_TAG = "ranking_exercises"
