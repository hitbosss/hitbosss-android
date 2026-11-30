package com.hitbosss.core.format

import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.util.Locale

// Formato de cifras de la 4.0 (A19, ranking.md «Formato de cifras»): separadores del idioma de la app (es: miles
// «.», decimales «,»), redondeo a la mitad hacia arriba sobre el valor decimal que da el servidor (76.85 → 76,9 HP).
// El `locale` es el idioma con el que se resolvieron los recursos (es/en), no `Locale.getDefault()` ni
// `locales[0]` del sistema: con el sistema en fr saldría «1 412» con textos en español. Las mayúsculas («KG») las
// pone el estilo, no el texto.

/**
 * Peso con su unidad: «152,5 kg», «336.18 lbs», «60,45 kg», «220 kg». Hasta 2 decimales (los del API) sin ceros
 * sobrantes (ranking.md «Formato de cifras», profile.md, metrics-strength.md).
 */
fun formatWeight(weight: Weight, locale: Locale): String =
    "${formatWeightValue(weight.value, locale)} ${weight.unit.symbol}"

/** Solo la cifra del peso («152,5», «60,45»), para los componentes que pintan la unidad aparte. */
fun formatWeightValue(value: Double, locale: Locale): String =
    formatDecimal(value, locale, minFractionDigits = 0, maxFractionDigits = 2)

/**
 * Cifra de Progreso › Físico (metrics-physical.md «Números»): como mucho 1 decimal y sin «,0» final («70», «70,1»,
 * «17,8»): pesos, alturas, % de grasa e IMC.
 */
fun formatMetricValue(value: Double, locale: Locale): String =
    formatDecimal(value, locale, minFractionDigits = 0, maxFractionDigits = 1)

/**
 * Cifra de la lista de registros de Progreso (metrics-physical.md MTF-10.2): siempre con 1 decimal («71,0», «70,4»).
 */
fun formatMetricRecord(value: Double, locale: Locale): String =
    formatDecimal(value, locale, minFractionDigits = 1, maxFractionDigits = 1)

/** Símbolo de la unidad. Es el mismo en todos los idiomas (no es un texto traducible). */
val WeightUnit.symbol: String
    get() = when (this) {
        WeightUnit.Kg -> "kg"
        WeightUnit.Lbs -> "lbs"
    }

/** HitPoints con 1 decimal fijo: «90,2», «101,4», «90,0». */
fun formatHitPoints(value: Double, locale: Locale): String =
    formatDecimal(value, locale, minFractionDigits = 1, maxFractionDigits = 1)

/**
 * HitPoints del perfil y del vídeo de compartir (profile.md «Formato de números», Q16): hasta 2 decimales sin ceros
 * sobrantes, como el peso: «12.000», «1.980», «74,2», «158,89».
 */
fun formatHitPointsTrimmed(value: Double, locale: Locale): String =
    formatDecimal(value, locale, minFractionDigits = 0, maxFractionDigits = 2)

/**
 * HitPoints de la Calculadora (SET-08.1, F15.35) con 2 decimales fijos: «76,00», «76,50», «60,39», «0,00». Solo la
 * calculadora: el perfil y el vídeo de compartir usan [formatHitPointsTrimmed].
 */
fun formatHitPointsFixed2(value: Double, locale: Locale): String =
    formatDecimal(value, locale, minFractionDigits = 2, maxFractionDigits = 2)

/** Cantidades enteras con separador de miles: «1.412» (es), «1,412» (en). */
fun formatCount(value: Long, locale: Locale): String =
    formatDecimal(BigDecimal.valueOf(value), locale, minFractionDigits = 0, maxFractionDigits = 0)

fun formatCount(value: Int, locale: Locale): String = formatCount(value.toLong(), locale)

/** Altura en metros con 2 decimales desde los centímetros: 183 → «1,83» (es), «1.83» (en); 170 → «1,70» (login.md LOG-06.11). */
fun formatHeightMeters(centimeters: Int, locale: Locale): String =
    formatDecimal(BigDecimal.valueOf(centimeters.toLong(), 2), locale, minFractionDigits = 2, maxFractionDigits = 2)

/** Altura en pies y pulgadas desde las pulgadas totales: 71 → «5'11"», 72 → «6'0"» (igual en todos los idiomas). */
fun formatFeetInches(totalInches: Int): String = "${totalInches / INCHES_PER_FOOT}'${totalInches % INCHES_PER_FOOT}\""

private const val INCHES_PER_FOOT = 12

private fun formatDecimal(value: Double, locale: Locale, minFractionDigits: Int, maxFractionDigits: Int): String {
    if (!value.isFinite()) return value.toString()
    // valueOf usa la representación decimal más corta (76.85 → «76.85», no 76.8499…): el redondeo es el esperado.
    return formatDecimal(BigDecimal.valueOf(value), locale, minFractionDigits, maxFractionDigits)
}

/**
 * Agrupa a mano (de 3 en 3) con los símbolos del idioma, para que el resultado no dependa de los datos de CLDR de
 * cada plataforma: en español CLDR no agrupa números de 4 cifras («1412») y el Figma pide «1.412».
 */
private fun formatDecimal(value: BigDecimal, locale: Locale, minFractionDigits: Int, maxFractionDigits: Int): String {
    val symbols = DecimalFormatSymbols.getInstance(locale)
    val rounded = value.setScale(maxFractionDigits, RoundingMode.HALF_UP)
    val digits = rounded.abs().toPlainString()
    val integer = digits.substringBefore('.')
        .reversed().chunked(3).joinToString(symbols.groupingSeparator.toString()).reversed()
    val fraction = digits.substringAfter('.', "").trimEnd('0').padEnd(minFractionDigits, '0')
    val sign = if (rounded.signum() < 0) symbols.minusSign.toString() else ""
    return if (fraction.isEmpty()) "$sign$integer" else "$sign$integer${symbols.decimalSeparator}$fraction"
}
