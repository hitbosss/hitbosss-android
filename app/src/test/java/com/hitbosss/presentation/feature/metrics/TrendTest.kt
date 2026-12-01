package com.hitbosss.presentation.feature.metrics

import com.hitbosss.domain.model.BodyHistoryPoint
import com.hitbosss.domain.model.StrengthMark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Color de las tendencias (F15.42, metrics-physical.md P11, metrics-strength.md P27): verde si el cambio acerca al
 * objetivo activo, gris si aleja o no cambia; sin objetivo, peso y grasa bajar = verde, músculo y fuerza subir = verde.
 * Nunca rojo. Tarjeta y lista con la misma regla.
 */
class TrendTest {

    private val good = TrendTone.Good
    private val neutral = TrendTone.Neutral

    // Sin objetivo: lo que es bueno por métrica.

    @Test
    fun `sin objetivo, peso y grasa bajar es verde y subir gris`() {
        listOf(GoalMetric.Weight, GoalMetric.Fat).forEach { metric ->
            val rule = TrendRule.physical(metric, goal = null)
            assertEquals(metric.name, good, rule.tone(change = -0.4, current = 70.0))
            assertEquals(metric.name, neutral, rule.tone(change = 0.4, current = 70.0))
        }
    }

    @Test
    fun `sin objetivo, musculo subir es verde y bajar gris`() {
        val rule = TrendRule.physical(GoalMetric.Muscle, goal = null)
        assertEquals(good, rule.tone(change = 0.3, current = 38.0))
        assertEquals(neutral, rule.tone(change = -0.3, current = 38.0))
    }

    @Test
    fun `sin objetivo, fuerza subir es verde y bajar gris`() {
        val rule = TrendRule.strength(goal = null)
        assertEquals(good, rule.tone(change = 5.0, current = 125.0))
        assertEquals(neutral, rule.tone(change = -5.0, current = 120.0))
    }

    @Test
    fun `sin cambio es gris, con y sin objetivo`() {
        GoalMetric.entries.forEach { metric ->
            assertEquals(neutral, TrendRule.physical(metric, goal = null).tone(change = 0.0, current = 70.0))
            assertEquals(neutral, TrendRule.physical(metric, goal = 75.0).tone(change = 0.0, current = 70.0))
        }
        assertEquals(neutral, TrendRule.strength(goal = 140.0).tone(change = 0.0, current = 120.0))
    }

    // Con objetivo: lo que acerca a él.

    @Test
    fun `con objetivo de subir peso, subir es verde y bajar gris`() {
        val rule = TrendRule.physical(GoalMetric.Weight, goal = 75.0)
        assertEquals(good, rule.tone(change = 0.5, current = 70.5))
        assertEquals(neutral, rule.tone(change = -0.5, current = 69.5))
    }

    @Test
    fun `con objetivo de bajar grasa, bajar es verde y subir gris`() {
        val rule = TrendRule.physical(GoalMetric.Fat, goal = 15.0)
        assertEquals(good, rule.tone(change = -1.0, current = 20.0))
        assertEquals(neutral, rule.tone(change = 1.0, current = 22.0))
    }

    @Test
    fun `con objetivo de bajar musculo, bajar es verde y subir gris`() {
        val rule = TrendRule.physical(GoalMetric.Muscle, goal = 35.0)
        assertEquals(good, rule.tone(change = -0.5, current = 38.0))
        assertEquals(neutral, rule.tone(change = 0.5, current = 38.5))
    }

    @Test
    fun `con objetivo de fuerza por debajo de la marca, bajar acerca y es verde`() {
        val rule = TrendRule.strength(goal = 100.0)
        assertEquals(good, rule.tone(change = -10.0, current = 110.0))
        assertEquals(neutral, rule.tone(change = 10.0, current = 120.0))
    }

    @Test
    fun `pasarse del objetivo a la misma distancia no acerca`() {
        // De 74 a 76 con objetivo 75: sigue a 1.
        assertEquals(neutral, TrendRule.physical(GoalMetric.Weight, goal = 75.0).tone(change = 2.0, current = 76.0))
        // De 74 a 75,5: queda a 0,5, más cerca.
        assertEquals(good, TrendRule.physical(GoalMetric.Weight, goal = 75.0).tone(change = 1.5, current = 75.5))
    }

    // Tarjeta y lista con la misma regla.

    private val madrid = ZoneId.of("Europe/Madrid")

    private fun at(m: Int, d: Int) = LocalDateTime.of(2026, m, d, 12, 0).atZone(madrid).toEpochSecond()

    private fun readings(vararg points: Pair<Long, Double>) =
        Evolution.readings(points.mapIndexed { i, (t, v) -> BodyHistoryPoint(i + 1L, v, t) }, madrid)

    @Test
    fun `la tarjeta de fisico pinta la tendencia con la regla`() {
        val list = readings(at(6, 2) to 70.0, at(6, 9) to 70.6)
        val today = LocalDate.of(2026, 6, 10)
        val gaining = EvolutionCardModel.of(list, EvolutionRange.Week, today, TrendRule.physical(GoalMetric.Weight, 75.0))
        assertEquals(good, gaining.trend)
        val noGoal = EvolutionCardModel.of(list, EvolutionRange.Week, today, TrendRule.physical(GoalMetric.Weight, null))
        assertEquals(neutral, noGoal.trend)
        val single = EvolutionCardModel.of(readings(at(6, 9) to 70.0), EvolutionRange.Week, today, TrendRule.physical(GoalMetric.Weight, null))
        assertNull(single.trend)
    }

    @Test
    fun `la lista de fisico pinta cada delta con la regla`() {
        val list = readings(at(6, 2) to 70.0, at(6, 3) to 70.6, at(6, 4) to 70.2)
        val month = EvolutionPeriod.containing(EvolutionRange.Month, LocalDate.of(2026, 6, 1))
        val records = Evolution.summary(list, month, TrendRule.physical(GoalMetric.Weight, 75.0)).records
        // Del más reciente al más antiguo: −0,4 (aleja de 75), +0,6 (acerca), el primero sin delta.
        assertEquals(listOf(neutral, good, null), records.map { it.tone })
        val noGoal = Evolution.summary(list, month, TrendRule.physical(GoalMetric.Weight, null)).records
        assertEquals(listOf(good, neutral, null), noGoal.map { it.tone })
    }

    private fun mark(m: Int, d: Int, kg: Double, id: Long) =
        StrengthMark(weightKg = kg, performedAt = at(m, d), isHit = false, trainingId = id, hitId = null)

    @Test
    fun `fuerza, tarjeta y lista con la misma regla`() {
        val marks = listOf(mark(6, 2, 120.0, 1), mark(6, 9, 115.0, 2))
        val today = LocalDate.of(2026, 6, 10)
        assertEquals(neutral, StrengthEvolutionModel.of(marks, StrengthRange.Week, today, madrid, TrendRule.strength(null)).trend)
        assertEquals(good, StrengthEvolutionModel.of(marks, StrengthRange.Week, today, madrid, TrendRule.strength(100.0)).trend)
        val month = EvolutionPeriod.containing(EvolutionRange.Month, LocalDate.of(2026, 6, 1))
        val records = StrengthEvolution.summary(marks, month, madrid, TrendRule.strength(null)).records
        assertEquals(listOf(neutral, null), records.map { it.tone })
        val toward = StrengthEvolution.summary(marks, month, madrid, TrendRule.strength(100.0)).records
        assertEquals(listOf(good, null), toward.map { it.tone })
    }
}
