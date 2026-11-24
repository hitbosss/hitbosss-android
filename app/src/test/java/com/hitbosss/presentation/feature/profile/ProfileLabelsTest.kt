package com.hitbosss.presentation.feature.profile

import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Height
import com.hitbosss.domain.model.HeightUnit
import com.hitbosss.domain.model.ProfileStats
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbDiscipline
import com.hitbosss.presentation.designsystem.components.HbDisciplineShare
import com.hitbosss.presentation.designsystem.components.HbStatsUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

/** Cifras de la ficha ya formateadas (C1, C3, C4, «Formato de números»): KG/HP, sin marcas, imperial, nulos. */
class ProfileLabelsTest {

    private val es = Locale("es")

    @Test
    fun `la ficha en KG suma con la regla Official y la estrella es la de más kilos`() {
        val stats = ProfileFixtures.data().totals.toStatsUi(ProfileStatsMode.Weight, es, hitPointsSymbol = "HP")

        assertEquals(HbStatsUnit.KG, stats.unit)
        assertEquals("952,5", stats.total)
        assertEquals(7, stats.exercisesCount)
        assertEquals(listOf(HbDisciplineShare(HbDiscipline.PowerHit, 66), HbDisciplineShare(HbDiscipline.CrossHit, 34)), stats.shares)
        assertEquals(ExerciseId.Deadlift, stats.starExercise)
        assertEquals("262,5 kg", stats.starValue)
    }

    @Test
    fun `la ficha en HP suma los HitPoints de los mismos Hits`() {
        val stats = ProfileFixtures.data().totals.toStatsUi(ProfileStatsMode.HitPoints, es, hitPointsSymbol = "HP")

        assertEquals(HbStatsUnit.HP, stats.unit)
        assertEquals("7.630", stats.total)
        assertEquals(listOf(HbDisciplineShare(HbDiscipline.PowerHit, 66), HbDisciplineShare(HbDiscipline.CrossHit, 34)), stats.shares)
        assertEquals(ExerciseId.Deadlift, stats.starExercise)
        assertEquals("1.980 HP", stats.starValue)
    }

    @Test
    fun `sin marcas la ficha va a cero sin estrella`() {
        val totals = ProfileStats.totals(emptyList(), WeightUnit.Kg)

        listOf(ProfileStatsMode.Weight, ProfileStatsMode.HitPoints).forEach { mode ->
            val stats = totals.toStatsUi(mode, es, hitPointsSymbol = "HP")
            assertEquals("0", stats.total)
            assertEquals(0, stats.exercisesCount)
            assertEquals(listOf(0, 0), stats.shares.map { it.percent })
            assertNull(stats.starExercise)
            assertNull(stats.starValue)
        }
    }

    @Test
    fun `en libras la ficha usa LBS`() {
        val lbs = listOf(ProfileFixtures.best(ExerciseId.Squat, 474.0, 1740.0, 9, WeightUnit.Lbs))
        val stats = ProfileStats.totals(lbs, WeightUnit.Lbs).toStatsUi(ProfileStatsMode.Weight, es, hitPointsSymbol = "HP")

        assertEquals(HbStatsUnit.LBS, stats.unit)
        assertEquals("474 lbs", stats.starValue)
    }

    @Test
    fun `mejores marcas lista el catálogo por disciplina con subtotales, RK y guiones`() {
        val user = ProfileFixtures.user(bests = ProfileFixtures.bests.filterNot { it.exercise == ExerciseId.Clean })
        val data = ProfileFixtures.data(user, positions = mapOf(Sport.Powerlifting to 3, Sport.Crossfit to null))

        val rows = bestMarkRows(data, es)

        assertEquals(
            listOf(
                BestMarkRowUi(Sport.Powerlifting, null, "625", "5.030", "3"),
                BestMarkRowUi(Sport.Powerlifting, ExerciseId.Squat, "215", "1.740", "9"),
                BestMarkRowUi(Sport.Powerlifting, ExerciseId.BenchPress, "147,5", "1.310", "9"),
                BestMarkRowUi(Sport.Powerlifting, ExerciseId.Deadlift, "262,5", "1.980", "2"),
                BestMarkRowUi(Sport.Powerlifting, ExerciseId.SumoDeadlift, "250", "1.760", "5"),
                // CrossHIT incompleta (sin Clean): suma lo que tiene y no tiene RK de disciplina.
                BestMarkRowUi(Sport.Crossfit, null, "207,5", "1.720", null),
                BestMarkRowUi(Sport.Crossfit, ExerciseId.Snatch, "92,5", "780", "48"),
                BestMarkRowUi(Sport.Crossfit, ExerciseId.Clean, null, null, null),
                BestMarkRowUi(Sport.Crossfit, ExerciseId.CleanAndJerk, "115", "940", "41"),
            ),
            rows,
        )
    }

    @Test
    fun `una disciplina sin marcas va con guiones`() {
        val user = ProfileFixtures.user(bests = emptyList())
        val rows = bestMarkRows(ProfileFixtures.data(user, positions = emptyMap()), es)

        assertEquals(9, rows.size)
        rows.forEach { row ->
            assertNull(row.weight)
            assertNull(row.hitPoints)
            assertNull(row.position)
        }
    }

    @Test
    fun `peso y altura de la cabecera`() {
        assertEquals("92,4", profileWeightValue(Weight(92.4, WeightUnit.Kg), es))
        assertNull(profileWeightValue(null, es))
        assertEquals("1,83", profileHeightValue(Height(183, HeightUnit.Cm), es))
        assertEquals("5'11\"", profileHeightValue(Height(71, HeightUnit.Ft), es))
        assertNull(profileHeightValue(null, es))
    }
}
