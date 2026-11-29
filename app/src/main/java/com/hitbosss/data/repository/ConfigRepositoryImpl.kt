package com.hitbosss.data.repository

import com.hitbosss.core.network.MaintenanceMonitor
import com.hitbosss.data.remote.HitbosssApi
import com.hitbosss.domain.model.AppConfig
import com.hitbosss.domain.model.Maintenance
import com.hitbosss.domain.repository.ConfigRepository
import javax.inject.Inject

/**
 * `GET /config`: versión mínima y modo mantenimiento (F6.16). `/config` es la fuente del mantenimiento (sigue
 * contestando mientras dura): cada respuesta lo enciende o lo apaga en [maintenance], así el arranque, el «Reintentar»
 * de Acceso sin conexión y la pantalla de mantenimiento lo ven igual. Un fallo no cambia nada.
 */
class ConfigRepositoryImpl @Inject constructor(
    private val api: HitbosssApi,
    private val maintenance: MaintenanceMonitor,
) : ConfigRepository {
    override suspend fun getConfig(): Result<AppConfig> =
        runCatching {
            val dto = api.getConfig()
            AppConfig(
                minimumVersion = dto.minimumVersion ?: "1.0.0",
                maintenance = dto.maintenance?.let { Maintenance(it.until) },
            )
        }.onSuccess { config ->
            val window = config.maintenance
            if (window != null) maintenance.enter(window.until) else maintenance.exit()
        }
}
