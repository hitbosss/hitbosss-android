package com.hitbosss.presentation.feature.upload

import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** Reglas del peso de Subir Hit (UPL-10): entrada, redondeo, valores por defecto y tags C1–C6. */
class UploadWeightsTest {

    private val kg = WeightUnit.Kg
    private val es = Locale.forLanguageTag("es")

    @Test
    fun `admite coma o punto como separador y descarta lo que no es una cifra`() {
        assertEquals("172,5", UploadWeights.sanitize("172,5"))
        assertEquals("172.5", UploadWeights.sanitize("172.5"))
        assertEquals("170", UploadWeights.sanitize("-1 70"))
        assertEquals("", UploadWeights.sanitize(""))
        // Un segundo separador, más de 2 decimales o más de 4 cifras enteras: el cambio no se acepta.
        assertNull(UploadWeights.sanitize("17,2.5"))
        assertNull(UploadWeights.sanitize("172,555"))
        assertNull(UploadWeights.sanitize("12345"))
    }

    @Test
    fun `lee el valor escrito con coma, con punto o a medias`() {
        assertEquals(172.5, UploadWeights.parse("172,5")!!, 0.0)
        assertEquals(172.5, UploadWeights.parse("172.5")!!, 0.0)
        assertEquals(20.0, UploadWeights.parse("20,")!!, 0.0)
        assertEquals(0.5, UploadWeights.parse(",5")!!, 0.0)
        assertNull(UploadWeights.parse(""))
        assertNull(UploadWeights.parse(","))
    }

    @Test
    fun `redondea a 2,5 kg y a 5 lb, las mitades hacia arriba`() {
        assertEquals(172.5, UploadWeights.round(171.3, kg), 0.0)
        assertEquals(170.0, UploadWeights.round(171.2, kg), 0.0)
        assertEquals(172.5, UploadWeights.round(171.25, kg), 0.0)
        assertEquals(15.0, UploadWeights.round(15.0, kg), 0.0)
        assertEquals(0.0, UploadWeights.round(1.0, kg), 0.0)
        assertEquals(45.0, UploadWeights.round(47.0, WeightUnit.Lbs), 0.0)
        assertEquals(50.0, UploadWeights.round(47.5, WeightUnit.Lbs), 0.0)
    }

    @Test
    fun `formatea el campo en el idioma sin separador de miles`() {
        assertEquals("172,5", UploadWeights.format(172.5, es))
        assertEquals("1200", UploadWeights.format(1200.0, es))
        assertEquals("20", UploadWeights.format(20.0, es))
        assertEquals("0", UploadWeights.format(0.0, es))
        assertEquals("60.45", UploadWeights.format(60.45, Locale.ENGLISH))
    }

    @Test
    fun `tope de 500 kg o 1102 lb contado con los pesos redondeados (F15-17)`() {
        assertEquals(500.0, UploadWeights.maxTotal(kg), 0.0)
        assertEquals(1102.0, UploadWeights.maxTotal(WeightUnit.Lbs), 0.0)
        assertFalse(UploadWeights.exceedsMax(480.0, 20.0, kg))
        // 481,2 se queda en 480 al redondear: vale; 481,25 sube a 482,5: no.
        assertFalse(UploadWeights.exceedsMax(481.2, 20.0, kg))
        assertTrue(UploadWeights.exceedsMax(481.25, 20.0, kg))
        assertTrue(UploadWeights.exceedsMax(5600.0, 20.0, kg))
        assertFalse(UploadWeights.exceedsMax(1055.0, 45.0, WeightUnit.Lbs))
        assertTrue(UploadWeights.exceedsMax(1060.0, 45.0, WeightUnit.Lbs))
    }

    @Test
    fun `barra por defecto sin Hit previo 20 kg o 45 lb (B39)`() {
        assertEquals(20.0, UploadWeights.defaultBar(kg), 0.0)
        assertEquals(45.0, UploadWeights.defaultBar(WeightUnit.Lbs), 0.0)
    }

    @Test
    fun `tags de comparacion C1 a C6 contra el record de 172,5 kg`() {
        val record = Weight(172.5, kg)
        fun compare(total: Double, level: Level, recordLevel: Level = Level.Elite) =
            UploadWeights.compare(Weight(total, kg), level, record, recordLevel)

        assertEquals(WeightComparison.Beats(Weight(7.5, kg)), compare(180.0, Level.Elite))
        assertEquals(WeightComparison.Equals, compare(172.5, Level.Elite))
        assertEquals(WeightComparison.Below(Weight(2.5, kg)), compare(170.0, Level.Elite))
        assertEquals(WeightComparison.FirstHit, UploadWeights.compare(Weight(180.0, kg), Level.Elite, null, null))
        assertEquals(WeightComparison.LevelUp(Weight(17.5, kg)), compare(190.0, Level.Elite, recordLevel = Level.Advanced))
        assertEquals(WeightComparison.LevelDown(Weight(12.5, kg)), compare(160.0, Level.Advanced))
        // La diferencia sin errores de coma flotante.
        assertEquals(WeightComparison.Beats(Weight(0.1, kg)), UploadWeights.compare(Weight(0.3, kg), Level.Beginner, Weight(0.2, kg), Level.Beginner))
        // Un récord en otra unidad no se compara.
        assertNull(UploadWeights.compare(Weight(180.0, kg), Level.Elite, Weight(380.0, WeightUnit.Lbs), Level.Elite))
    }
}
