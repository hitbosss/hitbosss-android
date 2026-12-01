package com.hitbosss.presentation.feature.metrics

import com.hitbosss.domain.model.StrengthMark
import com.hitbosss.presentation.feature.upload.UploadWeights
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Fila de «Registros» del detalle de Fuerza (MTS-17.1): la marca (registro o Hit), su día local, la diferencia con la
 * marca anterior en el tiempo, aunque sea de otro período (`null` en la primera de todas), y su color ([tone], F15.42).
 */
data class StrengthRecord(val mark: StrengthMark, val date: LocalDate, val delta: Double?, val tone: TrendTone? = null) {
    /** Clave estable de la fila (para el menú ⋯): el id del registro o el del Hit. */
    val key: String get() = mark.key
}

/** Clave de una marca: `t{trainingId}` en un registro, `h{hitId}` en un Hit (con la fecha si no trae id). */
val StrengthMark.key: String
    get() = trainingId?.let { "t$it" } ?: hitId?.let { "h$it" } ?: "m$performedAt"

/**
 * Lo que se pinta de un período del detalle: «Mejor marca» ([best], la mayor del período), «Registros» ([count], todas
 * las marcas del período, registros y Hits), las filas de la más reciente a la más antigua y los puntos de la gráfica.
 */
data class StrengthEvolutionSummary(
    val period: EvolutionPeriod,
    val best: Double?,
    val count: Int,
    val records: List<StrengthRecord>,
    val points: List<StrengthChartPoint>,
)

/**
 * Detalle de Fuerza agrupado en la app (H10: el API solo da ventanas móviles; se pide `range=all` y se agrupa aquí por
 * períodos de calendario en la zona del móvil, como Físico).
 */
object StrengthEvolution {

    /** Las marcas en orden de tiempo; a la misma fecha, por id (la que se guardó después va detrás). */
    fun sorted(marks: List<StrengthMark>): List<StrengthMark> =
        marks.sortedWith(compareBy<StrengthMark> { it.performedAt }.thenBy { it.trainingId ?: it.hitId?.toLong() ?: 0L })

    /**
     * El período [period] de [marks]. Puntos: en Semana y Mes, uno por día con marca (la mejor del día; en el empate gana
     * el Hit) en `x` = día / (días − 1); en 6 meses y Año, uno por mes con marca (la mejor del mes) en `x` = mes /
     * (meses − 1). Delta de cada fila = su peso − el de la marca anterior; su color, con [rule] (F15.42).
     */
    fun summary(marks: List<StrengthMark>, period: EvolutionPeriod, zone: ZoneId, rule: TrendRule): StrengthEvolutionSummary {
        val ordered = sorted(marks)
        val records = ordered.mapIndexedNotNull { index, mark ->
            val date = mark.date(zone)
            if (date !in period) return@mapIndexedNotNull null
            val delta = if (index == 0) null else UploadWeights.sum(mark.weightKg, -ordered[index - 1].weightKg)
            StrengthRecord(mark, date, delta, delta?.let { rule.tone(it, mark.weightKg) })
        }.asReversed()
        val inPeriod = records.map { it.mark }
        return StrengthEvolutionSummary(
            period = period,
            best = inPeriod.maxOfOrNull { it.weightKg },
            count = records.size,
            records = records,
            points = points(inPeriod, period, zone),
        )
    }

    private fun points(marks: List<StrengthMark>, period: EvolutionPeriod, zone: ZoneId): List<StrengthChartPoint> {
        val days = StrengthEvolutionModel.bestPerDay(marks, zone)
        return when (period.range) {
            EvolutionRange.Week, EvolutionRange.Month -> {
                val last = ChronoUnit.DAYS.between(period.start, period.end).toFloat()
                days.map { StrengthChartPoint(ChronoUnit.DAYS.between(period.start, it.date) / last, it.weight, it.isHit) }
            }
            EvolutionRange.HalfYear, EvolutionRange.Year -> {
                val last = ChronoUnit.MONTHS.between(period.start, period.end.withDayOfMonth(1)).toFloat()
                days.groupBy { ChronoUnit.MONTHS.between(period.start, it.date.withDayOfMonth(1)) }
                    .map { (month, monthDays) ->
                        val best = monthDays.maxWith(compareBy<StrengthDay> { it.weight }.thenBy { it.isHit })
                        StrengthChartPoint(month / last, best.weight, best.isHit)
                    }
            }
        }.sortedBy { it.x }
    }

    private fun StrengthMark.date(zone: ZoneId): LocalDate = Instant.ofEpochSecond(performedAt).atZone(zone).toLocalDate()
}
