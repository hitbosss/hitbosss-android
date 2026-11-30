package com.hitbosss.presentation.feature.hit

import com.hitbosss.domain.model.Segments
import org.junit.Assert.assertEquals
import org.junit.Test

/** Tramo del vídeo de un Hit que se reproduce en Ver Hit y en Comprobar peso (F15.22). */
class HitClipTest {

    @Test
    fun `Ver Hit empieza en el ejercicio y sigue hasta el final`() {
        assertEquals(HitClip(start = 11.0, end = null), Segments(2.0, 8.0, 11.0).liftClip())
    }

    @Test
    fun `Comprobar peso va del principio al ejercicio`() {
        assertEquals(HitClip(start = 0.0, end = 11.0), Segments(2.0, 8.0, 11.0).weighInClip())
    }

    @Test
    fun `un Hit de la 3x con segundo del ejercicio se reproduce igual`() {
        val segments = Segments(0.0, 7.5, 7.5)
        assertEquals(HitClip(7.5, null), segments.liftClip())
        assertEquals(HitClip(0.0, 7.5), segments.weighInClip())
    }

    @Test
    fun `sin segmentos los dos van desde 0 y Comprobar peso hasta el final`() {
        val none = Segments(0.0, 0.0, 0.0)
        assertEquals(HitClip(0.0, null), none.liftClip())
        assertEquals(HitClip(0.0, null), none.weighInClip())
    }

    @Test
    fun `un segundo negativo no sale del video`() {
        val wrong = Segments(0.0, 0.0, -3.0)
        assertEquals(HitClip(0.0, null), wrong.liftClip())
        assertEquals(HitClip(0.0, null), wrong.weighInClip())
    }
}
