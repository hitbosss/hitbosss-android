package com.hitbosss.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.Period
import kotlin.math.roundToInt

/** Género de la ficha (login.md LOG-06.9): solo los dos que dibuja el Figma. Viaja como `gender` en el API. */
enum class Gender(override val apiName: String) : ApiEnum {
    Male("male"),
    Female("female");

    companion object {
        fun fromApi(value: String?): Gender? = apiEnumOf<Gender>(value)
    }
}

/** Unidad en la que se elige la altura (selector «FT» / «CM» de LOG-06.11). */
enum class HeightUnit { Cm, Ft }

/**
 * Altura tal como se eligió en la rueda: centímetros ([HeightUnit.Cm]) o pulgadas totales ([HeightUnit.Ft], se pinta
 * como pies y pulgadas: 71 → 5'11").
 */
data class Height(val value: Int, val unit: HeightUnit) {

    /** La misma altura en [target], redondeada al entero y dentro de la rueda de esa unidad. */
    fun convertTo(target: HeightUnit): Height = when {
        target == unit -> this
        target == HeightUnit.Ft -> Height((value / CM_PER_INCH).roundToInt().coerceIn(HEIGHT_INCH_RANGE), target)
        else -> Height((value * CM_PER_INCH).roundToInt().coerceIn(HEIGHT_CM_RANGE), target)
    }

    /** En centímetros, sin redondear la conversión. */
    val centimeters: Double get() = if (unit == HeightUnit.Cm) value.toDouble() else value * CM_PER_INCH

    /** En pulgadas, sin redondear la conversión. */
    val inches: Double get() = if (unit == HeightUnit.Ft) value.toDouble() else value / CM_PER_INCH

    companion object {
        /** Rangos de la rueda (los de la 3.x: 130–230 cm y 4'0"–7'11"). */
        val HEIGHT_CM_RANGE = 130..230
        val HEIGHT_INCH_RANGE = 48..95

        /** Valor inicial (el de la 3.x). */
        val DEFAULT = Height(170, HeightUnit.Cm)

        fun range(unit: HeightUnit): IntRange = if (unit == HeightUnit.Cm) HEIGHT_CM_RANGE else HEIGHT_INCH_RANGE
    }
}

/** Peso corporal tal como se eligió en la rueda (LOG-06.12): kilos o libras enteros. */
data class BodyWeight(val value: Int, val unit: WeightUnit) {

    /** El mismo peso en [target], redondeado al entero y dentro de la rueda de esa unidad. */
    fun convertTo(target: WeightUnit): BodyWeight = when {
        target == unit -> this
        target == WeightUnit.Lbs -> BodyWeight((value * LB_PER_KG).roundToInt().coerceIn(WEIGHT_LB_RANGE), target)
        else -> BodyWeight((value / LB_PER_KG).roundToInt().coerceIn(WEIGHT_KG_RANGE), target)
    }

    /** El sistema de medida que decide (B14: el selector de peso). */
    val system: MeasureSystem get() = if (unit == WeightUnit.Lbs) MeasureSystem.Imperial else MeasureSystem.Metric

    companion object {
        /** Rangos de la rueda (los de la 3.x: 45–200 kg y 100–440 lb). */
        val WEIGHT_KG_RANGE = 45..200
        val WEIGHT_LB_RANGE = 100..440

        /** Valor inicial (el de la 3.x): 70 kg o, en libras, su conversión (154). */
        fun default(unit: WeightUnit): BodyWeight = BodyWeight(70, WeightUnit.Kg).convertTo(unit)

        fun range(unit: WeightUnit): IntRange = if (unit == WeightUnit.Kg) WEIGHT_KG_RANGE else WEIGHT_LB_RANGE
    }
}

/**
 * La ficha de competición completa (login.md LOG-06). [toCreateUserData] es el cuerpo de `POST /api/users/{id}` y
 * [personalInfoFields], los campos del `PATCH personal-info` que va después.
 *
 * @param countryCode ISO 3166-1 alfa-2 en mayúsculas.
 * @param birthDate el día elegido; viaja como la medianoche UTC de ese día (el servidor calcula la edad en UTC, D18).
 */
data class CompetitorProfile(
    val username: String,
    val gender: Gender,
    val countryCode: String,
    val birthDate: LocalDate,
    val height: Height,
    val weight: BodyWeight,
) {
    /**
     * Un solo sistema de medida (B14): lo decide el peso. La altura se convierte a la unidad de ese sistema (cm en
     * métrico, pulgadas en imperial) y los dos valores viajan en la unidad declarada en `unit` (no como la 3.x, que
     * mandaba cm y kg con `unit = imperial`). La altura convertida lleva 2 decimales: el servidor la vuelve a pasar a cm
     * con un decimal sin perder el valor elegido.
     */
    fun toCreateUserData(): CreateUserData {
        val system = weight.system
        val height = if (system == MeasureSystem.Imperial) height.inches else height.centimeters
        return CreateUserData(
            username = username,
            gender = gender.apiName,
            countryCode = countryCode.uppercase(),
            height = height.roundTo(2),
            weight = weight.value.toDouble(),
            birthDate = birthDate.toEpochDay() * SECONDS_PER_DAY,
            unit = system.apiName,
        )
    }

    /**
     * Los campos de texto del `PATCH /api/users/{id}/personal-info` que sigue al alta (B14): el sistema de medida, el
     * mismo `unit` de [toCreateUserData]. La foto va en su propia parte (`profilePic`). Sin peso ni altura: el alta ya
     * los guardó y en este PATCH crearían otro registro de composición corporal.
     */
    fun personalInfoFields(): Map<String, String> = mapOf(MEASUREMENT_SYSTEM_FIELD to weight.system.apiName)
}

/** Campo de `PATCH personal-info` con el sistema de medida del usuario. */
private const val MEASUREMENT_SYSTEM_FIELD = "measurementSystem"

/** Años cumplidos en [today] (la edad de la tarjeta; el servidor la calcula igual, en UTC). */
fun ageOn(birthDate: LocalDate, today: LocalDate): Int = Period.between(birthDate, today).years.coerceAtLeast(0)

private fun Double.roundTo(decimals: Int): Double = BigDecimal.valueOf(this).setScale(decimals, RoundingMode.HALF_UP).toDouble()

/** Pulgada internacional. */
private const val CM_PER_INCH = 2.54

/** Libras por kilo (el mismo factor que el API, `unitConversions.js`). */
private const val LB_PER_KG = 2.20462

private const val SECONDS_PER_DAY = 86_400L
