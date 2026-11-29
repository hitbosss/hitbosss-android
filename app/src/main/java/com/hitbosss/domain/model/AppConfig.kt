package com.hitbosss.domain.model

/** Configuración pública de la app (GET /config). */
data class AppConfig(
    val minimumVersion: String,
    /** Modo mantenimiento del API (F6.16); `null` si no lo hay (o un API anterior que no manda la clave). */
    val maintenance: Maintenance? = null,
)

/**
 * El API está en mantenimiento (Login/Flujo 10.2): `/config` lo anuncia y el resto responde 503 `MAINTENANCE`.
 *
 * @param until hora prevista de vuelta (Unix s), solo informativa; `null` si no se sabe.
 */
data class Maintenance(val until: Long? = null)
