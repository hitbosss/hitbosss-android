package com.hitbosss.presentation.feature.metrics

import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.util.BodyFat
import com.hitbosss.domain.util.BodyLimits
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Campo con el valor de una métrica (objetivo, registro): lo que se manda al API (peso y músculo tal cual, en kg o lbs;
 * la grasa, escrita en %, en masa con [weight], B21) o `null` si no vale (vacío, fuera de los límites de H6 o grasa sin
 * peso: «Guardar» desactivado, B45).
 */
internal object MetricField {
    fun apiValue(metric: GoalMetric, text: String, system: MeasureSystem, weight: Double?): Double? {
        val value = MetricInput.parse(text) ?: return null
        return when (metric) {
            GoalMetric.Weight -> value.takeIf { it in BodyLimits.weight(system) }
            GoalMetric.Muscle -> value.takeIf { it in BodyLimits.muscle(system) }
            GoalMetric.Fat -> value.takeIf { it in BodyLimits.fatPercent }?.let { BodyFat.mass(it, weight) }
        }
    }
}

/** Lo que manda «Añadir registro» (MTF-07.2) en `POST metrics/body-composition`: solo esa métrica. */
internal fun GoalMetric.bodyUpdate(apiValue: Double): BodyUpdate = when (this) {
    GoalMetric.Weight -> BodyUpdate(weight = apiValue)
    GoalMetric.Fat -> BodyUpdate(fatMass = apiValue)
    GoalMetric.Muscle -> BodyUpdate(muscle = apiValue)
}

/**
 * Hoja «Editar registro de {métrica}» (MTF-11.3) abierta para [reading]: [value] = texto del campo en la unidad de la
 * pantalla (la grasa en %). La fecha es la del registro y no se cambia (B22, H2).
 */
data class RecordEdit(
    val reading: EvolutionReading,
    val value: String,
    val canSave: Boolean = true,
    val saving: Boolean = false,
)

/**
 * Un `PATCH metrics/body-composition/{metric}/points/{id}`: [apiValue] en la unidad del API (la grasa en masa) y
 * [shownValue] tal como se pinta (la grasa en %), para poner la fila al día sin esperar a la recarga.
 */
data class RecordUpdate(val readingId: Long, val apiValue: Double, val shownValue: Double)

/** Fecha del campo «Fecha» de las hojas de registro («15/06/2026», MTF-07.2 y 11.3). */
internal fun recordFieldDate(date: LocalDate): String = RECORD_FIELD_DATE.format(date)

private val RECORD_FIELD_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ROOT)
