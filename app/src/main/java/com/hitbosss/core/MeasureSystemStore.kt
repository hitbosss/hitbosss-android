package com.hitbosss.core

import com.hitbosss.domain.model.MeasureSystem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sistema de medida del usuario de la sesión (F12.2): lo llenan `GET /api/login` y cualquier lectura de
 * `personalInformation` propia, y Ajustes al guardarlo. Así Ajustes, Físico y Fuerza no piden `personalInformation`
 * solo para saberlo. `null` = aún no se sabe (quien lo necesite lo pide). Se vacía al cambiar de sesión.
 */
@Singleton
class MeasureSystemStore @Inject constructor(private val refreshCoordinator: RefreshCoordinator) {

    private val _system = MutableStateFlow<MeasureSystem?>(null)
    val system: StateFlow<MeasureSystem?> = _system.asStateFlow()

    val current: MeasureSystem? get() = _system.value

    init {
        refreshCoordinator.clearWithSession { _system.value = null }
    }

    /**
     * Un valor desconocido (`null`) no borra el que ya se sabe. Si cambia uno que ya se sabía (p. ej. se cambió en otro
     * dispositivo y llega con una lectura de `personalInformation`), avisa con [RefreshCoordinator.onUnitsChanged] para
     * que las pantallas abiertas recarguen. Devuelve si ha avisado (quien guarda el sistema avisa solo si no).
     */
    fun update(system: MeasureSystem?): Boolean {
        if (system == null) return false
        val previous = _system.getAndUpdate { system }
        if (previous == null || previous == system) return false
        refreshCoordinator.onUnitsChanged()
        return true
    }
}
