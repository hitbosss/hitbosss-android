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
}
