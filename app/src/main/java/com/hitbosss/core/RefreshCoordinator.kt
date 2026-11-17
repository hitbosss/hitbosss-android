package com.hitbosss.core

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordina recargas de datos dirigidas por acción: una acción "invalida" un área y los ViewModels
 * vivos de esa área recargan. Sin polling (no satura el servidor): solo recarga cuando hace falta.
 * Las pantallas además tienen pull-to-refresh manual.
 */
@Singleton
class RefreshCoordinator @Inject constructor() {
    private val _ranking = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val ranking: SharedFlow<Unit> = _ranking

    private val _profile = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val profile: SharedFlow<Unit> = _profile

    private val _metrics = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val metrics: SharedFlow<Unit> = _metrics

    fun invalidateRanking() { _ranking.tryEmit(Unit) }
    fun invalidateProfile() { _profile.tryEmit(Unit) }
    fun invalidateMetrics() { _metrics.tryEmit(Unit) }

    /** Tras subir un HIT: cambia el ranking global y el perfil del usuario. */
    fun onHitUploaded() {
        invalidateRanking()
        invalidateProfile()
    }
}
