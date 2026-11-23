package com.hitbosss.presentation.feature.ranking

import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.LevelRange
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.RankingWindow
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.feature.ranking.RankingListItem.FreeLevel
import com.hitbosss.presentation.feature.ranking.RankingListItem.LevelHeader
import com.hitbosss.presentation.feature.ranking.RankingListItem.Row
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lista del ranking con franjas de nivel (ranking.md RNK-04.5, RNK-05, RNK-01.4; B37, B47, B18): franjas solo con un
 * género elegido, rangos de la tabla local en kg, lbs y HitPoints, niveles libres que se saben y tramos del contenedor.
 */
class RankingListEntriesTest {

    private val squat = RankingQuery(Sport.Powerlifting, ExerciseId.Squat)
    private val women = squat.copy(gender = Gender.Female)
    private val men = squat.copy(gender = Gender.Male)

    private fun row(
        position: Int,
        level: Level?,
        kg: Double = 100.0,
        unit: WeightUnit = WeightUnit.Kg,
        hpLevel: Level? = level,
        hp: Double = 80.0,
    ) = RankingRow(
        position = position,
        user = UserRef("u$position", "USER_$position", null, "ES"),
        total = Weight(kg, unit),
        hitPoints = hp,
        levelWeight = level,
        levelHitPoints = hpLevel,
        hitId = position,
        hits = emptyList(),
    )

    private fun window(rows: List<RankingRow>, start: Int = 0, total: Int = start + rows.size) =
        RankingWindow(rows, start = start, end = start + rows.size, total = total, limit = 50, me = null)

    private fun items(window: RankingWindow, query: RankingQuery) = rankingListEntries(window, query).map { it.item }

    @Test
    fun `con genero ambos solo hay filas en un contenedor`() {
        val entries = rankingListEntries(window(listOf(row(1, Level.Elite), row(2, Level.Beginner))), squat)

        assertEquals(listOf(Row(0, row(1, Level.Elite)), Row(1, row(2, Level.Beginner))), entries.map { it.item })
        assertEquals(listOf(true to false, false to true), entries.map { it.first to it.last })
        assertTrue(entries.none { it.dashed })
    }

    @Test
    fun `con mujer cada nivel lleva su franja con el rango de la tabla en kg`() {
        val rows = listOf(row(1, Level.Elite, 137.5), row(2, Level.Elite, 132.5), row(3, Level.Advanced, 95.0))
        val result = items(window(rows, total = 3), women)

        assertEquals(
            listOf(
                LevelHeader(LevelRange(Level.Elite, 120, null), RankingRangeUnit.Kg, "u1"),
                Row(0, rows[0]),
                Row(1, rows[1]),
                LevelHeader(LevelRange(Level.Advanced, 90, 119), RankingRangeUnit.Kg, "u3"),
                Row(2, rows[2]),
                // La última página está cargada: los niveles de debajo están libres (RNK-01.4).
                FreeLevel(LevelRange(Level.Intermediate, 60, 89), RankingRangeUnit.Kg),
                FreeLevel(LevelRange(Level.Noob, 35, 59), RankingRangeUnit.Kg),
                FreeLevel(LevelRange(Level.Beginner, null, 34), RankingRangeUnit.Kg),
            ),
            result,
        )
    }

    @Test
    fun `en libras los rangos van convertidos`() {
        val rows = listOf(row(1, Level.Elite, 400.0, WeightUnit.Lbs))
        val header = items(window(rows, total = 10), men).first() as LevelHeader

        assertEquals(RankingRangeUnit.Lbs, header.unit)
        // Sentadilla hombre: Élite desde 170 kg = por encima de floor(169 × 2,20462) = 372 lbs.
        assertEquals(LevelRange(Level.Elite, 373, null), header.range)
    }

