package com.hitbosss.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class UserProfileDto(
    val id: String? = null,
    val fullName: String? = null,
    val username: String? = null,
    val description: String? = null,
    val profilePic: String? = null,
    val coverPic: String? = null,
    val measurementSystem: String? = null,
    val countryCode: String? = null,
    val photos: List<UserPhotoDto> = emptyList(),
    val socialNetworks: List<SocialNetworkDto> = emptyList(),
    val participations: List<ParticipationDto> = emptyList(),
)

@Serializable
data class UserPhotoDto(
    val id: Int? = null,
    val photoUrl: String? = null,
    val uploadedAt: Long? = null,
)

@Serializable
data class SocialNetworkDto(
    val name: String? = null,
    val url: String? = null,
    val username: String? = null,
)

@Serializable
data class ParticipationDto(
    val exercise: String? = null,
    val sport: String? = null,
    val context: String? = null,
    val hitId: Int? = null,
    val maxLift: MeasurementDto? = null,
    val performedAt: Double? = null, // segundo del vídeo (seek), no fecha
    val createdAt: Long? = null,     // timestamp del hit -> fecha
    val videoUrl: String? = null,
    val wilksScore: Double? = null,
    val levelWeight: String? = null,
    val levelWilks: String? = null,
    val position: Int? = null,
)

/** PATCH /ranking/hit/{id}/visibility */
@Serializable
data class HitVisibilityRequestDto(val hidden: Boolean)

/** GET /ranking/hits/hidden → hits con la misma forma que participations. */
@Serializable
data class HiddenHitsResponseDto(val hits: List<ParticipationDto>? = null)
