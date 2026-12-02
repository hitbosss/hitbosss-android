package com.hitbosss.data.remote

import com.hitbosss.data.remote.dto.AppConfigDto
import com.hitbosss.data.remote.dto.BodyCompositionDto
import com.hitbosss.data.remote.dto.BodyHistoryPointDto
import com.hitbosss.data.remote.dto.CreateGoalRequestDto
import com.hitbosss.data.remote.dto.CreateStrengthGoalRequestDto
import com.hitbosss.data.remote.dto.CreateTrainingLoadRequestDto
import com.hitbosss.data.remote.dto.CreatedTrainingDto
import com.hitbosss.data.remote.dto.UpdateTrainingRequestDto
import com.hitbosss.data.remote.dto.GoalDto
import com.hitbosss.data.remote.dto.GoalHistoryEntryDto
import com.hitbosss.data.remote.dto.ProgressPhotoDto
import com.hitbosss.data.remote.dto.StrengthStatsDto
import com.hitbosss.data.remote.dto.EvolutionPointDto
import com.hitbosss.data.remote.dto.TrainingEntryDto
import com.hitbosss.data.remote.dto.UpdateBodyCompositionDto
import com.hitbosss.data.remote.dto.UpdateBodyPointDto
import com.hitbosss.data.remote.dto.CreateUserRequestDto
import com.hitbosss.data.remote.dto.CreateUserResponseDto
import com.hitbosss.data.remote.dto.LoginResponseDto
import com.hitbosss.data.remote.dto.MessageResponseDto
import com.hitbosss.data.remote.dto.PersonalInfoDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Lo que sigue en el API v1 en la 4.0 (`02-api-client.md` §3): arranque, login, alta y edición del perfil, borrar la
 * cuenta y métricas. El resto va por [HitbosssApiV2].
 */
interface HitbosssApi {

    @GET("config")
    suspend fun getConfig(): AppConfigDto

    /** GET /login. Requiere token Firebase (lo añade el AuthInterceptor). */
    @GET("login")
    suspend fun checkUserExists(): LoginResponseDto

    /** DELETE /users/delete/{id} — eliminar cuenta. */
    @DELETE("users/delete/{id}")
    suspend fun deleteAccount(@Path("id") userId: String): MessageResponseDto

    /** GET /users/personalInformation/{id}. Requiere auth. */
    @GET("users/personalInformation/{id}")
    suspend fun getPersonalInfo(@Path("id") userId: String): PersonalInfoDto

    /** POST /users/{id}. Crea el perfil del usuario tras el registro en Firebase. Requiere auth. */
    @POST("users/{id}")
    suspend fun createUser(
        @Path("id") userId: String,
        @Body body: CreateUserRequestDto,
    ): CreateUserResponseDto

    /** PATCH /users/{id}/personal-info (multipart: campos + fotos). Actualiza el perfil. */
    @Multipart
    @PATCH("users/{userId}/personal-info")
    suspend fun updateProfile(
        @Path("userId") userId: String,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part profilePic: MultipartBody.Part?,
        @Part coverPic: MultipartBody.Part?,
    ): okhttp3.ResponseBody

    // ============ Métricas (contrato iOS 663: /user/..., usuario del token) ============

    /** GET /metrics/body-composition — última composición (números en la unidad pedida). */
    @GET("metrics/body-composition")
    suspend fun getBodyComposition(@Query("unit") unit: String? = null): BodyCompositionDto

    /** GET /metrics/body-composition/history — serie de una métrica (weight/height/muscle/fat) en un rango. */
    @GET("metrics/body-composition/history")
    suspend fun getBodyCompositionHistory(
        @Query("metric") metric: String,
        @Query("range") range: String,
        @Query("unit") unit: String? = null,
    ): List<BodyHistoryPointDto>

    /** POST /metrics/body-composition — inserta una medición (solo campos provistos, planos + unit). */
    @POST("metrics/body-composition")
    suspend fun updateBodyComposition(@Body body: UpdateBodyCompositionDto, @Query("tzOffset") tzOffset: Int? = null): MessageResponseDto

    /** PATCH /metrics/body-composition/{metric}/points/{pointId} — edita el valor de un punto de la gráfica. */
    @PATCH("metrics/body-composition/{metric}/points/{pointId}")
    suspend fun updateBodyPoint(
        @Path("metric") metric: String,
        @Path("pointId") pointId: Long,
        @Body body: UpdateBodyPointDto,
    ): BodyHistoryPointDto

    /** DELETE /metrics/body-composition/{metric}/points/{pointId} — borra un punto de la gráfica. */
    @DELETE("metrics/body-composition/{metric}/points/{pointId}")
    suspend fun deleteBodyPoint(@Path("metric") metric: String, @Path("pointId") pointId: Long)

    /**
     * GET /metrics/goals — objetivo activo de una body-metric (weight/fat/muscle). Sin activo responde `200 null`:
     * `Response` para leer `body()` nulo (un `suspend fun …: GoalDto?` no lo admite; ver NullBodyConverterFactory).
     */
    @GET("metrics/goals")
    suspend fun getGoal(@Query("metric") metric: String, @Query("unit") unit: String? = null): Response<GoalDto>

