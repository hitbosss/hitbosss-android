package com.hitbosss.presentation.feature.profile

import androidx.annotation.StringRes
import com.hitbosss.R
import com.hitbosss.core.format.formatCount
import com.hitbosss.core.format.formatFeetInches
import com.hitbosss.core.format.formatHeightMeters
import com.hitbosss.core.format.formatHitPointsTrimmed
import com.hitbosss.core.format.formatWeight
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Height
import com.hitbosss.domain.model.HeightUnit
import com.hitbosss.domain.model.ProfileTotals
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbDiscipline
import com.hitbosss.presentation.designsystem.components.HbDisciplineShare
import com.hitbosss.presentation.designsystem.components.HbStatsUnit
import java.util.Locale

// Cifras del Perfil ya formateadas (profile.md «Formato de números», A19): miles con «.» y coma decimal en español;
// pesos y HitPoints con hasta 2 decimales sin ceros (Q16). Los cálculos son de `ProfileStats` (B34); aquí solo se pintan.

/**
 * Ficha de estadísticas (C3) en el modo del segmentado.
 *
 * @param shares los porcentajes de `ProfileStats`, redondeados cada uno por su lado: con dos disciplinas solo pueden
 *   sumar 101 en un empate exacto a ,5 (p. ej. 50,5 % y 49,5 % → «51 %» y «50 %»). Se pintan tal cual (decisión de
 *   F6.2a): la barra reparte el ancho en proporción y no se nota; ajustar uno de los dos falsearía su cifra.
 * @param starValue la marca del ejercicio estrella con su unidad («262,5 kg», «1.980 HP»); `null` sin marcas.
 */
data class ProfileStatsUi(
    val unit: HbStatsUnit,
    val total: String,
    val exercisesCount: Int,
    val shares: List<HbDisciplineShare>,
    val starExercise: ExerciseId?,
    val starValue: String?,
)

/**
 * La ficha en [mode]: en KG, el total en la unidad de los `bests` (kg o lbs) y la estrella de más peso; en HP, los
 * HitPoints de los mismos Hits y la estrella de más HitPoints. [hitPointsSymbol] = «HP» (de los recursos).
 */
fun ProfileTotals.toStatsUi(mode: ProfileStatsMode, locale: Locale, hitPointsSymbol: String): ProfileStatsUi {
    val shares = disciplines.map { discipline ->
        HbDisciplineShare(
            discipline = discipline.sport.toHbDiscipline(),
            percent = if (mode == ProfileStatsMode.Weight) discipline.weightPercent else discipline.hitPointsPercent,
        )
    }
    return when (mode) {
        ProfileStatsMode.Weight -> ProfileStatsUi(
            unit = weight.unit.toStatsUnit(),
            total = formatWeightValue(weight.value, locale),
            exercisesCount = exerciseCount,
            shares = shares,
            starExercise = starByWeight?.exercise,
            starValue = starByWeight?.let { formatWeight(it.total, locale) },
        )
        ProfileStatsMode.HitPoints -> ProfileStatsUi(
            unit = HbStatsUnit.HP,
            total = formatHitPointsTrimmed(hitPoints, locale),
            exercisesCount = exerciseCount,
            shares = shares,
            starExercise = starByHitPoints?.exercise,
            starValue = starByHitPoints?.hitPoints?.let { "${formatHitPointsTrimmed(it, locale)} $hitPointsSymbol" },
        )
    }
}

/**
 * Una fila de «Mejores marcas» (C4): la de una disciplina ([exercise] `null`, con sus subtotales y su RK del ranking
 * official) o la de un ejercicio del catálogo. Las cifras van sin unidad; `null` = «—» (sin marca o sin puesto).
 */
data class BestMarkRowUi(
    val sport: Sport,
    val exercise: ExerciseId?,
    val weight: String?,
    val hitPoints: String?,
    val position: String?,
)

/**
 * Las filas de la tabla: por disciplina (orden de [Sport], sin StreetHIT, B3) su fila y todos sus ejercicios en orden de
 * catálogo, tengan marca o no. Subtotales de `ProfileStats` (regla de Official, B34; una disciplina incompleta suma lo
 * que tiene) y RK de disciplina = `me.position` del official (B34, H3). La tabla es igual en KG y en HP.
 */
fun bestMarkRows(data: ProfileData, locale: Locale): List<BestMarkRowUi> = Sport.entries.flatMap { sport ->
    val discipline = data.totals.disciplines.firstOrNull { it.sport == sport }
    val hasMarks = discipline != null && discipline.exercises.isNotEmpty()
    val disciplineRow = BestMarkRowUi(
        sport = sport,
        exercise = null,
        weight = discipline?.takeIf { hasMarks }?.let { formatWeightValue(it.weight.value, locale) },
        hitPoints = discipline?.takeIf { hasMarks }?.let { formatHitPointsTrimmed(it.hitPoints, locale) },
        position = data.positions[sport]?.let { formatCount(it, locale) },
    )
    val exerciseRows = ExerciseId.forSport(sport).map { exercise ->
        val best = data.user.bestIn(exercise)
        BestMarkRowUi(
            sport = sport,
            exercise = exercise,
            weight = best?.let { formatWeightValue(it.total.value, locale) },
            hitPoints = best?.hitPoints?.let { formatHitPointsTrimmed(it, locale) },
            position = best?.position?.let { formatCount(it, locale) },
        )
    }
    listOf(disciplineRow) + exerciseRows
}

/** Peso de la cabecera sin la unidad («92,4»); `null` si no tiene (se pinta «—», Q8). */
fun profileWeightValue(weight: Weight?, locale: Locale): String? = weight?.let { formatWeightValue(it.value, locale) }

/**
 * Altura de la cabecera: en métrico, en metros («1,83», con la unidad «m» al lado); en imperial, pies y pulgadas
 * («5'11"», sin unidad: Q9). `null` si no tiene.
 */
fun profileHeightValue(height: Height?, locale: Locale): String? = height?.let {
    when (it.unit) {
        HeightUnit.Cm -> formatHeightMeters(it.value, locale)
        HeightUnit.Ft -> formatFeetInches(it.value)
    }
}

/** Disciplina del DS para un deporte (B3: PowerHIT y CrossHIT). */
fun Sport.toHbDiscipline(): HbDiscipline = when (this) {
    Sport.Powerlifting -> HbDiscipline.PowerHit
    Sport.Crossfit -> HbDiscipline.CrossHit
}

/** Nombre de la disciplina (B3). */
@StringRes
fun Sport.disciplineName(): Int = when (this) {
    Sport.Powerlifting -> R.string.ds_discipline_powerhit
    Sport.Crossfit -> R.string.ds_discipline_crosshit
}

/** Nombre de un ejercicio del catálogo («Peso muerto sumo»). */
@StringRes
fun ExerciseId.exerciseName(): Int = when (this) {
    ExerciseId.Squat -> R.string.exercise_squat
    ExerciseId.BenchPress -> R.string.exercise_bench
    ExerciseId.Deadlift -> R.string.exercise_deadlift
    ExerciseId.SumoDeadlift -> R.string.exercise_sumo
    ExerciseId.Snatch -> R.string.exercise_snatch
    ExerciseId.Clean -> R.string.exercise_clean
    ExerciseId.CleanAndJerk -> R.string.exercise_clean_jerk
    ExerciseId.Official -> R.string.category_official
}

private fun WeightUnit.toStatsUnit(): HbStatsUnit = when (this) {
    WeightUnit.Kg -> HbStatsUnit.KG
    WeightUnit.Lbs -> HbStatsUnit.LBS
}
