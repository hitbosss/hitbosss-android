package com.hitbosss.presentation.feature.upload

import com.hitbosss.domain.model.BodyComposition
import com.hitbosss.domain.model.BodyHistoryPoint
import com.hitbosss.domain.model.BodyTrend
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.GoalHistoryEntry
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.MetricGoal
import com.hitbosss.domain.model.ProgressPhoto
import com.hitbosss.domain.model.StrengthMark
import com.hitbosss.domain.model.StrengthStats
import com.hitbosss.domain.repository.MetricsRepository
import java.io.File

/**
 * Registros de fuerza falsos para Subir Hit (F5.8): la evolución que devuelve cada lectura (en orden: antes y después
 * de guardar), el alta y la edición, con lo que se pidió.
 */
internal class FakeMetricsRepository : MetricsRepository {

    /** Respuestas de `getStrengthEvolution`, una por llamada (la última se repite). */
    val evolutions = ArrayDeque<Result<List<StrengthMark>>>()
    val evolutionCalls = mutableListOf<Triple<String, String, String>>()

    var createResult: Result<Long?> = Result.success(null)
    val created = mutableListOf<Triple<ExerciseId, List<LoadPart>, Long>>()

    var updateResult: Result<Unit> = Result.success(Unit)
    val updates = mutableListOf<Update>()

    data class Update(
        val trainingId: Long,
        val weight: Double,
        val unit: String,
        val performedAt: Long?,
        val load: List<LoadPart>? = null,
    )

    override suspend fun getStrengthEvolution(exercise: String, range: String, unit: String): Result<List<StrengthMark>> {
        evolutionCalls += Triple(exercise, range, unit)
        return if (evolutions.size > 1) evolutions.removeFirst() else evolutions.firstOrNull() ?: Result.success(emptyList())
    }

    override suspend fun createTraining(exercise: ExerciseId, load: List<LoadPart>, performedAt: Long): Result<Long?> {
        created += Triple(exercise, load, performedAt)
        return createResult
    }

    override suspend fun updateTraining(
        trainingId: Long,
        weight: Double,
        unit: String,
        performedAt: Long?,
        load: List<LoadPart>?,
    ): Result<Unit> {
        updates += Update(trainingId, weight, unit, performedAt, load)
        return updateResult
    }

    override suspend fun getBodyComposition(unit: String): Result<BodyComposition?> = error("no usado")
    override suspend fun getBodyCompositionHistory(metric: String, range: String, unit: String): Result<List<BodyHistoryPoint>> =
        error("no usado")
    override suspend fun getBodyTrend(period: String, unit: String, tzOffset: Int): Result<BodyTrend> = error("no usado")
    override suspend fun updateBodyComposition(weight: Double?, height: Double?, muscle: Double?, fat: Double?, unit: String):
        Result<Unit> = error("no usado")
    override suspend fun updateBodyPoint(metric: String, pointId: Long, value: Double, unit: String): Result<Unit> = error("no usado")
    override suspend fun deleteBodyPoint(metric: String, pointId: Long): Result<Unit> = error("no usado")
    override suspend fun getGoal(metric: String, unit: String): Result<MetricGoal?> = error("no usado")
    override suspend fun createGoal(metric: String, target: Double, unit: String): Result<MetricGoal> = error("no usado")
    override suspend fun getGoalHistory(metric: String, unit: String): Result<List<GoalHistoryEntry>> = error("no usado")
    override suspend fun deleteGoal(goalId: Long): Result<Unit> = error("no usado")
    override suspend fun getProgressPhotos(unit: String): Result<List<ProgressPhoto>> = error("no usado")
    override suspend fun uploadProgressPhoto(photo: File, unit: String): Result<ProgressPhoto?> = error("no usado")
    override suspend fun deleteProgressPhoto(photoId: Long): Result<Unit> = error("no usado")
    override suspend fun getStrengthStats(exercise: String, unit: String): Result<StrengthStats> = error("no usado")
    override suspend fun createTraining(exercise: String, weight: Double, performedAt: Long, unit: String): Result<Unit> =
        error("no usado")
    override suspend fun deleteTraining(trainingId: Long): Result<Unit> = error("no usado")
    override suspend fun getStrengthBests(unit: String): Result<Map<String, Double>> = error("no usado")
    override suspend fun getStrengthGoal(exercise: String, unit: String): Result<MetricGoal?> = error("no usado")
    override suspend fun createStrengthGoal(exercise: String, target: Double, unit: String): Result<MetricGoal> = error("no usado")
    override suspend fun getStrengthGoalHistory(exercise: String, unit: String): Result<List<GoalHistoryEntry>> = error("no usado")
    override suspend fun deleteStrengthGoal(goalId: Long): Result<Unit> = error("no usado")
}
