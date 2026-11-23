package com.hitbosss.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.floor

/**
 * Máximo (incluido) de cada nivel por debajo de Élite, en kg o en HitPoints: `valor ≤ beginnerMax` → Principiante,
 * `≤ noobMax` → Novato, `≤ intermediateMax` → Intermedio, `≤ advancedMax` → Avanzado y, por encima, Élite (`classify`
 * de `getLevels.js`).
 */
data class LevelThresholds(val beginnerMax: Int, val noobMax: Int, val intermediateMax: Int, val advancedMax: Int) {

    /** Nivel de [value] en la unidad de estos umbrales (kg o HitPoints). */
    fun levelOf(value: Double): Level = when {
        value <= beginnerMax -> Level.Beginner
        value <= noobMax -> Level.Noob
        value <= intermediateMax -> Level.Intermediate
        value <= advancedMax -> Level.Advanced
        else -> Level.Elite
    }
}

/**
 * Rango de un nivel para pintarlo, de [min] a [max] incluidos, en la unidad pedida (kg, lbs o HitPoints). Principiante
 * no tiene mínimo («Hasta {max}») y Élite no tiene máximo («Desde {min}»).
 */
data class LevelRange(val level: Level, val min: Int?, val max: Int?)

/**
 * Tabla de niveles local (B18): copia de `hitbosss-api/src/utils/helpers/getLevels.js` (Anexo A de `ranking.md`),
 * porque el API da el nivel de cada HIT publicado pero no los umbrales (G9). Por ejercicio, género y orden (kg o
 * HitPoints, la columna `wilks` del API); `official` (el sumatorio) tiene los suyos por deporte. La usan las franjas y
 * Ver Hit del ranking y el nivel en vivo de Subir Hit. El test de paridad guarda la copia literal del fichero del API.
 *
 * Género: el del competidor. El servidor clasifica con los umbrales de hombre todo lo que no es `female` (también a
 * quien no tiene género); con Género = Ambos no hay rangos que pintar (B37).
 */
object LevelTable {

    /**
     * Umbrales de [exercise] para [gender] y [order]. [sport] solo cuenta en [ExerciseId.Official]; en un ejercicio
     * mandan los del ejercicio, como en el servidor.
     */
    fun thresholds(sport: Sport, exercise: ExerciseId, gender: Gender, order: RankingOrder): LevelThresholds {
        val byGender = levelsOf(sport, exercise).let { if (gender == Gender.Female) it.female else it.male }
        return if (order == RankingOrder.HitPoints) byGender.hitPoints else byGender.kg
    }

    /**
     * Nivel por kilos de un peso escrito (el total de Subir Hit), en kg o en lbs: lo pasa a kg como el servidor al
     * guardarlo (`parseLoad`: lbs → kg a 4 decimales y luego a 2) antes de compararlo con los umbrales.
     */
    fun levelFor(weight: Weight, sport: Sport, exercise: ExerciseId, gender: Gender): Level =
        thresholds(sport, exercise, gender, RankingOrder.Kg).levelOf(weight.storedKg())

    /**
     * Rangos de los cinco niveles, de Élite a Principiante (el orden del Figma). Por kilos, en [unit]: en lbs, cada
     * máximo es el mayor número entero de libras que el servidor guarda por debajo o igual al máximo en kg, de modo
     * que, como en kg, todo peso entero cae en el rango de su nivel. En HitPoints [unit] no cuenta.
     */
    fun ranges(sport: Sport, exercise: ExerciseId, gender: Gender, order: RankingOrder, unit: WeightUnit): List<LevelRange> {
        val limits = thresholds(sport, exercise, gender, order)
        val shown = if (order == RankingOrder.Kg && unit == WeightUnit.Lbs) limits.inLbs() else limits
        return listOf(
            LevelRange(Level.Elite, min = shown.advancedMax + 1, max = null),
            LevelRange(Level.Advanced, min = shown.intermediateMax + 1, max = shown.advancedMax),
            LevelRange(Level.Intermediate, min = shown.noobMax + 1, max = shown.intermediateMax),
            LevelRange(Level.Noob, min = shown.beginnerMax + 1, max = shown.noobMax),
            LevelRange(Level.Beginner, min = null, max = shown.beginnerMax),
        )
    }

    private data class GenderLevels(val kg: LevelThresholds, val hitPoints: LevelThresholds)

    private class ExerciseLevels(val male: GenderLevels, val female: GenderLevels)

    private fun levels(kg: List<Int>, hitPoints: List<Int>) = GenderLevels(thresholdsOf(kg), thresholdsOf(hitPoints))

    private fun thresholdsOf(v: List<Int>) = LevelThresholds(v[0], v[1], v[2], v[3])

