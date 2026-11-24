package com.hitbosss.presentation.designsystem.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** Escala del eje Y de `HbLineChart` (metrics-physical.md M4, metrics-strength.md «Gráfica de fuerza»). */
class HbChartScaleTest {

    private fun HbChartScale.assertContains(values: List<Double>, goal: Double?) {
        (values + listOfNotNull(goal)).forEach { v -> assertTrue("$v fuera de $ticks", v in min..max) }
    }

    private fun HbChartScale.assertRoundStep() {
        // 1 · 2 · 5 × 10ⁿ desde 0,1.
        val round = (if (step < 1) step * 10 else generateSequence(step) { it / 10 }.first { it < 10 }) in TENS
        assertTrue("paso no redondo: $step", round)
        ticks.forEach { assertEquals("marca $it no múltiplo de $step", 0.0, Math.IEEEremainder(it, step), 1e-9) }
    }

    // El Figma pinta 60–80 de 5 en 5, pero M4 dice que ese eje es mock: con la serie 1 · 2 · 5 los datos del ejemplo
    // (70,6–72,6 y objetivo 75) salen 68–76 de 2 en 2 y ocupan el 55 % del alto, no el 22 % (decisión de la revisión).
    @Test
    fun `peso del Figma (M4) da 68-76 de 2 en 2`() {
        val values = listOf(72.6, 70.6, 70.6, 71.0)
        val scale = HbChartScale.of(values, goal = 75.0)!!
        assertEquals(listOf(68.0, 70.0, 72.0, 74.0, 76.0), scale.ticks)
    }

    @Test
    fun `detalle de peso del Figma (MTF-10_2) da 68-76`() {
        val values = listOf(72.6, 72.2, 71.4, 71.0, 70.8, 70.6, 70.4)
        assertEquals(listOf(68.0, 70.0, 72.0, 74.0, 76.0), HbChartScale.of(values, goal = 75.0)!!.ticks)
    }

    @Test
    fun `fuerza del Figma con 4 marcas da 110-140 de 10 en 10`() {
        val values = listOf(120.0, 118.0, 122.5, 124.5, 121.0, 125.0)
        val scale = HbChartScale.of(values, goal = 135.0, tickCount = 4)!!
        assertEquals(listOf(110.0, 120.0, 130.0, 140.0), scale.ticks)
    }

    @Test
    fun `5 marcas con paso redondo que contienen datos y objetivo`() {
        val cases = listOf(
            listOf(18.6, 18.2, 17.9) to 15.0,
            listOf(33.4, 33.9) to null,
            listOf(81.2, 79.9, 80.4) to 70.0,
            listOf(152.5, 160.0, 157.5) to 180.0,
            listOf(3.2, 7.9) to 12.0,
            listOf(0.0, 2.0) to null,
        )
        cases.forEach { (values, goal) ->
            val scale = HbChartScale.of(values, goal)!!
            assertEquals(5, scale.ticks.size)
            scale.assertRoundStep()
            scale.assertContains(values, goal)
        }
    }

    @Test
    fun `el paso es el más fino que cabe`() {
        // 18,6 → 15: con paso 1 caben (15–19).
        assertEquals(listOf(15.0, 16.0, 17.0, 18.0, 19.0), HbChartScale.of(listOf(18.6, 18.2), goal = 15.0)!!.ticks)
    }

    @Test
    fun `fuerza 100-145 va de 20 en 20 y 100-131 con 4 marcas tambien`() {
        HbChartScale.of(listOf(100.0, 145.0), goal = null)!!.apply {
            assertEquals(20.0, step, 0.0)
            assertEquals(listOf(80.0, 100.0, 120.0, 140.0, 160.0), ticks)
        }
        HbChartScale.of(listOf(100.0, 131.0), goal = null, tickCount = 4)!!.apply {
            assertEquals(20.0, step, 0.0)
            assertEquals(listOf(80.0, 100.0, 120.0, 140.0), ticks)
        }
    }

    @Test
    fun `variacion pequena usa pasos por debajo de 1`() {
        HbChartScale.of(listOf(18.2, 18.6), goal = null)!!.apply {
            assertEquals(0.1, step, 0.0)
            assertEquals(listOf(18.2, 18.3, 18.4, 18.5, 18.6), ticks)
            assertEquals(listOf("18,2", "18,3", "18,4", "18,5", "18,6"), ticks.map { HbChartScale.label(it, ES) })
            assertEquals("18.2", HbChartScale.label(ticks.first(), EN))
        }
        HbChartScale.of(listOf(70.6, 70.9, 70.8), goal = null)!!.apply {
            assertEquals(0.1, step, 0.0)
            assertContains(listOf(70.6, 70.9), null)
        }
        HbChartScale.of(listOf(70.2, 71.0), goal = null)!!.apply {
            assertEquals(0.2, step, 0.0)
            assertEquals(listOf(70.2, 70.4, 70.6, 70.8, 71.0), ticks)
            assertEquals("70,4", HbChartScale.label(ticks[1], ES))
        }
        HbChartScale.of(listOf(2.2, 3.5), goal = null)!!.apply {
            assertEquals(0.5, step, 0.0)
            assertEquals(listOf("2", "2,5", "3", "3,5", "4"), ticks.map { HbChartScale.label(it, ES) })
        }
    }

