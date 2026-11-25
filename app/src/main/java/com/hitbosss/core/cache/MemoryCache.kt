package com.hitbosss.core.cache

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Caché en memoria de respuestas del API (F12.2): cada valor vale [ttlMs] desde que llegó y, si la misma clave ya está
 * en camino, quien llega después espera a esa petición en lugar de lanzar otra. Solo se guardan los aciertos (un fallo
 * no se cachea, pero quien esperaba lo recibe igual).
 *
 * La caducidad se mide con un reloj monotónico ([MonotonicClock]): cambiar la hora del móvil no la altera.
 *
 * [clear] la vacía y también olvida lo que está en camino: lo que se pidió antes de vaciarla no se guarda, y quien
 * llegue después pide de nuevo (puede venir de antes del cambio que provocó el vaciado).
 *
 * No crece sin fin: al guardar se quitan las caducadas y, si aun así pasa de [maxEntries], la más antigua.
 */
class MemoryCache<K : Any, V : Any>(
    private val ttlMs: Long,
    private val clock: MonotonicClock,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
) {

    private class Entry<V>(val value: V, val at: Long)

    private val lock = Any()
    private val entries = HashMap<K, Entry<V>>()
    private val inFlight = HashMap<K, CompletableDeferred<V>>()
    private var generation = 0L

    /** El valor de [key] si está y no ha caducado; si no, el de la petición en camino o el de [load]. */
    suspend fun get(key: K, load: suspend () -> V): V {
        while (true) {
            var owner = false
            var startedAt = 0L
            val deferred: CompletableDeferred<V> = synchronized(lock) {
                val cached = entries[key]
                if (cached != null) {
                    if (clock.elapsedMillis() - cached.at < ttlMs) return cached.value
                    entries.remove(key)
                }
                inFlight[key] ?: CompletableDeferred<V>().also {
                    inFlight[key] = it
                    owner = true
                    startedAt = generation
                }
            }
            if (!owner) {
                try {
                    return deferred.await()
                } catch (e: CancellationException) {
                    // Se canceló quien la pidió (no quien espera): se vuelve a intentar, ahora como dueño.
                    currentCoroutineContext().ensureActive()
                    continue
                }
            }
            return try {
                val value = load()
                synchronized(lock) {
                    if (generation == startedAt) store(key, value)
                    if (inFlight[key] === deferred) inFlight.remove(key)
                }
                deferred.complete(value)
                value
            } catch (t: Throwable) {
                synchronized(lock) { if (inFlight[key] === deferred) inFlight.remove(key) }
                deferred.completeExceptionally(t)
                throw t
            }
        }
    }

    /** Solo con [lock]. */
    private fun store(key: K, value: V) {
        val now = clock.elapsedMillis()
        entries.values.removeAll { now - it.at >= ttlMs }
        entries[key] = Entry(value, now)
        while (entries.size > maxEntries) {
            val oldest = entries.minByOrNull { it.value.at }?.key ?: break
            entries.remove(oldest)
        }
    }

    /** Valores guardados ahora mismo (también los caducados que aún no se han quitado). */
    val size: Int get() = synchronized(lock) { entries.size }

    fun clear() = synchronized(lock) {
        generation++
        entries.clear()
        inFlight.clear()
    }

    companion object {
        const val DEFAULT_MAX_ENTRIES = 100
    }
}
