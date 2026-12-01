package com.hitbosss.presentation.feature.metrics

import com.hitbosss.domain.model.MetricGoal
import com.hitbosss.domain.model.StrengthMark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Cálculos de Fuerza (MTS-15.1): top % (B33), rival, progreso del objetivo y la tarjeta «Evolución» (mejor marca por día,
 * semana actual/pasada y variación).
 */
class StrengthDataTest {

    private val zone: ZoneId = ZoneOffset.UTC

    /** Miércoles 10 jun 2026: semana del lunes 8 al domingo 14; la anterior, del 1 al 7. */
    private val today = LocalDate.of(2026, 6, 10)

    private val noGoal = TrendRule.strength(null)

    private fun mark(date: LocalDate, weight: Double, hit: Boolean = false, hour: Int = 12) =
        StrengthMark(weight, date.atStartOfDay(zone).toEpochSecond() + hour * 3600L, hit)

    @Test
    fun `top percent redondea hacia arriba`() {
        assertEquals(8, StrengthRanking.topPercent(23, 300))
        assertEquals(47, StrengthRanking.topPercent(140, 300))
    }

    @Test
    fun `el numero 1 es el 1 por ciento y nunca 0`() {
        assertEquals(1, StrengthRanking.topPercent(1, 300))
        assertEquals(2, StrengthRanking.topPercent(1, 50))
    }

    @Test
    fun `con un solo competidor el top es 100`() {
        assertEquals(100, StrengthRanking.topPercent(1, 1))
    }

    @Test
    fun `sin total o sin posicion no hay top`() {
        assertNull(StrengthRanking.topPercent(1, 0))
        assertNull(StrengthRanking.topPercent(0, 10))
    }

    @Test
    fun `sin fila propia no hay top ni rival`() {
        val ranking = StrengthRanking(me = null, total = 300, rival = null)
        assertNull(ranking.topPercent)
        assertNull(ranking.gap)
    }

    @Test
    fun `rival inexistente siendo el numero 1`() {
        val ranking = StrengthRanking(me = StrengthFixtures.row(1, "yo", 140.0), total = 300, rival = null)
        assertEquals(1, ranking.topPercent)
        assertNull(ranking.gap)
    }

    @Test
    fun `con los mismos kilos el rival va delante sin ventaja y la frase no sale`() {
        val ranking = StrengthRanking(StrengthFixtures.row(23, "yo", 125.0), 300, StrengthFixtures.row(22, "rival", 125.0))
        assertNull(ranking.gap)
        assertEquals(22, ranking.rival?.position)
    }

    @Test
    fun `ventaja del rival`() {
        val ranking = StrengthRanking(StrengthFixtures.row(23, "yo", 125.0), 300, StrengthFixtures.row(22, "rival", 127.0))
        assertEquals(2.0, ranking.gap!!, 1e-9)
        assertEquals(8, ranking.topPercent)
    }

    @Test
    fun `progreso del objetivo del Figma`() {
        val progress = StrengthGoalProgress.of(MetricGoal("strength", targetValue = 135.0, currentValue = 125.0))
        assertEquals(93, progress.percent)
        assertEquals(10.0, progress.remaining!!, 1e-9)
        assertEquals(125f / 135f, progress.progress, 1e-6f)
        assertEquals(89, StrengthGoalProgress(125.0, 140.0).percent)
    }

    @Test
    fun `objetivo alcanzado es 100 sin te faltan`() {
        val progress = StrengthGoalProgress(150.0, 140.0)
        assertEquals(100, progress.percent)
        assertEquals(1f, progress.progress)
        assertNull(progress.remaining)
    }

    @Test
    fun `mejor marca por dia y el hit gana el empate`() {
        val days = StrengthEvolutionModel.bestPerDay(
            listOf(
                mark(today, 120.0, hour = 9),
                mark(today, 122.5, hour = 10),
                mark(today, 122.5, hit = true, hour = 18),
                mark(today.minusDays(1), 118.0, hit = true),
                mark(today.minusDays(1), 119.0),
            ),
            zone,
        )
        assertEquals(listOf(StrengthDay(today.minusDays(1), 119.0, false), StrengthDay(today, 122.5, true)), days)
    }

    @Test
    fun `semana actual y pasada son la mejor marca de cada semana`() {
        val monday = LocalDate.of(2026, 6, 8)
        val marks = listOf(
            mark(monday, 120.0),
            mark(monday.plusDays(1), 118.0),
            mark(monday.plusDays(2), 125.0, hit = true),
            mark(monday.minusDays(7), 122.5),
            mark(monday.minusDays(3), 121.0),
            mark(monday.minusDays(14), 130.0),
        )
        val model = StrengthEvolutionModel.of(marks, StrengthRange.Week, today, zone, noGoal)
        assertEquals(monday, model.current.period.start)
        assertEquals(125.0, model.current.best!!, 1e-9)
        assertEquals(122.5, model.previous.best!!, 1e-9)
        assertEquals(2.5, model.change!!, 1e-9)
        assertEquals(listOf(0f, 1 / 6f, 2 / 6f), model.current.points.map { it.x })
        assertEquals(listOf(false, false, true), model.current.points.map { it.isHit })
    }

    @Test
    fun `variacion negativa`() {
        val monday = LocalDate.of(2026, 6, 8)
        val model = StrengthEvolutionModel.of(listOf(mark(monday, 120.0), mark(monday.minusDays(2), 125.0)), StrengthRange.Week, today, zone, noGoal)
        assertEquals(-5.0, model.change!!, 1e-9)
    }

    @Test
    fun `sin semana pasada no hay variacion`() {
        val model = StrengthEvolutionModel.of(listOf(mark(today, 120.0)), StrengthRange.Week, today, zone, noGoal)
        assertEquals(120.0, model.current.best!!, 1e-9)
        assertNull(model.previous.best)
        assertNull(model.change)
    }

    @Test
    fun `sin marcas esta semana no hay variacion`() {
        val model = StrengthEvolutionModel.of(listOf(mark(today.minusDays(7), 120.0)), StrengthRange.Week, today, zone, noGoal)
        assertNull(model.current.best)
        assertTrue(model.current.points.isEmpty())
        assertNull(model.change)
    }

    @Test
    fun `mes natural y el anterior`() {
        val marks = listOf(mark(LocalDate.of(2026, 6, 1), 120.0), mark(LocalDate.of(2026, 6, 30), 126.0), mark(LocalDate.of(2026, 5, 20), 121.0))
        val model = StrengthEvolutionModel.of(marks, StrengthRange.Month, today, zone, noGoal)
        assertEquals(LocalDate.of(2026, 6, 1), model.current.period.start)
        assertEquals(listOf(0f, 1f), model.current.points.map { it.x })
        assertEquals(126.0, model.current.best!!, 1e-9)
        assertEquals(121.0, model.previous.best!!, 1e-9)
        assertEquals(5.0, model.change!!, 1e-9)
        assertFalse(model.current.points.any { it.isHit })
    }
}
