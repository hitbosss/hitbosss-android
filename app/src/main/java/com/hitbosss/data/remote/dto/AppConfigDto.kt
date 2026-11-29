package com.hitbosss.data.remote.dto

import kotlinx.serialization.Serializable

/** Respuesta de GET /config (versión mínima y modo mantenimiento). */
@Serializable
data class AppConfigDto(
    val minimumVersion: String? = null,
    /** F6.16: `null`, o `{ until }` con el modo mantenimiento activo. Las versiones del API anteriores no lo mandan. */
    val maintenance: MaintenanceDto? = null,
)

/** `maintenance` de GET /config: hora prevista de vuelta (Unix s) o `null`. */
@Serializable
data class MaintenanceDto(
    val until: Long? = null,
)
