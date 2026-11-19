package com.hitbosss.data.remote.dto.v2

import kotlinx.serialization.Serializable

// Ranking v2 (`getRanking`, `getRankingSummary`). Los campos de fila son todos nullable con valor por defecto: una
// fila rara no tumba la página entera al decodificar; el mapper decide si se descarta (STATUS, F0.2).

/** `RankingRow`: `hitId` en los ejercicios; `hits` en `official` (uno por levantamiento del total). */
@Serializable
data class RankingRowDto(
    val position: Int? = null,
    val user: UserRefDto? = null,
    val total: WeightDto? = null,
    val hitPoints: Double? = null,
    val levelWeight: String? = null,
    val levelHitPoints: String? = null,
    val hitId: Int? = null,
    val hits: List<OfficialHitRefDto> = emptyList(),
)

/** `OfficialHitRef`: `{ exercise, hitId }`. */
@Serializable
data class OfficialHitRefDto(val exercise: String? = null, val hitId: Int? = null)

/** `RankingResponse`: la página (`{ items, total, offset, limit }`) y `me` (la fila propia, o `null`). */
@Serializable
data class RankingResponseDto(
    val items: List<RankingRowDto> = emptyList(),
    val total: Int,
    val offset: Int,
    val limit: Int,
    val me: RankingRowDto? = null,
)

/** `SummaryResponse`: un `{ exercise, total }` por ejercicio del deporte y `official` al final. */
@Serializable
data class RankingSummaryDto(val items: List<RankingSummaryItemDto> = emptyList())

@Serializable
data class RankingSummaryItemDto(val exercise: String? = null, val total: Int? = null)
