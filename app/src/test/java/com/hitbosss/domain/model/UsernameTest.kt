package com.hitbosss.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Formato D14 del nombre de usuario (B11) y el filtro del campo de la ficha (LOG-06.2). */
class UsernameTest {

    @Test
    fun `D14 admite de 3 a 16 letras o numeros con punto o guion bajo en medio`() {
        listOf("abc", "marcos_82", "Marcos.82", "a.b_c", "A1B2C3D4E5F6G7H8").forEach {
            assertTrue(it, isValidUsername(it))
        }
    }

    @Test
    fun `D14 rechaza corto, largo, separadores al principio o al final, repetidos y otros caracteres`() {
        listOf(
            "", "ab", "A1B2C3D4E5F6G7H8I", "_marcos", ".marcos", "marcos_", "marcos.",
            "mar__cos", "mar..cos", "mar._cos", "mar cos", "marcos-82", "maño",
        ).forEach { assertFalse(it, isValidUsername(it)) }
    }

    @Test
    fun `el campo descarta lo que no es letra, numero, punto o guion bajo y corta a 16`() {
        assertEquals("Marcos82", usernameInput("Marcos 82!"))
        assertEquals("mao_.x", usernameInput("maño_.x"))
        assertEquals("abcdefghijklmnop", usernameInput("abcdefghijklmnopqrs"))
        assertEquals(USERNAME_MAX_LENGTH, usernameInput("a".repeat(40)).length)
    }

    @Test
    fun `el campo no cambia las mayusculas`() {
        assertEquals("Marcos_82", usernameInput("Marcos_82"))
    }
}
