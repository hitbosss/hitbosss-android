package com.hitbosss.presentation.feature.metrics

import com.hitbosss.domain.model.BodyHistoryPoint
import com.hitbosss.domain.util.BodyFat
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Rangos de la evolución: la tarjeta (M4) tiene Semana y Mes; el detalle (MTF-10.2), los cuatro. */
enum class EvolutionRange { Week, Month, HalfYear, Year }

/**
 * Período de calendario (H4), con los dos extremos incluidos, en fechas locales: semana de lunes a domingo, mes natural,
 * los últimos 6 meses naturales hasta el mes de la fecha (la nota del Figma: «Últimos 6 meses»; en julio, «Febrero –
 * julio»; las flechas se mueven de 6 en 6) o año natural.
 */
data class EvolutionPeriod(val range: EvolutionRange, val start: LocalDate) {

    val end: LocalDate
        get() = shift(1).start.minusDays(1)

    operator fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(end)

    /** El período [by] veces más adelante (negativo: atrás). */
    fun shift(by: Int): EvolutionPeriod = copy(
        start = when (range) {
            EvolutionRange.Week -> start.plusWeeks(by.toLong())
            EvolutionRange.Month -> start.plusMonths(by.toLong())
            EvolutionRange.HalfYear -> start.plusMonths(HALF_YEAR_MONTHS * by.toLong())
            EvolutionRange.Year -> start.plusYears(by.toLong())
        },
    )

    val previous: EvolutionPeriod get() = shift(-1)

    companion object {
        private const val HALF_YEAR_MONTHS = 6

        /** El período de [range] que contiene [date]. */
        fun containing(range: EvolutionRange, date: LocalDate): EvolutionPeriod = EvolutionPeriod(
            range,
            when (range) {
                EvolutionRange.Week -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                EvolutionRange.Month -> date.withDayOfMonth(1)
                EvolutionRange.HalfYear -> date.withDayOfMonth(1).minusMonths(HALF_YEAR_MONTHS - 1L)
                EvolutionRange.Year -> LocalDate.of(date.year, 1, 1)
            },
        )
    }
}

/** Un registro del historial en la unidad de la tarjeta (la grasa en %) y su día local. */
data class EvolutionReading(val id: Long, val value: Double, val measuredAt: Long, val date: LocalDate)

/**
 * Fila de «Registros» (MTF-10.2): el registro, su diferencia con el anterior (`null` en el primero de todos) y el color
 * de esa diferencia ([tone], F15.42; `null` sin diferencia).
 */
data class EvolutionRecord(val reading: EvolutionReading, val delta: Double?, val tone: TrendTone? = null)

/** Punto de la gráfica: [x] de 0 a 1 en el ancho del período (ver [Evolution.summary]). */
data class EvolutionPoint(val x: Float, val value: Double)

/**
 * Lo que se pinta de un período: [average] = media de la última lectura de cada día (el criterio del servidor en
 * `trend`), [count] = registros del período, [records] del más reciente al más antiguo y los puntos de la gráfica.
 */
data class EvolutionSummary(
    val period: EvolutionPeriod,
    val average: Double?,
    val count: Int,
    val records: List<EvolutionRecord>,
    val points: List<EvolutionPoint>,
)

/**
 * Agrupación de la evolución en la app (H4: el API solo da ventanas móviles, así que se pide el historial y se agrupa
 * aquí por períodos de calendario en la zona del móvil).
 */
object Evolution {

    /**
     * Registros del historial (`GET metrics/body-composition/history`) en la unidad de la tarjeta: [convert] pasa cada
     * valor del API con su día local (`null` = no se puede y el registro no se pinta). Orden: por fecha y, a la misma,
     * por `id` (el último es el que se guardó después).
     */
    fun readings(
        history: List<BodyHistoryPoint>,
        zone: ZoneId,
        convert: (value: Double, date: LocalDate) -> Double? = { value, _ -> value },
    ): List<EvolutionReading> =
        history.mapNotNull { point ->
            val date = Instant.ofEpochSecond(point.measuredAt).atZone(zone).toLocalDate()
            val value = convert(point.value, date) ?: return@mapNotNull null
            EvolutionReading(point.id, value, point.measuredAt, date)
        }.sortedWith(compareBy<EvolutionReading> { it.measuredAt }.thenBy { it.id })

    /**
     * Registros de grasa en % (B21): cada masa con el último peso registrado ese día o antes ([weights], el historial de
     * peso); sin ninguno, con [currentWeight]. Así un cambio de peso no inventa una bajada de grasa. La cuenta, en
     * [BodyFat].
     */
    fun fatReadings(
        fat: List<BodyHistoryPoint>,
        weights: List<BodyHistoryPoint>,
        currentWeight: Double?,
        zone: ZoneId,
    ): List<EvolutionReading> {
        val byDay = readings(weights, zone)
        return readings(fat, zone) { mass, date -> BodyFat.percent(mass, weightOn(date, byDay, currentWeight)) }
    }

