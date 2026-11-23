package com.hitbosss.presentation.feature.ranking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import com.hitbosss.R
import com.hitbosss.domain.model.AgeGroup
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.LevelTable
import com.hitbosss.domain.model.Place
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbOptionRow
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import kotlinx.coroutines.launch

/**
 * Hojas de filtro del Ranking (ranking.md RNK-04.2, 04.4, 04.6 y 04.8): [HbModalSheet] con su título y las opciones
 * ([HbOptionRow]) separadas 8, la activa marcada; la neutra («Peso levantado», «Ambos», «Todos los niveles», «Todas
 * las edades») va primero y vuelve el chip a su estado por defecto.
 *
 * B49: en Ordenar por y Género, elegir cierra la hoja animando y después aplica ([RankingAction.ChangeFilters]); en
 * Nivel y Edad (varias a la vez) cada toque marca o desmarca en el borrador ([RankingUiState.sheetFilters]) y lo
 * marcado se aplica al cerrar la hoja («Cerrar», velo, deslizar o atrás: [RankingAction.DismissSheet]).
 *
 * Rangos de la hoja de Nivel («Desde 170 kg», «140–169 kg»…): los de la tabla local (B18) para el ejercicio, el género
 * y el orden del ranking, en la unidad de sus filas; con Género = Ambos, sin rangos (B37; el Figma dibuja los de
 * hombre, Q11).
 *
 * Localización (RNK-04.10): Global, Nacional y Actual con sus competidores ([RankingUiState.placeCounts]; sin cifra
 * mientras no llega) y el país del perfil; sin país, Nacional deshabilitado y su nota lo explica (B49). Elegir cierra la
 * hoja; «Actual» pide después el permiso ([RankingAction.SelectNear]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RankingFilterSheet(
    state: RankingUiState,
    onAction: (RankingAction) -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    val sheet = state.sheet ?: return
    val scope = rememberCoroutineScope()
    val filters = state.sheetFilters
    val choose: (RankingFilters) -> Unit = { chosen ->
        scope.launch { sheetState.hide() }.invokeOnCompletion { onAction(RankingAction.ChangeFilters(chosen)) }
    }
    val title = when (sheet) {
        RankingSheet.Order -> R.string.ranking_order_title
        RankingSheet.Gender -> R.string.ranking_filter_gender
        RankingSheet.Level -> R.string.ranking_level_title
        RankingSheet.Age -> R.string.ranking_age_title
        RankingSheet.Place -> R.string.ranking_place_title
        RankingSheet.Exercises -> return
    }
    HbModalSheet(
        onDismissRequest = { onAction(RankingAction.DismissSheet) },
        title = stringResource(title),
        sheetState = sheetState,
    ) {
        RankingFilterOptions(single = sheet != RankingSheet.Level && sheet != RankingSheet.Age) {
            when (sheet) {
                RankingSheet.Order -> {
                    HbOptionRow(
                        label = stringResource(R.string.order_lift),
                        note = stringResource(R.string.ranking_order_lift_note),
                        selected = filters.order == RankingOrder.Kg,
                        onClick = { choose(filters.copy(order = RankingOrder.Kg)) },
                    )
                    HbOptionRow(
                        label = stringResource(R.string.ds_unit_hp_spoken),
                        note = stringResource(R.string.ranking_order_hitpoints_note),
                        selected = filters.order == RankingOrder.HitPoints,
                        onClick = { choose(filters.copy(order = RankingOrder.HitPoints)) },
                    )
                }
                RankingSheet.Gender -> {
                    HbOptionRow(
                        label = stringResource(R.string.ranking_gender_all),
                        note = stringResource(R.string.ranking_gender_all_note),
                        selected = filters.gender == null,
                        onClick = { choose(filters.copy(gender = null)) },
                    )
                    Gender.entries.forEach { gender ->
                        HbOptionRow(
                            label = stringResource(gender.labelRes()),
                            selected = filters.gender == gender,
                            onClick = { choose(filters.copy(gender = gender)) },
                        )
                    }
                }
                RankingSheet.Level -> {
                    HbOptionRow(
                        label = stringResource(R.string.ranking_level_all),
                        note = stringResource(R.string.ranking_level_all_note),
                        selected = filters.levels.isEmpty(),
                        multiple = true,
                        onClick = { onAction(RankingAction.ToggleLevel(null)) },
                    )
                    val ranges = levelRanges(state)
                    LEVELS_IN_SHEET.forEach { level ->
                        HbOptionRow(
                            label = stringResource(level.nameRes()),
                            note = ranges?.let { (unit, byLevel) -> byLevel[level]?.text(unit) },
                            selected = level in filters.levels,
                            multiple = true,
                            onClick = { onAction(RankingAction.ToggleLevel(level)) },
                        )
                    }
                }
                RankingSheet.Age -> {
                    HbOptionRow(
                        label = stringResource(R.string.ranking_age_all),
                        note = stringResource(R.string.ranking_age_all_note),
                        selected = filters.ages.isEmpty(),
                        multiple = true,
                        onClick = { onAction(RankingAction.ToggleAge(null)) },
                    )
                    AgeGroup.entries.forEach { age ->
                        HbOptionRow(
                            label = stringResource(age.labelRes()),
                            note = stringResource(age.noteRes()),
                            selected = age in filters.ages,
                            multiple = true,
                            onClick = { onAction(RankingAction.ToggleAge(age)) },
                        )
                    }
                }
                RankingSheet.Place -> RankingPlaceOptions(
                    state = state,
                    selected = filters.place,
                    onChoose = { place -> choose(filters.copy(place = place)) },
                    onNear = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onAction(RankingAction.SelectNear) }
                    },
                )
                RankingSheet.Exercises -> Unit
            }
        }
    }
}

/** Opciones de la hoja «Localización» (RNK-04.10). */
@Composable
private fun RankingPlaceOptions(state: RankingUiState, selected: Place, onChoose: (Place) -> Unit, onNear: () -> Unit) {
    HbOptionRow(
        label = stringResource(Place.World.labelRes()),
        note = competitorsText(state.placeCounts[Place.World]),
        selected = selected == Place.World,
        onClick = { onChoose(Place.World) },
    )
    val nationalNote = if (state.nationalAvailable) {
        listOfNotNull(countryName(state.countryCode), competitorsText(state.placeCounts[Place.National]))
            .reduceOrNull { joined, next -> stringResource(R.string.ranking_dot_join, joined, next) }
    } else {
        stringResource(R.string.ranking_place_national_no_country)
    }
    HbOptionRow(
        label = stringResource(Place.National.labelRes()),
        note = nationalNote,
        selected = selected == Place.National,
        enabled = state.nationalAvailable,
        onClick = { onChoose(Place.National) },
    )
    HbOptionRow(
        label = stringResource(Place.Near.labelRes()),
        note = stringResource(R.string.ranking_place_near_note),
        selected = selected == Place.Near,
        onClick = onNear,
    )
}