    @POST("metrics/goals")
    suspend fun createGoal(@Body body: CreateGoalRequestDto, @Query("tzOffset") tzOffset: Int? = null): GoalDto

    @GET("metrics/goals/history")
    suspend fun getGoalHistory(@Query("metric") metric: String, @Query("unit") unit: String? = null): List<GoalHistoryEntryDto>

    @DELETE("metrics/goals/{goalId}")
    suspend fun deleteGoal(@Path("goalId") goalId: Long)

    /** GET /metrics/progress-photos — fotos de progreso (snapshot de composición en masa). */
    @GET("metrics/progress-photos")
    suspend fun getProgressPhotos(@Query("unit") unit: String? = null): List<ProgressPhotoDto>

    /**
     * POST /metrics/progress-photos (multipart) — sube la foto; el servidor snapshotea la composición y la devuelve en
     * [unit] (201).
     */
    @Multipart
    @POST("metrics/progress-photos")
    suspend fun uploadProgressPhoto(
        @Part photo: MultipartBody.Part,
        @Query("tzOffset") tzOffset: Int? = null,
        @Query("unit") unit: String? = null,
    ): ProgressPhotoDto

    /**
     * PATCH /metrics/progress-photos/{photoId} (multipart) — cambia solo la imagen de la foto: conserva el `id`, la fecha
     * y la composición, y la devuelve en [unit] (200; `MET_PHOTO_NOT_FOUND` si ya no existe). La URL firmada es otra.
     */
    @Multipart
    @PATCH("metrics/progress-photos/{photoId}")
    suspend fun replaceProgressPhoto(
        @Path("photoId") photoId: Long,
        @Part photo: MultipartBody.Part,
        @Query("unit") unit: String? = null,
    ): ProgressPhotoDto

    /** DELETE /metrics/progress-photos/{photoId} — borra la foto (204; `MET_PHOTO_NOT_FOUND` si ya no existe). */
    @DELETE("metrics/progress-photos/{photoId}")
    suspend fun deleteProgressPhoto(@Path("photoId") photoId: Long)

    /** GET /metrics/strength/{exercise}/stats — datos competitivos del ejercicio (server). */
    @GET("metrics/strength/{exercise}/stats")
    suspend fun getStrengthStats(@Path("exercise") exercise: String, @Query("unit") unit: String? = null): StrengthStatsDto

    /** POST /metrics/strength/{exercise}/trainings con el desglose (`load`, 4.0): «Guardar como registro». */
    @POST("metrics/strength/{exercise}/trainings")
    suspend fun createTrainingWithLoad(
        @Path("exercise") exercise: String,
        @Body body: CreateTrainingLoadRequestDto,
    ): CreatedTrainingDto

    /** GET /metrics/strength/{exercise}/trainings — registros del ejercicio con su desglose (`load`, F6.7 del API). */
    @GET("metrics/strength/{exercise}/trainings")
    suspend fun getStrengthTrainings(
        @Path("exercise") exercise: String,
        @Query("range") range: String,
        @Query("unit") unit: String? = null,
    ): List<TrainingEntryDto>

    /** PATCH /metrics/strength/trainings/{trainingId} — edita un entrenamiento por id. */
    @PATCH("metrics/strength/trainings/{trainingId}")
    suspend fun updateTraining(@Path("trainingId") trainingId: Long, @Body body: UpdateTrainingRequestDto): TrainingEntryDto

    /** DELETE /metrics/strength/trainings/{trainingId} — borra un entrenamiento por id. */
    @DELETE("metrics/strength/trainings/{trainingId}")
    suspend fun deleteTraining(@Path("trainingId") trainingId: Long)

    /** GET /metrics/strength/{exercise}/evolution — entrenos + HITs etiquetados (para la gráfica). */
    @GET("metrics/strength/{exercise}/evolution")
    suspend fun getStrengthEvolution(
        @Path("exercise") exercise: String,
        @Query("range") range: String,
        @Query("unit") unit: String? = null,
    ): List<EvolutionPointDto>

    // --- Objetivo de fuerza por ejercicio ---
    /** Sin objetivo responde `200 null`, como [getGoal]. */
    @GET("metrics/strength/{exercise}/goal")
    suspend fun getStrengthGoal(@Path("exercise") exercise: String, @Query("unit") unit: String? = null): Response<GoalDto>

    @POST("metrics/strength/{exercise}/goal")
    suspend fun createStrengthGoal(@Path("exercise") exercise: String, @Body body: CreateStrengthGoalRequestDto, @Query("tzOffset") tzOffset: Int? = null): GoalDto

    @GET("metrics/strength/{exercise}/goal/history")
    suspend fun getStrengthGoalHistory(@Path("exercise") exercise: String, @Query("unit") unit: String? = null): List<GoalHistoryEntryDto>

    @DELETE("metrics/strength/goals/{goalId}")
    suspend fun deleteStrengthGoal(@Path("goalId") goalId: Long)
}
