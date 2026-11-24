package com.hitbosss.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cálculos de la ficha (profile.md C3, B34, B35): total acumulado y reparto con la regla de Official (API·D3: en
 * powerlifting cuenta el mejor de peso muerto / sumo por kilos, con sus HitPoints), ejercicio estrella y ocultos fuera
 * de las cuentas.
 */
class ProfileStatsTest {

    private val kg = WeightUnit.Kg

    private fun best(exercise: ExerciseId, total: Double, hp: Double?, hitId: Int = exercise.ordinal + 1) =
        UserBest(requireNotNull(exercise.sport), exercise, hitId, Weight(total, kg), hp, position = 3, levelWeight = null, levelHitPoints = null)

    private val squat = best(ExerciseId.Squat, 152.5, 101.37)
    private val bench = best(ExerciseId.BenchPress, 105.0, 70.04)
    private val deadlift = best(ExerciseId.Deadlift, 190.0, 126.73)

    private fun ProfileTotals.of(sport: Sport) = disciplines.single { it.sport == sport }

    @Test
    fun `powerlifting sin sumo suma los tres y esta completo`() {
        val totals = ProfileStats.totals(listOf(squat, bench, deadlift), kg)

        assertEquals(Weight(447.5, kg), totals.weight)
        assertEquals(298.14, totals.hitPoints, 1e-9)
        assertEquals(3, totals.exerciseCount)
        val pl = totals.of(Sport.Powerlifting)
        assertEquals(listOf(ExerciseId.Squat, ExerciseId.BenchPress, ExerciseId.Deadlift), pl.exercises)
        assertTrue(pl.isComplete)
        assertEquals(100, pl.weightPercent)
        assertEquals(100, pl.hitPointsPercent)
        val cf = totals.of(Sport.Crossfit)
        assertEquals(Weight(0.0, kg), cf.weight)
        assertFalse(cf.isComplete)
        assertEquals(0, cf.weightPercent)
    }

    @Test
    fun `con sumo cuenta solo el mejor peso muerto por kilos, tambien en HitPoints`() {
        // El sumo pesa menos pero tiene más HitPoints: no cuenta en ninguna de las dos sumas (los mismos Hits, D3).
        val sumo = best(ExerciseId.SumoDeadlift, 180.0, 140.0)
        val totals = ProfileStats.totals(listOf(squat, bench, deadlift, sumo), kg)

        assertEquals(Weight(447.5, kg), totals.weight)
        assertEquals(298.14, totals.hitPoints, 1e-9)
        assertEquals(4, totals.exerciseCount) // «En 4 ejercicios»: todas las marcas
        assertEquals(listOf(ExerciseId.Squat, ExerciseId.BenchPress, ExerciseId.Deadlift), totals.of(Sport.Powerlifting).exercises)

        // Sumo más pesado: cuenta el sumo y no el convencional.
        val heavySumo = best(ExerciseId.SumoDeadlift, 200.0, 120.0)
        val withHeavySumo = ProfileStats.totals(listOf(squat, bench, deadlift, heavySumo), kg)
        assertEquals(Weight(457.5, kg), withHeavySumo.weight)
        assertEquals(291.41, withHeavySumo.hitPoints, 1e-9)
        assertEquals(listOf(ExerciseId.Squat, ExerciseId.BenchPress, ExerciseId.SumoDeadlift), withHeavySumo.of(Sport.Powerlifting).exercises)
        assertTrue(withHeavySumo.of(Sport.Powerlifting).isComplete)

        // Empate en kilos: cuenta el convencional.
        val tieSumo = best(ExerciseId.SumoDeadlift, 190.0, 150.0)
        assertEquals(
            listOf(ExerciseId.Squat, ExerciseId.BenchPress, ExerciseId.Deadlift),
            ProfileStats.totals(listOf(tieSumo, squat, bench, deadlift), kg).of(Sport.Powerlifting).exercises,
        )
    }

    @Test
    fun `solo sumo cuenta como peso muerto del total`() {
        val sumo = best(ExerciseId.SumoDeadlift, 180.0, 110.0)
        val pl = ProfileStats.totals(listOf(squat, bench, sumo), kg).of(Sport.Powerlifting)
        assertTrue(pl.isComplete)
        assertEquals(Weight(437.5, kg), pl.weight)
    }

    @Test
    fun `reparto entre disciplinas en kilos y en HitPoints redondeado a entero`() {
        val snatch = best(ExerciseId.Snatch, 90.0, 80.0)
        val clean = best(ExerciseId.Clean, 110.0, 95.0)
        val cleanAndJerk = best(ExerciseId.CleanAndJerk, 127.5, 112.0)
        val totals = ProfileStats.totals(listOf(squat, bench, deadlift, snatch, clean, cleanAndJerk), kg)

        assertEquals(Weight(775.0, kg), totals.weight)
        assertEquals(585.14, totals.hitPoints, 1e-9)
        // 447,5 / 775 = 57,7 % → 58; 327,5 / 775 = 42,3 % → 42
        assertEquals(58, totals.of(Sport.Powerlifting).weightPercent)
        assertEquals(42, totals.of(Sport.Crossfit).weightPercent)
        // 298,14 / 585,14 = 50,95 % → 51; 287 / 585,14 = 49,05 % → 49
        assertEquals(51, totals.of(Sport.Powerlifting).hitPointsPercent)
        assertEquals(49, totals.of(Sport.Crossfit).hitPointsPercent)
        assertEquals(listOf(Sport.Powerlifting, Sport.Crossfit), totals.disciplines.map { it.sport })
    }

