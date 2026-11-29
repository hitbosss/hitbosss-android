package com.hitbosss.core.network

import com.hitbosss.domain.model.Maintenance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ¿Está el API en mantenimiento? (Login/Flujo 10.2, API F6.16). Lo dicen dos señales: `GET /config` (`maintenance`,
 * [com.hitbosss.data.repository.ConfigRepositoryImpl], que también lo da por terminado) y un 503 `MAINTENANCE` en
 * cualquier otra llamada ([MaintenanceInterceptor]). El shell pinta la pantalla de mantenimiento mientras [state] no
 * sea `null`; el arranque espera a que termine ([awaitEnd]).
 */
@Singleton
class MaintenanceMonitor @Inject constructor() {
    private val _state = MutableStateFlow<Maintenance?>(null)
    val state: StateFlow<Maintenance?> = _state.asStateFlow()

    val isActive: Boolean get() = _state.value != null

    /** El API está en mantenimiento; [until] (Unix s) es la hora prevista de vuelta, si la da. */
    fun enter(until: Long?) {
        _state.value = Maintenance(until)
    }

    /** `/config` ya no anuncia mantenimiento. */
    fun exit() {
        _state.value = null
    }

    /** Vuelve en cuanto no hay mantenimiento (enseguida si no lo hay). */
    suspend fun awaitEnd() {
        _state.first { it == null }
    }
}
