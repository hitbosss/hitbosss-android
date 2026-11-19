package com.hitbosss.data.repository

import com.hitbosss.data.mapper.toDomain
import com.hitbosss.data.remote.HitbosssApi
import com.hitbosss.data.remote.HitbosssApiV2
import com.hitbosss.domain.model.AgeGroup
import com.hitbosss.domain.model.ApiEnum
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Place
import com.hitbosss.domain.model.RankingPage
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingSummaryItem
import com.hitbosss.domain.model.SportRanking
import com.hitbosss.domain.repository.RankingRepository
import javax.inject.Inject

class RankingRepositoryImpl @Inject constructor(
    private val api: HitbosssApi,
    private val apiV2: HitbosssApiV2,
) : RankingRepository {

    override suspend fun getRanking(sport: String, unit: String?): Result<SportRanking> =
        runCatching { api.getRanking(sport, unit).toDomain(sport) }

    override suspend fun getRankingPage(
        query: RankingQuery,
        offset: Int,
        limit: Int,
        unit: MeasureSystem?,
    ): Result<RankingPage> = runCatching {
        apiV2.getRanking(
            sport = query.sport.apiName,
            exercise = query.exercise.apiName,
            order = query.order.apiName,
            gender = query.gender?.apiName,
            levels = query.levelsParam,
            ages = query.agesParam,
            place = query.placeParam,
            q = query.q?.trim()?.takeIf { it.isNotEmpty() },
            offset = offset,
            limit = limit,
            unit = unit?.apiName,
        ).toDomain()
    }

    override suspend fun getRankingSummary(query: RankingQuery): Result<List<RankingSummaryItem>> = runCatching {
        apiV2.getRankingSummary(
            sport = query.sport.apiName,
            order = query.order.apiName,
            gender = query.gender?.apiName,
            levels = query.levelsParam,
            ages = query.agesParam,
            place = query.placeParam,
        ).toDomain()
    }
}

// Filtros que viajan en la query; sin filtro (Ambos, todos, Global) no se manda nada. Las listas en un orden fijo
// (el de las hojas del Figma y de ranking.md: Élite → Principiante; Subjunior → Masters) para que la misma selección
// dé siempre la misma petición; al servidor el orden le da igual.
private val RankingQuery.levelsParam: String? get() = levels.toCsv(Level.entries.reversed())
private val RankingQuery.agesParam: String? get() = ages.toCsv(AgeGroup.entries)
private val RankingQuery.placeParam: String? get() = place.takeIf { it != Place.World }?.apiName

private fun <E : ApiEnum> Set<E>.toCsv(order: List<E>): String? =
    order.filter { it in this }.takeIf { it.isNotEmpty() }?.joinToString(",") { it.apiName }