    /**
     * El peso con que se pasa a % (o a masa) la grasa de [date] (B21): el último de [weights] (registros de peso
     * ordenados como da [readings]) de ese día o antes; sin ninguno, [currentWeight].
     */
    fun weightOn(date: LocalDate, weights: List<EvolutionReading>, currentWeight: Double?): Double? =
        weights.lastOrNull { !it.date.isAfter(date) }?.value ?: currentWeight

    /** Los registros de [metric] en la unidad de la tarjeta (la grasa con [fatReadings], el resto tal cual). */
    fun readingsOf(
        metric: GoalMetric,
        history: List<BodyHistoryPoint>,
        weights: List<BodyHistoryPoint>,
        currentWeight: Double?,
        zone: ZoneId,
    ): List<EvolutionReading> = when (metric) {
        GoalMetric.Fat -> fatReadings(history, weights, currentWeight, zone)
        GoalMetric.Weight, GoalMetric.Muscle -> readings(history, zone)
    }

    /**
     * El período [period] de [readings] (ordenados como da [readings]).
     *
     * Puntos de la gráfica: en Semana y Mes, uno por día con dato (la última lectura del día) en `x` = día / (días − 1);
     * en 6 meses y Año, uno por mes con dato (la media de sus días) en `x` = mes / (meses − 1).
     *
     * Delta de cada fila = su valor − el del registro anterior, aunque sea de otro período (MTF-10.2: 70,2 − 70,6 =
     * −0,4), con los dos valores redondeados a 1 decimal como se pintan; su color, con [rule] (F15.42).
     */
    fun summary(readings: List<EvolutionReading>, period: EvolutionPeriod, rule: TrendRule): EvolutionSummary {
        val records = readings.mapIndexedNotNull { index, reading ->
            if (reading.date !in period) return@mapIndexedNotNull null
            val delta = if (index == 0) null else rounded(rounded(reading.value) - rounded(readings[index - 1].value))
            EvolutionRecord(reading, delta, delta?.let { rule.tone(it, rounded(reading.value)) })
        }.asReversed()
        val days = records.asReversed().associate { it.reading.date to it.reading.value }
        return EvolutionSummary(
            period = period,
            average = days.values.takeIf { it.isNotEmpty() }?.average(),
            count = records.size,
            records = records,
            points = points(days, period),
        )
    }

    /** Diferencia entre dos medias tal como se pintan (1 decimal): «Has perdido 0,1 KG» con 70 y 70,1. */
    fun change(current: Double?, previous: Double?): Double? {
        if (current == null || previous == null) return null
        return rounded(rounded(current) - rounded(previous))
    }

    private fun points(days: Map<LocalDate, Double>, period: EvolutionPeriod): List<EvolutionPoint> = when (period.range) {
        EvolutionRange.Week, EvolutionRange.Month -> {
            val last = ChronoUnit.DAYS.between(period.start, period.end).toFloat()
            days.map { (date, value) -> EvolutionPoint(ChronoUnit.DAYS.between(period.start, date) / last, value) }
        }
        EvolutionRange.HalfYear, EvolutionRange.Year -> {
            val last = ChronoUnit.MONTHS.between(period.start, period.end.withDayOfMonth(1)).toFloat()
            days.entries.groupBy { ChronoUnit.MONTHS.between(period.start, it.key.withDayOfMonth(1)) }
                .map { (month, entries) -> EvolutionPoint(month / last, entries.map { it.value }.average()) }
        }
    }.sortedBy { it.x }

    internal fun rounded(value: Double): Double = BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).toDouble()
}

/**
 * Tarjeta de evolución (M4) de una métrica: el período de [range] que contiene [today] y el anterior («Semana actual» /
 * «Semana pasada»), la diferencia entre sus medias (la línea «Has perdido…») y su color ([trend], con [rule]: F15.42).
 */
data class EvolutionCardModel(val current: EvolutionSummary, val previous: EvolutionSummary, val rule: TrendRule) {
    val change: Double? get() = Evolution.change(current.average, previous.average)

    val trend: TrendTone? get() = change?.let { rule.tone(it, Evolution.rounded(current.average!!)) }

    companion object {
        fun of(readings: List<EvolutionReading>, range: EvolutionRange, today: LocalDate, rule: TrendRule): EvolutionCardModel {
            val period = EvolutionPeriod.containing(range, today)
            return EvolutionCardModel(
                Evolution.summary(readings, period, rule), Evolution.summary(readings, period.previous, rule), rule,
            )
        }
    }
}
