package com.hitbosss.presentation.feature.upload

import com.hitbosss.core.upload.PendingSegments
import com.hitbosss.core.upload.PendingTrim
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Recorte e «Inicio» de Revisar Hit (B42, B55): las asas no cruzan el marcador (`trimStart < liftStart ≤ trimEnd − 1`)
 * y los segmentos salen en segundos del vídeo recortado con `weighInStart = 0` y `weighInEnd == liftStart`.
 */
class ReviewTimelineTest {

    /** Grabación de 23 s con «Pasar al levantamiento» en el 10. */
    private fun recorded() = ReviewTimeline.initial(23.0, trim = null, segments = PendingSegments(0.0, 10.0, 10.0))

    private fun ReviewTimeline.assertInvariants() {
        val s = segments
        assertEquals(0.0, s.weighInStart, 0.0)
        assertEquals("weighInEnd == liftStart", s.liftStart, s.weighInEnd, 0.0)
        assertTrue("0 ≤ liftStart ≤ duración del recorte ($s, $this)", s.liftStart >= 0.0 && s.liftStart <= clipDuration + 1e-9)
        assertTrue("0 ≤ trimStart ≤ liftStart ≤ trimEnd ≤ duración ($this)", trimStart >= 0 && trimStart <= liftStart && liftStart <= trimEnd && trimEnd <= duration)
    }

    @Test
    fun `publicar tal cual, sin recorte y con el Inicio de la grabacion`() {
        val t = recorded()

        assertNull(t.trim)
        assertEquals(PendingSegments(0.0, 10.0, 10.0), t.segments)
        t.assertInvariants()
    }

    @Test
    fun `el ejemplo de B55, 23 s recortados a 15 con Inicio en el 10 del recorte`() {
        val t = recorded().withTrimStart(4.0).withTrimEnd(19.0).withLiftStart(14.0)

        assertEquals(PendingTrim(4.0, 19.0), t.trim)
        assertEquals(15.0, t.clipDuration, 1e-9)
        assertEquals(PendingSegments(0.0, 10.0, 10.0), t.segments)
        t.assertInvariants()
    }

    @Test
    fun `recortar el principio resta al liftStart publicado`() {
        val t = recorded().withTrimStart(3.25)

        assertEquals(PendingTrim(3.25, 23.0), t.trim)
        assertEquals(PendingSegments(0.0, 6.75, 6.75), t.segments)
        t.assertInvariants()
    }

    @Test
    fun `el asa izquierda contra el marcador se para antes del Inicio`() {
        val t = recorded().withTrimStart(12.0)

        assertEquals(10.0 - ReviewTimeline.MIN_WEIGH_IN_SECONDS, t.trimStart, 1e-9)
        assertTrue(t.trimStart < t.liftStart)
        assertEquals(ReviewTimeline.MIN_WEIGH_IN_SECONDS, t.segments.liftStart, 1e-9)
        t.assertInvariants()
    }

    @Test
    fun `el asa derecha contra el marcador deja 1 s de levantamiento`() {
        val t = recorded().withTrimEnd(5.0)

        assertEquals(11.0, t.trimEnd, 1e-9)
        assertEquals(PendingTrim(0.0, 11.0), t.trim)
        assertEquals(PendingSegments(0.0, 10.0, 10.0), t.segments)
        t.assertInvariants()
    }

    @Test
    fun `las asas no salen del video`() {
        val t = recorded().withTrimStart(-3.0).withTrimEnd(40.0)

        assertEquals(0.0, t.trimStart, 0.0)
        assertEquals(23.0, t.trimEnd, 0.0)
        assertNull(t.trim)
    }

    @Test
    fun `mover el Inicio antes y despues del tap`() {
        val before = recorded().withLiftStart(10.0 - ReviewTimeline.STEP_SECONDS)
        assertEquals(PendingSegments(0.0, 9.0, 9.0), before.segments)
        before.assertInvariants()

        val after = recorded().withLiftStart(10.0 + ReviewTimeline.STEP_SECONDS * 2)
        assertEquals(PendingSegments(0.0, 12.0, 12.0), after.segments)
        after.assertInvariants()
    }

