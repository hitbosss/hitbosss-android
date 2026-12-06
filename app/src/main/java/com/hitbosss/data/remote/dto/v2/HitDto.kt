package com.hitbosss.data.remote.dto.v2

import kotlinx.serialization.Serializable

// HITs v2 (`getHit`, `reportHit`). Lo que el OpenAPI marca `nullable` (o puede faltar) va nullable con valor por
// defecto; los enums del servidor, como `String` (el mapper los traduce).

/** `HitUser`: `UserRef` + `gender` + `hitsCount` (publicados, visibles, globales). */
@Serializable
data class HitUserDto(
    val id: String,
    val username: String,
    val profilePic: String? = null,
    val countryCode: String? = null,
    /** `male` | `female` (API F6.27); el API de antes no lo trae. */
    val gender: String? = null,
    val hitsCount: Int? = null,
)

/** `HitDetail`: publicado o, solo para el dueño, pendiente (con nulos). `segments` nunca es `null` en el servidor. */
@Serializable
data class HitDetailDto(
    val hitId: Int,
    val status: String? = null,
    val user: HitUserDto,
    val sport: String? = null,
    val exercise: String? = null,
    val position: Int? = null,
    val previousPosition: Int? = null,
    val improvement: WeightDto? = null,
    /** HitPoints del HIT menos los del mejor anterior al publicar (F6.19); puede ser ≤ 0; `null` sin marca anterior. */
    val improvementHitPoints: Double? = null,
    val total: WeightDto,
    val load: List<LoadItemDto> = emptyList(),
    val hitPoints: Double? = null,
    val levelWeight: String? = null,
    val levelHitPoints: String? = null,
    val videoUrl: String? = null,
    val segments: SegmentsDto? = null,
    val performedAt: Long? = null,
    val publishedAt: Long? = null,
    val isOwn: Boolean = false,
    val isHidden: Boolean = false,
    val ownerBests: List<OwnerBestDto> = emptyList(),
)

/** `OwnerBest`: un HIT que cuenta del dueño (carrusel de Ver Hit). */
@Serializable
data class OwnerBestDto(val sport: String? = null, val exercise: String? = null, val hitId: Int)

/** `ReportRequest`: motivo de la lista cerrada y comentario opcional (≤ 1000; sin comentario se omite la clave). */
@Serializable
data class ReportRequestV2Dto(val reason: String, val comment: String? = null)

/** `ReportResponse`. */
@Serializable
data class ReportResponseDto(val reportId: Int? = null)

/**
 * `HitSummary` (`listUserHits`, `listHiddenHits`): un Hit de una lista. `position` solo en `ranked`; un oculto llega
 * como `beaten` con `isHidden` (solo a su dueño). `videoUrl` `null` si no tiene vídeo.
 */
@Serializable
data class HitSummaryDto(
    val hitId: Int,
    val sport: String? = null,
    val exercise: String? = null,
    val total: WeightDto? = null,
    val hitPoints: Double? = null,
    val videoUrl: String? = null,
    val performedAt: Long? = null,
    val publishedAt: Long? = null,
    val status: String? = null,
    val position: Int? = null,
    val isHidden: Boolean = false,
)

/** `EditHitRequest` (`editHit`): solo los segmentos (el peso no se edita, API·D12); `unit` de la respuesta, opcional. */
@Serializable
data class EditHitRequestDto(val segments: SegmentsDto, val unit: String? = null)

/** `VisibilityRequest` (`setHitVisibility`). */
@Serializable
data class VisibilityRequestDto(val hidden: Boolean)

/** `VisibilityResponse` (`setHitVisibility`): la visibilidad nueva. */
@Serializable
data class VisibilityResponseDto(val hitId: Int, val hidden: Boolean)
