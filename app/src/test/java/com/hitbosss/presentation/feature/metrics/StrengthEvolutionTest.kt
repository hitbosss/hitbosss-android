package com.hitbosss.presentation.feature.metrics

import com.hitbosss.domain.model.StrengthMark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

/** Agrupación del detalle de Fuerza (MTS-17.1, H10): filas, variación, mejor marca, recuento y puntos de la gráfica. */
class StrengthEvolutionTest {

    private val zone = ZoneOffset.UTC

    private fun mark(date: LocalDate, kg: Double, id: Long? = null, hit: Int? = null, hour: Int = 12) = StrengthMark(
        weightKg = kg,
        performedAt = date.atStartOfDay(zone).toEpochSecond() + hour * 3600L,
        isHit = hit != null,
        trainingId = id,
        hitId = hit,
    )

    private fun day(m: Int, d: Int) = LocalDate.of(2026, m, d)

    /** F21: 165 (10 jun), 170, 172,5, 175 y 180 (30 jun), con un 160 de mayo antes. */
    private val june = listOf(
        mark(day(5, 28), 160.0, id = 1),
        mark(day(6, 10), 165.0, id = 2),
        mark(day(6, 15), 170.0, id = 3),
        mark(day(6, 20), 172.5, id = 4),
        mark(day(6, 25), 175.0, id = 5),
        mark(day(6, 30), 180.0, id = 6),
    )

    @Test
    fun `mes con las filas de la mas reciente a la mas antigua y la variacion con la anterior aunque sea de otro mes`() {
        val summary = StrengthEvolution.summary(june.shuffled(), EvolutionPeriod.containing(EvolutionRange.Month, day(6, 30)), zone, TrendRule.strength(null))

        assertEquals(listOf(180.0, 175.0, 172.5, 170.0, 165.0), summary.records.map { it.mark.weightKg })
        assertEquals(listOf(5.0, 2.5, 2.5, 5.0, 5.0), summary.records.map { it.delta })
        assertEquals(180.0, summary.best)
        assertEquals(5, summary.count)
        assertEquals(day(6, 30), summary.records.first().date)
    }

    @Test
    fun `la primera marca de todas no tiene variacion y una bajada es negativa`() {
        val marks = listOf(mark(day(6, 1), 100.0, id = 1), mark(day(6, 2), 97.5, id = 2))
        val summary = StrengthEvolution.summary(marks, EvolutionPeriod.containing(EvolutionRange.Week, day(6, 2)), zone, TrendRule.strength(null))

        assertEquals(listOf(-2.5, null), summary.records.map { it.delta })
    }

    @Test
    fun `los hits cuentan como registros y en el empate del dia el punto es del hit`() {
        val marks = listOf(
            mark(day(6, 8), 120.0, id = 1, hour = 9),
            mark(day(6, 8), 120.0, hit = 7, hour = 18),
            mark(day(6, 9), 118.0, id = 2),
        )
        val summary = StrengthEvolution.summary(marks, EvolutionPeriod.containing(EvolutionRange.Week, day(6, 8)), zone, TrendRule.strength(null))

        assertEquals(3, summary.count)
        assertEquals(2, summary.points.size)
        assertTrue(summary.points.first().isHit)
        assertEquals(0f, summary.points.first().x)
        assertEquals(1f / 6, summary.points[1].x)
        assertEquals("h7", summary.records[1].key)
        assertEquals("t2", summary.records[0].key)
    }

    @Test
    fun `seis meses y año pintan la mejor marca de cada mes`() {
        val year = StrengthEvolution.summary(june, EvolutionPeriod.containing(EvolutionRange.Year, day(6, 30)), zone, TrendRule.strength(null))
        assertEquals(listOf(160.0, 180.0), year.points.map { it.value })
        assertEquals(listOf(4f / 11, 5f / 11), year.points.map { it.x })

        val half = StrengthEvolution.summary(june, EvolutionPeriod.containing(EvolutionRange.HalfYear, day(6, 30)), zone, TrendRule.strength(null))
        assertEquals(listOf(4f / 5, 1f), half.points.map { it.x })
        assertEquals(6, half.count)
    }

    @Test
    fun `periodo sin marcas`() {
        val summary = StrengthEvolution.summary(june, EvolutionPeriod.containing(EvolutionRange.Month, day(3, 1)), zone, TrendRule.strength(null))

        assertNull(summary.best)
        assertEquals(0, summary.count)
        assertTrue(summary.records.isEmpty() && summary.points.isEmpty())
    }
}
