package com.hitbosss.domain.repository

import com.hitbosss.domain.model.BodyComposition
import com.hitbosss.domain.model.BodyHistoryPoint
import com.hitbosss.domain.model.BodyTrend
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.GoalHistoryEntry
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.MetricGoal
import com.hitbosss.domain.model.ProgressPhoto
import com.hitbosss.domain.model.StrengthStats
import com.hitbosss.domain.model.StrengthMark
import java.io.File

/** Métricas (contrato /api/metrics). Usuario = token; unidad = measurementSystem del usuario. */
interface MetricsRepository {
    suspend fun getBodyComposition(unit: String): Result<BodyComposition?>
    suspend fun getBodyCompositionHistory(metric: String, range: String, unit: String): Result<List<BodyHistoryPoint>>
    suspend fun getBodyTrend(period: String, unit: String, tzOffset: Int): Result<BodyTrend>
    suspend fun updateBodyComposition(
        weight: Double? = null, height: Double? = null,
        muscle: Double? = null, fat: Double? = null, unit: String,
    ): Result<Unit>
    suspend fun updateBodyPoint(metric: String, pointId: Long, value: Double, unit: String): Result<Unit>
    suspend fun deleteBodyPoint(metric: String, pointId: Long): Result<Unit>

    suspend fun getGoal(metric: String, unit: String): Result<MetricGoal?>
    suspend fun createGoal(metric: String, target: Double, unit: String): Result<MetricGoal>
    suspend fun getGoalHistory(metric: String, unit: String): Result<List<GoalHistoryEntry>>
    suspend fun deleteGoal(goalId: Long): Result<Unit>

    suspend fun getProgressPhotos(unit: String): Result<List<ProgressPhoto>>
    /**
     * Sube [photo] (JPEG de ≤ 5 MB) con `POST metrics/progress-photos`: el servidor la ata a la última composición y
     * la fecha de hoy. Devuelve la foto creada en [unit] (`null` si la respuesta no trae URL o fecha).
     */
    suspend fun uploadProgressPhoto(photo: File, unit: String): Result<ProgressPhoto?>
    suspend fun deleteProgressPhoto(photoId: Long): Result<Unit>

    suspend fun getStrengthStats(exercise: String, unit: String): Result<StrengthStats>
    suspend fun createTraining(exercise: String, weight: Double, performedAt: Long, unit: String): Result<Unit>

    /**
     * «Guardar como registro» (API·P14): `POST /metrics/strength/{exercise}/trainings` con el desglose [load] en su
     * unidad (la del usuario: `unit` = `metric`/`imperial`) y [performedAt] en segundos Unix. Devuelve el id del registro
     * creado si el API ya lo da (G4); `null` si no (entonces se busca en la evolución, B19).
     */
    suspend fun createTraining(exercise: ExerciseId, load: List<LoadPart>, performedAt: Long): Result<Long?>

    /**
     * Edita el total [weight] (y, si se da, la fecha en segundos Unix) de un registro, sin cambiar el ejercicio (B20).
     * [load], si se conoce, va además del total (en [unit]) para que un API que guarda el desglose no lo pierda.
     */
    suspend fun updateTraining(
        trainingId: Long,
        weight: Double,
        unit: String,
        performedAt: Long? = null,
        load: List<LoadPart>? = null,
    ): Result<Unit>
    suspend fun deleteTraining(trainingId: Long): Result<Unit>
    suspend fun getStrengthEvolution(exercise: String, range: String, unit: String): Result<List<StrengthMark>>
    suspend fun getStrengthBests(unit: String): Result<Map<String, Double>>

    suspend fun getStrengthGoal(exercise: String, unit: String): Result<MetricGoal?>
    suspend fun createStrengthGoal(exercise: String, target: Double, unit: String): Result<MetricGoal>
    suspend fun getStrengthGoalHistory(exercise: String, unit: String): Result<List<GoalHistoryEntry>>
    suspend fun deleteStrengthGoal(goalId: Long): Result<Unit>
}
