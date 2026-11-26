package com.hitbosss.core.network

import android.content.Context
import androidx.annotation.StringRes
import com.hitbosss.R
import java.io.IOException

/** Título + cuerpo (recursos) para un error del API. */
data class ApiErrorCopy(@StringRes val title: Int, @StringRes val message: Int)

/**
 * Título + cuerpo ya localizados de un error, para pintarlo con el DS según dónde ocurra (`HbErrorState` a pantalla
 * completa, `HbErrorToasts` o `HbErrorAlert`).
 *
 * @param offline el fallo no tuvo respuesta del API (sin red o sin llegar al servidor): «Sin conexión» en vez de «Algo
 *   ha fallado».
 */
data class UiError(val title: String, val message: String, val offline: Boolean = false)

private val GENERIC = ApiErrorCopy(R.string.common_unexpected_error, R.string.common_unexpected_error_msg)
private val OFFLINE = ApiErrorCopy(R.string.err_title_offline, R.string.err_network)

/**
 * Códigos de sesión que una pantalla de Android pinta con el genérico ([toUiError]), aunque [apiErrorCopy] les dé el
 * texto de sesión (es la referencia de textos compartida con iOS y el API, que lee `gen-error-reference.js`).
 */
private val SESSION_CODES = setOf("AUTH_REQUIRED", "AUTH_INVALID")

/**
 * Traduce el `errorCode` estable del API a un título + cuerpo localizados (es/en). El servidor NO
 * localiza: manda EN + `errorCode`, y aquí el cliente elige idioma y copy. Un código sin entrada cae
 * al genérico — añade un `case` cuando un error merezca copy propio.
 */
fun apiErrorCopy(errorCode: String?): ApiErrorCopy = when (errorCode) {
    // conflictos de registro / perfil
    "USERNAME_TAKEN" -> ApiErrorCopy(R.string.err_title_conflict, R.string.onboarding_username_taken)
    "EMAIL_TAKEN" -> ApiErrorCopy(R.string.err_title_conflict, R.string.err_email_in_use)
    // validación de datos de entrada
    "USER_WEIGHT_INVALID" -> ApiErrorCopy(R.string.err_title_invalid_data, R.string.err_weight_invalid)
    "USER_HEIGHT_INVALID" -> ApiErrorCopy(R.string.err_title_invalid_data, R.string.err_height_invalid)
    "RANK_COMMENT_INVALID" -> ApiErrorCopy(R.string.err_title_invalid_data, R.string.err_comment_invalid)
    "MISSING_FIELDS", "VALIDATION_ERROR", "UNIT_INVALID" ->
        ApiErrorCopy(R.string.err_title_invalid_data, R.string.err_invalid_data)
    // permisos
    "FORBIDDEN", "USER_FORBIDDEN_OTHER", "EVT_FORBIDDEN", "GRP_FORBIDDEN",
    "RANK_EDIT_FORBIDDEN", "RANK_DELETE_FORBIDDEN", "RANK_SUBMIT_FORBIDDEN", "RANK_HIDE_FORBIDDEN" ->
        ApiErrorCopy(R.string.err_title_forbidden, R.string.err_forbidden)
    // pertenencia a evento / grupo
    "EVT_NOT_MEMBER", "GRP_NOT_MEMBER", "RANK_NOT_EVENT_MEMBER", "RANK_NOT_GROUP_MEMBER", "RANK_REPORT_NOT_EVENT_MEMBER" ->
        ApiErrorCopy(R.string.err_title_not_member, R.string.err_not_member)
    // recurso no encontrado
    "HIT_NOT_FOUND", "USER_NOT_FOUND", "EVT_NOT_FOUND", "GRP_NOT_FOUND", "RANK_GROUP_NOT_FOUND", "RESOURCE_NOT_FOUND" ->
        ApiErrorCopy(R.string.err_title_not_found, R.string.err_not_found)
    // estado de evento
    "RANK_EVENT_NOT_ACTIVE" -> ApiErrorCopy(R.string.err_title_event, R.string.err_event_not_active)
    "RANK_FINALIZED_EVENT_IMMUTABLE" -> ApiErrorCopy(R.string.err_title_event, R.string.err_event_finalized)
    // denuncias
    "USER_SELF_REPORT" -> ApiErrorCopy(R.string.err_title_report, R.string.err_self_report)
    // límites de foto
    "USER_PHOTO_LIMIT" -> ApiErrorCopy(R.string.err_title_photo_limit, R.string.err_photo_limit)
    // redes sociales del PATCH personal-info: más de 4 (7016); red desconocida, repetida o sin usuario (7011)
    "USER_SOCIALS_LIMIT" -> ApiErrorCopy(R.string.err_title_socials_limit, R.string.err_socials_limit)
    "USER_SOCIALS_INVALID" -> ApiErrorCopy(R.string.err_title_invalid_data, R.string.err_socials_invalid)
    // payload
    "PAYLOAD_TOO_LARGE" -> ApiErrorCopy(R.string.err_title_payload, R.string.err_payload_too_large)
    // sesión (referencia compartida con iOS y el API; en las pantallas de Android, ver SESSION_CODES)
    "AUTH_REQUIRED", "AUTH_INVALID" -> ApiErrorCopy(R.string.err_title_session, R.string.err_session_expired)
    // demasiadas peticiones
    "RATE_LIMITED" -> ApiErrorCopy(R.string.err_title_rate_limited, R.string.err_too_many_requests)
    // subidas
    "UPLOAD_NOT_IMAGE" -> ApiErrorCopy(R.string.err_title_invalid_data, R.string.err_upload_not_image)
    // comunidad: último admin, acceso, fechas, ejercicios/deportes de grupo
    "EVT_LAST_ADMIN", "GRP_LAST_ADMIN" -> ApiErrorCopy(R.string.err_title_last_admin, R.string.err_last_admin)
    "EVT_ACCESS_DENIED", "GRP_ACCESS_DENIED" -> ApiErrorCopy(R.string.err_title_not_found, R.string.err_not_found)
    "EVT_TIME_RANGE_INVALID", "EVT_TIME_REQUIRED" -> ApiErrorCopy(R.string.err_title_invalid_data, R.string.err_event_time_range)
    "GRP_EXERCISE_HAS_HITS" -> ApiErrorCopy(R.string.err_title_cant_remove, R.string.err_exercise_has_hits)
    "GRP_OFFICIAL_SPORT_HAS_DATA" -> ApiErrorCopy(R.string.err_title_cant_remove, R.string.err_official_sport_has_data)
    "GRP_OFFICIAL_SPORT_MISSING_EXERCISES" -> ApiErrorCopy(R.string.err_title_invalid_data, R.string.err_official_sport_missing_exercises)
    // fotos de progreso (métricas)
    "MET_METRICS_REQUIRED" -> ApiErrorCopy(R.string.metrics_photo_needs_update_title, R.string.metrics_photo_needs_update)
    "MET_PHOTO_LIMIT_REACHED" -> ApiErrorCopy(R.string.err_title_photo_limit, R.string.metrics_photo_limit)
    // 4.0 (API v2): los 4 con texto propio (contrato v2 §1). El resto de códigos v2 usan el genérico a
    // propósito: RANK_FILTER_INVALID, RANK_SELF_REPORT, RANK_REPORT_REASON_INVALID, USER_REPORT_REASON_INVALID
    // y los de la subida (RANK_HIT_EXPIRED, RANK_VIDEO_NOT_RECEIVED, RANK_HIT_NOT_PENDING), que la app resuelve sola.
    "RANK_LOAD_INVALID" -> ApiErrorCopy(R.string.err_title_load_invalid, R.string.err_load_invalid)
    "RANK_NEAR_NO_LOCATION" -> ApiErrorCopy(R.string.err_title_near_no_location, R.string.err_near_no_location)
    "USER_BODYWEIGHT_REQUIRED" -> ApiErrorCopy(R.string.err_title_bodyweight_required, R.string.err_bodyweight_required)
    "USERNAME_INVALID" -> ApiErrorCopy(R.string.err_title_username_invalid, R.string.err_username_invalid)
    else -> GENERIC
}

