package com.hitbosss.presentation.feature.metrics

import com.hitbosss.domain.model.BodyComposition
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.util.BmiCalculator
import com.hitbosss.domain.util.BodyFat
import com.hitbosss.domain.util.BodyLimits
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/**
 * Lo que pintan las tarjetas de Estado físico (M1, M2), en la unidad del usuario ([system]): altura en cm o in; peso,
 * masa de grasa (la del API, B21) y masa muscular en kg o lbs. `null` = sin dato.
 */
data class PhysicalData(
    val system: MeasureSystem,
    val height: Double? = null,
    val weight: Double? = null,
    val fatMass: Double? = null,
    val muscle: Double? = null,
) {
    /** % de grasa con el último peso (B21, [BodyFat]). */
    val fatPercent: Double? get() = fatMass?.let { BodyFat.percent(it, weight) }

    /** IMC (H8, [BmiCalculator]) en métrico: en imperial convierte antes. */
    val bmi: Double?
        get() {
            val h = height ?: return null
            val w = weight ?: return null
            return when (system) {
                MeasureSystem.Metric -> BmiCalculator.bmi(w, h)
                MeasureSystem.Imperial -> BmiCalculator.bmi(w * KG_PER_LB, h * CM_PER_IN)
            }
        }

    /** Usuario sin ninguna medida (MTF-01.5, «Empieza a registrar»). */
    val isEmpty: Boolean get() = height == null && weight == null && fatMass == null && muscle == null

    /** Reparto del peso (M2): fracciones de grasa, músculo y el resto sobre el peso total; sin peso, todo «Otros». */
    val weightSplit: WeightSplit
        get() {
            val w = weight?.takeIf { it > 0.0 } ?: return WeightSplit(0f, 0f, 1f)
            val fat = ((fatMass ?: 0.0) / w).coerceIn(0.0, 1.0)
            val muscle = ((muscle ?: 0.0) / w).coerceIn(0.0, 1.0 - fat)
            return WeightSplit(fat.toFloat(), muscle.toFloat(), (1.0 - fat - muscle).coerceAtLeast(0.0).toFloat())
        }

    companion object {
        /**
         * Medidas del usuario: lo último de `GET metrics/body-composition` y, si no hay, la altura y el peso del perfil
         * (los del alta, `personal-info`), pasados a la unidad del usuario. Sin [info], solo lo de la composición.
         */
        fun of(info: PersonalInfo?, composition: BodyComposition?, system: MeasureSystem): PhysicalData = PhysicalData(
            system = system,
            height = composition?.heightCm ?: info?.height?.takeIf { it.value > 0.0 }
                ?.let { lengthIn(it.value, it.unit, system) },
            weight = composition?.weightKg ?: info?.weight?.takeIf { it.value > 0.0 }
                ?.let { massIn(it.value, it.unit, system) },
            fatMass = composition?.fatKg,
            muscle = composition?.muscleKg,
        )

        /** A la composición le falta la altura o el peso: hacen falta los del alta (`personal-info`) para [of]. */
        fun needsProfileFallback(composition: BodyComposition?): Boolean =
            composition?.heightCm == null || composition.weightKg == null

        private fun massIn(value: Double, unit: String, system: MeasureSystem): Double {
            val isLbs = unit.equals("lbs", ignoreCase = true) || unit.equals("lb", ignoreCase = true)
            return when {
                isLbs && system == MeasureSystem.Metric -> value * KG_PER_LB
                !isLbs && system == MeasureSystem.Imperial -> value / KG_PER_LB
                else -> value
            }
        }

        private fun lengthIn(value: Double, unit: String, system: MeasureSystem): Double {
            val isIn = unit.equals("in", ignoreCase = true)
            return when {
                isIn && system == MeasureSystem.Metric -> value * CM_PER_IN
                !isIn && system == MeasureSystem.Imperial -> value / CM_PER_IN
                else -> value
            }
        }
    }
}

/** Partes de la barra «Reparto del peso», de 0 a 1 (suman 1). */
data class WeightSplit(val fat: Float, val muscle: Float, val other: Float)

/**
 * Dónde va el marcador del IMC (M1): la barra tiene 4 segmentos del mismo ancho (16–18,5, 18,5–25, 25–30, 30–35) y el
 * marcador se coloca de forma lineal dentro del suyo, con el IMC acotado a [16, 35]. [segment] de 0 a 3 y [fraction]
 * de 0 a 1 dentro de él.
 */
