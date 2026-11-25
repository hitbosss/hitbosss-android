package com.hitbosss.data.remote.dto

import kotlinx.serialization.Serializable

/** Respuesta genérica de acciones (leave, delete, create, report…). */
@Serializable
data class MessageResponseDto(
    val message: String? = null,
    val success: Boolean? = null,
)

/** `{value, unit}` del API v1 (perfil y métricas), ya en la unidad pedida. */
@Serializable
data class MeasurementDto(
    val value: Double? = null,
    val unit: String? = null,
)