/**
 * Opciones de la hoja: 16 a los lados, 8 entre ellas y 16 por debajo (Flujo 04 r1c1–r1c4). Con [single], grupo de
 * selección única para TalkBack.
 */
@Composable
private fun RankingFilterOptions(single: Boolean, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HbSpacing.screenHorizontal)
            .padding(bottom = HbSpacing.md)
            .then(if (single) Modifier.selectableGroup() else Modifier)
            .testTag(RANKING_FILTER_SHEET_TAG),
        verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        content = content,
    )
}

/**
 * Rangos de cada nivel para la hoja de Nivel y su unidad (la de las filas, o HP por HitPoints); `null` con Género =
 * Ambos (B37).
 */
private fun levelRanges(state: RankingUiState) = state.query.gender?.let { gender ->
    val query = state.query
    val rowsUnit = (state.window?.rows?.firstOrNull() ?: state.me)?.total?.unit
    val unit = when {
        query.order == RankingOrder.HitPoints -> RankingRangeUnit.HitPoints
        rowsUnit == WeightUnit.Lbs -> RankingRangeUnit.Lbs
        else -> RankingRangeUnit.Kg
    }
    val ranges = LevelTable.ranges(
        sport = query.sport,
        exercise = query.exercise,
        gender = gender,
        order = query.order,
        unit = if (unit == RankingRangeUnit.Lbs) WeightUnit.Lbs else WeightUnit.Kg,
    )
    unit to ranges.associateBy { it.level }
}

/** Opciones de la hoja de filtro abierta (tests de interacción). */
internal const val RANKING_FILTER_SHEET_TAG = "ranking_filter_sheet"
