package com.hitbosss.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tabla de niveles local (B18): paridad con `getLevels.js` del API, clasificación, lbs y rangos. */
class LevelTableTest {

    /**
     * Copia literal de `hitbosss-api/src/utils/helpers/getLevels.js` (EXERCISE_LEVELS y OFFICIAL_LEVELS, sin cambios
     * desde 3df0afc, 2026-09-01). Si el API cambia los umbrales, se pega aquí el bloque nuevo y el test dice qué falta.
     */
    private val apiSource = """
const EXERCISE_LEVELS = {
    squat: {
        male:   { kg: [59, 99, 139, 169],   wilks: [55, 75, 95, 110] },
        female: { kg: [34, 59, 89, 119],    wilks: [40, 65, 90, 110] }
    },
    bench_press: {
        male:   { kg: [49, 79, 109, 129],   wilks: [45, 65, 85, 100] },
        female: { kg: [24, 39, 59, 79],     wilks: [35, 55, 75, 95] }
    },
    deadlift: {
        male:   { kg: [69, 119, 159, 189],  wilks: [60, 85, 105, 120] },
        female: { kg: [39, 69, 99, 129],    wilks: [45, 70, 95, 115] }
    },
    sumo_deadlift: {
        male:   { kg: [79, 129, 169, 199],  wilks: [65, 90, 110, 125] },
        female: { kg: [44, 74, 104, 134],   wilks: [45, 72, 98, 118] }
    },
    snatch: {
        male:   { kg: [39, 59, 79, 99],     wilks: [30, 45, 60, 71] },
        female: { kg: [24, 39, 54, 69],     wilks: [26, 40, 56, 70] }
    },
    clean: {
        male:   { kg: [44, 74, 104, 129],   wilks: [35, 50, 70, 85] },
        female: { kg: [24, 44, 64, 79],     wilks: [28, 49, 64, 85] }
    },
    clean_and_jerk: {
        male:   { kg: [49, 79, 109, 139],   wilks: [40, 56, 75, 92] },
        female: { kg: [29, 49, 69, 89],     wilks: [34, 54, 74, 94] }
    }
}

// Thresholds for the official ranking (sum of the 3 lifts)
const OFFICIAL_LEVELS = {
    powerlifting: {
        male:   { kg: [229, 339, 409, 489], wilks: [139, 209, 269, 319] },
        female: { kg: [99, 169, 249, 329],  wilks: [119, 189, 259, 319] }
    },
    crossfit: {
        male:   { kg: [129, 209, 289, 359], wilks: [109, 159, 209, 259] },
        female: { kg: [79, 139, 199, 249],  wilks: [99, 149, 199, 239] }
    }
}
"""

    private data class ApiLevels(val kg: List<Int>, val wilks: List<Int>)

    /** Bloques `nombre: { male: { kg, wilks }, female: { kg, wilks } }` de una sección del fichero. */
    private fun parse(section: String): Map<String, Map<Gender, ApiLevels>> {
        val list = """\[([^\]]*)\]"""
        val block = Regex(
            """(\w+):\s*\{\s*male:\s*\{\s*kg:\s*$list,\s*wilks:\s*$list\s*\},\s*female:\s*\{\s*kg:\s*$list,\s*wilks:\s*$list\s*\}\s*\}""",
        )
        fun ints(csv: String) = csv.split(',').map { it.trim().toInt() }
        return block.findAll(section).associate { m ->
            val g = m.groupValues
            g[1] to mapOf(
                Gender.Male to ApiLevels(ints(g[2]), ints(g[3])),
                Gender.Female to ApiLevels(ints(g[4]), ints(g[5])),
            )
        }
    }

    private val apiExercises = parse(apiSource.substringBefore("OFFICIAL_LEVELS"))
    private val apiOfficial = parse(apiSource.substringAfter("OFFICIAL_LEVELS"))

    /** Nombre de BBDD del API → ejercicio de la app. */
    private val dbNames = mapOf(
        "squat" to ExerciseId.Squat,
        "bench_press" to ExerciseId.BenchPress,
        "deadlift" to ExerciseId.Deadlift,
        "sumo_deadlift" to ExerciseId.SumoDeadlift,
        "snatch" to ExerciseId.Snatch,
        "clean" to ExerciseId.Clean,
        "clean_and_jerk" to ExerciseId.CleanAndJerk,
    )

