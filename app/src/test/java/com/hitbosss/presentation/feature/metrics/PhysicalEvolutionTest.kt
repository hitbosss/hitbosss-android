package com.hitbosss.presentation.feature.metrics

import com.hitbosss.domain.model.BodyHistoryPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Agrupación de la evolución (H4, M4, MTF-10.2): períodos de calendario (semana de lunes a domingo, mes, semestre y año),
 * media de la última lectura de cada día, nº de registros, delta con el registro anterior y bordes.
 */
class PhysicalEvolutionTest {

    private val madrid = ZoneId.of("Europe/Madrid")

    private val noGoal = TrendRule.physical(GoalMetric.Weight, null)

    private fun at(y: Int, m: Int, d: Int, h: Int = 12, zone: ZoneId = madrid) =
        LocalDateTime.of(y, m, d, h, 0).atZone(zone).toEpochSecond()

    private fun readings(vararg points: Pair<Long, Double>, zone: ZoneId = madrid) =
        Evolution.readings(points.mapIndexed { i, (t, v) -> BodyHistoryPoint(i + 1L, v, t) }, zone)

    // Períodos

    @Test
    fun `la semana va de lunes a domingo`() {
        // 9 de junio de 2026 es martes.
        val week = EvolutionPeriod.containing(EvolutionRange.Week, LocalDate.of(2026, 6, 9))
        assertEquals(LocalDate.of(2026, 6, 8), week.start)
        assertEquals(LocalDate.of(2026, 6, 14), week.end)
        assertEquals(week, EvolutionPeriod.containing(EvolutionRange.Week, LocalDate.of(2026, 6, 14)))
        assertEquals(LocalDate.of(2026, 6, 15), EvolutionPeriod.containing(EvolutionRange.Week, LocalDate.of(2026, 6, 15)).start)
        assertEquals(LocalDate.of(2026, 6, 1), week.previous.start)
    }

    @Test
    fun `la semana que cruza el año`() {
        val week = EvolutionPeriod.containing(EvolutionRange.Week, LocalDate.of(2027, 1, 1))
        assertEquals(LocalDate.of(2026, 12, 28), week.start)
        assertEquals(LocalDate.of(2027, 1, 3), week.end)
    }

    @Test
    fun `mes natural, con febrero bisiesto`() {
        val june = EvolutionPeriod.containing(EvolutionRange.Month, LocalDate.of(2026, 6, 17))
        assertEquals(LocalDate.of(2026, 6, 1), june.start)
        assertEquals(LocalDate.of(2026, 6, 30), june.end)
        assertEquals(LocalDate.of(2028, 2, 29), EvolutionPeriod.containing(EvolutionRange.Month, LocalDate.of(2028, 2, 3)).end)
        assertEquals(LocalDate.of(2026, 5, 1), june.previous.start)
        assertEquals(LocalDate.of(2026, 7, 1), june.shift(1).start)
    }

    @Test
    fun `seis meses son los ultimos seis meses hasta el mes en curso`() {
        val half = EvolutionPeriod.containing(EvolutionRange.HalfYear, LocalDate.of(2026, 7, 15))
        assertEquals(LocalDate.of(2026, 2, 1), half.start)
        assertEquals(LocalDate.of(2026, 7, 31), half.end)
        // El primer y el último día del mes en curso dan el mismo período.
        assertEquals(half, EvolutionPeriod.containing(EvolutionRange.HalfYear, LocalDate.of(2026, 7, 1)))
        assertEquals(half, EvolutionPeriod.containing(EvolutionRange.HalfYear, LocalDate.of(2026, 7, 31)))
    }

    @Test
    fun `seis meses que cruzan de año`() {
        val half = EvolutionPeriod.containing(EvolutionRange.HalfYear, LocalDate.of(2026, 3, 10))
        assertEquals(LocalDate.of(2025, 10, 1), half.start)
        assertEquals(LocalDate.of(2026, 3, 31), half.end)
    }

    @Test
    fun `las flechas de seis meses se mueven de seis en seis`() {
        val half = EvolutionPeriod.containing(EvolutionRange.HalfYear, LocalDate.of(2026, 7, 15))
        assertEquals(LocalDate.of(2025, 8, 1), half.previous.start)
        assertEquals(LocalDate.of(2026, 1, 31), half.previous.end)
        assertEquals(half, half.previous.shift(1))
        assertEquals(LocalDate.of(2026, 8, 1), half.shift(1).start)
    }

