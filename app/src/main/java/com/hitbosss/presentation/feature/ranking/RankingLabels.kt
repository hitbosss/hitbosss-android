package com.hitbosss.presentation.feature.ranking

import androidx.annotation.StringRes
import com.hitbosss.R
import com.hitbosss.core.format.formatHitPoints
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbStatsUnit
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