    @Test
    fun `por hitpoints la franja usa el nivel y los rangos de hitpoints`() {
        val rows = listOf(row(1, level = Level.Elite, hpLevel = Level.Intermediate, hp = 90.0))
        val header = items(window(rows, total = 10), men.copy(order = RankingOrder.HitPoints)).last { it is LevelHeader }

        // Sentadilla hombre por HitPoints: 55 / 75 / 95 / 110. Por encima de la primera fila, libres.
        assertEquals(LevelHeader(LevelRange(Level.Intermediate, 76, 95), RankingRangeUnit.HitPoints, "u1"), header)
    }

    @Test
    fun `un unico hit con los niveles de encima libres como en el caso limite`() {
        val eli = row(1, Level.Beginner, 55.0)
        val entries = rankingListEntries(window(listOf(eli)), men)

        assertEquals(
            listOf(
                FreeLevel(LevelRange(Level.Elite, 170, null), RankingRangeUnit.Kg),
                FreeLevel(LevelRange(Level.Advanced, 140, 169), RankingRangeUnit.Kg),
                FreeLevel(LevelRange(Level.Intermediate, 100, 139), RankingRangeUnit.Kg),
                FreeLevel(LevelRange(Level.Noob, 60, 99), RankingRangeUnit.Kg),
                LevelHeader(LevelRange(Level.Beginner, null, 59), RankingRangeUnit.Kg, "u1"),
                Row(0, eli),
            ),
            entries.map { it.item },
        )
        // Dos contenedores: el discontinuo de los libres y el de las filas.
        assertEquals(listOf(true, true, true, true, false, false), entries.map { it.dashed })
        assertEquals(listOf(true, false, false, false, true, false), entries.map { it.first })
        assertEquals(listOf(false, false, false, true, false, true), entries.map { it.last })
    }

    @Test
    fun `sin la primera pagina no se sabe si los niveles de encima estan libres`() {
        val rows = listOf(row(51, Level.Intermediate), row(52, Level.Noob))
        val result = items(window(rows, start = 50, total = 200), men)

        assertEquals(
            listOf(
                LevelHeader(LevelRange(Level.Intermediate, 100, 139), RankingRangeUnit.Kg, "u51"),
                Row(0, rows[0]),
                LevelHeader(LevelRange(Level.Noob, 60, 99), RankingRangeUnit.Kg, "u52"),
                Row(1, rows[1]),
            ),
            result,
        )
    }

    @Test
    fun `un nivel sin filas entre dos cargados esta libre`() {
        val rows = listOf(row(1, Level.Elite), row(2, Level.Intermediate))
        val result = items(window(rows, total = 100), men)

        assertEquals(FreeLevel(LevelRange(Level.Advanced, 140, 169), RankingRangeUnit.Kg), result[2])
        assertEquals(LevelHeader(LevelRange(Level.Intermediate, 100, 139), RankingRangeUnit.Kg, "u2"), result[3])
    }

    @Test
    fun `con niveles no monotonos cada nivel libre sale una sola vez`() {
        val rows = listOf(row(1, Level.Elite), row(2, Level.Intermediate), row(3, Level.Elite), row(4, Level.Intermediate))
        val free = items(window(rows, total = 100), men).filterIsInstance<FreeLevel>().map { it.range.level }

        assertEquals(free.distinct(), free)
    }

    @Test
    fun `con filtro de nivel solo cuentan como libres los niveles elegidos`() {
        val rows = listOf(row(1, Level.Intermediate))
        val result = items(window(rows), men.copy(levels = setOf(Level.Advanced, Level.Intermediate)))

        assertEquals(
            listOf(
                FreeLevel(LevelRange(Level.Advanced, 140, 169), RankingRangeUnit.Kg),
                LevelHeader(LevelRange(Level.Intermediate, 100, 139), RankingRangeUnit.Kg, "u1"),
                Row(0, rows[0]),
            ),
            result,
        )
    }

    @Test
    fun `sin nivel del servidor se calcula con la tabla`() {
        val rows = listOf(row(1, level = null, kg = 150.0))
        val header = items(window(rows, total = 5), men).first { it is LevelHeader }

        assertEquals(LevelHeader(LevelRange(Level.Advanced, 140, 169), RankingRangeUnit.Kg, "u1"), header)
    }
}
