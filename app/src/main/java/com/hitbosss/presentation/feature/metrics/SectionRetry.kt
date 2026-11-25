package com.hitbosss.presentation.feature.metrics

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/**
 * «Reintentar» de una sección secundaria de Físico o Fuerza: la pone cargando y vuelve a pedir solo ella (una a la vez).
 * El trabajo se guarda para cortarlo cuando llega una carga entera (más nueva): así una respuesta vieja no pisa la
 * sección fresca.
 *
 * [L] es el contenido cargado de la pantalla; [current] lo lee (null si no hay) y [update] lo cambia en el estado.
 * [request] se llama al pulsar, con el contenido de ese momento (lo que necesite, como el ejercicio, lo lee ahí) y
 * devuelve la petición que se lanza.
 */
internal class SectionRetry<L : Any, T>(
    private val scope: CoroutineScope,
    private val current: () -> L?,
    private val update: ((L) -> L) -> Unit,
    private val read: (L) -> PhysicalSection<T>,
    private val write: (L, PhysicalSection<T>) -> L,
    private val request: (L) -> suspend () -> PhysicalSection<T>,
) {
    private var job: Job? = null

    fun retry() {
        val loaded = current() ?: return
        if (read(loaded) == PhysicalSection.Loading) return
        val fetch = request(loaded)
        set(PhysicalSection.Loading)
        job = scope.launch {
            val section = fetch()
            ensureActive()
            set(section)
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
    }

    private fun set(section: PhysicalSection<T>) = update { write(it, section) }
}
