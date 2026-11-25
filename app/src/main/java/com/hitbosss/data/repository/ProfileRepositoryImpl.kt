package com.hitbosss.data.repository

import com.hitbosss.data.mapper.toDomain
import com.hitbosss.data.remote.HitbosssApiV2
import com.hitbosss.data.remote.dto.v2.EditHitRequestDto
import com.hitbosss.data.remote.dto.v2.ReportRequestV2Dto
import com.hitbosss.data.remote.dto.v2.SegmentsDto
import com.hitbosss.data.remote.dto.v2.VisibilityRequestDto
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.ExerciseProgress
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitStatusFilter
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Page
import com.hitbosss.domain.model.RankingOrder
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.repository.ProfileRepository
import retrofit2.HttpException
import javax.inject.Inject

class ProfileRepositoryImpl @Inject constructor(
    private val api: HitbosssApiV2,
    private val users: UserCache,
) : ProfileRepository {

    override suspend fun getUser(userId: String, unit: MeasureSystem?): Result<UserSummary> =
        runCatching { users.get(userId, unit).toDomain() }

    override fun forgetCachedUsers() = users.clear()

    override suspend fun getUserByUsername(username: String, unit: MeasureSystem?): Result<UserSummary> =
        runCatching { api.getUserByUsername(username, unit?.apiName).toDomain() }

    override suspend fun listUserHits(
        userId: String,
        sport: Sport?,
        status: HitStatusFilter,
        offset: Int,
        limit: Int,
        unit: MeasureSystem?,
    ): Result<Page<HitSummary>> = runCatching {
        api.listUserHits(userId, sport?.apiName, status.apiName, offset, limit, unit?.apiName).toDomain { it.toDomain() }
    }

    override suspend fun countUserHits(userId: String, sport: Sport?, status: HitStatusFilter): Result<Int> =
        runCatching { api.listUserHits(userId, sport?.apiName, status.apiName, offset = 0, limit = 1).total }

    override suspend fun getUserProgress(userId: String, unit: MeasureSystem?): Result<List<ExerciseProgress>> =
        runCatching { api.getUserProgress(userId, unit?.apiName).toDomain() }

    override suspend fun reportUser(userId: String, reason: ReportReason, comment: String?): Result<Unit> = runCatching {
        api.reportUser(userId, ReportRequestV2Dto(reason.apiName, comment?.takeIf { it.isNotBlank() }))
        Unit
    }

    override suspend fun setHitVisibility(hitId: Int, hidden: Boolean): Result<Boolean> =
        runCatching { api.setHitVisibility(hitId, VisibilityRequestDto(hidden)).hidden }

    override suspend fun editHit(hitId: Int, segments: Segments, unit: MeasureSystem?): Result<HitDetail> = runCatching {
        val body = EditHitRequestDto(
            segments = SegmentsDto(segments.weighInStart, segments.weighInEnd, segments.liftStart),
            unit = unit?.apiName,
        )
        api.editHit(hitId, body).toDomain()
    }

    override suspend fun deleteHit(hitId: Int): Result<Unit> = runCatching {
        // Sin `onlyPending`: borra también un publicado (D24). El 204 no trae cuerpo; un error se lanza como
        // HttpException para que `toApiError()` lea su `errorCode` como en el resto de llamadas.
        val response = api.deleteHit(hitId, onlyPending = null)
        if (!response.isSuccessful) throw HttpException(response)
    }

    override suspend fun listHiddenHits(offset: Int, limit: Int, unit: MeasureSystem?): Result<Page<HitSummary>> =
        runCatching { api.listHiddenHits(offset, limit, unit?.apiName).toDomain { it.toDomain() } }

    override suspend fun getOwnOfficialPosition(sport: Sport): Result<Int?> = runCatching {
        // Sin filtros = los valores por defecto del ranking (no se mandan); con una fila basta, solo interesa `me`.
        api.getRanking(
            sport = sport.apiName,
            exercise = ExerciseId.Official.apiName,
            order = RankingOrder.Kg.apiName,
            gender = null,
            levels = null,
            ages = null,
            place = null,
            q = null,
            offset = 0,
            limit = 1,
            unit = null,
        ).me?.position?.takeIf { it >= 1 }
    }
}
