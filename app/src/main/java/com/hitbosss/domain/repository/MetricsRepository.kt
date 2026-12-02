package com.hitbosss.domain.repository

import com.hitbosss.domain.model.BodyComposition
import com.hitbosss.domain.model.BodyHistoryPoint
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

    /**
     * Cambia la imagen de la foto [photoId] por [photo] (`PATCH metrics/progress-photos/{id}`): conserva la fecha y la
     * composición. Devuelve la foto en [unit] (`null` si la respuesta no trae URL o fecha).
     */
    suspend fun replaceProgressPhoto(photoId: Long, photo: File, unit: String): Result<ProgressPhoto?>

    /** Borra la foto [photoId] (`DELETE metrics/progress-photos/{id}`). */
    suspend fun deleteProgressPhoto(photoId: Long): Result<Unit>

    suspend fun getStrengthStats(exercise: String, unit: String): Result<StrengthStats>
    /**
     * «Guardar como registro» (API·P14): `POST /metrics/strength/{exercise}/trainings` con el desglose [load] en su
     * unidad (la del usuario: `unit` = `metric`/`imperial`) y [performedAt] en segundos Unix. Devuelve el id del registro
     * creado si el API ya lo da (G4); `null` si no (entonces se busca en la evolución, B19).
     */
    suspend fun createTraining(exercise: ExerciseId, load: List<LoadPart>, performedAt: Long): Result<Long?>

    /**
     * Registros del ejercicio (`GET metrics/strength/{exercise}/trainings`) en [unit], con su desglose
     * ([StrengthMark.load]): la evolución no lo trae.
     */
    suspend fun getStrengthTrainings(exercise: String, range: String, unit: String): Result<List<StrengthMark>>

    /**
     * Edita el total [weight] (y, si se da, la fecha en segundos Unix) de un registro, sin cambiar el ejercicio (B20).
     * [load] (en [unit]) va además del total: el API lo guarda y manda sobre [weight]; sin él, el API vuelve al desglose
     * por defecto (barra hasta 20 kg y discos el resto).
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

    suspend fun getStrengthGoal(exercise: String, unit: String): Result<MetricGoal?>
    suspend fun createStrengthGoal(exercise: String, target: Double, unit: String): Result<MetricGoal>
    suspend fun getStrengthGoalHistory(exercise: String, unit: String): Result<List<GoalHistoryEntry>>
    suspend fun deleteStrengthGoal(goalId: Long): Result<Unit>
}
