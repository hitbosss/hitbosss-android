package com.hitbosss.presentation.feature.metrics

import com.hitbosss.domain.model.GoalHistoryEntry
import com.hitbosss.domain.util.BodyFat
import com.hitbosss.domain.util.BodyLimits
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Métricas con objetivo (M3), en el orden del carrusel; [apiKey] = `metric` de `/metrics/goals`. */
enum class GoalMetric(val apiKey: String) { Weight("weight"), Fat("fat"), Muscle("muscle") }

/**
 * Objetivo activo de `GET metrics/goals`: [target] en la unidad del API (peso y músculo en kg o lbs; la grasa, en
 * **masa**, B21) y [reached] tal como lo calcula el servidor (con la dirección real, por el valor de partida).
 */
data class ActiveGoal(val target: Double, val reached: Boolean?)

/** Historial de objetivos de una métrica (MTF-06.2): se pide al desplegarlo. */
sealed interface GoalHistoryState {
    data object Loading : GoalHistoryState
    data class Loaded(val entries: List<GoalHistoryEntry>) : GoalHistoryState
}

/**
 * Objetivos de Físico: el activo de cada métrica (sin entrada = sin objetivo) y el historial de las que están
 * desplegadas (una métrica está desplegada si tiene entrada en [history]).
 */
data class PhysicalGoals(
    val active: Map<GoalMetric, ActiveGoal> = emptyMap(),
    val history: Map<GoalMetric, GoalHistoryState> = emptyMap(),
)

/** Hacia dónde va un objetivo. */
enum class GoalDirection { Up, Down }

/**
 * Lo que pinta la tarjeta de objetivo (M3, H7), en la unidad de la tarjeta (la grasa en %, B21): valor actual, objetivo,
 * progreso de 0 a 1 y lo que falta (`null` = no se pinta «Te faltan…»: alcanzado o sin datos).
 */
data class GoalProgress(
    val current: Double?,
    val target: Double?,
    val progress: Float,
    val remaining: Double?,
    val reached: Boolean,
) {
    /** El % de la fila «Progreso», redondeado sin decimales. */
    val percent: Int get() = (progress * PERCENT).roundToInt()

    companion object {

        /**
         * Progreso de [goal] con las medidas actuales de [data] (H7: el API no da el actual ni el valor de partida).
         * Se calcula con las cifras tal como se ven (1 decimal) para que «Te faltan» cuadre con lo pintado.
         *
         * Progreso = actual/objetivo si se sube y objetivo/actual si se baja, acotado a 0–1; alcanzado = 1. La grasa
         * se pasa a % con el último peso ([BodyFat]); sin peso no hay cifras.
         */
        fun of(metric: GoalMetric, goal: ActiveGoal, data: PhysicalData): GoalProgress {
            val current = data.current(metric)?.let(::rounded)
            val target = data.shownValue(metric, goal.target)?.let(::rounded)
            if (current == null || target == null) {
                return GoalProgress(current, target, if (goal.reached == true) 1f else 0f, null, goal.reached == true)
            }
            val direction = direction(metric, current, target, goal.reached)
            val reachedNow = when (direction) {
                GoalDirection.Up -> current >= target
                GoalDirection.Down -> current <= target
            }
            val reached = goal.reached ?: reachedNow
            val progress = when {
                reached -> 1.0
                current <= 0.0 || target <= 0.0 -> 0.0
                direction == GoalDirection.Up -> current / target
                else -> target / current
            }.coerceIn(0.0, 1.0)
            val remaining = rounded(abs(target - current)).takeIf { !reached && it > 0.0 }
            return GoalProgress(current, target, progress.toFloat(), remaining, reached)
        }

        /**
         * Dirección del objetivo (M3: «por el valor de partida si se conoce; si no, peso y músculo suben y la grasa
         * baja»). El valor de partida no llega, pero el `reached` del servidor se calcula con él: con el actual por
         * debajo del objetivo, «no alcanzado» solo puede ser subir y «alcanzado» solo puede ser bajar (y al revés por
         * encima). Sin `reached` o con el actual igual al objetivo, la regla por defecto.
         */
        fun direction(metric: GoalMetric, current: Double?, target: Double, reached: Boolean?): GoalDirection {
            if (reached == null || current == null || current == target) return defaultDirection(metric)
            val below = current < target
            return if (reached != below) GoalDirection.Up else GoalDirection.Down
        }

        /** Regla por defecto (la `legacyDirection` del servidor): la grasa baja; el peso y el músculo suben. */
        fun defaultDirection(metric: GoalMetric): GoalDirection =
            if (metric == GoalMetric.Fat) GoalDirection.Down else GoalDirection.Up

        private fun rounded(value: Double): Double =
            BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).toDouble()

        private const val PERCENT = 100
    }
}

/** Valor actual de [metric] en la unidad de la tarjeta (la grasa en %). */
internal fun PhysicalData.current(metric: GoalMetric): Double? = when (metric) {
    GoalMetric.Weight -> weight
    GoalMetric.Fat -> fatPercent
    GoalMetric.Muscle -> muscle
}

/**
 * Un valor del API ([apiValue]: un objetivo, un registro del historial) en la unidad de la tarjeta: la masa de grasa pasa
 * a % con el último peso (B21).
 */
internal fun PhysicalData.shownValue(metric: GoalMetric, apiValue: Double): Double? = when (metric) {
    GoalMetric.Fat -> BodyFat.percent(apiValue, weight)
    GoalMetric.Weight, GoalMetric.Muscle -> apiValue
}

/**
 * Campo «Objetivo» de la hoja (MTF-03.2): el valor que se manda a `POST metrics/goals` (en la unidad del API: la grasa
 * en masa con el último peso, B21) o `null` si no vale (vacío, fuera de los límites de H6 o grasa sin peso: B45).
 */
internal object GoalForm {
    fun target(metric: GoalMetric, text: String, data: PhysicalData): Double? {
        val value = MetricInput.parse(text) ?: return null
        return when (metric) {
            GoalMetric.Weight -> value.takeIf { it in BodyLimits.weight(data.system) }
            GoalMetric.Muscle -> value.takeIf { it in BodyLimits.muscle(data.system) }
            GoalMetric.Fat -> value.takeIf { it in BodyLimits.fatPercent }?.let { BodyFat.mass(it, data.weight) }
        }
    }
}

/**
 * Fechas de una fila del historial (M3): en curso, solo el inicio («01/03/26»); archivado, inicio y fin
 * («01/11/25 – 15/02/26»). Fechas del API en segundos Unix, en la zona del móvil.
 */
internal object GoalDates {
    private val FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yy", Locale.ROOT)

    fun of(entry: GoalHistoryEntry, zone: ZoneId = ZoneId.systemDefault()): Pair<String, String?> =
        format(entry.createdAt, zone) to entry.archivedAt?.let { format(it, zone) }

    private fun format(seconds: Long, zone: ZoneId): String = FORMAT.format(Instant.ofEpochSecond(seconds).atZone(zone))
}
