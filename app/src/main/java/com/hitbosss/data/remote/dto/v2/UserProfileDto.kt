package com.hitbosss.data.remote.dto.v2

import kotlinx.serialization.Serializable

/**
 * `UserProfile` (`getUser`): el resumen del perfil. Lo usan Ver Hit (género, F4.4), Subir Hit
 * (peso corporal y `bests`, F5.3) y el Perfil (todo, F6).
 */
@Serializable
data class UserProfileDto(
    val id: String,
    val username: String,
    val profilePic: String? = null,
    val countryCode: String? = null,
    val gender: String? = null,
    /** Último peso corporal, o `null` si no hay. */
    val weight: WeightDto? = null,
    val height: HeightDto? = null,
    val age: Int? = null,
    val socialNetworks: List<SocialNetworkDto> = emptyList(),
    val bests: List<BestDto> = emptyList(),
    /** Peso total acumulado de todos sus HITs publicados, en la unidad de la respuesta (API F6.25); el API de antes no lo trae. */
    val totalLifted: WeightDto? = null,
    /** Puesto en el `official` sin filtros de cada deporte con el total completo (API F6.20); el API de antes no lo trae. */
    val officialPositions: List<OfficialPositionDto> = emptyList(),
    val isOwn: Boolean = false,
)

/** `OfficialPosition`: puesto del usuario en el ranking `official` sin filtros de [sport]. */
@Serializable
data class OfficialPositionDto(val sport: String, val position: Int)

/** `Best`: el HIT que cuenta del usuario en un ejercicio, con su puesto en el ranking sin filtros. */
@Serializable
data class BestDto(
    val sport: String,
    val exercise: String,
    val hitId: Int,
    val total: WeightDto,
    val hitPoints: Double? = null,
    val position: Int? = null,
    val levelWeight: String? = null,
    val levelHitPoints: String? = null,
)

/** `LastLoadResponse` (`getLastLoad`): el desglose del último HIT publicado en el ejercicio, o `null` si no hay. */
@Serializable
data class LastLoadResponseDto(val load: List<LoadItemDto>? = null)

/** `Height`: `{ value, unit: "cm" | "in" }`. */
@Serializable
data class HeightDto(val value: Double, val unit: String)

/** `SocialNetwork`: `name` (`instagram`, `tiktok`…), `username` y `url`. */
@Serializable
data class SocialNetworkDto(val name: String, val username: String, val url: String)

/** `ProgressResponse` (`getUserProgress`): una fila por ejercicio con alguna marca. */
@Serializable
data class ProgressResponseDto(val items: List<ProgressItemDto> = emptyList())

@Serializable
data class ProgressItemDto(
    val exercise: String? = null,
    val sport: String? = null,
    val first: ProgressPointDto? = null,
    val current: ProgressPointDto? = null,
    /** Objetivo de fuerza activo (API F6.21) o `null`; opcional para el API anterior, que no lo manda. */
    val goal: ProgressGoalDto? = null,
)

/** `ProgressGoal`: `target` en la unidad de la respuesta. */
@Serializable
data class ProgressGoalDto(val target: WeightDto)

/** `ProgressPoint`: total y fecha (segundos Unix). */
@Serializable
data class ProgressPointDto(val total: WeightDto, val date: Long)