/** Solo el cuerpo (para banners de una línea). */
@StringRes
fun apiErrorMessageRes(errorCode: String?): Int = apiErrorCopy(errorCode).message

/**
 * De un throwable de red a título + cuerpo localizados. Sin cuerpo del API y con fallo de red
 * (offline/timeout) → copy de "sin conexión".
 */
fun Throwable.toUiError(context: Context, @StringRes fallbackMessage: Int? = null): UiError =
    toUiError(context, toApiError(), fallbackMessage)

/**
 * [toUiError] con el [apiError] ya leído de este throwable ([toApiError]): para quien mira antes el `errorCode` (el
 * `errorBody` solo se puede leer una vez; leído dos veces, la segunda sale vacía y el texto cae al genérico).
 */
fun Throwable.toUiError(context: Context, apiError: ApiError?, @StringRes fallbackMessage: Int? = null): UiError {
    val offline = apiError == null && isOffline()
    val copy = when {
        offline -> OFFLINE
        // Sesión: genérico a propósito (F2.3). Un 401 solo llega a una pantalla si no se pudo renovar el token: si la
        // sesión caducó de verdad, el shell ya la cierra y lo explica en Acceso; si renovar falló por algo pasajero, la
        // sesión sigue abierta y «vuelve a iniciar sesión» sería falso.
        apiError?.errorCode in SESSION_CODES -> GENERIC
        else -> apiErrorCopy(apiError?.errorCode)
    }.let {
        // Código sin copy propio + cuerpo de dominio ("No se pudo salir") → mejor que el genérico.
        if (it == GENERIC && fallbackMessage != null) it.copy(message = fallbackMessage) else it
    }
    return UiError(context.getString(copy.title), context.getString(copy.message), offline)
}

/**
 * ¿Es un fallo sin respuesta del API (sin red, sin llegar al servidor o tiempo agotado)? El criterio de
 * [UiError.offline], para quien decide sin pintar un error (el arranque, LOG-01.A).
 */
fun Throwable.isOffline(): Boolean = this is IOException
