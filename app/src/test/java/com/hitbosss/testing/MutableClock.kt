package com.hitbosss.testing

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** Reloj que solo avanza cuando el test lo dice ([advance]): para probar caducidades sin esperar. */
class MutableClock(private var now: Instant = Instant.parse("2026-11-25T10:00:00Z")) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId?): Clock = this
    override fun instant(): Instant = now

    fun advance(millis: Long) {
        now = now.plusMillis(millis)
    }
}
