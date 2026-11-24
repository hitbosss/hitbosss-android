package com.hitbosss.data.remote.dto

import com.hitbosss.data.remote.dto.v2.LoadInputDto
import kotlinx.serialization.Serializable

// Contrato /api/metrics (spec feature-metrics-api). Las masas/longitudes salen como {value, unit}
// ya en la unidad pedida (MeasurementDto, reutilizado de RankingDto); el mapper desenvuelve a Double.
// La entrada va plana + unit compartido.

// ===== Composición corporal =====

@Serializable
data class BodyCompositionDto(
    val weight: MeasurementDto? = null,
    val height: MeasurementDto? = null,
    val muscle: MeasurementDto? = null,
    val fat: MeasurementDto? = null,
    val weightMeasuredAt: Long? = null,
    val heightMeasuredAt: Long? = null,
    val muscleMeasuredAt: Long? = null,
    val fatMeasuredAt: Long? = null,
)

@Serializable
data class BodyHistoryPointDto(val id: Long? = null, val value: Double? = null, val unit: String? = null, val measuredAt: Long? = null)

/** POST /metrics/body-composition: campos planos (solo los provistos) + unit. */
@Serializable
data class UpdateBodyCompositionDto(
    val weight: Double? = null,
    val height: Double? = null,
    val muscle: Double? = null,
    val fat: Double? = null,
    val unit: String,
)

/** PATCH /metrics/body-composition/{metric}/points/{id}: edita el valor de un punto. */
@Serializable
data class UpdateBodyPointDto(val value: Double, val unit: String)

// ===== Tendencia (body-composition/trend) =====

/** Punto de serie: semana → {date, value}; mes → {weekStart, weekEnd, average, days}. */
@Serializable
data class SeriesPointDto(
    val date: Long? = null,
    val value: Double? = null,
    val weekStart: Long? = null,
    val weekEnd: Long? = null,
    val average: Double? = null,
    val days: List<SeriesPointDto>? = null,   // solo en mes: desglose diario (7 puntos) del bucket semanal
)

@Serializable
data class MetricSeriesDto(val unit: String? = null, val average: Double? = null, val points: List<SeriesPointDto> = emptyList())

@Serializable
data class TrendPeriodDto(
    val rangeStart: Long? = null,
    val rangeEnd: Long? = null,
    val weight: MetricSeriesDto? = null,
    val fat: MetricSeriesDto? = null,
    val muscle: MetricSeriesDto? = null,
)

@Serializable
data class TrendDto(val period: String? = null, val current: TrendPeriodDto? = null, val previous: TrendPeriodDto? = null)

// ===== Objetivos =====

@Serializable
data class GoalDto(val metric: String? = null, val target: MeasurementDto? = null, val current: MeasurementDto? = null, val createdAt: Long? = null, val reached: Boolean? = null)

@Serializable
data class CreateGoalRequestDto(val metric: String, val target: Double, val unit: String)

@Serializable
data class GoalHistoryEntryDto(
    val id: Long? = null,
    val target: MeasurementDto? = null,
    val createdAt: Long? = null,
    val archivedAt: Long? = null,
    val reached: Boolean? = null,
)

// ===== Fuerza =====

@Serializable
data class StrengthStatsDto(
    val accumulatedImprovement: MeasurementDto? = null,
    val progressRate: MeasurementDto? = null,
    val communityAdvantage: MeasurementDto? = null,
    val rankingPercentage: Double? = null,
)

/** El ejercicio va en el path → no se repite en cada item. */
@Serializable
data class TrainingEntryDto(val weight: MeasurementDto? = null, val performedAt: Long? = null)

/** Punto de evolución: entreno manual o HIT real, etiquetado por `type` (training|hit). */
@Serializable
data class EvolutionPointDto(
    val weight: MeasurementDto? = null,
    val createdAt: Long? = null,       // fecha de la marca (eje X) — convención de la API (antes venía como performedAt)
    val type: String? = null,
    val trainingId: Long? = null,      // solo en type=training: id del entreno (para editar/borrar)
    // Solo en type=hit: para abrir/pintar el HIT sin depender del ranking/perfil.
    val hitId: Int? = null,
    val videoUrl: String? = null,
    val performedAt: Double? = null,   // segundo del vídeo (seek), como en ranking/perfil; null en training
    val wilksScore: Double? = null,    // "POINTS" del overlay
    val levelWeight: String? = null,   // badge de nivel por peso
    val levelWilks: String? = null,    // badge de nivel por Wilks
)

/** Mejor marca (HIT) por ejercicio — para la comparativa y el ownBest sin cruzar participations. */
@Serializable
data class StrengthBestDto(val exercise: String? = null, val best: MeasurementDto? = null)

@Serializable
data class CreateTrainingRequestDto(val weight: Double, val unit: String, val performedAt: Long? = null)

/**
 * Alta de un registro con el desglose (4.0, API·P14): `load` en `unit` (`metric`/`imperial`), como en `POST /v2/hits`.
 * El servidor suma el total.
 */
@Serializable
data class CreateTrainingLoadRequestDto(
    val load: List<LoadInputDto>,
    val unit: String,
    val performedAt: Long? = null,
)

/**
 * Edición de un registro: `weight` siempre (lo que entiende un API sin desglose) y, si se conoce, `load` en `unit` (con
 * F6.7 del API, `load` manda y se conserva el desglose; sin él, el servidor vuelve al desglose por defecto).
 */
@Serializable
data class UpdateTrainingRequestDto(
    val weight: Double,
    val unit: String,
    val performedAt: Long? = null,
    val load: List<LoadInputDto>? = null,
)

/**
 * Respuesta 201 del alta: `{success: true}`; el `id` del registro creado solo si el API ya lo devuelve (G4, aditivo).
 * Sin él, la app lo busca en la evolución (B19).
 */
@Serializable
data class CreatedTrainingDto(val success: Boolean? = null, val id: Long? = null)

/** Objetivo de fuerza por ejercicio: la respuesta reutiliza GoalDto (sin metric); el body es {target, unit}. */
@Serializable
data class CreateStrengthGoalRequestDto(val target: Double, val unit: String)

// ===== Fotos de progreso =====

@Serializable
data class ProgressPhotoDto(
    val id: Long? = null,
    val photoUrl: String? = null,
    val takenAt: Long? = null,
    val weight: MeasurementDto? = null,
    val fat: MeasurementDto? = null,
    val muscle: MeasurementDto? = null,
)