    @Test
    fun `año natural`() {
        val year = EvolutionPeriod.containing(EvolutionRange.Year, LocalDate.of(2026, 6, 9))
        assertEquals(LocalDate.of(2026, 1, 1), year.start)
        assertEquals(LocalDate.of(2026, 12, 31), year.end)
        assertTrue(LocalDate.of(2026, 12, 31) in year)
        assertFalse(LocalDate.of(2027, 1, 1) in year)
    }

    // Días locales

    @Test
    fun `el dia de un registro es el de la zona del movil`() {
        // 23:30 UTC del domingo 14 = 01:30 del lunes 15 en Madrid: cuenta en la semana siguiente.
        val late = LocalDateTime.of(2026, 6, 14, 23, 30).toEpochSecond(ZoneOffset.UTC)
        val list = readings(late to 70.0)
        assertEquals(LocalDate.of(2026, 6, 15), list.single().date)
        val week = EvolutionPeriod.containing(EvolutionRange.Week, LocalDate.of(2026, 6, 9))
        assertEquals(0, Evolution.summary(list, week, noGoal).count)
    }

    @Test
    fun `los registros se ordenan por fecha y despues por id`() {
        val list = Evolution.readings(
            listOf(BodyHistoryPoint(5, 71.0, at(2026, 6, 10)), BodyHistoryPoint(3, 70.0, at(2026, 6, 10)), BodyHistoryPoint(1, 72.0, at(2026, 6, 9))),
            madrid,
        )
        assertEquals(listOf(1L, 3L, 5L), list.map { it.id })
    }

    @Test
    fun `un valor que no se puede convertir no se pinta`() {
        val list = Evolution.readings(listOf(BodyHistoryPoint(1, 13.0, at(2026, 6, 9))), madrid) { _, _ -> null }
        assertTrue(list.isEmpty())
    }

    // Semana (MTF-07.1)

    @Test
    fun `semana con la ultima lectura de cada dia`() {
        val list = readings(
            at(2026, 6, 8) to 72.6, // lunes
            at(2026, 6, 9, 8) to 71.0, // martes, primera
            at(2026, 6, 9, 20) to 70.6, // martes, última
            at(2026, 6, 11) to 70.6, // jueves
            at(2026, 6, 12) to 71.0, // viernes
        )
        val week = Evolution.summary(list, EvolutionPeriod.containing(EvolutionRange.Week, LocalDate.of(2026, 6, 12)), noGoal)
        assertEquals(5, week.count)
        // Media de 72,6 · 70,6 · 70,6 · 71,0 (sin la primera del martes).
        assertEquals((72.6 + 70.6 + 70.6 + 71.0) / 4, week.average!!, 1e-9)
        assertEquals(listOf(0f, 1 / 6f, 3 / 6f, 4 / 6f), week.points.map { it.x })
        assertEquals(listOf(72.6, 70.6, 70.6, 71.0), week.points.map { it.value })
    }

    @Test
    fun `semana sin datos`() {
        val list = readings(at(2026, 6, 1) to 72.0)
        val week = Evolution.summary(list, EvolutionPeriod.containing(EvolutionRange.Week, LocalDate.of(2026, 6, 9)), noGoal)
        assertNull(week.average)
        assertEquals(0, week.count)
        assertTrue(week.records.isEmpty())
        assertTrue(week.points.isEmpty())
    }

    @Test
    fun `sin ningun registro`() {
        val month = Evolution.summary(emptyList(), EvolutionPeriod.containing(EvolutionRange.Month, LocalDate.of(2026, 6, 9)), noGoal)
        assertEquals(EvolutionSummary(month.period, null, 0, emptyList(), emptyList()), month)
    }

    @Test
    fun `un solo dato`() {
        val list = readings(at(2026, 6, 30) to 70.4)
        val month = Evolution.summary(list, EvolutionPeriod.containing(EvolutionRange.Month, LocalDate.of(2026, 6, 30)), noGoal)
        assertEquals(70.4, month.average!!, 1e-9)
        assertEquals(1, month.count)
        assertNull(month.records.single().delta)
        assertEquals(listOf(EvolutionPoint(1f, 70.4)), month.points)
    }

