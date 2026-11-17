package com.hitbosss.data.remote

import com.hitbosss.data.remote.dto.v2.UsernameAvailabilityDto
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * API v2 (`<API_BASE_URL>v2/`, A7): mismo OkHttp que v1 (token, `X-App-Version`, `X-Client-Version`) y mismo
 * contrato de errores con `details`. Contrato: `hitbosss-api/src/docs/openapi-v2.yaml`; resumen en
 * `.claude/specs/4.0/02-api-client.md` §2. Rutas relativas sin `/` inicial (la base acaba en `v2/`).
 * Cada operación se añade con la tarea que la usa (`/add-v2-call`).
 */
interface HitbosssApiV2 {

    /**
     * GET usernames/{username}/availability → `{available}`. Formato no válido → `USERNAME_INVALID` (400).
     * No comprobar el nombre propio sin cambios (el servidor lo da como disponible).
     */
    @GET("usernames/{username}/availability")
    suspend fun checkUsernameAvailability(@Path("username") username: String): UsernameAvailabilityDto
}
