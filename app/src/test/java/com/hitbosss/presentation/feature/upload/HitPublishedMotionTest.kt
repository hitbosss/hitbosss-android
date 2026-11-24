package com.hitbosss.presentation.feature.upload

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * La animación «Hit publicado» (ANI-HP) en los instantes del Storyboard y de la tabla de movimiento de la
 * Documentación: contador por saltos, golpe y resplandor solo con marca personal, y la composición final.
 */
class HitPublishedMotionTest {

    private fun at(ms: Int, personalBest: Boolean = true) = HitPublishedMotion.frame(ms.toFloat(), personalBest)

    @Test
    fun `01 - a los 0 s solo se ve el ranking`() {
        val f = at(0)
        assertEquals(0f, f.veilAlpha)
        assertEquals(0f, f.modalAlpha)
        assertEquals(-1, f.counterStep)
    }

    @Test
    fun `02-03 - el modal entra con zoom desde el 70 por ciento y sin cifra`() {
        assertEquals(0.7f, at(150).modalScale, 0.001f)
        val f = at(300)
        assertEquals(1f, f.modalAlpha)
        assertTrue(f.modalScale in 0.7f..1f)
        assertEquals(-1, at(550).counterStep)
        assertEquals(1f, at(800).modalScale, 0.001f)
        assertEquals(1f, at(350).veilAlpha)
    }

    @Test
    fun `04 a 07 - la cifra cuenta por saltos sin KG`() {
        assertEquals(0, at(950).counterStep)
        assertEquals(3, at(1_500).counterStep)
        assertEquals(5, at(1_750).counterStep)
        assertEquals(7, at(2_050).counterStep)
        assertEquals(0f, at(2_050).unitAlpha)
        val values = (0..HitPublishedMotion.FINAL_STEP).map { HitPublishedMotion.counterValue(it, 180.0) }
        assertEquals(listOf(0.0, 42.0, 88.0, 124.0, 151.0, 167.0, 175.0, 178.0, 180.0), values)
        // El peso final con decimales se enseña tal cual; los intermedios, enteros.
        assertEquals(172.5, HitPublishedMotion.counterValue(HitPublishedMotion.FINAL_STEP, 172.5), 0.0)
        assertEquals(162.0, HitPublishedMotion.counterValue(4, 192.5), 0.0)
    }

    @Test
    fun `08-09 - impacto - cifra grande, borde y resplandor, vibracion y golpe de escala`() {
        val impact = at(2_100)
        assertTrue(impact.isFinalFigure)
        assertEquals(1.35f, impact.figureScale, 0.001f)
        val hit = at(2_160)
        assertEquals(1f, hit.glowAlpha, 0.001f)
        assertEquals(44f, hit.glowRadius, 0.01f)
        assertEquals(1.035f, hit.modalScale, 0.001f)
        assertEquals(-9f, at(2_190).shakeX, 0.01f)
        assertEquals(6f, at(2_190).shakeY, 0.01f)
        assertEquals(4f, at(2_180).borderWidth, 0.01f)
        assertEquals(1f, at(2_320).modalScale, 0.001f)
    }

    @Test
    fun `10-11 - KG, sello girado, mejora y datos entran en su orden`() {
        assertEquals(1f, at(2_250).unitAlpha)
        val seal = at(2_400)
        assertEquals(0f, seal.sealAlpha)
        assertEquals(-8f, seal.sealRotation, 0.01f)
        assertEquals(1.8f, seal.sealScale, 0.01f)
        assertEquals(1f, at(2_600).sealScale, 0.01f)
        assertEquals(0f, at(2_300).improvementAlpha)
        assertEquals(1f, at(2_550).improvementAlpha)
        assertEquals(0f, at(2_550).dataAlpha)
        assertEquals(0f, at(2_700).actionsAlpha)
    }

    @Test
    fun `12 - fin - todo visible y el resplandor sutil al 45 por ciento`() {
        val f = HitPublishedMotion.final(personalBest = true)
        assertEquals(1f, f.dataAlpha)
        assertEquals(1f, f.actionsAlpha)
        assertEquals(0.45f, f.glowAlpha, 0.001f)
        assertEquals(28f, f.glowRadius, 0.01f)
        assertEquals(2f, f.borderWidth, 0.01f)
        assertEquals(1f, f.modalScale)
        assertEquals(0f, f.shakeX)
    }

    @Test
    fun `sin marca personal - sin sello, sin golpe y sin resplandor, con borde fijo`() {
        for (ms in listOf(0, 1_000, 2_100, 2_160, 2_190, 2_400, 3_000)) {
            val f = at(ms, personalBest = false)
            assertEquals(0f, f.glowAlpha)
            assertEquals(0f, f.sealAlpha)
            assertEquals(0f, f.shakeX)
            assertEquals(1f, f.figureScale)
            assertEquals(2f, f.borderWidth)
        }
        assertEquals(1f, at(2_200, personalBest = false).modalScale)
        assertEquals(1f, HitPublishedMotion.final(personalBest = false).actionsAlpha)
    }
}
