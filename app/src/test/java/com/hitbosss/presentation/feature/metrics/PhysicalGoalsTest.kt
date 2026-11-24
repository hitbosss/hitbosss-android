package com.hitbosss.presentation.feature.metrics

import com.hitbosss.domain.model.GoalHistoryEntry
import com.hitbosss.domain.model.MeasureSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Objetivos de Físico (M3, H7): progreso calculado en la app, dirección (subir/bajar) a partir del `reached` del servidor
 * o por la regla por defecto, la grasa en % (B21), el campo de la hoja y las fechas del historial.
 */
class PhysicalGoalsTest {

    private val data = PhysicalData(MeasureSystem.Metric, height = 178.0, weight = 70.0, fatMass = 13.02, muscle = 38.9)

    // Dirección

    @Test
    fun `por debajo del objetivo y sin alcanzar es subir`() {
        assertEquals(GoalDirection.Up, GoalProgress.direction(GoalMetric.Weight, 70.0, 75.0, reached = false))
    }

    @Test
    fun `por encima del objetivo y sin alcanzar es bajar`() {
        assertEquals(GoalDirection.Down, GoalProgress.direction(GoalMetric.Weight, 80.0, 75.0, reached = false))
    }

    @Test
    fun `alcanzado por debajo es bajar y alcanzado por encima es subir`() {
        assertEquals(GoalDirection.Down, GoalProgress.direction(GoalMetric.Muscle, 40.0, 42.0, reached = true))
        assertEquals(GoalDirection.Up, GoalProgress.direction(GoalMetric.Fat, 16.0, 15.0, reached = true))
    }

    @Test
    fun `sin reached la regla por defecto sube peso y musculo y baja grasa`() {
        assertEquals(GoalDirection.Up, GoalProgress.direction(GoalMetric.Weight, 80.0, 75.0, reached = null))
        assertEquals(GoalDirection.Up, GoalProgress.direction(GoalMetric.Muscle, 30.0, 42.0, reached = null))
        assertEquals(GoalDirection.Down, GoalProgress.direction(GoalMetric.Fat, 10.0, 15.0, reached = null))
        assertEquals(GoalDirection.Up, GoalProgress.direction(GoalMetric.Weight, null, 75.0, reached = false))
    }

    // Progreso

    @Test
    fun `subir es actual entre objetivo y faltan la diferencia`() {
        val progress = GoalProgress.of(GoalMetric.Weight, ActiveGoal(75.0, reached = false), data)
        assertEquals(70.0, progress.current)
        assertEquals(75.0, progress.target)
        assertEquals(93, progress.percent)
        assertEquals(5.0, progress.remaining!!, 1e-9)
        assertFalse(progress.reached)
    }

    @Test
    fun `bajar la grasa es objetivo entre actual, en porcentaje`() {
        // 18,6 % de 70 kg = 13,02 kg; objetivo 15 % = 10,5 kg (el API guarda la masa).
        val progress = GoalProgress.of(GoalMetric.Fat, ActiveGoal(10.5, reached = false), data)
        assertEquals(18.6, progress.current!!, 1e-9)
        assertEquals(15.0, progress.target!!, 1e-9)
        assertEquals(81, progress.percent)
        assertEquals(3.6, progress.remaining!!, 1e-9)
    }

    @Test
    fun `musculo del Figma`() {
        val progress = GoalProgress.of(GoalMetric.Muscle, ActiveGoal(42.0, reached = false), data)
        assertEquals(38.9 / 42.0, progress.progress.toDouble(), 1e-6)
        assertEquals(3.1, progress.remaining!!, 1e-9)
    }

    @Test
    fun `perder peso por encima del objetivo progresa como bajar`() {
        val heavy = data.copy(weight = 80.0)
        val progress = GoalProgress.of(GoalMetric.Weight, ActiveGoal(72.0, reached = false), heavy)
        assertEquals(90, progress.percent)
        assertEquals(8.0, progress.remaining!!, 1e-9)
    }

