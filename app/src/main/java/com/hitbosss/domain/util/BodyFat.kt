package com.hitbosss.domain.util

/**
 * Grasa corporal en % (B21, provisional mientras GA-G2 · G1 no decida otra cosa): la UI la pinta y la pide en %, pero el
 * API v1 guarda y devuelve la **masa** de grasa (`fat`, en la unidad del usuario). La conversión vive solo aquí.
 *
 * El peso de referencia es el último peso conocido del usuario (el del día si lo apuntó hoy; si no, el más reciente):
 * leer con el mismo peso con el que se escribió devuelve el % que se escribió. Grasa y peso van en la misma unidad (kg o
 * lbs), así que el % no depende del sistema de medida. Sin peso (o con peso ≤ 0) no hay conversión: `null`.
 */
object BodyFat {

    /** % de grasa de [fatMass] sobre [weight]. */
    fun percent(fatMass: Double, weight: Double?): Double? =
        if (weight == null || weight <= 0.0) null else fatMass / weight * PERCENT

    /** Masa de grasa (en la unidad de [weight]) que corresponde a [percent] % de [weight]. */
    fun mass(percent: Double, weight: Double?): Double? =
        if (weight == null || weight <= 0.0) null else percent * weight / PERCENT

    private const val PERCENT = 100.0
}
