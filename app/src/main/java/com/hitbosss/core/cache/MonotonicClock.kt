package com.hitbosss.core.cache

import android.os.SystemClock

/**
 * Reloj monotónico en milisegundos para las caducidades de [MemoryCache]: no salta si el usuario cambia la hora del
 * móvil (la hora de pared sí). Solo sirve para medir intervalos, no para fechas. Los tests ponen el suyo.
 */
fun interface MonotonicClock {
    fun elapsedMillis(): Long

    companion object {
        /** Tiempo desde el arranque del móvil, también dormido (`SystemClock.elapsedRealtime`). */
        val SYSTEM = MonotonicClock { SystemClock.elapsedRealtime() }
    }
}
