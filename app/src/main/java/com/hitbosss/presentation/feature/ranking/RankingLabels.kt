package com.hitbosss.presentation.feature.ranking

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.hitbosss.R
import com.hitbosss.core.format.formatCount
import com.hitbosss.core.format.formatHitPoints
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.LevelRange
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbLevel
import com.hitbosss.presentation.designsystem.components.HbStatsUnit
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import java.util.Locale

/** Nombre de la disciplina (B3: PowerHIT y CrossHIT). */
@StringRes
internal fun Sport.disciplineRes(): Int = when (this) {
    Sport.Powerlifting -> R.string.ds_discipline_powerhit
    Sport.Crossfit -> R.string.ds_discipline_crosshit
}

/** Overline del hero (RNK-01.1): la disciplina en un ejercicio, «Sumatorio» en `official`. */
@StringRes
internal fun heroOverlineRes(sport: Sport, exercise: ExerciseId): Int =
    if (exercise == ExerciseId.Official) R.string.ranking_total_overline else sport.disciplineRes()

/** Título del hero: el ejercicio o, en `official`, la disciplina. */
@StringRes
internal fun heroTitleRes(sport: Sport, exercise: ExerciseId): Int = when (exercise) {
    ExerciseId.Squat -> R.string.exercise_squat
    ExerciseId.BenchPress -> R.string.exercise_bench
    ExerciseId.Deadlift -> R.string.exercise_deadlift
    ExerciseId.SumoDeadlift -> R.string.exercise_sumo
    ExerciseId.Snatch -> R.string.exercise_snatch
    ExerciseId.Clean -> R.string.exercise_clean
    ExerciseId.CleanAndJerk -> R.string.exercise_clean_jerk
    ExerciseId.Official -> sport.disciplineRes()
}

/** Cifras de una fila o de «Tu posición» ya formateadas: la principal es la del orden del ranking. */
internal data class RankingFigures(
    val primaryValue: String,
    val primaryUnit: HbStatsUnit,
    val secondaryValue: String,
    val secondaryUnit: HbStatsUnit,
)

/**
 * Peso y HitPoints de [this] en el idioma [locale] (A19, ranking.md «Formato de cifras»): por kilos, «220 kg» delante y
 * «142,3 HP» debajo; por HitPoints, al revés (la Ranking Card y «Tu posición» las intercambian según el orden, Q27).
 */
internal fun RankingRow.figures(order: RankingOrder, locale: Locale): RankingFigures {
    val weight = formatWeightValue(total.value, locale)
    val weightUnit = when (total.unit) {
        WeightUnit.Kg -> HbStatsUnit.KG
        WeightUnit.Lbs -> HbStatsUnit.LBS
    }
    val points = formatHitPoints(hitPoints, locale)
    return when (order) {
        RankingOrder.Kg -> RankingFigures(weight, weightUnit, points, HbStatsUnit.HP)
        RankingOrder.HitPoints -> RankingFigures(points, HbStatsUnit.HP, weight, weightUnit)
    }
}

/** Nombre de la opción en «Todos los ejercicios» (RNK-03.2): el ejercicio o «PowerHIT · Sumatorio». */
@Composable
internal fun RankingExercise.optionLabel(): String =
    if (exercise == ExerciseId.Official) {
        stringResource(R.string.ranking_exercises_total, stringResource(sport.disciplineRes()))
    } else {
        stringResource(heroTitleRes(sport, exercise))
    }

/** «{n} competidores» con separador de miles; `null` sin cifra. */
@Composable
internal fun competitorsText(count: Int?): String? =
    count?.let { pluralStringResource(R.plurals.ranking_competitors, it, formatCount(it, hbResourceLocale())) }

/** Nombre del nivel (el de la etiqueta de nivel del DS: «Élite»…). */
@StringRes
internal fun Level.nameRes(): Int = when (this) {
    Level.Elite -> HbLevel.Elite.fullName
    Level.Advanced -> HbLevel.Advanced.fullName
    Level.Intermediate -> HbLevel.Intermediate.fullName
    Level.Noob -> HbLevel.Noob.fullName
    Level.Beginner -> HbLevel.Beginner.fullName
}

/**
 * Rango de una franja de nivel: «Desde 170 kg», «140–169 kg», «Hasta 59 kg» (Anexo A). En lbs y en HitPoints el Figma
 * no lo dibuja: misma forma con «lbs» o «HP» (B18 + propuesta en «Para diseño»).
 */
@Composable
internal fun LevelRange.text(unit: RankingRangeUnit): String {
    val locale = hbResourceLocale()
    val symbol = when (unit) {
        RankingRangeUnit.Kg -> HbStatsUnit.KG.symbol
        RankingRangeUnit.Lbs -> HbStatsUnit.LBS.symbol
        RankingRangeUnit.HitPoints -> HbStatsUnit.HP.symbol
    }
    return when {
        min == null -> stringResource(R.string.ranking_level_up_to, formatCount(max ?: 0, locale), symbol)
        max == null -> stringResource(R.string.ranking_level_from, formatCount(min, locale), symbol)
        else -> stringResource(R.string.ranking_level_between, formatCount(min, locale), formatCount(max, locale), symbol)
    }
}
