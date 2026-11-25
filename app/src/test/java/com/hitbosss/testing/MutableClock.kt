package com.hitbosss.testing

import com.hitbosss.core.cache.MonotonicClock

/** Reloj monotónico que solo avanza cuando el test lo dice ([advance]): para probar caducidades sin esperar. */
class MutableClock(private var now: Long = 1_000_000L) : MonotonicClock {
    override fun elapsedMillis(): Long = now

    fun advance(millis: Long) {
        now += millis
    }
}