    /** Cada (deporte, ejercicio) con sus umbrales del API: los 7 ejercicios y `official` de cada deporte. */
    private val cases: List<Triple<Sport, ExerciseId, Map<Gender, ApiLevels>>> =
        apiExercises.map { (name, levels) ->
            val exercise = dbNames.getValue(name)
            Triple(exercise.sport!!, exercise, levels)
        } + apiOfficial.map { (sport, levels) -> Triple(Sport.fromApi(sport)!!, ExerciseId.Official, levels) }

    private fun LevelThresholds.asList() = listOf(beginnerMax, noobMax, intermediateMax, advancedMax)

    private val ascending = listOf(Level.Beginner, Level.Noob, Level.Intermediate, Level.Advanced, Level.Elite)

    @Test
    fun `la copia del API trae todos los ejercicios y los dos deportes`() {
        assertEquals(dbNames.keys, apiExercises.keys)
        assertEquals(Sport.entries.map { it.apiName }.toSet(), apiOfficial.keys)
        assertEquals(ExerciseId.entries.filter { it.sport != null }.toSet(), cases.map { it.second }.filter { it != ExerciseId.Official }.toSet())
    }

    @Test
    fun `los umbrales coinciden con los del API en cada ejercicio, género y orden`() {
        for ((sport, exercise, byGender) in cases) {
            for ((gender, api) in byGender) {
                val where = "$sport $exercise $gender"
                assertEquals("kg $where", api.kg, LevelTable.thresholds(sport, exercise, gender, RankingOrder.Kg).asList())
                assertEquals("HP $where", api.wilks, LevelTable.thresholds(sport, exercise, gender, RankingOrder.HitPoints).asList())
            }
        }
    }

    @Test
    fun `cada umbral es el último valor de su nivel, como classify`() {
        for ((sport, exercise, byGender) in cases) for (gender in byGender.keys) for (order in RankingOrder.entries) {
            val t = LevelTable.thresholds(sport, exercise, gender, order)
            val where = "$sport $exercise $gender $order"
            assertEquals(where, Level.Beginner, t.levelOf(0.0))
            t.asList().forEachIndexed { i, max ->
                assertEquals("$where ≤ $max", ascending[i], t.levelOf(max.toDouble()))
                assertEquals("$where > $max", ascending[i + 1], t.levelOf(max + 0.01))
            }
            assertEquals(where, Level.Elite, t.levelOf(10_000.0))
        }
    }

    @Test
    fun `en un ejercicio el deporte no cuenta y en official sí`() {
        val squat = LevelTable.thresholds(Sport.Powerlifting, ExerciseId.Squat, Gender.Male, RankingOrder.Kg)
        assertEquals(squat, LevelTable.thresholds(Sport.Crossfit, ExerciseId.Squat, Gender.Male, RankingOrder.Kg))
        assertEquals(
            listOf(229, 339, 409, 489),
            LevelTable.thresholds(Sport.Powerlifting, ExerciseId.Official, Gender.Male, RankingOrder.Kg).asList(),
        )
        assertEquals(
            listOf(99, 149, 199, 239),
            LevelTable.thresholds(Sport.Crossfit, ExerciseId.Official, Gender.Female, RankingOrder.HitPoints).asList(),
        )
    }

    @Test
    fun `levelFor en kg redondea a 2 decimales como el servidor`() {
        fun level(kg: Double, gender: Gender = Gender.Male) =
            LevelTable.levelFor(Weight(kg, WeightUnit.Kg), Sport.Powerlifting, ExerciseId.Squat, gender)
        assertEquals(Level.Beginner, level(59.0))
        assertEquals(Level.Beginner, level(59.004))
        assertEquals(Level.Noob, level(59.006))
        assertEquals(Level.Advanced, level(152.5)) // ejemplo getHit.200.published
        assertEquals(Level.Elite, level(180.0)) // upload.md P4: 180 kg de sentadilla = Élite por peso
        assertEquals(Level.Advanced, level(119.0, Gender.Female))
        assertEquals(Level.Elite, level(120.0, Gender.Female))
    }

