package com.hitbosss.data.remote

import com.hitbosss.data.remote.dto.v2.CreateHitRequestDto
import com.hitbosss.data.remote.dto.v2.EditHitRequestDto
import com.hitbosss.data.remote.dto.v2.HitDetailDto
import com.hitbosss.data.remote.dto.v2.HitSummaryDto
import com.hitbosss.data.remote.dto.v2.LastLoadResponseDto
import com.hitbosss.data.remote.dto.v2.PageDto
import com.hitbosss.data.remote.dto.v2.ProgressResponseDto
import com.hitbosss.data.remote.dto.v2.RankingResponseDto
import com.hitbosss.data.remote.dto.v2.RankingSummaryDto
import com.hitbosss.data.remote.dto.v2.ReportRequestV2Dto
import com.hitbosss.data.remote.dto.v2.ReportResponseDto
import com.hitbosss.data.remote.dto.v2.UnitBodyDto
import com.hitbosss.data.remote.dto.v2.UploadUrlResponseDto
import com.hitbosss.data.remote.dto.v2.UserProfileDto
import com.hitbosss.data.remote.dto.v2.UsernameAvailabilityDto
import com.hitbosss.data.remote.dto.v2.VisibilityRequestDto
import com.hitbosss.data.remote.dto.v2.VisibilityResponseDto
import kotlinx.serialization.json.JsonObject
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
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
     * POST hits → 201 pendiente nuevo, o 200 repetición con el mismo `clientHitId`: sigue pendiente (URL nueva) **o** ya
     * publicado (`HitDetail`, sin `upload`). Es `oneOf`: se lee como [JsonObject] y lo separa `toCreateHitOutcome()`.
     * Errores: `MISSING_FIELDS`, `VALIDATION_ERROR` (`details.field`), `RANK_EXERCISE_NOT_ALLOWED`, `UNIT_INVALID`,
     * `RANK_LOAD_INVALID` (`details.reason`) (400), `USER_BODYWEIGHT_REQUIRED` (409), `HIT_NOT_FOUND` (404, publicado y
     * borrado), `PAYLOAD_TOO_LARGE` (413), `RATE_LIMITED` (429, 10/min).
     */
    @POST("hits")
    suspend fun createHit(@Body body: CreateHitRequestDto): JsonObject

    /**
     * POST hits/{hitId}/upload-url → `{upload}` nuevo. Errores: `RANK_HIT_NOT_PENDING` (409, ya publicado),
     * `RANK_HIT_EXPIRED` (410, volver a `createHit` con el mismo `clientHitId`), `HIT_NOT_FOUND` (404), `RATE_LIMITED`.
     */
    @POST("hits/{hitId}/upload-url")
    suspend fun renewUploadUrl(@Path("hitId") hitId: Int): UploadUrlResponseDto

    /**
     * POST hits/{hitId}/complete `{unit?}` → el `HitDetail` publicado (idempotente: ya publicado → el mismo). Errores:
     * `RANK_VIDEO_NOT_RECEIVED` (409, reintentar), `RANK_HIT_EXPIRED` (410), `HIT_NOT_FOUND` (404), `UNIT_INVALID` (400).
     */
    @POST("hits/{hitId}/complete")
    suspend fun completeHit(@Path("hitId") hitId: Int, @Body body: UnitBodyDto): HitDetailDto

    /**
     * DELETE hits/{hitId}?onlyPending → 204 sin cuerpo. Con `onlyPending=true` solo cancela un pendiente (publicado →
     * `RANK_HIT_NOT_PENDING`, 409); **sin él (`null`, no se manda) borra un HIT publicado** (D24: el perfil). `Response`
     * porque el 204 no trae cuerpo: el llamador mira `isSuccessful` y lee el error con `parseApiError`. Otros:
     * `HIT_NOT_FOUND` (404), `VALIDATION_ERROR` (400, `onlyPending` no booleano).
     */
    @DELETE("hits/{hitId}")
    suspend fun deleteHit(@Path("hitId") hitId: Int, @Query("onlyPending") onlyPending: Boolean? = null): Response<Unit>

    /**
     * PATCH hits/{hitId} `{segments, unit?}` → el `HitDetail` editado. Solo los segmentos (el peso no se edita, D12).
     * Errores: `VALIDATION_ERROR` (400, `details.field` de `segments`), `RANK_INVALID_HIT_ID`, `UNIT_INVALID` (400),
     * `HIT_NOT_FOUND` (404, también el ajeno).
     */
    @PATCH("hits/{hitId}")
    suspend fun editHit(@Path("hitId") hitId: Int, @Body body: EditHitRequestDto): HitDetailDto

    /**
     * PATCH hits/{hitId}/visibility `{hidden}` → `{hitId, hidden}`. Oculto sale del ranking al momento (D27). Errores:
     * `VALIDATION_ERROR` (400, `details.field: hidden`), `RANK_INVALID_HIT_ID` (400), `HIT_NOT_FOUND` (404, el ajeno).
     */
    @PATCH("hits/{hitId}/visibility")
    suspend fun setHitVisibility(@Path("hitId") hitId: Int, @Body body: VisibilityRequestDto): VisibilityResponseDto

    /**
     * GET hits/hidden → página de los Hits ocultos del usuario de la sesión (`isHidden: true`, `status: beaten`,
     * `position: null`), los publicados más recientes primero. Errores: `VALIDATION_ERROR` (400, `offset`/`limit`),
     * `UNIT_INVALID` (400).
     */
    @GET("hits/hidden")
    suspend fun listHiddenHits(
        @Query("offset") offset: Int,
        @Query("limit") limit: Int,
        @Query("unit") unit: String? = null,
    ): PageDto<HitSummaryDto>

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

    /**
     * GET users/by-username/{username} → el mismo perfil que `getUser` (enlace `hitbosss.app/<usuario>`). Sensible a
     * mayúsculas (H16): el nombre va tal cual. Errores: `USER_NOT_FOUND` (404), `UNIT_INVALID` (400).
     */
    @GET("users/by-username/{username}")
    suspend fun getUserByUsername(@Path("username") username: String, @Query("unit") unit: String? = null): UserProfileDto

    /**
     * GET users/{id}/hits → página de Hits publicados globales del usuario, los publicados más recientes primero.
     * `sport` `null` = todos; `status` `all` | `ranked` | `beaten`. Al dueño le llegan también sus ocultos (`beaten`,
     * `isHidden`, H5). Errores: `VALIDATION_ERROR` (400, `details.field`), `UNIT_INVALID` (400), `USER_NOT_FOUND` (404).
     */
    @GET("users/{id}/hits")
    suspend fun listUserHits(
        @Path("id") userId: String,
        @Query("sport") sport: String?,
        @Query("status") status: String,
        @Query("offset") offset: Int,
        @Query("limit") limit: Int,
        @Query("unit") unit: String? = null,
    ): PageDto<HitSummaryDto>

    /**
     * GET users/{id}/progress → primera y mejor marca por ejercicio (D13). Propio: Hits (también ocultos) y
     * entrenamientos sin vídeo; ajeno: solo Hits publicados visibles. Errores: `UNIT_INVALID` (400), `USER_NOT_FOUND`.
     */
    @GET("users/{id}/progress")
    suspend fun getUserProgress(@Path("id") userId: String, @Query("unit") unit: String? = null): ProgressResponseDto

    /**
     * POST users/{id}/report `{reason, comment?}` → 201 `{reportId}` (sin comentario se omite la clave). Repetir se
     * permite. Errores: `USER_SELF_REPORT`, `USER_REPORT_REASON_INVALID`, `RANK_COMMENT_INVALID` (400), `USER_NOT_FOUND`.
     */
    @POST("users/{id}/report")
    suspend fun reportUser(@Path("id") userId: String, @Body body: ReportRequestV2Dto): ReportResponseDto

    /**
     * GET me/last-load/{exercise}?unit → `{load}`: el desglose del último HIT publicado del usuario de la sesión en ese
     * ejercicio (los ocultos cuentan; los pendientes y los de grupo o evento no), o `{load: null}` si no hay ninguno.
     * Errores: `RANK_EXERCISE_NOT_ALLOWED`, `UNIT_INVALID` (400).
     */
    @GET("me/last-load/{exercise}")
    suspend fun getLastLoad(@Path("exercise") exercise: String, @Query("unit") unit: String? = null): LastLoadResponseDto
}
