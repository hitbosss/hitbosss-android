package com.hitbosss.data.remote.dto.v2

import kotlinx.serialization.Serializable

/**
 * `UserProfile` (`getUser`): el resumen del perfil. Lo que usa la app hasta ahora: el género (umbral de nivel en Ver
 * Hit, F4.4), el último peso corporal y los `bests` (Subir Hit, F5.3: comprobación previa del peso, B40, y el récord del
 * tag, H4). `height` y `socialNetworks` los añade la tarea que los pinte (F6.1); el `Json` de la app ignora las claves
 * que no están aquí.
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
    val age: Int? = null,
    val bests: List<BestDto> = emptyList(),
    val isOwn: Boolean = false,
)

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
