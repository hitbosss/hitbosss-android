package com.hitbosss.core.network

import android.util.Log
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import retrofit2.HttpException

/**
 * Cuerpo de error del API (contrato central retrocompatible):
 * `{ error, code, errorCode, requestId, details? }`.
 * - `error`  = mensaje EN (lo que leían las apps viejas; fallback).
 * - `errorCode` = clave estable (SCREAMING_SNAKE) que el cliente localiza — ver [apiErrorMessageRes].
 * - `code`   = código numérico del catálogo del servidor.
 * - `requestId` = correlación con los logs del servidor (útil para soporte).
 * - `details` = en 4xx y en el 503 `MAINTENANCE`; objeto abierto (se lee a mano para que una forma nueva no tumbe el
 *   resto).
 */
@Serializable
private data class ApiErrorBody(
    val error: String? = null,
    val code: Int? = null,
    val errorCode: String? = null,
    val requestId: String? = null,
    val details: JsonElement? = null,
)

/** `details` de un 4xx (qué campo, parámetro o motivo ha fallado) o del 503 `MAINTENANCE` ([until]). */
data class ApiErrorDetails(
    /** Campo no válido (`VALIDATION_ERROR`), p. ej. `performedAt`, `video.contentType`. */
    val field: String? = null,
    /** Motivo (`RANK_LOAD_INVALID`), p. ej. `type_not_allowed`. */
    val reason: String? = null,
    /** Parámetro de query no válido (`RANK_FILTER_INVALID`), p. ej. `order`. */
    val param: String? = null,
    /** Campos que faltan (`MISSING_FIELDS`). */
    val missing: List<String> = emptyList(),
    /** Hora prevista de vuelta del mantenimiento (Unix s; `MAINTENANCE`, F6.16), o `null` si no la da. */
    val until: Long? = null,
)

data class ApiError(
    val errorCode: String?,
    val code: Int?,
    val httpStatus: Int,
    val serverMessage: String?,
    val requestId: String?,
    val details: ApiErrorDetails? = null,
)

private val errorJson = Json { ignoreUnknownKeys = true }

/**
 * Lee el cuerpo de error del API. Sin cuerpo o con un cuerpo que no es el contrato, devuelve un
 * [ApiError] solo con el status (la UI caerá al genérico). Sin efectos (no loguea): testeable en JVM.
 */
fun parseApiError(httpStatus: Int, rawBody: String?, json: Json = errorJson): ApiError {
    val body = rawBody?.takeIf { it.isNotBlank() }
        ?.let { runCatching { json.decodeFromString<ApiErrorBody>(it) }.getOrNull() }
    return ApiError(
        errorCode = body?.errorCode,
        code = body?.code,
        httpStatus = httpStatus,
        serverMessage = body?.error,
        requestId = body?.requestId,
        details = (body?.details as? JsonObject)?.toDetails(),
    )
}

private fun JsonObject.toDetails() = ApiErrorDetails(
    field = string("field"),
    reason = string("reason"),
    param = string("param"),
    missing = (get("missing") as? JsonArray)
        ?.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content }
        .orEmpty(),
    until = (get("until") as? JsonPrimitive)?.takeUnless { it.isString }?.longOrNull,
)

private fun JsonObject.string(key: String): String? =
    (get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content

/**
 * Extrae el [ApiError] de un fallo de red. Solo un [HttpException] trae cuerpo del API; cualquier
 * otro throwable (IO/timeout/parseo) devuelve null → la UI usará el genérico/offline.
 * El `errorBody` solo se puede leer una vez, así que este es el único punto que lo consume.
 */
fun Throwable.toApiError(): ApiError? {
    val http = this as? HttpException ?: return null
    val raw = runCatching { http.response()?.errorBody()?.string() }.getOrNull()
    val error = parseApiError(http.code(), raw)
    // Traza para desarrolladores: el requestId cruza con la línea de log del servidor.
    Log.w("HitbosssApi", "HTTP ${http.code()} errorCode=${error.errorCode} code=${error.code} requestId=${error.requestId}")
    return error
}
