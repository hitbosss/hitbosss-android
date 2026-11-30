package com.hitbosss.presentation.feature.hit

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ancho de la tarjeta de Ver Hit según el hueco bajo la barra (F15.24): el del Figma (306) en su marco, el vídeo 9:16
 * crece con el alto sobrante hasta dejar asomar las vecinas como en el Figma (42 a cada lado) y nunca baja de 306.
 */
class HitCardLayoutTest {

    @Test
    fun `en el marco del Figma la tarjeta mide 306`() {
        // 844 - barra de estado 40 - gestos 16 - barra superior 52.
        assertEquals(306f, hitCardWidth(390.dp, 736.dp).value, 0.01f)
    }

    @Test
    fun `en un movil alto el video crece hasta dejar asomar las vecinas`() {
        // Ancho 411: tope 411 - 2 × 42 = 327 (el alto daría para más).
        assertEquals(327f, hitCardWidth(411.dp, 818.dp).value, 0.01f)
    }

    @Test
    fun `si el ancho sobra, el alto decide manteniendo el 9-16`() {
        // Hueco del vídeo 760 - 192 = 568 → 568 × 9 / 16 = 319,5.
        assertEquals(319.5f, hitCardWidth(480.dp, 760.dp).value, 0.01f)
    }

    @Test
    fun `en un movil bajo o estrecho no baja de 306`() {
        assertEquals(306f, hitCardWidth(390.dp, 560.dp).value, 0.01f)
        assertEquals(306f, hitCardWidth(360.dp, 900.dp).value, 0.01f)
    }

    @Test
    fun `nunca es mas ancha que la ventana`() {
        assertEquals(300f, hitCardWidth(300.dp, 900.dp).value, 0.01f)
    }
}
