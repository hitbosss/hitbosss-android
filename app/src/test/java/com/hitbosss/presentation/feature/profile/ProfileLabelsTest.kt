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
import java.time.ZoneOffset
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
        // CrossHIT sin total completo: el API no la trae en `officialPositions`.
        val user = ProfileFixtures.user(
            bests = ProfileFixtures.bests.filterNot { it.exercise == ExerciseId.Clean },
            officialPositions = mapOf(Sport.Powerlifting to 3),
        )
        val data = ProfileFixtures.data(user)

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
        val user = ProfileFixtures.user(bests = emptyList(), officialPositions = emptyMap())
        val rows = bestMarkRows(ProfileFixtures.data(user), es)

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

    // Pestaña Hits (C5)

    @Test
    fun `la fecha de una miniatura lleva dos cifras de día, el mes corto sin punto y el año`() {
        assertEquals("28 jul 2026", hitDate(1_785_240_000, es, ZoneOffset.UTC))
        assertEquals("04 ago 2026", hitDate(1_785_844_800, es, ZoneOffset.UTC))
        assertEquals("02 Jun 2026", hitDate(1_780_401_600, Locale.ENGLISH, ZoneOffset.UTC))
    }

    @Test
    fun `el peso de una miniatura va con la unidad en mayúsculas y sin ceros`() {
        assertEquals("215 KG", hitWeightLabel(Weight(215.0, WeightUnit.Kg), es))
        assertEquals("147,5 KG", hitWeightLabel(Weight(147.5, WeightUnit.Kg), es))
        assertEquals("325,25 LBS", hitWeightLabel(Weight(325.25, WeightUnit.Lbs), es))
    }

    @Test
    fun `el sumo tiene nombre corto y el resto el de siempre`() {
        assertEquals(com.hitbosss.R.string.profile_hits_exercise_sumo_short, ExerciseId.SumoDeadlift.shortExerciseName())
        assertEquals(ExerciseId.Squat.exerciseName(), ExerciseId.Squat.shortExerciseName())
    }

    // Pestaña Progreso (C6)

    @Test
    fun `el progreso suma las mejoras y escala las barras a la mayor marca por 1,1 en decenas`() {
        val ui = progressUi(ProfileFixtures.progressItems.reversed(), es)

        // 77,5 + 25 + 75 + 57,5 + 27,5 + 32,5 + 20
        assertEquals("315", ui.totalImprovement)
        assertEquals(WeightUnit.Kg, ui.unit)
        assertEquals(ExerciseId.entries.filter { it != ExerciseId.Official }, ui.rows.map { it.exercise })
        val squat = ui.rows.first()
        assertEquals(Weight(77.5, WeightUnit.Kg), squat.improvement)
        assertEquals(Weight(150.0, WeightUnit.Kg), squat.start)
        assertEquals(Weight(227.5, WeightUnit.Kg), squat.today)
        // Escala: 270 × 1,1 = 297 → 300.
        assertEquals(0.5f, squat.startFraction, 0.001f)
        assertEquals(227.5f / 300f, squat.currentFraction, 0.001f)
        assertEquals(0.9f, ui.rows.first { it.exercise == ExerciseId.Deadlift }.currentFraction, 0.001f)
    }

    @Test
    fun `sin mejora la barra no tiene rojo y la mejora es 0`() {
        val ui = progressUi(listOf(ProfileFixtures.progress(ExerciseId.Snatch, 80.0, 80.0)), es)

        assertEquals("0", ui.totalImprovement)
        assertEquals(Weight(0.0, WeightUnit.Kg), ui.rows.single().improvement)
        assertEquals(ui.rows.single().startFraction, ui.rows.single().currentFraction, 0f)
    }

    @Test
    fun `sin marcas no hay filas ni división por cero`() {
        val ui = progressUi(emptyList(), es)

        assertEquals("0", ui.totalImprovement)
        assertEquals(emptyList<ProgressRowUi>(), ui.rows)
    }

    // Cromo (C8, PRF-03).

    @Test
    fun `el PNG del cromo se llama hitbosss-cromo-usuario con sus mayusculas`() {
        assertEquals("hitbosss-cromo-marcos_vidal.png", profileCardFileName("marcos_vidal"))
        assertEquals("hitbosss-cromo-Marcos_Vidal.82.png", profileCardFileName("Marcos_Vidal.82"))
        // Un nombre antiguo con un carácter que no vale en un fichero: ese carácter pasa a «_».
        assertEquals("hitbosss-cromo-a_b_c.png", profileCardFileName("a/b:c"))
    }

    @Test
    fun `el enlace del cromo es el del API con tu id`() {
        assertEquals(
            "http://10.0.2.2:3001/api/deeplink/profile/uid-marcos",
            ProfileCardUiState(username = "Marcos_Vidal", userId = "uid-marcos").link,
        )
        assertNull(ProfileCardUiState(username = "Marcos_Vidal").link)
        assertNull(ProfileCardUiState().link)
    }

    @Test
    fun `la estrella del cromo es la de mas peso en la unidad de las marcas`() {
        val star = ProfileFixtures.data().totals.cardStar(es)
        assertEquals(ProfileCardStar(ExerciseId.Deadlift, "262,5", WeightUnit.Kg), star)

        val lbs = ProfileStats.totals(listOf(ProfileFixtures.best(ExerciseId.Squat, 474.0, null, 1, WeightUnit.Lbs)), WeightUnit.Lbs)
        assertEquals(ProfileCardStar(ExerciseId.Squat, "474", WeightUnit.Lbs), lbs.cardStar(es))
    }

    @Test
    fun `sin Hits el cromo no tiene estrella`() {
        assertNull(ProfileStats.totals(emptyList(), WeightUnit.Kg).cardStar(es))
    }
}