    @Test
    fun `levelFor en lbs pasa a kg como el servidor`() {
        // Valores sacados de parseLoad + getLevels del API (unit = imperial).
        fun level(lbs: Double) = LevelTable.levelFor(Weight(lbs, WeightUnit.Lbs), Sport.Powerlifting, ExerciseId.Squat, Gender.Male)
        assertEquals(Level.Beginner, level(130.0)) // 58,97 kg
        assertEquals(Level.Beginner, level(130.08)) // 59,0043 → 59,00 kg
        assertEquals(Level.Noob, level(130.09)) // 59,01 kg
        assertEquals(Level.Noob, level(131.0))
        assertEquals(Level.Advanced, level(372.0)) // 168,74 kg
        assertEquals(Level.Elite, level(373.0)) // 169,19 kg
    }

    @Test
    fun `rangos en kg de sentadilla como el Figma`() {
        assertEquals(
            listOf(
                LevelRange(Level.Elite, 170, null),
                LevelRange(Level.Advanced, 140, 169),
                LevelRange(Level.Intermediate, 100, 139),
                LevelRange(Level.Noob, 60, 99),
                LevelRange(Level.Beginner, null, 59),
            ),
            LevelTable.ranges(Sport.Powerlifting, ExerciseId.Squat, Gender.Male, RankingOrder.Kg, WeightUnit.Kg),
        )
        assertEquals(
            listOf(
                LevelRange(Level.Elite, 120, null),
                LevelRange(Level.Advanced, 90, 119),
                LevelRange(Level.Intermediate, 60, 89),
                LevelRange(Level.Noob, 35, 59),
                LevelRange(Level.Beginner, null, 34),
            ),
            LevelTable.ranges(Sport.Powerlifting, ExerciseId.Squat, Gender.Female, RankingOrder.Kg, WeightUnit.Kg),
        )
    }

    @Test
    fun `rangos en lbs con libras enteras`() {
        assertEquals(
            listOf(
                LevelRange(Level.Elite, 373, null),
                LevelRange(Level.Advanced, 307, 372),
                LevelRange(Level.Intermediate, 219, 306),
                LevelRange(Level.Noob, 131, 218),
                LevelRange(Level.Beginner, null, 130),
            ),
            LevelTable.ranges(Sport.Powerlifting, ExerciseId.Squat, Gender.Male, RankingOrder.Kg, WeightUnit.Lbs),
        )
    }

    @Test
    fun `en lbs cada peso entero cae en el rango de su nivel en toda la tabla`() {
        for ((sport, exercise, byGender) in cases) for (gender in byGender.keys) {
            val ranges = LevelTable.ranges(sport, exercise, gender, RankingOrder.Kg, WeightUnit.Lbs)
            for (r in ranges) {
                val where = "$sport $exercise $gender ${r.level}"
                r.max?.let { assertEquals(where, r.level, LevelTable.levelFor(Weight(it.toDouble(), WeightUnit.Lbs), sport, exercise, gender)) }
                r.min?.let { assertEquals(where, r.level, LevelTable.levelFor(Weight(it.toDouble(), WeightUnit.Lbs), sport, exercise, gender)) }
            }
            ranges.zipWithNext().forEach { (upper, lower) -> assertEquals(lower.max!! + 1, upper.min) }
        }
    }

    @Test
    fun `rangos en HitPoints sin conversión de unidad`() {
        val expected = listOf(
            LevelRange(Level.Elite, 111, null),
            LevelRange(Level.Advanced, 96, 110),
            LevelRange(Level.Intermediate, 76, 95),
            LevelRange(Level.Noob, 56, 75),
            LevelRange(Level.Beginner, null, 55),
        )
        assertEquals(expected, LevelTable.ranges(Sport.Powerlifting, ExerciseId.Squat, Gender.Male, RankingOrder.HitPoints, WeightUnit.Kg))
        assertEquals(expected, LevelTable.ranges(Sport.Powerlifting, ExerciseId.Squat, Gender.Male, RankingOrder.HitPoints, WeightUnit.Lbs))
    }
}
