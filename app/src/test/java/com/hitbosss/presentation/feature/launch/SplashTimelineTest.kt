package com.hitbosss.presentation.feature.launch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * La línea de tiempo del splash cumple la «Tabla de movimiento» de login.md (ANI-SPL) en los instantes que fija, y la
 * geometría cuadra con los vectores del storyboard (marco de 390 × 844, centro en 195, 422).
 */
class SplashTimelineTest {

    private val t = SplashTimeline

    private fun close(expected: Float, actual: Float, delta: Float = 0.01f, what: String = "") =
        assertEquals(what, expected, actual, delta)

    @Test
    fun `las franjas esperan fuera a la izquierda y recorren 1100, 1200 y 1200 dp en 550 ms`() {
        listOf(t.diagonal to 0f, t.white to 60f, t.thinRed to 120f).forEach { (stripe, delay) ->
            close(stripe.startX, t.stripeX(stripe, 0f))
            close(stripe.startX, t.stripeX(stripe, delay))
            close(stripe.startX + stripe.distance, t.stripeX(stripe, delay + 550f))
            close(stripe.startX + stripe.distance, t.stripeX(stripe, 1700f))
        }
        close(1100f, t.diagonal.distance)
        close(1200f, t.white.distance)
        close(1200f, t.thinRed.distance)
    }

    @Test
    fun `al final solo queda la cuña de la roja fina abajo a la derecha, de 48 dp en el borde inferior`() {
        val tan = kotlin.math.tan(Math.toRadians(20.0)).toFloat()
        val cos = kotlin.math.cos(Math.toRadians(20.0)).toFloat()
        // Borde izquierdo de cada franja a la altura del borde inferior (422 dp bajo el centro), en el marco de 390.
        fun leftAtBottom(stripe: SplashStripe) = 195f + t.stripeX(stripe, 1700f) - 422f * tan - stripe.width / cos / 2
        assertTrue(leftAtBottom(t.diagonal) > 390f)
        assertTrue(leftAtBottom(t.white) > 390f)
        close(292f, leftAtBottom(t.thinRed), delta = 1f, what = "cuña desde x ≈ 292")
        close(48.95f, t.thinRed.width / cos, delta = 0.1f, what = "ancho horizontal de la cuña")
    }

    @Test
    fun `al empezar ninguna franja asoma en el marco de 390 x 844`() {
        val tan = kotlin.math.tan(Math.toRadians(20.0)).toFloat()
        val cos = kotlin.math.cos(Math.toRadians(20.0)).toFloat()
        listOf(t.diagonal, t.white, t.thinRed).forEach { stripe ->
            // El punto más a la derecha dentro del marco es el borde derecho a la altura del borde superior.
            val rightAtTop = 195f + t.stripeX(stripe, 0f) + 422f * tan + stripe.width / cos / 2
            assertTrue("asoma: $rightAtTop", rightAtTop < 0f)
        }
    }

    @Test
    fun `el isotipo aparece entre 0,34 y 0,36 s al 170, cae al 100 en 0,62 y rebota al 96 en 0,70`() {
        close(0f, t.brandAlpha(340f))
        close(1f, t.brandAlpha(360f))
        close(1.7f, t.brandScale(0f))
        close(1.7f, t.brandScale(360f))
        close(1f, t.brandScale(620f))
        close(0.96f, t.brandScale(700f))
        close(1f, t.brandScale(880f))
        // La caída acelera («golpe»): a 0,45 s aún está cerca del 170 % (storyboard 05: 166,8 %).
        assertTrue(t.brandScale(450f) in 1.66f..1.69f)
    }

    @Test
    fun `el impacto a 0,62 s trae destello al 55, nombre y temblor`() {
        close(0f, t.flashAlpha(600f))
        close(0.55f, t.flashAlpha(620f))
        close(0f, t.flashAlpha(760f))
        close(0f, t.wordmarkAlpha(610f))
        close(1f, t.wordmarkAlpha(720f))
        close(0f, t.shakeX(620f))
        close(9f, t.shakeX(660f))
        close(-7.2f, t.shakeX(700f))
        close(4.8f, t.shakeY(700f))
        close(-2.7f, t.shakeX(790f))
        close(0f, t.shakeX(860f))
        close(0f, t.shakeY(1000f))
    }

    @Test
    fun `el lema entra entre 1,25 y 1,65 s`() {
        close(0f, t.sloganAlpha(1250f))
        assertTrue(t.sloganAlpha(1450f) in 0.5f..0.95f)
        close(1f, t.sloganAlpha(1650f))
    }

    @Test
    fun `las 7 lineas de velocidad salen cada 45 ms, recorren lo de la tabla y llegan al 35 por ciento a mitad`() {
        val distances = listOf(640f, 693f, 746f, 799f, 692f, 745f, 798f)
        assertEquals(7, t.speedLines.size)
        t.speedLines.forEachIndexed { i, line ->
            close(80f + 45f * i, line.delayMs)
            close(distances[i], line.distance)
            close(0f, t.speedLineAlpha(line, line.delayMs))
            close(0.35f, t.speedLineAlpha(line, line.delayMs + 250f))
            close(0f, t.speedLineAlpha(line, line.delayMs + 500f))
            // Empiezan con el borde derecho fuera por la izquierda y acaban fuera por la derecha.
            assertTrue(195f + t.speedLineCenterX(line, 0f) + line.length / 2 < 0f)
            assertTrue(195f + t.speedLineCenterX(line, 1700f) - line.length / 2 > 390f)
        }
    }

    @Test
    fun `la animacion entera dura 1,7 s y sin animacion no hay espera`() {
        close(1700f, SplashMotion.Full.endMs)
        close(0f, SplashMotion.Reduced.endMs)
        close(1700f, SplashMotion.None.endMs)
    }
}
