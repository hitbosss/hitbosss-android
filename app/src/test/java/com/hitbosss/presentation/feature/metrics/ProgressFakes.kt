package com.hitbosss.presentation.feature.metrics

import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.BodyComposition
import com.hitbosss.domain.model.BodyHistoryPoint
import com.hitbosss.domain.model.CreateUserData
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.GoalHistoryEntry
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Measurement
import com.hitbosss.domain.model.MetricGoal
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.model.ProgressPhoto
import com.hitbosss.domain.model.StrengthMark
import com.hitbosss.domain.model.StrengthStats
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.MetricsRepository
import com.hitbosss.domain.repository.ProgressPhotoRepository
import com.hitbosss.domain.repository.UserRepository
import kotlinx.coroutines.CompletableDeferred
import java.io.File

/** Datos del Figma (MTF-01.1 y 02.1): 178 cm, 51 kg, 17,8 % de grasa (con 81,2 kg) y 38,9 kg de músculo. */
internal object ProgressFixtures {
    fun composition(
        weight: Double? = 51.0,
        height: Double? = 178.0,
        muscle: Double? = 38.9,
        fat: Double? = 14.4536,
    ) = BodyComposition(weight, height, muscle, fat, null, null, null, null)

    fun info(system: String = "metric", weight: Double = 51.0, height: Double = 178.0) = PersonalInfo(
        gender = "male",
        weight = Measurement(weight, if (system == "imperial") "lbs" else "kg"),
        measurementSystem = system,
        height = Measurement(height, if (system == "imperial") "in" else "cm"),
    )

    /** Tarjeta de Medidas (01.1): IMC 16, bajo. */
    val measures = PhysicalData(MeasureSystem.Metric, height = 178.0, weight = 51.0, fatMass = 9.078, muscle = 38.9)

    /** Tarjeta de Composición (02.1): 81,2 kg, 17,8 % y 38,9 kg. */
    val composition = PhysicalData(MeasureSystem.Metric, height = 178.0, weight = 81.2, fatMass = 14.4536, muscle = 38.9)

    /** Foto de progreso del Figma (M5): 81,2 kg, 17,8 % de grasa (14,4536 kg) y 38,9 kg de músculo. */
    fun photo(id: Long, takenAt: Long, weight: Double? = 81.2, fat: Double? = 14.4536, muscle: Double? = 38.9) =
        ProgressPhoto(id, "https://fotos.example/$id.jpg", takenAt, weight, fat, muscle)

    /** Las fechas de MTF-14.x: 12 oct 2025, 14 dic 2025 y 28 feb 2026 (a mediodía UTC). */
    const val OCT_12_2025 = 1_760_270_400L
    const val DEC_14_2025 = 1_765_713_600L
    const val FEB_28_2026 = 1_772_280_000L

    /** La que devuelve la subida (MTF-13.4: 15 jun 2026). */
    val uploadedPhoto = photo(99, 1_781_524_800L)

    /** La que devuelve el reemplazo de [id] (D9): misma foto (fecha y composición de la de [id] en los tests) con otra URL. */
    fun replacedPhoto(id: Long) = photo(id, DEC_14_2025).copy(photoUrl = "https://fotos.example/$id-nueva.jpg")
}

/** Preparación local de la foto de progreso: lo que se preparó y lo que se borró. */
internal class FakeProgressPhotos(var prepareResult: (String) -> Result<String> = { Result.success("/cache/progress/photo-1.jpg") }) :
    ProgressPhotoRepository {
    val prepared = mutableListOf<String>()
    val deleted = mutableListOf<String>()
    val existing = mutableSetOf<String>()
    var prepareGate: CompletableDeferred<Unit>? = null

    override fun cameraTarget(): String = CAMERA

    override suspend fun prepare(source: String): Result<String> {
        prepared += source
        prepareGate?.await()
        return prepareResult(source).onSuccess { existing += it }
    }

    override suspend fun exists(path: String): Boolean = path in existing

    override suspend fun delete(path: String) {
        deleted += path
        existing -= path
    }

    /** Fotos cuya imagen cacheada se olvidó (D9). */
    val forgotten = mutableListOf<Long>()

    override suspend fun forgetImage(photoId: Long) {
        forgotten += photoId
    }

    companion object {
        const val CAMERA = "content://com.hitbosss.fileprovider/progress/camera.jpg"
    }
}

