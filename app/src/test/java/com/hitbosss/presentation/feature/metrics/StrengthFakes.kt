package com.hitbosss.presentation.feature.metrics

import com.hitbosss.domain.model.BodyComposition
import com.hitbosss.domain.model.BodyHistoryPoint
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.GoalHistoryEntry
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.MetricGoal
import com.hitbosss.domain.model.Page
import com.hitbosss.domain.model.ProgressPhoto
import com.hitbosss.domain.model.RankingPage
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.RankingSummaryItem
import com.hitbosss.domain.model.StrengthMark
import com.hitbosss.domain.model.StrengthStats
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.MetricsRepository
import com.hitbosss.domain.repository.RankingRepository
import kotlinx.coroutines.CompletableDeferred
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset

/** Datos del Figma de Fuerza (MTS-15.1, Press de banca): objetivo 125/135, 30 kg, 0,25 kg/mes, +23 kg, 8 %, rival a 2 kg. */
internal object StrengthFixtures {
    val zone: ZoneOffset = ZoneOffset.UTC

    /** Domingo 14 jun 2026: la semana del Figma del lunes 8 al domingo 14 (el Figma dice «9 al 15», dato de relleno). */
    val today: LocalDate = LocalDate.of(2026, 6, 14)

    fun row(position: Int, username: String, total: Double, country: String? = "ES", unit: WeightUnit = WeightUnit.Kg) = RankingRow(
        position = position,
        user = UserRef("id-$username", username, null, country),
        total = Weight(total, unit),
        hitPoints = 0.0,
        levelWeight = Level.Advanced,
        levelHitPoints = Level.Advanced,
        hitId = position,
        hits = emptyList(),
    )

    val stats = StrengthStats(30.0, 0.25, 23.0, 92.0)

    /** El historial del Figma (MTS-19.1): 135 en curso desde el 01/05/26 y 125 conseguido (01/01/26 – 20/04/26). */
    val history = listOf(
        GoalHistoryEntry(2, 135.0, LocalDate.of(2026, 5, 1).atStartOfDay(ZoneOffset.UTC).toEpochSecond(), null, null),
        GoalHistoryEntry(
            1, 125.0,
            LocalDate.of(2026, 1, 1).atStartOfDay(ZoneOffset.UTC).toEpochSecond(),
            LocalDate.of(2026, 4, 20).atStartOfDay(ZoneOffset.UTC).toEpochSecond(),
            true,
        ),
    )
    val goal = MetricGoal("strength", targetValue = 135.0, currentValue = 125.0, reached = false)

    /** Tú, #23 de 300 con 125 kg; encima, un rival inventado con 127 kg (no el alias del Figma). */
    val me = row(23, "MARCOS_VIDAL", 125.0)
    val rival = row(22, "LASER", 127.0, country = "GB")
    val ranking = StrengthRanking(me, 300, rival)

    private fun at(date: LocalDate, hour: Int = 12) = date.atStartOfDay(zone).toEpochSecond() + hour * 3600L

    /**
     * La semana del Figma: L 120, M 118, J 122,5 (registro) y Hit 124,5, V 121, D 125; la semana pasada, 122,5 como mejor
     * (125 − 122,5 = «Has subido 2,5 KG»).
     */
    val marks: List<StrengthMark> = run {
        val monday = LocalDate.of(2026, 6, 8)
        listOf(
            StrengthMark(119.0, at(monday.minusDays(6)), false, trainingId = 1),
            StrengthMark(122.5, at(monday.minusDays(3)), false, trainingId = 2),
            StrengthMark(120.0, at(monday), false, trainingId = 3),
            StrengthMark(118.0, at(monday.plusDays(1)), false, trainingId = 4),
            StrengthMark(124.5, at(monday.plusDays(3)), true, hitId = 9),
            StrengthMark(121.0, at(monday.plusDays(4)), false, trainingId = 5),
            StrengthMark(125.0, at(monday.plusDays(6)), false, trainingId = 6),
        )
    }

    fun loaded(
        marks: List<StrengthMark> = this.marks,
        goal: PhysicalSection<MetricGoal?> = PhysicalSection.Ready(this.goal),
        stats: PhysicalSection<StrengthStats> = PhysicalSection.Ready(this.stats),
        ranking: PhysicalSection<StrengthRanking> = PhysicalSection.Ready(this.ranking),
        system: MeasureSystem = MeasureSystem.Metric,
    ) = StrengthContent.Loaded(system, marks, goal, stats, ranking, today, zone)
}

/** Métricas de Fuerza (v1): evolución, objetivo y datos competitivos por ejercicio, con lo que se pidió. */
internal class FakeStrengthMetrics : MetricsRepository {
    var evolution: (String) -> Result<List<StrengthMark>> = { Result.success(StrengthFixtures.marks) }
    var goal: (String) -> Result<MetricGoal?> = { Result.success(StrengthFixtures.goal) }
    var stats: (String) -> Result<StrengthStats> = { Result.success(StrengthFixtures.stats) }
    val evolutionCalls = mutableListOf<Triple<String, String, String>>()
    val goalCalls = mutableListOf<Pair<String, String>>()
    val statsCalls = mutableListOf<Pair<String, String>>()

