package com.hitbosss.presentation.feature.upload

import org.junit.Assert.assertEquals
import org.junit.Test

/** La cuenta atrás del chip esperando su reintento ([formatRetryCountdown]): m:ss, y h:mm:ss desde una hora. */
class RetryCountdownTest {

    @Test
    fun `segundos con dos cifras y los minutos sin cero delante`() {
        assertEquals("0:45", formatRetryCountdown(45))
        assertEquals("0:05", formatRetryCountdown(5))
        assertEquals("1:00", formatRetryCountdown(60))
        assertEquals("2:01", formatRetryCountdown(121))
    }

    @Test
    fun `desde una hora, h-mm-ss`() {
        assertEquals("59:59", formatRetryCountdown(3_599))
        assertEquals("1:00:00", formatRetryCountdown(3_600))
        assertEquals("1:15:00", formatRetryCountdown(75 * 60))
        assertEquals("5:00:07", formatRetryCountdown(5 * 3_600 + 7))
    }

    @Test
    fun `cero y negativos son 0-00`() {
        assertEquals("0:00", formatRetryCountdown(0))
        assertEquals("0:00", formatRetryCountdown(-3))
    }
}
