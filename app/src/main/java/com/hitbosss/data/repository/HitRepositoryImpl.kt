package com.hitbosss.data.repository

import com.hitbosss.data.mapper.toDomain
import com.hitbosss.data.remote.HitbosssApiV2
import com.hitbosss.data.remote.dto.v2.ReportRequestV2Dto
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.repository.HitRepository
import javax.inject.Inject

class HitRepositoryImpl @Inject constructor(
    private val apiV2: HitbosssApiV2,
) : HitRepository {

    override suspend fun getHit(hitId: Int, unit: MeasureSystem?): Result<HitDetail> =
        runCatching { apiV2.getHit(hitId, unit?.apiName).toDomain() }

    override suspend fun getLastLoad(exercise: ExerciseId, unit: MeasureSystem?): Result<List<LoadPart>?> =
        runCatching { apiV2.getLastLoad(exercise.apiName, unit?.apiName).toDomain() }

    override suspend fun reportHit(hitId: Int, reason: ReportReason, comment: String?): Result<Unit> = runCatching {
        apiV2.reportHit(hitId, ReportRequestV2Dto(reason.apiName, comment?.takeIf { it.isNotBlank() }))
        Unit
    }
}
