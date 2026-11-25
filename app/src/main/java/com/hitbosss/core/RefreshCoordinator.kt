package com.hitbosss.core

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Por qué se invalida el ranking o el perfil: cada pantalla recarga solo lo que depende de ello (F12.1).
 */
enum class RefreshReason {
    /** Un HIT propio publicado, ocultado, mostrado, editado o borrado: cambian puestos, recuentos y listas de Hits. */
    Hits,

    /** El sistema de medida: todo lo que lleva pesos o medidas (los recuentos del ranking no). */
    Units,

    /** Datos de la ficha (nombre, foto, redes, género, país, fecha de nacimiento). */
    Info,

    /** Peso o altura del usuario. Los HitPoints no cambian: se guardan con el peso del día en que se subió cada HIT. */
    Body,
}

/**
 * Coordina recargas de datos dirigidas por acción: una acción "invalida" un área y los ViewModels
 * vivos de esa área recargan. Sin polling (no satura el servidor): solo recarga cuando hace falta.
 * Las pantallas además tienen pull-to-refresh manual.
 */
@Singleton
class RefreshCoordinator @Inject constructor() {
    // Con motivo: una ráfaga de motivos distintos no puede perder ninguno (con capacidad 1 se perdería el segundo).
    private val _ranking = MutableSharedFlow<RefreshReason>(extraBufferCapacity = 8)
    val ranking: SharedFlow<RefreshReason> = _ranking

    private val _profile = MutableSharedFlow<RefreshReason>(extraBufferCapacity = 8)
    val profile: SharedFlow<RefreshReason> = _profile

    private val _metrics = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val metrics: SharedFlow<Unit> = _metrics

    /** Id de un HIT propio que ha cambiado (ocultado, mostrado, editado o que ya no existe): Ver Hit lo recarga. */
    private val _hit = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    val hit: SharedFlow<Int> = _hit

    fun invalidateRanking(reason: RefreshReason) { _ranking.tryEmit(reason) }
    fun invalidateProfile(reason: RefreshReason) { _profile.tryEmit(reason) }
    fun invalidateMetrics() { _metrics.tryEmit(Unit) }

    /** Tras cambiar el sistema de medida: ranking, perfil y métricas. */
    fun onUnitsChanged() {
        invalidateRanking(RefreshReason.Units)
        invalidateProfile(RefreshReason.Units)
        invalidateMetrics()
    }

    /** Tras subir un HIT: cambia el ranking global y el perfil del usuario. */
    fun onHitUploaded() {
        invalidateRanking(RefreshReason.Hits)
        invalidateProfile(RefreshReason.Hits)
    }

    /** Tras ocultar, mostrar o editar un HIT propio (o saber que ya no existe): ese HIT, el ranking y el perfil. */
    fun onHitChanged(hitId: Int) {
        _hit.tryEmit(hitId)
        invalidateRanking(RefreshReason.Hits)
        invalidateProfile(RefreshReason.Hits)
    }

    /** Tras borrar un HIT propio: el ranking y el perfil (quien lo enseñaba se cierra solo). */
    fun onHitDeleted() {
        invalidateRanking(RefreshReason.Hits)
        invalidateProfile(RefreshReason.Hits)
    }
}
