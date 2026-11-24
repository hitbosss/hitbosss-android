package com.hitbosss.presentation.feature.upload

import androidx.compose.ui.unit.dp
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Assert.assertEquals
import org.junit.Test

/** Dónde va el chip de la subida en la barra de estado ([chipStart]): a 64 dp, salvo que un recorte de cámara lo pise. */
class UploadChipStartTest {

    @Test
    fun `sin recorte va a 64 dp`() {
        assertEquals(64.dp, chipStart(emptyList()))
    }

    @Test
    fun `un recorte que se cruza con el chip lo corre a su derecha`() {
        assertEquals(110.dp + HbSpacing.xs, chipStart(listOf(80.dp to 110.dp)))
    }

    @Test
    fun `un recorte que no se cruza no lo mueve`() {
        // Centrado en un móvil de 390 dp: el chip acaba en 126 dp.
        assertEquals(64.dp, chipStart(listOf(183.dp to 207.dp)))
    }

    @Test
    fun `un chip mas ancho se aparta de un recorte que el de la ficha no pisaba`() {
        // «Reintentando en 0:45» llega más allá del recorte centrado.
        assertEquals(207.dp + HbSpacing.xs, chipStart(listOf(183.dp to 207.dp), width = 150.dp))
    }

    // Forma adaptable del chip de reintento ([chipPlacement]), en un móvil de 390 dp: entero si acaba antes de los 88 dp
    // de iconos del sistema (x ≤ 302), si no la forma corta.

    @Test
    fun `sin recorte el chip entero cabe y no se pide la forma corta`() {
        var asked = false
        val placement = chipPlacement(emptyList(), 390.dp, fullWidth = 155.dp) { asked = true; 62.dp }
        assertEquals(ChipPlacement(64.dp, compact = false), placement)
        assertEquals(false, asked)
    }

    @Test
    fun `con un recorte centrado el entero pisaria los iconos - va la corta en su sitio de siempre`() {
        val placement = chipPlacement(listOf(183.dp to 207.dp), 390.dp, fullWidth = 155.dp) { 62.dp }
        assertEquals(ChipPlacement(64.dp, compact = true), placement)
    }

    @Test
    fun `con un recorte a la izquierda que lo corre, la corta va tras el recorte`() {
        val placement = chipPlacement(listOf(60.dp to 100.dp), 390.dp, fullWidth = 220.dp) { 62.dp }
        assertEquals(ChipPlacement(100.dp + HbSpacing.xs, compact = true), placement)
    }

    @Test
    fun `justo hasta el limite cabe entero`() {
        assertEquals(ChipPlacement(64.dp, compact = false), chipPlacement(emptyList(), 390.dp, 238.dp) { 62.dp })
        assertEquals(ChipPlacement(64.dp, compact = true), chipPlacement(emptyList(), 390.dp, 239.dp) { 62.dp })
    }

    @Test
    fun `sin forma corta (el del porcentaje) va entero`() {
        val placement = chipPlacement(listOf(183.dp to 207.dp), 390.dp, fullWidth = 155.dp) { null }
        assertEquals(ChipPlacement(207.dp + HbSpacing.xs, compact = false), placement)
    }
}
