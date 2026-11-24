package com.hitbosss.presentation.feature.metrics

import com.hitbosss.domain.model.BodyComposition
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Measurement
import com.hitbosss.domain.model.PersonalInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/** Estado físico (M1, M2): IMC y su marcador, reparto del peso, medidas de reserva del perfil y las hojas (H6, B21). */
class PhysicalDataTest {

    private val es = Locale.forLanguageTag("es-ES")
    private val figma = PhysicalData(MeasureSystem.Metric, height = 178.0, weight = 81.2, fatMass = 14.4536, muscle = 38.9)

    private fun composition(weight: Double? = null, height: Double? = null, muscle: Double? = null, fat: Double? = null) =
        BodyComposition(weight, height, muscle, fat, null, null, null, null)

    private fun info(weight: Measurement = Measurement(0.0, "kg"), height: Measurement = Measurement(0.0, "cm")) =
        PersonalInfo(gender = "male", weight = weight, measurementSystem = "metric", height = height)

    // IMC

    @Test
    fun `imc en metrico`() {
        assertEquals(16.096, PhysicalData(MeasureSystem.Metric, height = 178.0, weight = 51.0).bmi!!, 1e-3)
        assertEquals(22.093, PhysicalData(MeasureSystem.Metric, height = 178.0, weight = 70.0).bmi!!, 1e-3)
    }

    @Test
    fun `imc en imperial convierte antes`() {
        val metric = PhysicalData(MeasureSystem.Metric, height = 178.0, weight = 70.0).bmi!!
        val imperial = PhysicalData(MeasureSystem.Imperial, height = 178.0 / 2.54, weight = 70.0 / 0.45359237).bmi!!
        assertEquals(metric, imperial, 1e-9)
    }

    @Test
    fun `sin altura o sin peso no hay imc`() {
        assertNull(PhysicalData(MeasureSystem.Metric, weight = 70.0).bmi)
        assertNull(PhysicalData(MeasureSystem.Metric, height = 178.0).bmi)
    }

    @Test
    fun `marcador del imc lineal dentro de su segmento`() {
        assertEquals(BmiScalePosition(0, 0f), BmiScalePosition.of(16.0))
        assertEquals(BmiScalePosition(1, 0f), BmiScalePosition.of(18.5))
        assertEquals(1, BmiScalePosition.of(22.1).segment)
        assertEquals((22.1 - 18.5) / 6.5, BmiScalePosition.of(22.1).fraction.toDouble(), 1e-6)
        assertEquals(BmiScalePosition(2, 0.5f), BmiScalePosition.of(27.5))
        assertEquals(BmiScalePosition(3, 0f), BmiScalePosition.of(30.0))
        assertEquals(BmiScalePosition(3, 1f), BmiScalePosition.of(35.0))
    }

    @Test
    fun `marcador del imc acotado a 16 y 35`() {
        assertEquals(BmiScalePosition(0, 0f), BmiScalePosition.of(12.3))
        assertEquals(BmiScalePosition(3, 1f), BmiScalePosition.of(41.0))
    }

    // Composición

    @Test
    fun `grasa en porcentaje y reparto del figma`() {
        assertEquals(17.8, figma.fatPercent!!, 1e-9)
        val split = figma.weightSplit
        // Medido en el Figma: 17 % / 48 % / 34 %.
        assertEquals(0.178f, split.fat, 1e-4f)
        assertEquals(0.479f, split.muscle, 1e-3f)
        assertEquals(1f, split.fat + split.muscle + split.other, 1e-5f)
    }

    @Test
    fun `reparto sin peso es todo otros y sin grasa ni musculo cuenta cero`() {
        assertEquals(WeightSplit(0f, 0f, 1f), PhysicalData(MeasureSystem.Metric, muscle = 30.0).weightSplit)
        val noFat = PhysicalData(MeasureSystem.Metric, weight = 80.0, muscle = 40.0).weightSplit
        assertEquals(0f, noFat.fat)
        assertEquals(0.5f, noFat.muscle, 1e-6f)
        assertEquals(0.5f, noFat.other, 1e-6f)
    }

    @Test
    fun `reparto no pasa del total con datos incoherentes`() {
        val split = PhysicalData(MeasureSystem.Metric, weight = 60.0, fatMass = 40.0, muscle = 40.0).weightSplit
        assertEquals(1f, split.fat + split.muscle + split.other, 1e-5f)
        assertEquals(0f, split.other)
    }

    // Medidas de la composición y del perfil

    @Test
    fun `la composicion manda y el perfil cubre lo que falta`() {
        val data = PhysicalData.of(
            info(Measurement(75.0, "kg"), Measurement(180.0, "cm")),
            composition(weight = 70.0, fat = 12.0),
            MeasureSystem.Metric,
        )
        assertEquals(PhysicalData(MeasureSystem.Metric, height = 180.0, weight = 70.0, fatMass = 12.0), data)
    }

