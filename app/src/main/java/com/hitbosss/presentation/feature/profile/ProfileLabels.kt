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
import com.hitbosss.domain.model.ExerciseProgress
import com.hitbosss.domain.model.Height
import com.hitbosss.domain.model.HeightUnit
import com.hitbosss.domain.model.ProfileTotals
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbDiscipline
import com.hitbosss.presentation.designsystem.components.HbDisciplineShare
import com.hitbosss.presentation.designsystem.components.HbStatsUnit
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToLong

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
 * que tiene) y RK de disciplina = `officialPositions` del perfil (B34, F15.45; sin total completo, «—»). La tabla es
 * igual en KG y en HP.
 */
fun bestMarkRows(data: ProfileData, locale: Locale): List<BestMarkRowUi> = Sport.entries.flatMap { sport ->
    val discipline = data.totals.disciplines.firstOrNull { it.sport == sport }
    val hasMarks = discipline != null && discipline.exercises.isNotEmpty()
    val disciplineRow = BestMarkRowUi(
        sport = sport,
        exercise = null,
        weight = discipline?.takeIf { hasMarks }?.let { formatWeightValue(it.weight.value, locale) },
        hitPoints = discipline?.takeIf { hasMarks }?.let { formatHitPointsTrimmed(it.hitPoints, locale) },
        position = data.user.officialPositions[sport]?.let { formatCount(it, locale) },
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

/**
 * Nombre del PNG del cromo (profile.md C8, PRF-03.3): `hitbosss-cromo-<username>.png`, con el usuario tal cual (sus
 * mayúsculas se conservan, B11). Por si un nombre antiguo trae un carácter que no vale en un fichero, ese se cambia
 * por `_`.
 */
fun profileCardFileName(username: String): String =
    "hitbosss-cromo-${username.replace(FILE_NAME_FORBIDDEN, "_")}.png"

/**
 * Ejercicio estrella del cromo (C8): el de más peso de `bests` (C3 en KG) con la cifra sin unidad («262,5») y su unidad
 * (la de la petición); `null` = sin Hits («Primer Hit en camino», PRF-03.7).
 */
data class ProfileCardStar(val exercise: ExerciseId, val value: String, val unit: WeightUnit)

fun ProfileTotals.cardStar(locale: Locale): ProfileCardStar? =
    starByWeight?.let { ProfileCardStar(it.exercise, formatWeightValue(it.total.value, locale), it.total.unit) }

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

/** Nombre corto de un ejercicio bajo la miniatura de un Hit (C5): «P. muerto sumo»; el resto, el de siempre. */
@StringRes
fun ExerciseId.shortExerciseName(): Int = when (this) {
    ExerciseId.SumoDeadlift -> R.string.profile_hits_exercise_sumo_short
    else -> exerciseName()
}

/**
 * Fecha de un Hit bajo su miniatura (C5, «Formato de números»): día con 2 cifras, mes abreviado y año en el idioma de
 * la app («28 jul 2026»; el estilo lo pasa a mayúsculas), sin el punto que pone CLDR en algunas abreviaturas.
 */
fun hitDate(epochSeconds: Long, locale: Locale, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochSecond(epochSeconds).atZone(zone).toLocalDate()
        .format(DateTimeFormatter.ofPattern(HIT_DATE_PATTERN, locale))
        .replace(".", "")

/** Peso sobre la miniatura (C5): «215 KG», «147,5 KG» (la cifra del servidor, sin ceros, y la unidad en mayúsculas). */
fun hitWeightLabel(weight: Weight, locale: Locale): String = formatWeight(weight, locale).uppercase(locale)

/**
 * Pestaña Progreso (C6) ya calculada (marcos Android 02.2 y 08.2 del Figma del 2026-11-28).
 *
 * @param totalImprovement «414» = suma de las mejoras (`current − first`) de todos los ejercicios, sin signo.
 * @param unit la de las marcas (la de la petición).
 * @param sections una por disciplina con marcas (PowerHIT, CrossHIT), cada una con sus ejercicios en orden de catálogo.
 * @param showGoals leyenda «Objetivo» y columna Objetivo en cada tarjeta («-» sin objetivo). Siempre en mi perfil (02.2);
 *   en el de otro, solo si tiene algún objetivo (08.2 lo dibuja sin ellos).
 */
data class ProgressUi(
    val totalImprovement: String,
    val unit: WeightUnit,
    val sections: List<ProgressSectionUi>,
    val showGoals: Boolean,
) {
    val rows: List<ProgressRowUi> get() = sections.flatMap { it.rows }
}

/** Rótulo de disciplina y sus tarjetas de ejercicio. */
data class ProgressSectionUi(val sport: Sport, val rows: List<ProgressRowUi>)

/**
 * Una tarjeta de Progreso: la mejora, la primera marca, la de hoy y el objetivo (se formatean al pintar con
 * `hitWeightLabel`) y la barra como fracciones de la escala común: negro de 0 a [startFraction], rojo de ahí a
 * [currentFraction], gris hasta el final y la marca del objetivo en [goalFraction] (`null` sin objetivo).
 *
 * @param goalReached `current ≥ goal`: la columna Objetivo va en verde con el check (02.2, Press banca).
 */
data class ProgressRowUi(
    val exercise: ExerciseId,
    val improvement: Weight,
    val start: Weight,
    val today: Weight,
    val startFraction: Float,
    val currentFraction: Float,
    val goal: Weight? = null,
    val goalFraction: Float? = null,
    val goalReached: Boolean = false,
)

/**
 * Progreso (C6) desde `GET /v2/users/{id}/progress`. Mejora de un ejercicio = `current − first` (D13: `current` es la
 * mejor marca, nunca menor que la primera; si lo fuera, 0). Escala de las barras común a todas las tarjetas (en el
 * Figma todas usan la misma, ≈297 kg = la mayor marca × 1,1; Q12): la mayor marca actual × 1,1 redondeada hacia arriba
 * a la decena, o el mayor objetivo redondeado igual si queda más allá, para que su marca no se salga de la barra.
 */
fun progressUi(items: List<ExerciseProgress>, locale: Locale, own: Boolean = true): ProgressUi {
    val sorted = items.sortedBy { it.exercise.ordinal }
    val unit = sorted.firstOrNull()?.current?.total?.unit ?: WeightUnit.Kg
    val maxCurrent = sorted.maxOfOrNull { it.current.total.value } ?: 0.0
    val maxGoal = sorted.mapNotNull { it.goal?.value }.maxOrNull() ?: 0.0
    val scale = maxOf(roundUpToStep(maxCurrent * PROGRESS_SCALE_FACTOR), roundUpToStep(maxGoal)).takeIf { it > 0 } ?: 1.0
    val improvements = sorted.map { round2((it.current.total.value - it.first.total.value).coerceAtLeast(0.0)) }
    val rows = sorted.mapIndexed { index, item ->
        val first = item.first.total.value
        val current = item.current.total.value.coerceAtLeast(first)
        item to ProgressRowUi(
            exercise = item.exercise,
            improvement = Weight(improvements[index], item.current.total.unit),
            start = item.first.total,
            today = item.current.total,
            startFraction = fraction(first, scale),
            currentFraction = fraction(current, scale),
            goal = item.goal,
            goalFraction = item.goal?.let { fraction(it.value, scale) },
            goalReached = item.goal?.let { item.current.total.value >= it.value } ?: false,
        )
    }
    val sections = Sport.entries.mapNotNull { sport ->
        rows.filter { it.first.sport == sport }.map { it.second }.takeIf { it.isNotEmpty() }?.let { ProgressSectionUi(sport, it) }
    }
    val showGoals = own || sorted.any { it.goal != null }
    return ProgressUi(formatWeightValue(round2(improvements.sum()), locale), unit, sections, showGoals)
}

private fun roundUpToStep(value: Double): Double = ceil(value / PROGRESS_SCALE_STEP) * PROGRESS_SCALE_STEP

private fun fraction(value: Double, scale: Double): Float = (value / scale).toFloat().coerceIn(0f, 1f)

/** Las marcas llegan con 2 decimales: las sumas se dejan en 2 para no arrastrar errores de coma flotante. */
private fun round2(value: Double): Double = (value * 100).roundToLong() / 100.0

private const val HIT_DATE_PATTERN = "dd MMM yyyy"
private val FILE_NAME_FORBIDDEN = Regex("""[/\\:*?"<>|\p{Cntrl}]""")
private const val PROGRESS_SCALE_FACTOR = 1.1
private const val PROGRESS_SCALE_STEP = 10.0