/** Composición y guardado de Físico, con lo que se pidió. */
internal class FakeBodyMetrics(
    var composition: Result<BodyComposition?> = Result.success(ProgressFixtures.composition()),
    var update: Result<Unit> = Result.success(Unit),
) : MetricsRepository {
    val compositionCalls = mutableListOf<String>()
    val updates = mutableListOf<Update>()
    var compositionGate: CompletableDeferred<Unit>? = null
    var updateGate: CompletableDeferred<Unit>? = null

    data class Update(val weight: Double?, val height: Double?, val muscle: Double?, val fat: Double?, val unit: String)

    override suspend fun getBodyComposition(unit: String): Result<BodyComposition?> {
        compositionCalls += unit
        compositionGate?.await()
        return composition
    }

    override suspend fun updateBodyComposition(weight: Double?, height: Double?, muscle: Double?, fat: Double?, unit: String):
        Result<Unit> {
        updates += Update(weight, height, muscle, fat, unit)
        updateGate?.await()
        return update
    }

    /** Historial por `metric` (sin entrada = vacío). */
    var history: Map<String, Result<List<BodyHistoryPoint>>> = emptyMap()
    val historyCalls = mutableListOf<Triple<String, String, String>>()

    /** Si está, cada petición de historial espera a que se abra (la respuesta es la de cuando se pidió). */
    var historyGate: CompletableDeferred<Unit>? = null

    override suspend fun getBodyCompositionHistory(metric: String, range: String, unit: String): Result<List<BodyHistoryPoint>> {
        historyCalls += Triple(metric, range, unit)
        val result = history[metric] ?: Result.success(emptyList())
        historyGate?.await()
        return result
    }

    /** `PATCH …/points/{id}` y `DELETE …/points/{id}`: respuestas y lo que se pidió. */
    var updatePointResult: Result<Unit> = Result.success(Unit)
    var deletePointResult: Result<Unit> = Result.success(Unit)
    val pointUpdates = mutableListOf<PointUpdate>()
    val pointDeletes = mutableListOf<Pair<String, Long>>()
    var pointGate: CompletableDeferred<Unit>? = null

    data class PointUpdate(val metric: String, val pointId: Long, val value: Double, val unit: String)

    override suspend fun updateBodyPoint(metric: String, pointId: Long, value: Double, unit: String): Result<Unit> {
        pointUpdates += PointUpdate(metric, pointId, value, unit)
        pointGate?.await()
        return updatePointResult
    }

    override suspend fun deleteBodyPoint(metric: String, pointId: Long): Result<Unit> {
        pointDeletes += metric to pointId
        pointGate?.await()
        return deletePointResult
    }

    /** Objetivo activo por `metric` (sin entrada = sin objetivo). */
    var goals: Map<String, Result<MetricGoal?>> = emptyMap()
    var goalHistory: Map<String, Result<List<GoalHistoryEntry>>> = emptyMap()

    /** Respuesta de `POST metrics/goals`; `null` = el objetivo enviado, sin alcanzar. */
    var createGoalResult: Result<MetricGoal>? = null
    var deleteGoalResult: Result<Unit> = Result.success(Unit)
    val goalCalls = mutableListOf<Pair<String, String>>()
    val createdGoals = mutableListOf<Triple<String, Double, String>>()
    val goalHistoryCalls = mutableListOf<String>()
    val deletedGoals = mutableListOf<Long>()
    var deleteGate: CompletableDeferred<Unit>? = null

    override suspend fun getGoal(metric: String, unit: String): Result<MetricGoal?> {
        goalCalls += metric to unit
        return goals[metric] ?: Result.success(null)
    }

    var createGate: CompletableDeferred<Unit>? = null

    override suspend fun createGoal(metric: String, target: Double, unit: String): Result<MetricGoal> {
        createdGoals += Triple(metric, target, unit)
        createGate?.await()
        val result = createGoalResult ?: Result.success(MetricGoal(metric, target, reached = false))
        // El servidor lo guarda: la siguiente carga ya lo trae.
        result.onSuccess { goals = goals + (metric to Result.success(it)) }
        return result
    }

    override suspend fun getGoalHistory(metric: String, unit: String): Result<List<GoalHistoryEntry>> {
        goalHistoryCalls += metric
        return goalHistory[metric] ?: Result.success(emptyList())
    }

    override suspend fun deleteGoal(goalId: Long): Result<Unit> {
        deletedGoals += goalId
        deleteGate?.await()
        return deleteGoalResult
    }
    /** Fotos de progreso (por defecto, ninguna) y la subida, con lo que se pidió. */
    var photos: Result<List<ProgressPhoto>> = Result.success(emptyList())
    val photoCalls = mutableListOf<String>()
    var photosGate: CompletableDeferred<Unit>? = null

    /** Respuesta de `POST metrics/progress-photos`; `null` = la foto subida con los datos de [uploadedPhoto]. */
    var uploadResult: Result<ProgressPhoto?>? = null
    val uploads = mutableListOf<Pair<String, String>>()
    var uploadGate: CompletableDeferred<Unit>? = null

    override suspend fun getProgressPhotos(unit: String): Result<List<ProgressPhoto>> {
        photoCalls += unit
        val result = photos
        photosGate?.await()
        return result
    }

    override suspend fun uploadProgressPhoto(photo: File, unit: String): Result<ProgressPhoto?> {
        uploads += photo.path to unit
        uploadGate?.await()
        return uploadResult ?: Result.success(ProgressFixtures.uploadedPhoto)
    }

    /** Respuesta de `PATCH metrics/progress-photos/{id}`; `null` = la foto con la imagen nueva ([replacedPhoto]). */
    var replaceResult: Result<ProgressPhoto?>? = null
    val replaces = mutableListOf<Triple<Long, String, String>>()

    /** Respuesta de `DELETE metrics/progress-photos/{id}`. */
    var deletePhotoResult: Result<Unit> = Result.success(Unit)
    val deletedPhotos = mutableListOf<Long>()
    var deletePhotoGate: CompletableDeferred<Unit>? = null

    override suspend fun replaceProgressPhoto(photoId: Long, photo: File, unit: String): Result<ProgressPhoto?> {
        replaces += Triple(photoId, photo.path, unit)
        uploadGate?.await()
        return replaceResult ?: Result.success(ProgressFixtures.replacedPhoto(photoId))
    }

    override suspend fun deleteProgressPhoto(photoId: Long): Result<Unit> {
        deletedPhotos += photoId
        deletePhotoGate?.await()
        return deletePhotoResult
    }
    override suspend fun getStrengthStats(exercise: String, unit: String): Result<StrengthStats> = error("no usado")
    override suspend fun createTraining(exercise: ExerciseId, load: List<LoadPart>, performedAt: Long): Result<Long?> =
        error("no usado")
    override suspend fun updateTraining(
        trainingId: Long,
        weight: Double,
        unit: String,
        performedAt: Long?,
        load: List<LoadPart>?,
    ): Result<Unit> = error("no usado")
    override suspend fun deleteTraining(trainingId: Long): Result<Unit> = error("no usado")
    override suspend fun getStrengthEvolution(exercise: String, range: String, unit: String): Result<List<StrengthMark>> =
        error("no usado")
    override suspend fun getStrengthGoal(exercise: String, unit: String): Result<MetricGoal?> = error("no usado")
    override suspend fun createStrengthGoal(exercise: String, target: Double, unit: String): Result<MetricGoal> = error("no usado")
    override suspend fun getStrengthGoalHistory(exercise: String, unit: String): Result<List<GoalHistoryEntry>> = error("no usado")
    override suspend fun deleteStrengthGoal(goalId: Long): Result<Unit> = error("no usado")
}

