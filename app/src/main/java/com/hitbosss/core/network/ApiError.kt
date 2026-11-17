package com.hitbosss.core.network

import android.util.Log
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException

/**
 * Cuerpo de error del API (contrato central retrocompatible):
 * `{ error, code, errorCode, requestId, details? }`.
 * - `error`  = mensaje EN (lo que leían las apps viejas; fallback).
 * - `errorCode` = clave estable (SCREAMING_SNAKE) que el cliente localiza — ver [apiErrorMessageRes].
 * - `code`   = código numérico del catálogo del servidor.
 * - `requestId` = correlación con los logs del servidor (útil para soporte).
 */
@Serializable
private data class ApiErrorBody(
    val error: String? = null,
    val code: Int? = null,
    val errorCode: String? = null,
    val requestId: String? = null,
)

data class ApiError(
    val errorCode: String?,
    val code: Int?,
    val httpStatus: Int,
    val serverMessage: String?,
    val requestId: String?,
)

private val errorJson = Json { ignoreUnknownKeys = true }

/**
 * Extrae el [ApiError] de un fallo de red. Solo un [HttpException] trae cuerpo del API; cualquier
 * otro throwable (IO/timeout/parseo) devuelve null → la UI usará el genérico/offline.
 * El `errorBody` solo se puede leer una vez, así que este es el único punto que lo consume.
 */
fun Throwable.toApiError(): ApiError? {
    val http = this as? HttpException ?: return null
    val raw = runCatching { http.response()?.errorBody()?.string() }.getOrNull().orEmpty()
    val body = raw.takeIf { it.isNotBlank() }
        ?.let { runCatching { errorJson.decodeFromString<ApiErrorBody>(it) }.getOrNull() }
    // Traza para desarrolladores: el requestId cruza con la línea de log del servidor.
    Log.w("HitbosssApi", "HTTP ${http.code()} errorCode=${body?.errorCode} code=${body?.code} requestId=${body?.requestId}")
    return ApiError(
        errorCode = body?.errorCode,
        code = body?.code,
        httpStatus = http.code(),
        serverMessage = body?.error,
        requestId = body?.requestId,
    )
}