    @Test
    fun `el Inicio se queda dentro del recorte con al menos 1 s detras`() {
        val trimmed = recorded().withTrimStart(4.0).withTrimEnd(16.0)

        val tooLate = trimmed.withLiftStart(30.0)
        assertEquals(15.0, tooLate.liftStart, 1e-9)
        assertEquals(PendingSegments(0.0, 11.0, 11.0), tooLate.segments)
        tooLate.assertInvariants()

        val tooEarly = trimmed.withLiftStart(1.0)
        assertEquals(4.0 + ReviewTimeline.MIN_WEIGH_IN_SECONDS, tooEarly.liftStart, 1e-9)
        tooEarly.assertInvariants()
    }

    @Test
    fun `sin Inicio marcado (corte a 2 30) empieza en medio del video`() {
        val t = ReviewTimeline.initial(150.0, trim = null, segments = null)

        assertEquals(75.0, t.liftStart, 0.0)
        assertEquals(PendingSegments(0.0, 75.0, 75.0), t.segments)
        t.assertInvariants()
    }

    @Test
    fun `Inicio marcado al empezar (0 s) se lleva al minimo de pesaje`() {
        val t = ReviewTimeline.initial(8.0, trim = null, segments = PendingSegments(0.0, 0.0, 0.0))

        assertEquals(ReviewTimeline.MIN_WEIGH_IN_SECONDS, t.liftStart, 1e-9)
        t.assertInvariants()
    }

    @Test
    fun `Inicio marcado en el ultimo segundo se lleva a 1 s del final`() {
        val t = ReviewTimeline.initial(8.0, trim = null, segments = PendingSegments(0.0, 7.8, 7.8))

        assertEquals(7.0, t.liftStart, 1e-9)
        t.assertInvariants()
    }

    @Test
    fun `video de 1 s, no cabe el pesaje y manda el contrato`() {
        val t = ReviewTimeline.initial(1.0, trim = null, segments = PendingSegments(0.0, 0.6, 0.6))

        assertEquals(PendingSegments(0.0, 0.0, 0.0), t.segments)
        t.assertInvariants()
        // Ni las asas ni el marcador lo rompen.
        t.withTrimStart(0.5).assertInvariants()
        t.withTrimEnd(0.2).assertInvariants()
        t.withLiftStart(0.9).assertInvariants()
        assertNull(t.withTrimStart(0.5).trim)
    }

    @Test
    fun `retoma el recorte y el Inicio guardados (segundos del recorte)`() {
        val t = ReviewTimeline.initial(23.0, trim = PendingTrim(4.0, 19.0), segments = PendingSegments(0.0, 10.0, 10.0))

        assertEquals(4.0, t.trimStart, 0.0)
        assertEquals(19.0, t.trimEnd, 0.0)
        assertEquals(14.0, t.liftStart, 1e-9)
        assertEquals(PendingSegments(0.0, 10.0, 10.0), t.segments)
    }

    @Test
    fun `los segundos se guardan con milesimas`() {
        val t = recorded().withTrimStart(1.23456).withLiftStart(7.65432)

        assertEquals(PendingTrim(1.235, 23.0), t.trim)
        // Respecto al inicio guardado (1,235), que es donde empezará el vídeo exportado.
        assertEquals(6.419, t.segments.liftStart, 1e-9)
    }

    @Test
    fun `un asa a menos de 50 ms del principio no cuenta como recorte ni se resta del Inicio`() {
        val t = recorded().withTrimStart(0.04)

        assertNull(t.trim)
        assertEquals(PendingSegments(0.0, 10.0, 10.0), t.segments)
        t.assertInvariants()
    }

    @Test
    fun `Comprobar peso acaba en el Inicio y, con menos de medio segundo de pesaje, en el fin del recorte`() {
        val timeline = ReviewTimeline(duration = 30.0, trimStart = 2.0, trimEnd = 20.0, liftStart = 10.0)
        assertEquals(10.0, timeline.checkWeightEnd, 0.0)
        assertEquals(20.0, timeline.copy(liftStart = 2.3).checkWeightEnd, 0.0)
        assertEquals(2.5, timeline.copy(liftStart = 2.5).checkWeightEnd, 0.0)
    }
}
