package com.hitbosss.presentation.feature.upload

import kotlin.math.ceil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Reparto de Puesto · HitPoints · Nivel del modal «Hit publicado» (F5.fix-5): tres huecos si cabe, si no las columnas
 * que hay se reparten el ancho, encogen solo las cifras que no caben (nunca por debajo del mínimo) y, como último
 * recurso, parten línea.
 */
class HitPublishedDataLayoutTest {

    /** Cifras que miden [widths] px a escala 1, proporcionales a la escala. */
    private fun values(vararg widths: Int): (Int, Float) -> Int = { i, scale -> ceil(widths[i] * scale).toInt() }

    private fun layout(
        available: Int,
        units: List<Int>,
        fixed: List<Int>,
        margins: List<Int>,
        values: (Int, Float) -> Int,
        fixedWrapped: List<Int> = fixed,
    ) = publishedDataLayout(available, units, fixed, fixedWrapped, margins, slots = 3, valueWidth = values)

    @Test
    fun `si todo cabe en su tercio, tres huecos iguales aunque falten columnas`() {
        val layout = layout(300, units = listOf(20, 0), fixed = listOf(50, 40), margins = listOf(4, 0), values(60, 80))
        assertEquals(listOf(100, 100), layout.widths)
        assertEquals(listOf(1f, 1f), layout.valueScales)
        assertFalse(layout.wrapLabels)
    }

    @Test
    fun `el margen antes del separador cuenta para caber en el tercio`() {
        // 80 + 4 de margen no cabe en 82: se pasa al reparto.
        val layout = layout(246, units = listOf(20, 0), fixed = listOf(50, 40), margins = listOf(4, 0), values(60, 80))
        assertEquals(listOf(84 + 41, 80 + 41), layout.widths)
        assertEquals(listOf(4, 0), layout.margins)
    }

    @Test
    fun `si una no cabe en su tercio, las que hay se reparten el ancho sin encoger`() {
        val layout = layout(300, units = listOf(20, 0), fixed = listOf(50, 40), margins = listOf(0, 0), values(60, 150))
        // Necesitan 80 y 150; sobran 70, 35 para cada una.
        assertEquals(listOf(115, 185), layout.widths)
        assertEquals(listOf(1f, 1f), layout.valueScales)
    }

    @Test
    fun `si ni repartiendo cabe, encoge solo la cifra que no cabe`() {
        val widths = values(40, 60, 200)
        val units = listOf(0, 30, 0)
        val fixed = listOf(60, 70, 40)
        val margins = listOf(4, 4, 0)
        val layout = layout(280, units, fixed, margins, widths)
        assertEquals(1f, layout.valueScales[0])
        assertEquals(1f, layout.valueScales[1])
        assertTrue(layout.valueScales[2] in MIN_VALUE_SCALE..0.99f)
        assertTrue(layout.widths.sum() <= 280)
        layout.widths.indices.forEach { i ->
            assertTrue(layout.widths[i] >= widths(i, layout.valueScales[i]) + units[i] + margins[i])
            assertTrue(layout.widths[i] >= fixed[i] + margins[i])
        }
        assertFalse(layout.wrapLabels)
    }

    @Test
    fun `si con la mas ancha al minimo no basta, encogen tambien las demas`() {
        val widths = values(150, 150, 200)
        val layout = layout(330, units = listOf(0, 0, 0), fixed = listOf(10, 10, 10), margins = listOf(0, 0, 0), widths)
        assertTrue(layout.valueScales.all { it < 1f && it >= MIN_VALUE_SCALE })
        assertTrue(layout.widths.sum() <= 330)
        assertFalse(layout.wrapLabels)
    }

    @Test
    fun `si ni con las cifras al minimo caben, parten las etiquetas por palabras y no las cifras`() {
        val fixed = listOf(200, 200, 200)
        val layout = layout(300, listOf(0, 30, 0), fixed, listOf(4, 4, 0), values(40, 60, 200), fixedWrapped = listOf(50, 60, 40))
        assertTrue(fixed.sum() > 300)
        assertTrue(layout.valueScales.all { it >= MIN_VALUE_SCALE })
        assertTrue(layout.wrapLabels)
        assertFalse(layout.wrapValues)
        assertTrue(layout.widths.sum() <= 300)
    }

    @Test
    fun `si ni partiendo las etiquetas caben, las cifras se quedan en el minimo y tambien parten`() {
        val fixed = listOf(200, 200, 200)
        val layout = layout(300, listOf(0, 30, 0), fixed, listOf(4, 4, 0), values(40, 60, 200), fixedWrapped = listOf(150, 150, 150))
        assertTrue(layout.valueScales.all { it >= MIN_VALUE_SCALE })
        assertTrue(layout.wrapLabels)
        assertTrue(layout.wrapValues)
        assertTrue(layout.widths.sum() <= 300)
    }
}
