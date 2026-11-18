package com.hitbosss.presentation.designsystem.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/** Regla de iniciales del Avatar (Perfil/Flujo 03, ds-content.md P2). */
class HbInitialsTest {

    // La nota de Desarrollo manda sobre el dibujo (A20): «IKER_SOLA» → «IS», no el «IK» de la hoja Comment Row.
    @Test
    fun `toma la primera letra de las dos primeras partes separadas por guion bajo`() {
        assertEquals("IS", hbInitials("IKER_SOLA"))
        assertEquals("MV", hbInitials("marcos_vidal_82"))
    }

    @Test
    fun `parte tambien por guion, punto y espacio`() {
        assertEquals("AJ", hbInitials("andrew-jhonson1903"))
        assertEquals("MV", hbInitials("marcos.vidal"))
        assertEquals("EF", hbInitials("Energym Fit"))
    }

    @Test
    fun `con una sola parte toma sus dos primeras letras`() {
        assertEquals("LA", hbInitials("laser"))
        assertEquals("X", hbInitials("x"))
        assertEquals("82", hbInitials("82"))
    }

    @Test
    fun `ignora los separadores al principio, al final y repetidos`() {
        assertEquals("MV", hbInitials("__marcos__vidal_"))
        assertEquals("LA", hbInitials(".laser."))
    }

    @Test
    fun `sin letras da una cadena vacia`() {
        assertEquals("", hbInitials(""))
        assertEquals("", hbInitials(" _-. "))
    }

    @Test
    fun `pone las mayusculas con el idioma dado`() {
        assertEquals("IS", hbInitials("iker_sola", Locale.forLanguageTag("es")))
        assertEquals("İS", hbInitials("iker_sola", Locale.forLanguageTag("tr")))
    }

    @Test
    fun `no parte letras fuera del plano basico`() {
        assertEquals("𝔸B", hbInitials("𝔸bc"))
        assertEquals("𝔸L", hbInitials("𝔸_laser"))
    }
}