    @Test
    fun `el perfil en otra unidad se pasa a la del usuario`() {
        val data = PhysicalData.of(info(Measurement(80.0, "kg"), Measurement(180.0, "cm")), null, MeasureSystem.Imperial)
        assertEquals(176.37, data.weight!!, 1e-2)
        assertEquals(70.87, data.height!!, 1e-2)
    }

    @Test
    fun `sin composicion ni perfil esta vacio`() {
        assertTrue(PhysicalData.of(info(), composition(), MeasureSystem.Metric).isEmpty)
        assertTrue(PhysicalData.of(info(), null, MeasureSystem.Metric).isEmpty)
        assertFalse(PhysicalData.of(info(height = Measurement(170.0, "cm")), null, MeasureSystem.Metric).isEmpty)
    }

    // Campos de las hojas

    @Test
    fun `campo decimal con coma o punto, una cifra decimal y tres enteras`() {
        assertEquals("70,5", MetricInput.sanitize("70,5"))
        assertEquals("70.", MetricInput.sanitize("70."))
        assertNull(MetricInput.sanitize("70,55"))
        assertNull(MetricInput.sanitize("1000"))
        assertNull(MetricInput.sanitize("7,0,5"))
        assertEquals("705", MetricInput.sanitize("7a05"))
        assertEquals(70.5, MetricInput.parse("70,5")!!, 0.0)
        assertEquals(70.0, MetricInput.parse("70.")!!, 0.0)
        assertEquals(0.5, MetricInput.parse(",5")!!, 0.0)
        assertNull(MetricInput.parse(""))
        assertEquals("17,8", MetricInput.format(17.8, es))
        assertEquals("51", MetricInput.format(51.0, es))
        assertEquals("70.3", MetricInput.format(70.25, Locale.ENGLISH))
    }

    @Test
    fun `medidas sin cambios se cierran sin enviar`() {
        assertEquals(BodyForm.Unchanged, BodyForm.measures("178", "81,2", figma, es))
    }

    @Test
    fun `medidas envian solo lo que cambia`() {
        assertEquals(BodyForm.Valid(BodyUpdate(weight = 70.0)), BodyForm.measures("178", "70", figma, es))
        assertEquals(BodyForm.Valid(BodyUpdate(height = 180.0, weight = 70.0)), BodyForm.measures("180", "70", figma, es))
    }

    @Test
    fun `medidas fuera de los limites o vaciadas no se pueden guardar`() {
        assertEquals(BodyForm.Invalid, BodyForm.measures("178", "44", figma, es))
        assertEquals(BodyForm.Invalid, BodyForm.measures("178", "201", figma, es))
        assertEquals(BodyForm.Invalid, BodyForm.measures("129", "70", figma, es))
        assertEquals(BodyForm.Invalid, BodyForm.measures("", "70", figma, es))
        assertEquals(BodyForm.Valid(BodyUpdate(weight = 45.0)), BodyForm.measures("178", "45", figma, es))
    }

    @Test
    fun `limites imperiales`() {
        val imperial = PhysicalData(MeasureSystem.Imperial, height = 70.0, weight = 180.0)
        assertEquals(BodyForm.Valid(BodyUpdate(weight = 441.0)), BodyForm.measures("70", "441", imperial, es))
        assertEquals(BodyForm.Invalid, BodyForm.measures("70", "98", imperial, es))
        assertEquals(BodyForm.Invalid, BodyForm.measures("91", "180", imperial, es))
    }

    @Test
    fun `campo vacio que no tenia valor no se envia`() {
        val noHeight = figma.copy(height = null)
        assertEquals(BodyForm.Valid(BodyUpdate(weight = 70.0)), BodyForm.measures("", "70", noHeight, es))
    }

    @Test
    fun `composicion manda la grasa en masa con el ultimo peso`() {
        val form = BodyForm.composition("16,9", "39,4", figma, es) as BodyForm.Valid
        assertEquals(81.2 * 0.169, form.update.fatMass!!, 1e-9)
        assertEquals(39.4, form.update.muscle!!, 0.0)
        assertNull(form.update.weight)
        assertEquals(BodyForm.Unchanged, BodyForm.composition("17,8", "38,9", figma, es))
    }

    @Test
    fun `composicion sin peso no puede guardar la grasa pero si el musculo`() {
        val noWeight = PhysicalData(MeasureSystem.Metric, height = 178.0, muscle = 38.9)
        assertEquals(BodyForm.Invalid, BodyForm.composition("17,8", "38,9", noWeight, es))
        assertEquals(BodyForm.Valid(BodyUpdate(muscle = 40.0)), BodyForm.composition("", "40", noWeight, es))
    }

    @Test
    fun `composicion fuera de limites`() {
        assertEquals(BodyForm.Invalid, BodyForm.composition("71", "38,9", figma, es))
        assertEquals(BodyForm.Invalid, BodyForm.composition("0,5", "38,9", figma, es))
        assertEquals(BodyForm.Invalid, BodyForm.composition("17,8", "4", figma, es))
    }
}
