package com.hitbosss.data.mapper

import com.hitbosss.data.remote.dto.BodyCompositionDto
import com.hitbosss.data.remote.dto.BodyHistoryPointDto
import com.hitbosss.data.remote.dto.GoalDto
import com.hitbosss.data.remote.dto.GoalHistoryEntryDto
import com.hitbosss.data.remote.dto.MeasurementDto
import com.hitbosss.data.remote.dto.ProgressPhotoDto
import com.hitbosss.data.remote.dto.StrengthStatsDto
import com.hitbosss.data.remote.dto.EvolutionPointDto
import com.hitbosss.data.remote.dto.TrainingEntryDto
import com.hitbosss.domain.model.BodyComposition
import com.hitbosss.domain.model.BodyHistoryPoint
import com.hitbosss.domain.model.GoalHistoryEntry
import com.hitbosss.domain.model.MetricGoal
import com.hitbosss.domain.model.ProgressPhoto
import com.hitbosss.domain.model.StrengthStats
import com.hitbosss.domain.model.StrengthMark

// El valor ya viene en la unidad pedida; nos quedamos con el número (la etiqueta la pone la UI).
private fun MeasurementDto?.value(): Double? = this?.value

fun BodyCompositionDto.toDomain(): BodyComposition = BodyComposition(
    weightKg = weight.value(),
    heightCm = height.value(),
    muscleKg = muscle.value(),
    fatKg = fat.value(),
    weightMeasuredAt = weightMeasuredAt,
    heightMeasuredAt = heightMeasuredAt,
    muscleMeasuredAt = muscleMeasuredAt,
    fatMeasuredAt = fatMeasuredAt,
)

fun BodyHistoryPointDto.toDomain(): BodyHistoryPoint? {
    val v = value ?: return null
    val at = measuredAt ?: return null
    return BodyHistoryPoint(id ?: return null, v, at)
}

fun GoalDto.toDomain(): MetricGoal? {
    val m = metric ?: return null
    val t = target.value() ?: return null
    return MetricGoal(metric = m, targetValue = t, reached = reached)
}

/**
 * Objetivo de fuerza: metric placeholder "strength". `current`/`reached` los da el SERVIDOR contando
 * entrenos + HITs (getBestLift) → no se recalcula en cliente (fuente única, sin divergencia iOS/Android).
 */
fun GoalDto.toStrengthDomain(): MetricGoal? {
    val t = target.value() ?: return null
    val cur = current.value() ?: 0.0
    val prog = if (t > 0.0 && cur > 0.0) (cur / t).coerceIn(0.0, 1.0) else 0.0
    return MetricGoal(metric = "strength", targetValue = t, currentValue = cur, progress = prog, reached = reached)
}

fun GoalHistoryEntryDto.toDomain(): GoalHistoryEntry? {
    val t = target.value() ?: return null
    val at = createdAt ?: return null
    return GoalHistoryEntry(id = id, targetValue = t, createdAt = at, archivedAt = archivedAt, reached = reached)
}

fun StrengthStatsDto.toDomain(): StrengthStats = StrengthStats(
    accumulatedImprovementKg = accumulatedImprovement.value(),
    progressRateKgPerMonth = progressRate.value(),
    communityAdvantageKg = communityAdvantage.value(),
    rankingPercentage = rankingPercentage,
)

fun EvolutionPointDto.toDomain(): StrengthMark? {
    val w = weight.value() ?: return null
    val at = createdAt ?: return null              // fecha (eje X) — convención de la API
    return StrengthMark(
        weightKg = w, performedAt = at, isHit = type == "hit",
        trainingId = trainingId,
        hitId = hitId, videoUrl = videoUrl,
        videoSecond = performedAt,                 // seek = performedAt de la API (segundo del vídeo)
        wilksScore = wilksScore, levelWeight = levelWeight, levelWilks = levelWilks,
    )
}

/**
 * Registro de la lista `GET …/trainings` como marca (sin Hit) con su desglose; `null` sin id, peso o fecha. Una entrada
 * del desglose que no se entiende se descarta (el total sigue siendo el del servidor).
 */
fun TrainingEntryDto.toStrengthMark(): StrengthMark? {
    val trainingId = id ?: return null
    val w = weight.value() ?: return null
    val at = performedAt ?: return null
    return StrengthMark(
        weightKg = w, performedAt = at, isHit = false, trainingId = trainingId,
        load = load?.mapNotNull { it.toDomain() },
    )
}

fun ProgressPhotoDto.toDomain(): ProgressPhoto? {
    val url = photoUrl ?: return null
    val at = takenAt ?: return null
    return ProgressPhoto(id = id, photoUrl = url, takenAt = at, weightKg = weight.value(), fatKg = fat.value(), muscleKg = muscle.value())
}
