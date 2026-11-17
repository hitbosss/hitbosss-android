package com.hitbosss.data.remote.dto.v2

import kotlinx.serialization.Serializable

// Tipos que se repiten en las respuestas v2 (OpenAPI `components/schemas`). Los enums del servidor van
// como `String`: el mapper los traduce y tolera valores nuevos (02-api-client §4).

/** `Weight`: `{ value, unit: "kg" | "lbs" }` (2 decimales). */
@Serializable
data class WeightDto(val value: Double, val unit: String)

/** `LoadItem`: una entrada del desglose de salida (`type`: `bar`, `plates`… ). */
@Serializable
data class LoadItemDto(val type: String, val weight: WeightDto)

/** `Segments`: segundos del vídeo, `weighInStart ≤ weighInEnd ≤ liftStart`. */
@Serializable
data class SegmentsDto(val weighInStart: Double, val weighInEnd: Double, val liftStart: Double)

/** `UserRef` (también lee `HitUser`, que añade `hitsCount`). */
@Serializable
data class UserRefDto(
    val id: String,
    val username: String,
    val profilePic: String? = null,
    val countryCode: String? = null,
)

/** Lista paginada: `{ items, total, offset, limit }`. */
@Serializable
data class PageDto<T>(
    val items: List<T> = emptyList(),
    val total: Int,
    val offset: Int,
    val limit: Int,
)