data class BmiScalePosition(val segment: Int, val fraction: Float) {
    companion object {
        /** Bordes de los segmentos (también las etiquetas bajo la barra). */
        val BOUNDS = listOf(16.0, 18.5, 25.0, 30.0, 35.0)

        fun of(bmi: Double): BmiScalePosition {
            val value = bmi.coerceIn(BOUNDS.first(), BOUNDS.last())
            val segment = (0 until BOUNDS.size - 1).last { value >= BOUNDS[it] }.coerceAtMost(BOUNDS.size - 2)
            val start = BOUNDS[segment]
            val end = BOUNDS[segment + 1]
            return BmiScalePosition(segment, ((value - start) / (end - start)).toFloat())
        }
    }
}

/**
 * Texto de los campos numéricos de las hojas (MTF-01.2, 02.2): cifras con un solo separador decimal («,» o «.», teclado
 * decimal) y como mucho 3 cifras enteras y 1 decimal (los valores del Figma: «178», «70,5», «17,8»).
 */
object MetricInput {

    /** El texto escrito si es válido mientras se escribe; `null` = se ignora la tecla. */
    fun sanitize(input: String): String? {
        val kept = input.filter { it.isDigit() || it == ',' || it == '.' }
        val separators = kept.count { it == ',' || it == '.' }
        if (separators > 1) return null
        val integer = kept.takeWhile { it.isDigit() }
        val decimals = if (separators == 1) kept.substringAfter(',', kept.substringAfter('.', "")) else ""
        if (integer.length > MAX_INTEGER_DIGITS || decimals.length > MAX_DECIMALS) return null
        return kept
    }

    /** Valor del campo («70,5», «70.», «,5»); vacío o sin cifras → `null`. */
    fun parse(text: String): Double? {
        if (text.none { it.isDigit() }) return null
        return text.replace(',', '.').removeSuffix(".").let { if (it.startsWith('.')) "0$it" else it }.toDoubleOrNull()
    }

    /** El valor como texto del campo, en el idioma de la app y sin separador de miles («17,8», «178»). */
    fun format(value: Double, locale: Locale): String {
        val plain = BigDecimal.valueOf(value).setScale(MAX_DECIMALS, RoundingMode.HALF_UP).stripTrailingZeros()
            .toPlainString()
        val separator = java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator
        return plain.replace('.', separator)
    }

    private const val MAX_INTEGER_DIGITS = 3
    private const val MAX_DECIMALS = 1
}

/** Lo que se manda en `POST metrics/body-composition` (solo lo que cambia), en la unidad del usuario. */
data class BodyUpdate(
    val weight: Double? = null,
    val height: Double? = null,
    val fatMass: Double? = null,
    val muscle: Double? = null,
)

/** Resultado de revisar una hoja: no se puede guardar, no ha cambiado nada (se cierra) o se manda [update]. */
sealed interface BodyForm {
    data object Invalid : BodyForm
    data object Unchanged : BodyForm
    data class Valid(val update: BodyUpdate) : BodyForm

    companion object {
        /**
         * Hoja «Medidas corporales» (MTF-01.2): altura y peso. Un campo que tenía valor no se puede vaciar (el API no
         * borra); uno cambiado tiene que estar en sus límites (H6).
         */
        fun measures(height: String, weight: String, data: PhysicalData, locale: Locale): BodyForm {
            val h = field(height, data.height, BodyLimits.height(data.system), locale) ?: return Invalid
            val w = field(weight, data.weight, BodyLimits.weight(data.system), locale) ?: return Invalid
            val update = BodyUpdate(height = h.changed, weight = w.changed)
            return if (update == BodyUpdate()) Unchanged else Valid(update)
        }

        /**
         * Hoja «Composición corporal» (MTF-02.2): grasa en % (se manda en masa con el último peso, B21: sin peso no se
         * puede guardar la grasa) y masa muscular.
         */
        fun composition(fat: String, muscle: String, data: PhysicalData, locale: Locale): BodyForm {
            val f = field(fat, data.fatPercent, BodyLimits.fatPercent, locale) ?: return Invalid
            val m = field(muscle, data.muscle, BodyLimits.muscle(data.system), locale) ?: return Invalid
            val fatMass = f.changed?.let { BodyFat.mass(it, data.weight) ?: return Invalid }
            val update = BodyUpdate(fatMass = fatMass, muscle = m.changed)
            return if (update == BodyUpdate()) Unchanged else Valid(update)
        }

        /** Un campo: `null` si no vale; si no, el valor nuevo o `null` en [Field.changed] si no ha cambiado. */
        private fun field(
            text: String,
            current: Double?,
            limits: ClosedFloatingPointRange<Double>,
            locale: Locale,
        ): Field? {
            val value = MetricInput.parse(text)
            val shown = current?.let { MetricInput.parse(MetricInput.format(it, locale)) }
            return when {
                value == null -> if (current == null) Field(null) else null
                value == shown -> Field(null)
                value in limits -> Field(value)
                else -> null
            }
        }

        private data class Field(val changed: Double?)
    }
}

private const val KG_PER_LB = 0.45359237
private const val CM_PER_IN = 2.54