    @Test
    fun `los datos ocupan al menos el 40 por ciento del alto en rangos tipicos`() {
        val cases = listOf(
            Triple(listOf(18.2, 18.6), null, 5),
            Triple(listOf(70.6, 70.9), null, 5),
            Triple(listOf(70.2, 71.4), null, 5),
            Triple(listOf(17.9, 18.6), 15.0, 5),
            Triple(listOf(2.0, 3.5), null, 5),
            Triple(listOf(60.0, 72.0), 75.0, 5),
            // Franja que antes caía en el salto de 1 a 5 (4–5 de rango con 5 marcas, 3–3,5 con 4).
            Triple(listOf(70.6, 72.6), 75.0, 5),
            Triple(listOf(80.0, 84.5), null, 5),
            Triple(listOf(17.0, 21.8), null, 5),
            Triple(listOf(100.0, 103.5), null, 4),
            Triple(listOf(40.0, 48.0), null, 5),
            Triple(listOf(100.0, 145.0), null, 5),
            Triple(listOf(100.0, 131.0), null, 4),
            Triple(listOf(118.0, 125.0), 135.0, 4),
            Triple(listOf(150.0, 210.0), null, 5),
            Triple(listOf(140.0, 182.5), 200.0, 5),
            Triple(listOf(200.0, 260.0), null, 5),
            Triple(listOf(315.0, 405.0), 450.0, 5),
            Triple(listOf(1180.0, 1500.0), null, 5),
        )
        cases.forEach { (values, goal, ticks) ->
            val scale = HbChartScale.of(values, goal, ticks)!!
            val all = values + listOfNotNull(goal)
            val used = (all.max() - all.min()) / (scale.max - scale.min)
            assertTrue("$values/$goal usa ${"%.0f".format(used * 100)} % de ${scale.ticks}", used >= 0.4)
            scale.assertContains(values, goal)
        }
    }

    @Test
    fun `un solo punto queda centrado con paso 1`() {
        val scale = HbChartScale.of(listOf(70.4), goal = null)!!
        assertEquals(listOf(68.0, 69.0, 70.0, 71.0, 72.0), scale.ticks)
    }

    @Test
    fun `todos iguales quedan en la marca central`() {
        val scale = HbChartScale.of(listOf(80.0, 80.0, 80.0), goal = null)!!
        assertEquals(listOf(78.0, 79.0, 80.0, 81.0, 82.0), scale.ticks)
    }

    @Test
    fun `todos iguales con objetivo lejano`() {
        val values = listOf(80.0, 80.0)
        val scale = HbChartScale.of(values, goal = 100.0)!!
        scale.assertRoundStep()
        scale.assertContains(values, 100.0)
        assertEquals(listOf(80.0, 85.0, 90.0, 95.0, 100.0), scale.ticks)
    }

    @Test
    fun `valores grandes`() {
        val values = listOf(1180.0, 1320.0)
        val scale = HbChartScale.of(values, goal = 1500.0)!!
        assertEquals(listOf(1100.0, 1200.0, 1300.0, 1400.0, 1500.0), scale.ticks)
        val huge = listOf(2_350_000.0, 2_410_000.0)
        HbChartScale.of(huge, goal = null)!!.apply {
            assertRoundStep()
            assertContains(huge, null)
        }
    }

    @Test
    fun `datos positivos no bajan de 0`() {
        assertEquals(listOf(0.0, 1.0, 2.0, 3.0, 4.0), HbChartScale.of(listOf(0.4), goal = null)!!.ticks)
        assertEquals(0.0, HbChartScale.of(listOf(0.0), goal = null)!!.min, 0.0)
    }

    @Test
    fun `sin puntos usa el objetivo y sin nada no hay escala`() {
        assertNull(HbChartScale.of(emptyList(), goal = null))
        assertEquals(listOf(73.0, 74.0, 75.0, 76.0, 77.0), HbChartScale.of(emptyList(), goal = 75.0)!!.ticks)
    }

    @Test
    fun `fracción de un valor en la escala`() {
        val scale = HbChartScale.of(listOf(72.6, 70.6), goal = 75.0)!! // 68–76
        assertEquals(0f, scale.fraction(68.0), 1e-6f)
        assertEquals(0.75f, scale.fraction(74.0), 1e-6f)
        assertEquals(1f, scale.fraction(76.0), 1e-6f)
    }

    @Test
    fun `etiquetas enteras sin decimales y con miles del idioma`() {
        val scale = HbChartScale.of(listOf(1180.0, 1320.0), goal = 1500.0)!!
        assertEquals(listOf("1.100", "1.200", "1.300", "1.400", "1.500"), scale.ticks.map { HbChartScale.label(it, ES) })
        assertEquals("1,100", HbChartScale.label(1100.0, EN))
    }

    private companion object {
        val TENS = setOf(1.0, 2.0, 5.0)
        val ES: Locale = Locale.forLanguageTag("es-ES")
        val EN: Locale = Locale.ENGLISH
    }
}