    // EXERCISE_LEVELS de getLevels.js (nombres de BBDD: bench_press, sumo_deadlift, clean_and_jerk).
    private val SQUAT = ExerciseLevels(
        male = levels(kg = listOf(59, 99, 139, 169), hitPoints = listOf(55, 75, 95, 110)),
        female = levels(kg = listOf(34, 59, 89, 119), hitPoints = listOf(40, 65, 90, 110)),
    )
    private val BENCH_PRESS = ExerciseLevels(
        male = levels(kg = listOf(49, 79, 109, 129), hitPoints = listOf(45, 65, 85, 100)),
        female = levels(kg = listOf(24, 39, 59, 79), hitPoints = listOf(35, 55, 75, 95)),
    )
    private val DEADLIFT = ExerciseLevels(
        male = levels(kg = listOf(69, 119, 159, 189), hitPoints = listOf(60, 85, 105, 120)),
        female = levels(kg = listOf(39, 69, 99, 129), hitPoints = listOf(45, 70, 95, 115)),
    )
    private val SUMO_DEADLIFT = ExerciseLevels(
        male = levels(kg = listOf(79, 129, 169, 199), hitPoints = listOf(65, 90, 110, 125)),
        female = levels(kg = listOf(44, 74, 104, 134), hitPoints = listOf(45, 72, 98, 118)),
    )
    private val SNATCH = ExerciseLevels(
        male = levels(kg = listOf(39, 59, 79, 99), hitPoints = listOf(30, 45, 60, 71)),
        female = levels(kg = listOf(24, 39, 54, 69), hitPoints = listOf(26, 40, 56, 70)),
    )
    private val CLEAN = ExerciseLevels(
        male = levels(kg = listOf(44, 74, 104, 129), hitPoints = listOf(35, 50, 70, 85)),
        female = levels(kg = listOf(24, 44, 64, 79), hitPoints = listOf(28, 49, 64, 85)),
    )
    private val CLEAN_AND_JERK = ExerciseLevels(
        male = levels(kg = listOf(49, 79, 109, 139), hitPoints = listOf(40, 56, 75, 92)),
        female = levels(kg = listOf(29, 49, 69, 89), hitPoints = listOf(34, 54, 74, 94)),
    )

    // OFFICIAL_LEVELS de getLevels.js (el sumatorio de cada deporte).
    private val OFFICIAL_POWERLIFTING = ExerciseLevels(
        male = levels(kg = listOf(229, 339, 409, 489), hitPoints = listOf(139, 209, 269, 319)),
        female = levels(kg = listOf(99, 169, 249, 329), hitPoints = listOf(119, 189, 259, 319)),
    )
    private val OFFICIAL_CROSSFIT = ExerciseLevels(
        male = levels(kg = listOf(129, 209, 289, 359), hitPoints = listOf(109, 159, 209, 259)),
        female = levels(kg = listOf(79, 139, 199, 249), hitPoints = listOf(99, 149, 199, 239)),
    )

    // Exhaustivo a propósito: un ejercicio o deporte nuevo no compila sin sus umbrales.
    private fun levelsOf(sport: Sport, exercise: ExerciseId): ExerciseLevels = when (exercise) {
        ExerciseId.Squat -> SQUAT
        ExerciseId.BenchPress -> BENCH_PRESS
        ExerciseId.Deadlift -> DEADLIFT
        ExerciseId.SumoDeadlift -> SUMO_DEADLIFT
        ExerciseId.Snatch -> SNATCH
        ExerciseId.Clean -> CLEAN
        ExerciseId.CleanAndJerk -> CLEAN_AND_JERK
        ExerciseId.Official -> when (sport) {
            Sport.Powerlifting -> OFFICIAL_POWERLIFTING
            Sport.Crossfit -> OFFICIAL_CROSSFIT
        }
    }

    /** Los máximos en kg pasados a libras enteras (para pintar; [levelFor] compara siempre en kg). */
    private fun LevelThresholds.inLbs() = LevelThresholds(
        beginnerMax = lbsCeiling(beginnerMax),
        noobMax = lbsCeiling(noobMax),
        intermediateMax = lbsCeiling(intermediateMax),
        advancedMax = lbsCeiling(advancedMax),
    )

    private fun lbsCeiling(kg: Int): Int = floor(kg * KG_TO_LBS).toInt()

    /** Los kg que guarda el servidor para este peso (`parseLoad` + `lbsToKg` de `unitConversions.js`). */
    private fun Weight.storedKg(): Double {
        val kg = if (unit == WeightUnit.Lbs) (value * LBS_TO_KG).toFixed(4) else value
        return kg.toFixed(2)
    }

    /**
     * `Number.prototype.toFixed` de JS: el valor binario exacto redondeado a la mitad hacia fuera (con
     * `BigDecimal.valueOf`, 1.005 daría 1.01; el servidor da 1.00). NaN e infinitos quedan igual.
     */
    private fun Double.toFixed(decimals: Int): Double =
        if (isFinite()) BigDecimal(this).setScale(decimals, RoundingMode.HALF_UP).toDouble() else this

    /** Libras por kilo y su inversa: los factores del API (`unitConversions.js`). */
    private const val KG_TO_LBS = 2.20462
    private const val LBS_TO_KG = 1.0 / KG_TO_LBS
}
