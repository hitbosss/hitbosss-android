package com.hitbosss.core

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.concurrent.CopyOnWriteArrayList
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

    /** Entrenamientos (registros sin vídeo): solo la pestaña Progreso del perfil propio (sus marcas los incluyen). */
    Trainings,
}

/**
 * Coordina recargas de datos dirigidas por acción: una acción "invalida" un área y los ViewModels
 * vivos de esa área recargan. Sin polling (no satura el servidor): solo recarga cuando hace falta.
 * Las pantallas además tienen pull-to-refresh manual.
 *
 * Las cachés en memoria (F12.2) se apuntan con [clearWithRanking], [clearWithProfile] o [clearWithSession] y se vacían
 * **antes** de emitir la señal: quien recarga al recibirla ya no encuentra lo viejo. [onSessionChanged] las vacía
 * todas (cerrar sesión o entrar con otra cuenta: nada del usuario anterior).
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

    private val rankingCaches = CopyOnWriteArrayList<() -> Unit>()
    private val profileCaches = CopyOnWriteArrayList<() -> Unit>()
    private val sessionCaches = CopyOnWriteArrayList<() -> Unit>()

    /** [clear] se llama con cada invalidación del ranking y al cambiar de sesión. */
    fun clearWithRanking(clear: () -> Unit) { rankingCaches += clear }

    /** [clear] se llama con cada invalidación del perfil y al cambiar de sesión. */
    fun clearWithProfile(clear: () -> Unit) { profileCaches += clear }

    /** [clear] se llama solo al cambiar de sesión. */
    fun clearWithSession(clear: () -> Unit) { sessionCaches += clear }

    fun invalidateRanking(reason: RefreshReason) {
        rankingCaches.forEach { it() }
        _ranking.tryEmit(reason)
    }

    fun invalidateProfile(reason: RefreshReason) {
        profileCaches.forEach { it() }
        _profile.tryEmit(reason)
    }

    fun invalidateMetrics() { _metrics.tryEmit(Unit) }

    /** Se cierra la sesión o empieza otra (puede ser de otra cuenta): se vacía todo lo cacheado, sin recargar nada. */
    fun onSessionChanged() {
        rankingCaches.forEach { it() }
        profileCaches.forEach { it() }
        sessionCaches.forEach { it() }
    }

    /**
     * Se vuelve a entrar con la misma cuenta tras caducar la sesión (Login/Flujo 10.4) y se vuelve a la pantalla donde
     * estaba: lo que quedó abierto (quizá con el error de la llamada que caducó) recarga en silencio. Con el motivo más
     * amplio que recargan ranking, perfil, Ver Hit y métricas ([RefreshReason.Units]).
     */
    fun onSessionRestored() {
        invalidateRanking(RefreshReason.Units)
        invalidateProfile(RefreshReason.Units)
        invalidateMetrics()
    }

    /**
     * Ha terminado el mantenimiento del API (Login/Flujo 10.2): lo que quedó abierto debajo de la pantalla de
     * mantenimiento (quizá con el error del 503) recarga en silencio, igual que al recuperar la sesión.
     */
    fun onMaintenanceEnded() = onSessionRestored()

    /** Tras guardar, editar o borrar un entrenamiento: métricas y la pestaña Progreso del perfil. */
    fun onTrainingsChanged() {
        invalidateMetrics()
        invalidateProfile(RefreshReason.Trainings)
    }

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