    @Test
    fun `alcanzado es 100 y sin te faltan`() {
        val progress = GoalProgress.of(GoalMetric.Weight, ActiveGoal(68.0, reached = true), data)
        assertEquals(1f, progress.progress)
        assertEquals(100, progress.percent)
        assertNull(progress.remaining)
        assertTrue(progress.reached)
    }

    @Test
    fun `igual al objetivo esta alcanzado`() {
        val progress = GoalProgress.of(GoalMetric.Weight, ActiveGoal(70.0, reached = null), data)
        assertTrue(progress.reached)
        assertEquals(100, progress.percent)
        assertNull(progress.remaining)
    }

    @Test
    fun `sin valor actual no hay progreso ni te faltan`() {
        val progress = GoalProgress.of(GoalMetric.Muscle, ActiveGoal(42.0, reached = null), data.copy(muscle = null))
        assertNull(progress.current)
        assertEquals(42.0, progress.target)
        assertEquals(0, progress.percent)
        assertNull(progress.remaining)
    }

    @Test
    fun `grasa sin peso no tiene cifras`() {
        val progress = GoalProgress.of(GoalMetric.Fat, ActiveGoal(10.5, reached = false), data.copy(weight = null))
        assertNull(progress.current)
        assertNull(progress.target)
        assertEquals(0, progress.percent)
    }

    @Test
    fun `te faltan cuadra con las cifras redondeadas`() {
        val progress = GoalProgress.of(GoalMetric.Weight, ActiveGoal(75.04, reached = false), data.copy(weight = 70.06))
        assertEquals(4.9, progress.remaining!!, 1e-9)
    }

    @Test
    fun `imperial usa los valores tal cual`() {
        val lbs = PhysicalData(MeasureSystem.Imperial, weight = 154.0)
        val progress = GoalProgress.of(GoalMetric.Weight, ActiveGoal(165.0, reached = false), lbs)
        assertEquals(93, progress.percent)
        assertEquals(11.0, progress.remaining!!, 1e-9)
    }

    // Campo de la hoja

    @Test
    fun `el objetivo de peso y musculo va tal cual dentro de los limites`() {
        assertEquals(75.0, GoalForm.target(GoalMetric.Weight, "75", data))
        assertEquals(42.5, GoalForm.target(GoalMetric.Muscle, "42,5", data))
        assertNull(GoalForm.target(GoalMetric.Weight, "30", data))
        assertNull(GoalForm.target(GoalMetric.Weight, "", data))
        assertNull(GoalForm.target(GoalMetric.Muscle, "4", data))
    }

    @Test
    fun `el objetivo de grasa se escribe en porcentaje y se manda en masa`() {
        assertEquals(10.5, GoalForm.target(GoalMetric.Fat, "15", data)!!, 1e-9)
        assertNull(GoalForm.target(GoalMetric.Fat, "75", data))
        assertNull(GoalForm.target(GoalMetric.Fat, "15", data.copy(weight = null)))
    }

    @Test
    fun `el objetivo imperial usa los limites en libras`() {
        val lbs = PhysicalData(MeasureSystem.Imperial, weight = 154.0)
        assertEquals(165.0, GoalForm.target(GoalMetric.Weight, "165", lbs))
        assertNull(GoalForm.target(GoalMetric.Weight, "60", lbs))
    }

    // Fechas

    @Test
    fun `fechas del historial en curso y archivado`() {
        val zone: ZoneId = ZoneOffset.UTC
        fun seconds(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atStartOfDay(zone).toEpochSecond()
        val active = GoalHistoryEntry(1, 75.0, seconds(2026, 3, 1), null, null)
        val archived = GoalHistoryEntry(2, 72.0, seconds(2025, 11, 1), seconds(2026, 2, 15), true)
        assertEquals("01/03/26" to null, GoalDates.of(active, zone))
        assertEquals("01/11/25" to "15/02/26", GoalDates.of(archived, zone))
    }
}
