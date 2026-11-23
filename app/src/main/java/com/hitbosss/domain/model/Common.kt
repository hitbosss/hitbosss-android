package com.hitbosss.domain.model

/** Enum con su nombre en el API v2 (`apiName`, el valor exacto que viaja en JSON, rutas y query). */
interface ApiEnum {
    val apiName: String
}

/**
 * Valor del servidor → enum, sin distinguir mayúsculas. Desconocido, vacío o nulo → `null`: un valor nuevo del
 * servidor no rompe la lectura (02-api-client §4).
 */
inline fun <reified E> apiEnumOf(value: String?): E? where E : Enum<E>, E : ApiEnum {
    val v = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return enumValues<E>().firstOrNull { it.apiName.equals(v, ignoreCase = true) }
}

/** Segundos del vídeo final: `weighInStart ≤ weighInEnd ≤ liftStart ≤ duración` (A11). */
data class Segments(val weighInStart: Double, val weighInEnd: Double, val liftStart: Double)

/** Página de una lista v2 (paginación por `offset`, A21). `total` = filas tras filtros. */
data class Page<T>(val items: List<T>, val total: Int, val offset: Int, val limit: Int)

/** Usuario tal como lo referencian las respuestas v2 (`profilePic`/`countryCode` nulos si no hay). */
data class UserRef(
    val id: String,
    val username: String,
    val profilePic: String?,
    val countryCode: String?,
)

/** Motivo de denuncia de un HIT o un usuario (API·P15). */
enum class ReportReason(override val apiName: String) : ApiEnum {
    InappropriateContent("inappropriate_content"),
    Spam("spam"),
    OffensiveLanguage("offensive_language"),
    Other("other");

    companion object {
        fun fromApi(value: String?): ReportReason? = apiEnumOf<ReportReason>(value)

        /** Largo máximo del comentario de una denuncia (API·P15; más → `RANK_COMMENT_INVALID`). */
        const val COMMENT_MAX_LENGTH = 1000
    }
}
