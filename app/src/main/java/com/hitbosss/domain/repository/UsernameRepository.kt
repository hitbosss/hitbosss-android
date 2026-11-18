package com.hitbosss.domain.repository

/** Disponibilidad de un nombre de usuario (API v2). */
interface UsernameRepository {
    /**
     * `GET /v2/usernames/{username}/availability`: `true` si está libre, `false` si ya lo tiene alguien. Formato no válido
     * → fallo con `USERNAME_INVALID` (400). No comprobar el nombre propio sin cambios (el servidor lo da como libre).
     */
    suspend fun isAvailable(username: String): Result<Boolean>
}