    // Mes y registros (MTF-10.2)

    @Test
    fun `mes con registros del mas reciente al mas antiguo y su delta`() {
        val list = readings(
            at(2026, 5, 28) to 72.1, // fuera del mes: solo da el delta del primero de junio
            at(2026, 6, 10) to 71.4,
            at(2026, 6, 15) to 71.0,
            at(2026, 6, 20) to 70.8,
            at(2026, 6, 25) to 70.6,
            at(2026, 6, 30) to 70.4,
            at(2026, 7, 2) to 70.0, // fuera del mes
        )
        val june = Evolution.summary(list, EvolutionPeriod.containing(EvolutionRange.Month, LocalDate.of(2026, 6, 1)), noGoal)
        assertEquals(5, june.count)
        assertEquals(listOf(30, 25, 20, 15, 10), june.records.map { it.reading.date.dayOfMonth })
        assertEquals(listOf(-0.2, -0.2, -0.2, -0.4, -0.7), june.records.map { it.delta })
        assertEquals((71.4 + 71.0 + 70.8 + 70.6 + 70.4) / 5, june.average!!, 1e-9)
        // Día d de un mes de 30 días en (d − 1) / 29.
        assertEquals(listOf(9 / 29f, 14 / 29f, 19 / 29f, 24 / 29f, 1f), june.points.map { it.x })
    }

    @Test
    fun `el delta se calcula con las cifras que se pintan`() {
        // 70,24 se pinta 70,2 y 70,56 se pinta 70,6: −0,4 (MTF-11.4), no −0,32.
        val list = readings(at(2026, 6, 10) to 70.56, at(2026, 6, 12) to 70.24)
        val records = Evolution.summary(list, EvolutionPeriod.containing(EvolutionRange.Month, LocalDate.of(2026, 6, 1)), noGoal).records
        assertEquals(-0.4, records.first().delta!!, 1e-9)
    }

    @Test
    fun `dos registros el mismo dia cuentan los dos pero la media usa el ultimo`() {
        val list = readings(at(2026, 6, 10, 8) to 71.0, at(2026, 6, 10, 21) to 70.0)
        val june = Evolution.summary(list, EvolutionPeriod.containing(EvolutionRange.Month, LocalDate.of(2026, 6, 1)), noGoal)
        assertEquals(2, june.count)
        assertEquals(70.0, june.average!!, 1e-9)
        assertEquals(-1.0, june.records.first().delta!!, 1e-9)
        assertEquals(1, june.points.size)
    }

    // 6 meses y año

    @Test
    fun `seis meses con un punto por mes`() {
        val list = readings(
            at(2026, 1, 5) to 74.0,
            at(2026, 1, 20) to 73.0,
            at(2026, 3, 10) to 72.0,
            at(2026, 6, 30) to 70.4,
        )
        val half = Evolution.summary(list, EvolutionPeriod.containing(EvolutionRange.HalfYear, LocalDate.of(2026, 6, 30)), noGoal)
        assertEquals(4, half.count)
        assertEquals(listOf(0f, 2 / 5f, 1f), half.points.map { it.x })
        assertEquals(listOf(73.5, 72.0, 70.4), half.points.map { it.value })
        assertEquals((74.0 + 73.0 + 72.0 + 70.4) / 4, half.average!!, 1e-9)
    }

    @Test
    fun `año con un punto por mes`() {
        val list = readings(at(2025, 12, 31) to 75.0, at(2026, 1, 15) to 74.0, at(2026, 12, 1) to 70.0)
        val year = Evolution.summary(list, EvolutionPeriod.containing(EvolutionRange.Year, LocalDate.of(2026, 6, 9)), noGoal)
        assertEquals(2, year.count)
        assertEquals(listOf(0f, 1f), year.points.map { it.x })
        assertEquals(-1.0, year.records.last().delta!!, 1e-9)
    }

    // Grasa en % con el peso de cada día (B21)