/** `personal-info` del usuario de la sesión. */
internal class FakePersonalInfo(var info: Result<PersonalInfo> = Result.success(ProgressFixtures.info())) : UserRepository {
    val calls = mutableListOf<String>()

    override suspend fun getPersonalInfo(userId: String): Result<PersonalInfo> {
        calls += userId
        return info
    }

    override suspend fun getUserGender(userId: String): Result<Gender?> = error("no usado")
    override suspend fun getUser(userId: String, unit: MeasureSystem?): Result<UserSummary> = error("no usado")
    override suspend fun createUser(userId: String, data: CreateUserData): Result<Unit> = error("no usado")
    override suspend fun deleteAccount(userId: String): Result<Unit> = error("no usado")
    override suspend fun updateProfile(userId: String, fields: Map<String, String>, profilePic: File?, coverPic: File?):
        Result<Unit> = error("no usado")
}

internal class FakeSession(private val uid: String?) : AuthRepository {
    override fun currentUser() = uid?.let { AuthUser(it, null, null, null) }
    override suspend fun signInWithEmailPassword(email: String, password: String) = error("no usado")
    override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no usado")
    override suspend fun sendPasswordReset(email: String) = error("no usado")
    override suspend fun verifyPasswordResetCode(code: String) = error("no usado")
    override suspend fun confirmPasswordReset(code: String, newPassword: String) = error("no usado")
    override suspend fun signInWithGoogle(googleIdToken: String) = error("no usado")
    override fun signOut() = Unit
}
