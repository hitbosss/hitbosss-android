package com.hitbosss.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/**
 * Ficha de competición (login.md LOG-06.10–06.12, «Guardado»; B14): conversión de unidades al cambiar el selector, el
 * sistema que decide el peso, los valores que viajan en la unidad declarada (no el bug de la 3.x, que mandaba cm y kg
 * con `unit = imperial`), la fecha en la medianoche UTC, el sistema del `PATCH personal-info` y la edad en años cumplidos.
 */
class CompetitorProfileTest {

    private fun profile(height: Height, weight: BodyWeight) = CompetitorProfile(
        username = "marcos_82",
        gender = Gender.Male,
        countryCode = "fr",
        birthDate = LocalDate.of(1995, 12, 22),
        height = height,
        weight = weight,
    )

    // Cambiar de unidad en la rueda

    @Test
    fun `altura de cm a pies y vuelta redondea a la pulgada y al centimetro`() {
        val inches = Height(183, HeightUnit.Cm).convertTo(HeightUnit.Ft)
        assertEquals(Height(72, HeightUnit.Ft), inches) // 72,05 in = 6'0"
        assertEquals(Height(183, HeightUnit.Cm), inches.convertTo(HeightUnit.Cm)) // 182,88
        assertEquals(Height(71, HeightUnit.Ft), Height(180, HeightUnit.Cm).convertTo(HeightUnit.Ft)) // 70,87 in
    }

    @Test
    fun `la conversion se queda dentro de la rueda de la otra unidad`() {
        assertEquals(Height(130, HeightUnit.Cm), Height(48, HeightUnit.Ft).convertTo(HeightUnit.Cm)) // 121,9
        assertEquals(Height(91, HeightUnit.Ft), Height(230, HeightUnit.Cm).convertTo(HeightUnit.Ft))
        assertEquals(BodyWeight(100, WeightUnit.Lbs), BodyWeight(45, WeightUnit.Kg).convertTo(WeightUnit.Lbs)) // 99,2
        assertEquals(BodyWeight(200, WeightUnit.Kg), BodyWeight(440, WeightUnit.Lbs).convertTo(WeightUnit.Kg)) // 199,6
    }

    @Test
    fun `peso de kilos a libras y vuelta`() {
        assertEquals(BodyWeight(165, WeightUnit.Lbs), BodyWeight(75, WeightUnit.Kg).convertTo(WeightUnit.Lbs)) // 165,3
        assertEquals(BodyWeight(75, WeightUnit.Kg), BodyWeight(165, WeightUnit.Lbs).convertTo(WeightUnit.Kg)) // 74,8
        assertEquals(BodyWeight(154, WeightUnit.Lbs), BodyWeight.default(WeightUnit.Lbs))
        assertEquals(BodyWeight(70, WeightUnit.Kg), BodyWeight.default(WeightUnit.Kg))
    }

    @Test
    fun `cambiar a la misma unidad no toca el valor`() {
        assertEquals(Height(183, HeightUnit.Cm), Height(183, HeightUnit.Cm).convertTo(HeightUnit.Cm))
        assertEquals(BodyWeight(75, WeightUnit.Kg), BodyWeight(75, WeightUnit.Kg).convertTo(WeightUnit.Kg))
    }

    // Lo que se envía (B14)

    @Test
    fun `metrico con la altura en cm manda cm y kg con unit metric`() {
        val data = profile(Height(183, HeightUnit.Cm), BodyWeight(75, WeightUnit.Kg)).toCreateUserData()
        assertEquals(183.0, data.height, 0.0)
        assertEquals(75.0, data.weight, 0.0)
        assertEquals("metric", data.unit)
    }

    @Test
    fun `imperial con la altura en pies manda pulgadas y libras con unit imperial`() {
        val data = profile(Height(71, HeightUnit.Ft), BodyWeight(165, WeightUnit.Lbs)).toCreateUserData()
        assertEquals(71.0, data.height, 0.0)
        assertEquals(165.0, data.weight, 0.0)
        assertEquals("imperial", data.unit)
    }

    @Test
    fun `el peso decide el sistema y la altura en pies se convierte a cm`() {
        val data = profile(Height(71, HeightUnit.Ft), BodyWeight(75, WeightUnit.Kg)).toCreateUserData()
        assertEquals(180.34, data.height, 0.0) // 71 × 2,54
        assertEquals(75.0, data.weight, 0.0)
        assertEquals("metric", data.unit)
    }

    @Test
    fun `el peso en libras decide imperial y la altura en cm se convierte a pulgadas sin perder el valor`() {
        val data = profile(Height(180, HeightUnit.Cm), BodyWeight(165, WeightUnit.Lbs)).toCreateUserData()
        assertEquals(70.87, data.height, 0.0) // 180 / 2,54 = 70,866
        assertEquals("imperial", data.unit)
        // El servidor (inToCm y toFixed(1)) vuelve a 180,0 cm.
        assertEquals("180.0", "%.1f".format(java.util.Locale.ROOT, data.height * 2.54))
    }

    @Test
    fun `fecha en la medianoche UTC del dia elegido, genero y pais como los pide el API`() {
        val data = profile(Height(183, HeightUnit.Cm), BodyWeight(75, WeightUnit.Kg)).toCreateUserData()
        assertEquals(819_590_400L, data.birthDate) // 1995-12-22T00:00:00Z
        assertEquals("male", data.gender)
        assertEquals("FR", data.countryCode)
        assertEquals("marcos_82", data.username)
    }

    @Test
    fun `el PATCH de despues lleva solo el sistema de medida, el mismo del alta`() {
        val metric = profile(Height(71, HeightUnit.Ft), BodyWeight(75, WeightUnit.Kg))
        assertEquals(mapOf("measurementSystem" to "metric"), metric.personalInfoFields())
        assertEquals(metric.toCreateUserData().unit, metric.personalInfoFields()["measurementSystem"])

        val imperial = profile(Height(180, HeightUnit.Cm), BodyWeight(165, WeightUnit.Lbs))
        assertEquals(mapOf("measurementSystem" to "imperial"), imperial.personalInfoFields())
    }

    // Edad de la tarjeta

    @Test
    fun `edad en anos cumplidos`() {
        val birth = LocalDate.of(1995, 12, 22)
        assertEquals(30, ageOn(birth, LocalDate.of(2026, 11, 18)))
        assertEquals(30, ageOn(birth, LocalDate.of(2026, 12, 21)))
        assertEquals(31, ageOn(birth, LocalDate.of(2026, 12, 22)))
        assertEquals(0, ageOn(LocalDate.of(2026, 11, 18), LocalDate.of(2026, 11, 18)))
    }

    @Test
    fun `genero desde el API`() {
        assertEquals(Gender.Female, Gender.fromApi("FEMALE"))
        assertEquals(null, Gender.fromApi("otro"))
    }
}
