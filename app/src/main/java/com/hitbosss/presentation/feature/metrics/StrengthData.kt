package com.hitbosss.presentation.feature.metrics

import com.hitbosss.domain.model.MetricGoal
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.StrengthMark
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Rangos de la tarjeta «Evolución» de Fuerza (MTS-15.1): Semana y Mes de calendario. */
enum class StrengthRange { Week, Month }

internal val StrengthRange.evolutionRange: EvolutionRange
    get() = when (this) {
        StrengthRange.Week -> EvolutionRange.Week
        StrengthRange.Month -> EvolutionRange.Month
    }

/**
 * La posición del usuario en el ranking v2 del ejercicio en la vista sin filtros (B33, API·D4): su fila ([me], `null` si
 * no tiene Hit en el ejercicio), los competidores de esa vista ([total]) y la fila inmediatamente por encima ([rival],
 * `null` si es el #1 o no compite).
 */
data class StrengthRanking(val me: RankingRow?, val total: Int, val rival: RankingRow?) {

    /** «Porcentaje de ranking» (B33): el top % = `ceil(posición / total × 100)`; sin fila propia, `null`. */
    val topPercent: Int? get() = me?.let { topPercent(it.position, total) }

    /**
     * «Te saca una ventaja de {n}»: lo que el rival levanta de más (en la unidad pedida al ranking). Con los mismos kilos
     * (va delante por HitPoints o por fecha), `null`: «Te saca una ventaja de 0 KG» no tiene sentido y la frase no sale.
     */
    val gap: Double?
        get() = if (me != null && rival != null) (rival.total.value - me.total.value).takeIf { it > 0.0 } else null

    companion object {
        /** `ceil(position / total × 100)` entre 1 y 100 (#1 de 50 → 2 %; único competidor → 100 %); sin total, `null`. */
        fun topPercent(position: Int, total: Int): Int? {
            if (total <= 0 || position <= 0) return null
            return ceil(position * 100.0 / total).toInt().coerceIn(1, 100)
        }
    }
}

/**
 * Progreso hacia el objetivo de fuerza (MTS-15.1): actual = mejor marca (registros ∪ Hits, del servidor) y objetivo;
 * % redondeado (125/135 → 93 %), barra `min(1, actual / objetivo)` y «Te faltan {objetivo − actual}». Alcanzado: 100 % y
 * sin «Te faltan» (como en Físico, F7.3).
 */
data class StrengthGoalProgress(val current: Double, val target: Double) {
    val progress: Float get() = if (target > 0.0) (current / target).coerceIn(0.0, 1.0).toFloat() else 0f
    val percent: Int get() = if (target > 0.0) (current / target * 100).roundToInt().coerceIn(0, 100) else 0
    val remaining: Double? get() = (target - current).takeIf { it > 0.0 }

    companion object {
        fun of(goal: MetricGoal): StrengthGoalProgress = StrengthGoalProgress(goal.currentValue, goal.targetValue)
    }
}

/** Mejor marca de un día (MTS-15.1): el peso y si es un Hit (en el empate gana el Hit). */
data class StrengthDay(val date: LocalDate, val weight: Double, val isHit: Boolean)

/** Lo que se pinta de un período de la tarjeta: sus días con marca, los puntos de la gráfica y la mejor marca. */
data class StrengthPeriodSummary(val period: EvolutionPeriod, val days: List<StrengthDay>, val points: List<StrengthChartPoint>) {
    val best: Double? get() = days.maxOfOrNull { it.weight }
}

/** Punto de la gráfica: [x] de 0 a 1 en el ancho del período (día / (días − 1)). */
data class StrengthChartPoint(val x: Float, val value: Double, val isHit: Boolean)

/**
 * Tarjeta «Evolución» de Fuerza (MTS-15.1, H11): el período de calendario de [range] que contiene hoy y el anterior.
 * «Semana actual» / «Semana pasada» = la mejor marca de cada período (el Figma pinta 125, la mejor de la semana, no la
 * media de las mejores por día de la 3.x: P9); la variación, la diferencia entre las dos (sin una de ellas, `null`).
 */
data class StrengthEvolutionModel(
    val current: StrengthPeriodSummary,
    val previous: StrengthPeriodSummary,
    val rule: TrendRule,
) {
    val change: Double? get() {
        val now = current.best ?: return null
        val before = previous.best ?: return null
        return now - before
    }

    /** Color de la variación (F15.42), con [rule]. */
    val trend: TrendTone? get() = change?.let { rule.tone(it, current.best!!) }

    companion object {
        fun of(marks: List<StrengthMark>, range: StrengthRange, today: LocalDate, zone: ZoneId, rule: TrendRule): StrengthEvolutionModel {
            val days = bestPerDay(marks, zone)
            val period = EvolutionPeriod.containing(range.evolutionRange, today)
            return StrengthEvolutionModel(summary(days, period), summary(days, period.previous), rule)
        }

        /**
         * Un punto por día (zona del móvil) = la mejor marca del día; en el empate gana el Hit, y el tipo del punto es el
         * de esa marca (lo que hacía la 3.x en `StrengthEvolutionCard`). Ordenados por fecha.
         */
        fun bestPerDay(marks: List<StrengthMark>, zone: ZoneId): List<StrengthDay> =
            marks.groupBy { Instant.ofEpochSecond(it.performedAt).atZone(zone).toLocalDate() }
                .map { (date, dayMarks) ->
                    val best = dayMarks.maxWith(compareBy<StrengthMark> { it.weightKg }.thenBy { it.isHit })
                    StrengthDay(date, best.weightKg, best.isHit)
                }
                .sortedBy { it.date }

        private fun summary(days: List<StrengthDay>, period: EvolutionPeriod): StrengthPeriodSummary {
            val inPeriod = days.filter { it.date in period }
            val last = ChronoUnit.DAYS.between(period.start, period.end).toFloat()
            val points = inPeriod.map {
                StrengthChartPoint(ChronoUnit.DAYS.between(period.start, it.date) / last, it.weight, it.isHit)
            }
            return StrengthPeriodSummary(period, inPeriod, points)
        }
    }
}
