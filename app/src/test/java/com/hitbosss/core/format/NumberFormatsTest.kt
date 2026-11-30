package com.hitbosss.core.format

import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/** Formato de cifras (A19): peso con hasta 2 decimales sin ceros sobrantes, HitPoints con 1 decimal, miles agrupados. */
class NumberFormatsTest {

    private val es = Locale("es")
    private val en = Locale.ENGLISH

    private fun kg(value: Double) = Weight(value, WeightUnit.Kg)
    private fun lbs(value: Double) = Weight(value, WeightUnit.Lbs)

    @Test
    fun `peso en kg y lbs con la coma o el punto del idioma`() {
        assertEquals("152,5 kg", formatWeight(kg(152.5), es))
        assertEquals("152.5 kg", formatWeight(kg(152.5), en))
        assertEquals("336,18 lbs", formatWeight(lbs(336.18), es))
        assertEquals("336.18 lbs", formatWeight(lbs(336.18), en))
        assertEquals("60,45 kg", formatWeight(kg(60.45), es))
        assertEquals("60.45 kg", formatWeight(kg(60.45), en))
    }

    @Test
    fun `peso sin ceros sobrantes`() {
        assertEquals("220 kg", formatWeight(kg(220.0), es))
        assertEquals("220 kg", formatWeight(kg(220.00), en))
        assertEquals("152,5 kg", formatWeight(kg(152.50), es))
        assertEquals("197,5", formatWeightValue(197.5, es))
        assertEquals("152,25 kg", formatWeight(kg(152.25), es))
        assertEquals("152.25 kg", formatWeight(kg(152.25), en))
    }

    @Test
    fun `peso con más de 2 decimales redondea a la mitad hacia arriba`() {
        assertEquals("220 kg", formatWeight(kg(219.996), es))
        assertEquals("152,25 kg", formatWeight(kg(152.245), es))
        assertEquals("152,24 kg", formatWeight(kg(152.244), es))
        assertEquals("0,01 kg", formatWeight(kg(0.005), es))
        // 1.005 no es exacto en binario (1.00499…): se redondea sobre el decimal, no sobre el binario.
        assertEquals("1,01", formatWeightValue(1.005, es))
    }

    @Test
    fun `peso cero y negativo`() {
        assertEquals("0 kg", formatWeight(kg(0.0), es))
        assertEquals("0 kg", formatWeight(kg(-0.0), es))
        assertEquals("0 kg", formatWeight(kg(-0.004), es))
        assertEquals("-7,5 kg", formatWeight(kg(-7.5), es))
        assertEquals("-7.5 lbs", formatWeight(lbs(-7.5), en))
        assertEquals("-2,25 kg", formatWeight(kg(-2.25), es))
    }

    @Test
    fun `peso de cuatro cifras o más agrupa los miles`() {
        assertEquals("1.250,5 lbs", formatWeight(lbs(1250.5), es))
        assertEquals("1,250.5 lbs", formatWeight(lbs(1250.5), en))
        assertEquals("1.412,75 kg", formatWeight(kg(1412.75), es))
        assertEquals("999,5", formatWeightValue(999.5, es))
    }

    @Test
    fun `HitPoints siempre con un decimal`() {
        assertEquals("90,2", formatHitPoints(90.2, es))
        assertEquals("90.2", formatHitPoints(90.2, en))
        assertEquals("101,4", formatHitPoints(101.37, es))
        assertEquals("137,7", formatHitPoints(137.67, es))
        assertEquals("90,0", formatHitPoints(90.0, es))
        assertEquals("76,9", formatHitPoints(76.85, es))
        assertEquals("0,0", formatHitPoints(0.0, es))
        assertEquals("0,0", formatHitPoints(-0.04, es))
        assertEquals("-3,3", formatHitPoints(-3.25, es))
        assertEquals("1.024,5", formatHitPoints(1024.5, es))
    }

    @Test
    fun `números grandes con separador de miles`() {
        assertEquals("1.412", formatCount(1412, es))
        assertEquals("1,412", formatCount(1412, en))
        assertEquals("18.492", formatCount(18492, es))
        assertEquals("1.234.567", formatCount(1_234_567L, es))
        assertEquals("999", formatCount(999, es))
        assertEquals("0", formatCount(0, es))
        assertEquals("-1.412", formatCount(-1412, es))
    }

    @Test
    fun `altura en metros con dos decimales y en pies y pulgadas`() {
        assertEquals("1,83", formatHeightMeters(183, es))
        assertEquals("1.83", formatHeightMeters(183, en))
        assertEquals("1,70", formatHeightMeters(170, es))
        assertEquals("2,30", formatHeightMeters(230, es))
        assertEquals("5'11\"", formatFeetInches(71))
        assertEquals("6'0\"", formatFeetInches(72))
        assertEquals("4'0\"", formatFeetInches(48))
    }

    @Test
    fun `HitPoints del perfil con hasta 2 decimales sin ceros sobrantes`() {
        assertEquals("12.000", formatHitPointsTrimmed(12000.0, es))
        assertEquals("1.980", formatHitPointsTrimmed(1980.00, es))
        assertEquals("74,2", formatHitPointsTrimmed(74.20, es))
        assertEquals("158,89", formatHitPointsTrimmed(158.89, es))
        assertEquals("158.89", formatHitPointsTrimmed(158.89, en))
        assertEquals("76,9", formatHitPointsTrimmed(76.895, es))
    }

    @Test
    fun `HitPoints de la calculadora con 2 decimales fijos`() {
        assertEquals("76,00", formatHitPointsFixed2(76.0, es))
        assertEquals("76.00", formatHitPointsFixed2(76.0, en))
        assertEquals("76,50", formatHitPointsFixed2(76.5, es))
        assertEquals("60,39", formatHitPointsFixed2(60.39, es))
        assertEquals("60.39", formatHitPointsFixed2(60.39, en))
        assertEquals("0,00", formatHitPointsFixed2(0.0, es))
        assertEquals("100,00", formatHitPointsFixed2(99.995, es))
        assertEquals("101,65", formatHitPointsFixed2(101.645, es))
        assertEquals("202,33", formatHitPointsFixed2(202.334, es))
        assertEquals("1.024,50", formatHitPointsFixed2(1024.5, es))
        assertEquals("1,024.50", formatHitPointsFixed2(1024.5, en))
    }
}
