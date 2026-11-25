package com.hitbosss.data.repository

import com.hitbosss.core.MeasureSystemStore
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.cache.MemoryCache
import com.hitbosss.core.cache.MonotonicClock
import com.hitbosss.data.mapper.toDomain
import com.hitbosss.data.remote.HitbosssApiV2
import com.hitbosss.domain.model.AgeGroup
import com.hitbosss.domain.model.ApiEnum
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Place
import com.hitbosss.domain.model.RankingPage
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingSummaryItem
import com.hitbosss.domain.repository.RankingRepository
import javax.inject.Inject

/**
 * Ranking v2. Las páginas se cachean [PAGE_TTL_MS] (F12.2) con clave = la petición tal como sale (deporte, ejercicio,
 * orden y filtros) + offset + limit + unidad (sin unidad, la de la sesión: la que aplica el servidor); si la misma ya
 * está en camino, se espera a esa. Se vacía con `RefreshCoordinator.ranking` (un Hit publicado, ocultado o borrado, la
 * unidad, la ficha) y al cambiar de sesión. El `summary` no se cachea.
 */
class RankingRepositoryImpl @Inject constructor(
    private val apiV2: HitbosssApiV2,
    private val measureSystems: MeasureSystemStore,
    refreshCoordinator: RefreshCoordinator,
    clock: MonotonicClock,
) : RankingRepository {

    private data class PageKey(
        val sport: String,
        val exercise: String,
        val order: String,
        val gender: String?,
        val levels: String?,
        val ages: String?,
        val place: String?,
        val q: String?,
        val offset: Int,
        val limit: Int,
        val unit: String?,
    )

    private val pages = MemoryCache<PageKey, RankingPage>(PAGE_TTL_MS, clock)

    init {
        refreshCoordinator.clearWithRanking(pages::clear)
    }

    override suspend fun getRankingPage(
        query: RankingQuery,
        offset: Int,
        limit: Int,
        unit: MeasureSystem?,
    ): Result<RankingPage> = runCatching {
        val key = PageKey(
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
            unit = (unit ?: measureSystems.current)?.apiName,
        )
        pages.get(key) {
            apiV2.getRanking(
                sport = key.sport,
                exercise = key.exercise,
                order = key.order,
                gender = key.gender,
                levels = key.levels,
                ages = key.ages,
                place = key.place,
                q = key.q,
                offset = offset,
                limit = limit,
                unit = unit?.apiName,
            ).toDomain()
        }
    }

    override fun forgetCachedPages() = pages.clear()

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

    companion object {
        const val PAGE_TTL_MS = 60_000L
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
