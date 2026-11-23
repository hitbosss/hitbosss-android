package com.hitbosss.data.remote.dto.v2

import kotlinx.serialization.Serializable

/**
 * `UserProfile` (`getUser`). De momento solo lo que usa la app: el género del dueño de un HIT para el umbral de su
 * nivel en Ver Hit (F4.4). El resto del esquema (`weight`, `height`, `age`, `socialNetworks`, `bests`, `isOwn`) lo
 * añade la tarea que lo pinte (F5.3/F6.1); el `Json` de la app ignora las claves que no están aquí.
 */
@Serializable
data class UserProfileDto(
    val id: String,
    val username: String,
    val profilePic: String? = null,
    val countryCode: String? = null,
    val gender: String? = null,
)
