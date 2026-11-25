package com.hitbosss.domain.repository

import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.RankingPage
import com.hitbosss.domain.model.RankingPaging
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingSummaryItem

interface RankingRepository {
    /**
     * Una página del ranking v2 (`GET /v2/ranking/{sport}/{exercise}`) con el orden y los filtros de [query], y `me`.
     * Paginación por [offset] (ver [RankingPaging] y `RankingWindow`). [unit] `null` = el sistema de medida del
     * usuario (lo resuelve el servidor, A19). Fallos con su `errorCode`: `RANK_NEAR_NO_LOCATION` (Cerca sin ubicación
     * guardada), `RANK_FILTER_INVALID`, `RATE_LIMITED`…
     *
     * La implementación cachea cada página unos segundos (F12.2): volver a un ejercicio o filtro ya visto no la pide.
     */
    suspend fun getRankingPage(
        query: RankingQuery,
        offset: Int = 0,
        limit: Int = RankingPaging.LIMIT,
        unit: MeasureSystem? = null,
    ): Result<RankingPage>

    /**
     * Competidores por ejercicio con el orden y los filtros de [query] (`GET /v2/ranking/{sport}/summary`; ahí no
     * cuentan `exercise` ni `q`), en el orden del servidor con `official` al final.
     */
    suspend fun getRankingSummary(query: RankingQuery): Result<List<RankingSummaryItem>>

    /** Olvida las páginas cacheadas: lo que se pida después va al servidor (tirar para recargar). */
    fun forgetCachedPages() = Unit
}
