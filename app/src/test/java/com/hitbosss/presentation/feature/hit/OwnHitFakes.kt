package com.hitbosss.presentation.feature.hit

import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.ExerciseProgress
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitStatusFilter
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Page
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.repository.ProfileRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

/** `ProfileRepository` falso con lo que usa la gestión de Hits propios: ocultar/mostrar, editar segmentos y borrar. */
internal class FakeOwnHits : ProfileRepository {
    val visibilityCalls = mutableListOf<Pair<Int, Boolean>>()
    val editCalls = mutableListOf<Pair<Int, Segments>>()
    val deleteCalls = mutableListOf<Int>()
    var visibility: Result<Boolean>? = null
    var edit: Result<HitDetail>? = null
    var delete: Result<Unit> = Result.success(Unit)

    /** Si no es `null`, la llamada espera a que se complete (para ver el estado «en camino»). */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun setHitVisibility(hitId: Int, hidden: Boolean): Result<Boolean> {
        visibilityCalls += hitId to hidden
        gate?.await()
        return visibility ?: Result.success(hidden)
    }

    override suspend fun editHit(hitId: Int, segments: Segments, unit: MeasureSystem?): Result<HitDetail> {
        editCalls += hitId to segments
        gate?.await()
        return checkNotNull(edit) { "edit sin preparar" }
    }

    override suspend fun deleteHit(hitId: Int): Result<Unit> {
        deleteCalls += hitId
        gate?.await()
        return delete
    }

    override suspend fun getUser(userId: String, unit: MeasureSystem?): Result<UserSummary> = error("no usado")
    override suspend fun getUserByUsername(username: String, unit: MeasureSystem?): Result<UserSummary> = error("no usado")
    override suspend fun listUserHits(
        userId: String,
        sport: Sport?,
        status: HitStatusFilter,
        offset: Int,
        limit: Int,
        unit: MeasureSystem?,
    ): Result<Page<HitSummary>> = error("no usado")
    override suspend fun countUserHits(userId: String, sport: Sport?, status: HitStatusFilter): Result<Int> = error("no usado")
    override suspend fun getUserProgress(userId: String, unit: MeasureSystem?): Result<List<ExerciseProgress>> = error("no usado")
    override suspend fun reportUser(userId: String, reason: ReportReason, comment: String?): Result<Unit> = error("no usado")
    override suspend fun listHiddenHits(offset: Int, limit: Int, unit: MeasureSystem?): Result<Page<HitSummary>> =
        error("no usado")
    override suspend fun getOwnOfficialPosition(sport: Sport): Result<Int?> = error("no usado")
}

/** Lo que avisa el [RefreshCoordinator]: HITs cambiados y cuántas veces se invalidan ranking y perfil. */
internal class RefreshLog(scope: CoroutineScope, refresh: RefreshCoordinator) {
    val hits = mutableListOf<Int>()
    var rankings = 0
    var profiles = 0

    // Sin confinar: se suscriben ya y cuentan en el momento del aviso (`advanceUntilIdle` no espera al backgroundScope).
    init {
        scope.launch(Dispatchers.Unconfined) { refresh.hit.collect { hits += it } }
        scope.launch(Dispatchers.Unconfined) { refresh.ranking.collect { rankings++ } }
        scope.launch(Dispatchers.Unconfined) { refresh.profile.collect { profiles++ } }
    }
}

/** Un error del API con su `errorCode`, como lo lee `toApiError()`. */
internal fun apiFailure(code: Int, errorCode: String): HttpException = HttpException(
    Response.error<Any>(code, """{"error":"x","errorCode":"$errorCode"}""".toResponseBody("application/json".toMediaType())),
)

/** El Hit del Figma (Perfil · Flujo 13): tu Sentadilla de 205 kg, la que cuenta en el ranking. */
internal fun ownTarget(hitId: Int = 812, hidden: Boolean = false, ranked: Boolean = true) =
    OwnHitTarget(hitId, hidden = hidden, exercise = ExerciseId.Squat, total = Weight(205.0, WeightUnit.Kg), ranked = ranked)
