package com.hitbosss.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** B21: la grasa se pinta y se pide en % y el API guarda la masa; la conversión con el último peso, en un sitio. */
class BodyFatTest {

    @Test
    fun `de masa a porcentaje con el peso en kg`() {
        // M2 del Figma: 81,2 kg y 17,8 % → 14,4536 kg de grasa.
        assertEquals(17.8, BodyFat.percent(14.4536, 81.2)!!, 1e-9)
    }

    @Test
    fun `de porcentaje a masa con el peso en kg`() {
        assertEquals(14.4536, BodyFat.mass(17.8, 81.2)!!, 1e-9)
    }

    @Test
    fun `ida y vuelta con el mismo peso devuelve el porcentaje escrito`() {
        val mass = BodyFat.mass(16.9, 80.5)!!
        assertEquals(16.9, BodyFat.percent(mass, 80.5)!!, 1e-9)
    }

    @Test
    fun `en imperial la grasa y el peso van en libras y el porcentaje no cambia`() {
        // 81,2 kg = 179,0154 lb; 17,8 % de grasa = 31,8647 lb.
        val weightLbs = 81.2 / 0.45359237
        val massLbs = BodyFat.mass(17.8, weightLbs)!!
        assertEquals(31.8647, massLbs, 1e-4)
        assertEquals(17.8, BodyFat.percent(massLbs, weightLbs)!!, 1e-9)
        assertEquals(BodyFat.mass(17.8, 81.2)!! / 0.45359237, massLbs, 1e-9)
    }

    @Test
    fun `sin peso del dia se usa el ultimo peso conocido que se le pase`() {
        // El peso de referencia es el último (aunque sea de otro día): se escribe y se lee con el mismo.
        val lastWeight = 79.4
        val mass = BodyFat.mass(18.0, lastWeight)!!
        assertEquals(14.292, mass, 1e-9)
        assertEquals(18.0, BodyFat.percent(mass, lastWeight)!!, 1e-9)
    }

    @Test
    fun `sin ningun peso no hay conversion`() {
        assertNull(BodyFat.percent(14.0, null))
        assertNull(BodyFat.mass(17.8, null))
        assertNull(BodyFat.percent(14.0, 0.0))
        assertNull(BodyFat.mass(17.8, -1.0))
    }

    @Test
    fun `porcentaje de la composicion y de la foto del contrato`() {
        // MetricsContractTest: 14,2 kg de 78,5 kg; foto con 16 kg de 80 kg.
        assertEquals(18.09, BodyFat.percent(14.2, 78.5)!!, 1e-2)
        assertEquals(20.0, BodyFat.percent(16.0, 80.0)!!, 1e-9)
    }
}