    /** Si está, la evolución espera a que se abra (la respuesta es la de cuando se pidió). */
    var evolutionGate: CompletableDeferred<Unit>? = null

    data class TrainingCreate(val exercise: ExerciseId, val load: List<LoadPart>, val performedAt: Long)
    data class TrainingUpdate(val id: Long, val weight: Double, val unit: String, val performedAt: Long?, val load: List<LoadPart>?)

    var history: (String) -> Result<List<GoalHistoryEntry>> = { Result.success(StrengthFixtures.history) }
    var createGoalResult: (Double) -> Result<MetricGoal> = { Result.success(MetricGoal("strength", it)) }
    var deleteGoalResult: () -> Result<Unit> = { Result.success(Unit) }
    var createTrainingResult: () -> Result<Long?> = { Result.success(null) }
    var updateTrainingResult: () -> Result<Unit> = { Result.success(Unit) }
    var deleteTrainingResult: () -> Result<Unit> = { Result.success(Unit) }
    val historyCalls = mutableListOf<Pair<String, String>>()
    val goalCreates = mutableListOf<Triple<String, Double, String>>()
    val goalDeletes = mutableListOf<Long>()
    val trainingCreates = mutableListOf<TrainingCreate>()
    val trainingUpdates = mutableListOf<TrainingUpdate>()
    val trainingDeletes = mutableListOf<Long>()

    override suspend fun getStrengthEvolution(exercise: String, range: String, unit: String): Result<List<StrengthMark>> {
        evolutionCalls += Triple(exercise, range, unit)
        val result = evolution(exercise)
        evolutionGate?.await()
        return result
    }

    /** Registros con su desglose (`GET …/trainings`); por defecto, sin ninguno. */
    var trainings: (String) -> Result<List<StrengthMark>> = { Result.success(emptyList()) }
    val trainingsCalls = mutableListOf<Triple<String, String, String>>()

    override suspend fun getStrengthTrainings(exercise: String, range: String, unit: String): Result<List<StrengthMark>> {
        trainingsCalls += Triple(exercise, range, unit)
        return trainings(exercise)
    }

    override suspend fun getStrengthGoal(exercise: String, unit: String): Result<MetricGoal?> {
        goalCalls += exercise to unit
        return goal(exercise)
    }

    override suspend fun getStrengthStats(exercise: String, unit: String): Result<StrengthStats> {
        statsCalls += exercise to unit
        return stats(exercise)
    }

    override suspend fun getBodyComposition(unit: String): Result<BodyComposition?> = error("no usado")
    override suspend fun getBodyCompositionHistory(metric: String, range: String, unit: String): Result<List<BodyHistoryPoint>> =
        error("no usado")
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
    override suspend fun replaceProgressPhoto(photoId: Long, photo: File, unit: String): Result<ProgressPhoto?> =
        error("no usado")
    override suspend fun deleteProgressPhoto(photoId: Long): Result<Unit> = error("no usado")
    override suspend fun createTraining(exercise: ExerciseId, load: List<LoadPart>, performedAt: Long): Result<Long?> {
        trainingCreates += TrainingCreate(exercise, load, performedAt)
        return createTrainingResult()
    }

    override suspend fun updateTraining(trainingId: Long, weight: Double, unit: String, performedAt: Long?, load: List<LoadPart>?):
        Result<Unit> {
        trainingUpdates += TrainingUpdate(trainingId, weight, unit, performedAt, load)
        return updateTrainingResult()
    }

    override suspend fun deleteTraining(trainingId: Long): Result<Unit> {
        trainingDeletes += trainingId
        return deleteTrainingResult()
    }
    override suspend fun createStrengthGoal(exercise: String, target: Double, unit: String): Result<MetricGoal> {
        goalCreates += Triple(exercise, target, unit)
        return createGoalResult(target)
    }

    override suspend fun getStrengthGoalHistory(exercise: String, unit: String): Result<List<GoalHistoryEntry>> {
        historyCalls += exercise to unit
        return history(exercise)
    }

    override suspend fun deleteStrengthGoal(goalId: Long): Result<Unit> {
        goalDeletes += goalId
        return deleteGoalResult()
    }
}

/**
 * Ranking v2 de un ejercicio: [rows] ordenadas (posición = índice + 1 salvo que se diga), [me] y lo que se pidió. Cada
 * página es el trozo `offset`/`limit` de [rows].
 */
internal class FakeStrengthRanking(
    var rows: List<RankingRow> = (1..300).map { StrengthFixtures.row(it, "U$it", 300.0 - it) },
    var me: RankingRow? = StrengthFixtures.me,
    var failure: Throwable? = null,
) : RankingRepository {
    data class Call(val query: RankingQuery, val offset: Int, val limit: Int, val unit: MeasureSystem?)

    val calls = mutableListOf<Call>()

    override suspend fun getRankingPage(query: RankingQuery, offset: Int, limit: Int, unit: MeasureSystem?): Result<RankingPage> {
        calls += Call(query, offset, limit, unit)
        failure?.let { return Result.failure(it) }
        val items = rows.drop(offset).take(limit)
        return Result.success(RankingPage(Page(items, rows.size, offset, limit), me))
    }

    override suspend fun getRankingSummary(query: RankingQuery): Result<List<RankingSummaryItem>> = error("no usado")
}