    @Test
    fun `la grasa usa el peso de ese dia o el anterior y no inventa bajadas`() {
        val weights = listOf(
            BodyHistoryPoint(1, 80.0, at(2026, 6, 1)),
            BodyHistoryPoint(2, 75.0, at(2026, 6, 10)),
            BodyHistoryPoint(3, 70.0, at(2026, 6, 20)),
            BodyHistoryPoint(4, 65.0, at(2026, 6, 25, 20)), // el mismo día que la grasa, después: cuenta
        )
        // Un 20 % constante guardado en masa con el peso de cada momento.
        val fat = listOf(
            BodyHistoryPoint(10, 14.0, at(2026, 5, 30)), // antes de cualquier peso: el actual (70)
            BodyHistoryPoint(11, 16.0, at(2026, 6, 2)),
            BodyHistoryPoint(12, 15.0, at(2026, 6, 12)),
            BodyHistoryPoint(13, 14.0, at(2026, 6, 22)),
            BodyHistoryPoint(14, 13.0, at(2026, 6, 25, 8)),
        )
        val list = Evolution.fatReadings(fat, weights, currentWeight = 70.0, zone = madrid)
        list.forEach { assertEquals(20.0, it.value, 1e-9) }
        val june = Evolution.summary(list, EvolutionPeriod.containing(EvolutionRange.Month, LocalDate.of(2026, 6, 1)), noGoal)
        assertEquals(20.0, june.average!!, 1e-9)
        assertEquals(listOf(0.0, 0.0, 0.0, 0.0), june.records.map { it.delta })
        june.points.forEach { assertEquals(20.0, it.value, 1e-9) }
        // Con el peso actual para todo, saldría una bajada falsa de 22,9 % a 20 %.
        val naive = Evolution.readings(fat, madrid) { mass, _ -> mass / 70.0 * 100 }
        assertTrue(naive[1].value > 22.8)
    }

    @Test
    fun `sin historial de peso la grasa usa el peso actual`() {
        val list = Evolution.fatReadings(listOf(BodyHistoryPoint(1, 16.0, at(2026, 6, 2))), emptyList(), 80.0, madrid)
        assertEquals(20.0, list.single().value, 1e-9)
        assertTrue(Evolution.fatReadings(listOf(BodyHistoryPoint(1, 16.0, at(2026, 6, 2))), emptyList(), null, madrid).isEmpty())
    }

    @Test
    fun `peso y musculo se pintan tal cual`() {
        val muscle = listOf(BodyHistoryPoint(1, 38.9, at(2026, 6, 2)))
        assertEquals(38.9, Evolution.readingsOf(GoalMetric.Muscle, muscle, emptyList(), 70.0, madrid).single().value, 1e-9)
    }

    // Tarjeta (M4)

    @Test
    fun `tarjeta con semana actual, pasada y lo que ha cambiado`() {
        val list = readings(
            at(2026, 6, 2) to 70.0,
            at(2026, 6, 4) to 70.2,
            at(2026, 6, 8) to 70.4,
            at(2026, 6, 9) to 69.6,
        )
        val card = EvolutionCardModel.of(list, EvolutionRange.Week, LocalDate.of(2026, 6, 10), noGoal)
        assertEquals(70.0, card.current.average!!, 1e-9)
        assertEquals(70.1, card.previous.average!!, 1e-9)
        assertEquals(-0.1, card.change!!, 1e-9)
    }

    @Test
    fun `tarjeta sin semana pasada no da cambio`() {
        val card = EvolutionCardModel.of(readings(at(2026, 6, 9) to 70.0), EvolutionRange.Week, LocalDate.of(2026, 6, 10), noGoal)
        assertNull(card.previous.average)
        assertNull(card.change)
    }

    @Test
    fun `tarjeta del mes compara con el mes anterior`() {
        val list = readings(at(2026, 5, 20) to 71.0, at(2026, 6, 3) to 71.5)
        val card = EvolutionCardModel.of(list, EvolutionRange.Month, LocalDate.of(2026, 6, 10), noGoal)
        assertEquals(0.5, card.change!!, 1e-9)
        assertEquals(LocalDate.of(2026, 5, 1), card.previous.period.start)
    }

    @Test
    fun `sin cambio es cero`() {
        assertEquals(0.0, Evolution.change(70.04, 69.96)!!, 1e-9)
    }
}