    @Test
    fun `ejercicio estrella por kilos y por HitPoints, con el sumo incluido`() {
        val sumo = best(ExerciseId.SumoDeadlift, 180.0, 140.0)
        val totals = ProfileStats.totals(listOf(squat, bench, deadlift, sumo), kg)
        assertEquals(deadlift, totals.starByWeight)
        assertEquals(sumo, totals.starByHitPoints)
    }

    @Test
    fun `estrella con empate se queda con el primero del catalogo y sin HitPoints no cuenta para HP`() {
        val cleanAndJerk = best(ExerciseId.CleanAndJerk, 190.0, null)
        val totals = ProfileStats.totals(listOf(cleanAndJerk, deadlift), kg)
        assertEquals(deadlift, totals.starByWeight)
        assertEquals(deadlift, totals.starByHitPoints)
        assertEquals(126.73, totals.hitPoints, 1e-9) // el HP que falta suma 0
    }

    @Test
    fun `sin bests todo a cero y sin estrella`() {
        val totals = ProfileStats.totals(emptyList(), WeightUnit.Lbs)
        assertEquals(Weight(0.0, WeightUnit.Lbs), totals.weight)
        assertEquals(0.0, totals.hitPoints, 0.0)
        assertEquals(0, totals.exerciseCount)
        assertNull(totals.starByWeight)
        assertNull(totals.starByHitPoints)
        totals.disciplines.forEach {
            assertEquals(0, it.weightPercent)
            assertEquals(0, it.hitPointsPercent)
            assertFalse(it.isComplete)
            assertTrue(it.exercises.isEmpty())
        }
    }

    @Test
    fun `solo crossfit es el 100 por cien y powerlifting queda a cero`() {
        val snatch = best(ExerciseId.Snatch, 70.5, 60.25)
        val clean = best(ExerciseId.Clean, 100.0, 85.5)
        val totals = ProfileStats.totals(listOf(snatch, clean), kg)

        assertEquals(Weight(170.5, kg), totals.weight)
        assertEquals(145.75, totals.hitPoints, 1e-9)
        val cf = totals.of(Sport.Crossfit)
        assertEquals(100, cf.weightPercent)
        assertEquals(100, cf.hitPointsPercent)
        assertFalse(cf.isComplete) // falta Clean & Jerk: suma lo que hay, pero no compite en Official
        assertEquals(0, totals.of(Sport.Powerlifting).weightPercent)
        assertEquals(clean, totals.starByWeight)
    }

    @Test
    fun `la suma no arrastra errores de coma flotante`() {
        val a = best(ExerciseId.Snatch, 0.1, 0.1)
        val b = best(ExerciseId.Clean, 0.2, 0.2)
        val totals = ProfileStats.totals(listOf(a, b), kg)
        assertEquals(Weight(0.3, kg), totals.weight)
        assertEquals(0.3, totals.hitPoints, 0.0)
    }

    // Ocultos (B35)

    private fun hit(id: Int, sport: Sport, hidden: Boolean, status: HitRankStatus = HitRankStatus.Beaten) = HitSummary(
        hitId = id,
        sport = sport,
        exercise = ExerciseId.forSport(sport).first(),
        total = Weight(100.0, kg),
        hitPoints = 70.0,
        videoUrl = null,
        performedAt = 1_700_000_000,
        publishedAt = 1_700_000_100,
        status = status,
        position = null,
        isHidden = hidden,
    )

    @Test
    fun `los ocultos salen de la lista y se descuentan de los contadores`() {
        val list = listOf(
            hit(1, Sport.Powerlifting, hidden = false, status = HitRankStatus.Ranked),
            hit(2, Sport.Powerlifting, hidden = true),
            hit(3, Sport.Crossfit, hidden = false),
        )
        assertEquals(listOf(1, 3), ProfileStats.withoutHidden(list).map { it.hitId })

        val hidden = listOf(hit(2, Sport.Powerlifting, true), hit(4, Sport.Powerlifting, true), hit(5, Sport.Crossfit, true))
        assertEquals(3, ProfileStats.hiddenCount(hidden))
        assertEquals(2, ProfileStats.hiddenCount(hidden, Sport.Powerlifting))
        assertEquals(1, ProfileStats.hiddenCount(hidden, Sport.Crossfit))
        // Lo que no viene marcado como oculto no se cuenta.
        assertEquals(0, ProfileStats.hiddenCount(listOf(hit(6, Sport.Crossfit, hidden = false))))

        // «Superados · N Hits» y «{n} Hits» de la hoja: `total` del servidor menos los ocultos, nunca negativo.
        assertEquals(6, ProfileStats.visibleCount(total = 8, hidden = 2))
        assertEquals(0, ProfileStats.visibleCount(total = 1, hidden = 3))
    }
}
