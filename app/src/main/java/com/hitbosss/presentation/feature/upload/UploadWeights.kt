package com.hitbosss.presentation.feature.upload

import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Reglas del peso de Subir Hit (upload.md UPL-10): lo que se escribe en Discos y Barra, el redondeo al salir del campo,
 * los valores por defecto (B39) y la comparación con el récord de la tarjeta «Peso total» (C1–C6). Puras: las prueba
 * `UploadWeightsTest` y las usa el ViewModel.
 */
internal object UploadWeights {

    /** Cifras enteras y decimales que admite un campo (el tope del total es [maxTotal]; 2 decimales del API). */
    private const val MAX_INTEGER_DIGITS = 4
    private const val MAX_DECIMALS = 2

    /**
     * Texto que admite un campo a partir de lo que se escribió: solo cifras y **un** separador decimal («,» o «.», los
     * dos valen, UPL-10), como mucho [MAX_INTEGER_DIGITS] cifras enteras y [MAX_DECIMALS] decimales. Lo demás (el «−» y
     * el espacio del teclado numérico, un segundo separador) se descarta. `null` si el cambio no se acepta (el campo se
     * queda como estaba).
     */
    fun sanitize(input: String): String? {
        val kept = input.filter { it.isDigit() || it == ',' || it == '.' }
        val separators = kept.count { it == ',' || it == '.' }
        if (separators > 1) return null
        val integer = kept.takeWhile { it.isDigit() }
        val decimals = kept.substringAfter(',', kept.substringAfter('.', "")).takeIf { separators == 1 }.orEmpty()
        if (integer.length > MAX_INTEGER_DIGITS || decimals.length > MAX_DECIMALS) return null
        return kept
    }

    /** Valor de un campo («172,5», «20.», «,5»); vacío o sin cifras → `null`. */
    fun parse(text: String): Double? {
        if (text.none { it.isDigit() }) return null
        return text.replace(',', '.').let { if (it.endsWith('.')) it.dropLast(1) else it }
            .let { if (it.startsWith('.')) "0$it" else it }
            .toDoubleOrNull()
    }

    /**
     * Texto de un campo para [value] en el idioma de la app («172,5» en español), hasta 2 decimales y **sin** separador
     * de miles: el campo se vuelve a leer con [parse] y un «1.200» sería 1,2.
     */
    fun format(value: Double, locale: Locale): String =
        BigDecimal.valueOf(value).setScale(MAX_DECIMALS, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
            .replace('.', DecimalFormatSymbols.getInstance(locale).decimalSeparator)

    /**
     * Paso del redondeo al salir del campo: 2,5 kg (UPL-10.5) y, en libras, 5 lb (P13 sin decidir: el disco más pequeño
     * habitual en lbs es de 2,5 lb por lado, como 1,25 kg por lado da los 2,5 kg).
     */
    fun step(unit: WeightUnit): Double = when (unit) {
        WeightUnit.Kg -> 2.5
        WeightUnit.Lbs -> 5.0
    }

    /** Al múltiplo de [step] más cercano (las mitades, hacia arriba). */
    fun round(value: Double, unit: WeightUnit): Double {
        val step = BigDecimal.valueOf(step(unit))
        return BigDecimal.valueOf(value).divide(step, 0, RoundingMode.HALF_UP).multiply(step).toDouble()
    }

    /**
     * Tope del peso de un Hit en la app (F15.17; el API no pone máximo): 500 kg o, en libras, 1102 (500 kg = 1102,31 lb,
     * redondeado al entero como la calculadora).
     */
    fun maxTotal(unit: WeightUnit): Double = when (unit) {
        WeightUnit.Kg -> MAX_TOTAL_KG
        WeightUnit.Lbs -> MAX_TOTAL_LB
    }

    /**
     * Discos + barra por encima de [maxTotal], contados como se mandarán (cada uno redondeado a su paso, [round]): 501
     * kg escritos se quedan en 500 al salir del campo y valen.
     */
    fun exceedsMax(plates: Double, bar: Double, unit: WeightUnit): Boolean =
        sum(round(plates, unit), round(bar, unit)) > maxTotal(unit)

    private const val MAX_TOTAL_KG = 500.0
    private const val MAX_TOTAL_LB = 1102.0

    /** Barra por defecto sin HIT previo (B39): 20 kg o 45 lb. */
    fun defaultBar(unit: WeightUnit): Double = when (unit) {
        WeightUnit.Kg -> 20.0
        WeightUnit.Lbs -> 45.0
    }

    /** Suma con 2 decimales (lo que guarda el servidor), sin arrastrar errores de coma flotante. */
    fun sum(vararg values: Double): Double =
        values.fold(BigDecimal.ZERO) { acc, v -> acc + BigDecimal.valueOf(v) }.setScale(MAX_DECIMALS, RoundingMode.HALF_UP).toDouble()

    /**
     * Tag de comparación con el récord (tu mejor Hit del ejercicio). Prioridad (P6, la propuesta de upload.md): sin
     * récord → [WeightComparison.FirstHit]; nivel nuevo por encima del del récord → [WeightComparison.LevelUp]; por
     * debajo → [WeightComparison.LevelDown]; si no, según la diferencia. La diferencia, siempre contra el récord.
     * `null` si el récord está en otra unidad (no debería pasar: se piden en la del usuario).
     */
    fun compare(total: Weight, level: Level, record: Weight?, recordLevel: Level?): WeightComparison? {
        if (record == null) return WeightComparison.FirstHit
        if (record.unit != total.unit) return null
        val diff = sum(total.value, -record.value)
        val difference = Weight(kotlin.math.abs(diff), total.unit)
        if (recordLevel != null && level.ordinal != recordLevel.ordinal) {
            return if (level.ordinal > recordLevel.ordinal) WeightComparison.LevelUp(difference) else WeightComparison.LevelDown(difference)
        }
        return when {
            diff > 0 -> WeightComparison.Beats(difference)
            diff < 0 -> WeightComparison.Below(difference)
            else -> WeightComparison.Equals
        }
    }
}

/** Tag de comparación de la tarjeta «Peso total» (upload.md C1–C6). [difference] va sin signo. */
sealed interface WeightComparison {
    /** C1 «Superas tu récord · +7,5 kg». */
    data class Beats(val difference: Weight) : WeightComparison

    /** C2 «Igualas tu récord». */
    data object Equals : WeightComparison

    /** C3 «No superas tu récord · −2,5 kg». */
    data class Below(val difference: Weight) : WeightComparison

    /** C4 «Tu primer Hit». */
    data object FirstHit : WeightComparison

    /** C5 «Subes de nivel · +17,5 kg». */
    data class LevelUp(val difference: Weight) : WeightComparison

    /** C6 «Bajas de nivel · −12,5 kg». */
    data class LevelDown(val difference: Weight) : WeightComparison
}
