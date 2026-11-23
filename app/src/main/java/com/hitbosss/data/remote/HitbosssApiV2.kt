package com.hitbosss.data.remote

import com.hitbosss.data.remote.dto.v2.HitDetailDto
import com.hitbosss.data.remote.dto.v2.RankingResponseDto
import com.hitbosss.data.remote.dto.v2.RankingSummaryDto
import com.hitbosss.data.remote.dto.v2.ReportRequestV2Dto
import com.hitbosss.data.remote.dto.v2.ReportResponseDto
import com.hitbosss.data.remote.dto.v2.UserProfileDto
import com.hitbosss.data.remote.dto.v2.UsernameAvailabilityDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * API v2 (`<API_BASE_URL>v2/`, A7): mismo OkHttp que v1 (token, `X-App-Version`, `X-Client-Version`) y mismo
 * contrato de errores con `details`. Contrato: `hitbosss-api/src/docs/openapi-v2.yaml`; resumen en
 * `.claude/specs/4.0/02-api-client.md` §2. Rutas relativas sin `/` inicial (la base acaba en `v2/`).
 * Cada operación se añade con la tarea que la usa (`/add-v2-call`).
 */
interface HitbosssApiV2 {

    /**
     * GET ranking/{sport}/{exercise} (`exercise` = un ejercicio del deporte u `official`) → una página, el `total` tras
     * filtros y `q`, y `me` (la fila propia con esos filtros, sin contar `q`; `null` si no compite). Un parámetro
     * `null` no se manda. `levels`/`ages` en CSV con comas sin codificar (`levels=elite,advanced`; solo llevan
     * nombres del API); `q` sí se codifica (lo escribe el usuario). Errores: `RANK_FILTER_INVALID` (400,
     * `details.param`), `RANK_EXERCISE_NOT_ALLOWED` (400), `UNIT_INVALID` (400), `RANK_NEAR_NO_LOCATION` (409).
     */
    @GET("ranking/{sport}/{exercise}")
    suspend fun getRanking(
        @Path("sport") sport: String,
        @Path("exercise") exercise: String,
        @Query("order") order: String,
        @Query("gender") gender: String?,
        @Query("levels", encoded = true) levels: String?,
        @Query("ages", encoded = true) ages: String?,
        @Query("place") place: String?,
        @Query("q") q: String?,
        @Query("offset") offset: Int,
        @Query("limit") limit: Int,
        @Query("unit") unit: String?,
    ): RankingResponseDto

    /**
     * GET ranking/{sport}/summary → competidores por ejercicio con los mismos filtros que el ranking (sin `q`, página
     * ni unidad), `official` al final. Errores: `RANK_FILTER_INVALID`, `RANK_EXERCISE_NOT_ALLOWED`, `RANK_NEAR_NO_LOCATION`.
     */
    @GET("ranking/{sport}/summary")
    suspend fun getRankingSummary(
        @Path("sport") sport: String,
        @Query("order") order: String,
        @Query("gender") gender: String?,
        @Query("levels", encoded = true) levels: String?,
        @Query("ages", encoded = true) ages: String?,
        @Query("place") place: String?,
    ): RankingSummaryDto

    /**
     * GET usernames/{username}/availability → `{available}`. Formato no válido → `USERNAME_INVALID` (400).
     * No comprobar el nombre propio sin cambios (el servidor lo da como disponible).
     */
    @GET("usernames/{username}/availability")
    suspend fun checkUsernameAvailability(@Path("username") username: String): UsernameAvailabilityDto

    /**
     * GET hits/{hitId} → el HIT (Ver Hit, Comprobar peso). El dueño ve también sus pendientes (`status: "pending"`, con
     * nulos) y sus ocultos (`isHidden`); de otro, oculto, pendiente, cancelado o borrado → `HIT_NOT_FOUND` (404).
     * `unit` `null` = el sistema de medida del usuario. Errores: `RANK_INVALID_HIT_ID`, `UNIT_INVALID` (400).
     */
    @GET("hits/{hitId}")
    suspend fun getHit(@Path("hitId") hitId: Int, @Query("unit") unit: String?): HitDetailDto

    /**
     * POST hits/{hitId}/report `{reason, comment?}` → 201 `{reportId}`. Repetir se permite. Errores: `RANK_SELF_REPORT`
     * (el propio: la app no ofrece la opción), `RANK_REPORT_REASON_INVALID`, `RANK_COMMENT_INVALID` (400),
     * `HIT_NOT_FOUND` (404).
     */
    @POST("hits/{hitId}/report")
    suspend fun reportHit(@Path("hitId") hitId: Int, @Body body: ReportRequestV2Dto): ReportResponseDto

    /** GET users/{id} → perfil (resumen). Errores: `USER_NOT_FOUND` (404), `UNIT_INVALID` (400). */
    @GET("users/{id}")
    suspend fun getUser(@Path("id") userId: String, @Query("unit") unit: String? = null): UserProfileDto
}
