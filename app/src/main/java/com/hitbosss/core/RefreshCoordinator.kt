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

    /** Id de un HIT propio que ha cambiado (ocultado, mostrado, editado o que ya no existe): Ver Hit lo recarga. */
    private val _hit = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    val hit: SharedFlow<Int> = _hit

    fun invalidateRanking() { _ranking.tryEmit(Unit) }
    fun invalidateProfile() { _profile.tryEmit(Unit) }
    fun invalidateMetrics() { _metrics.tryEmit(Unit) }

    /** Tras subir un HIT: cambia el ranking global y el perfil del usuario. */
    fun onHitUploaded() {
        invalidateRanking()
        invalidateProfile()
    }

    /** Tras ocultar, mostrar o editar un HIT propio (o saber que ya no existe): ese HIT, el ranking y el perfil. */
    fun onHitChanged(hitId: Int) {
        _hit.tryEmit(hitId)
        invalidateRanking()
        invalidateProfile()
    }

    /** Tras borrar un HIT propio: el ranking y el perfil (quien lo enseñaba se cierra solo). */
    fun onHitDeleted() {
        invalidateRanking()
        invalidateProfile()
    }
}
