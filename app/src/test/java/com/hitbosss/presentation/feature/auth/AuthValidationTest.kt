package com.hitbosss.presentation.feature.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Reglas de la contraseña de LOG-05.4 (8 o más, mayúscula y minúscula, número y carácter especial), lo que enseña el
 * campo según esté revisado o rechazado, cuándo se dice que no coinciden y el formato del correo (Crear cuenta y
 * «Crea una nueva contraseña»).
 */
class AuthValidationTest {

    @Test
    fun `el ejemplo de LOG-05_4 cumple todo menos el caracter especial`() {
        assertEquals(setOf(PasswordRequirement.Special), unmetRequirements("Contraseña12"))
        assertFalse(isValidPassword("Contraseña12"))
        assertTrue(isValidPassword("Contraseña12!"))
    }

    @Test
    fun `al menos 8 caracteres, contados como los ve el usuario`() {
        assertFalse(PasswordRequirement.Length.isMetBy("Ab1!xyz"))
        assertTrue(PasswordRequirement.Length.isMetBy("Ab1!xyzw"))
        // Un emoji son dos Char en Kotlin pero un carácter para quien lo escribe.
        assertFalse(PasswordRequirement.Length.isMetBy("Ab1!xy💪"))
    }

    @Test
    fun `una mayuscula y minusculas, tambien con letras del espanol`() {
        assertFalse(PasswordRequirement.Case.isMetBy("contraseña12!"))
        assertFalse(PasswordRequirement.Case.isMetBy("CONTRASEÑA12!"))
        assertTrue(PasswordRequirement.Case.isMetBy("Ñandú-2026"))
    }

    @Test
    fun `al menos un numero`() {
        assertFalse(PasswordRequirement.Number.isMetBy("Contraseña!"))
        assertTrue(PasswordRequirement.Number.isMetBy("Contraseña1!"))
    }

    /** Propuesta de login.md: especial = lo que no es letra, ni número, ni espacio. */
    @Test
    fun `un caracter especial es lo que no es letra, numero ni espacio`() {
        assertFalse(PasswordRequirement.Special.isMetBy("Contraseña 12"))
        listOf("!", ".", "_", "-", "@", "€", "💪").forEach {
            assertTrue(it, PasswordRequirement.Special.isMetBy("Contraseña12$it"))
        }
    }

    @Test
    fun `sin revisar el campo da la ayuda, aunque no cumpla`() {
        assertEquals(PasswordFeedback.Hint, passwordFeedback("abc", checked = false, rejected = false))
        assertEquals(PasswordFeedback.Hint, passwordFeedback("", checked = true, rejected = false))
    }

    @Test
    fun `revisado y sin cumplir da la lista con lo que cumple`() {
        assertEquals(
            PasswordFeedback.Requirements(
                met = setOf(PasswordRequirement.Length, PasswordRequirement.Case, PasswordRequirement.Number),
            ),
            passwordFeedback("Contraseña12", checked = true, rejected = false),
        )
    }

    @Test
    fun `cuando cumple todo vuelve la ayuda`() {
        assertEquals(PasswordFeedback.Hint, passwordFeedback("Contraseña12!", checked = true, rejected = false))
    }

    /** Firebase la rechaza aunque cumpla las de la app (si se activa una política más estricta): solo el error. */
    @Test
    fun `rechazada por firebase da el error, y la lista si ademas no cumple`() {
        assertEquals(PasswordFeedback.Rejected, passwordFeedback("Contraseña12!", checked = false, rejected = true))
        assertTrue(passwordFeedback("abc", checked = false, rejected = true) is PasswordFeedback.Requirements)
    }

    @Test
    fun `no coinciden al salir de la confirmacion o al llegar a la misma longitud`() {
        assertFalse(showsMismatch("Contraseña12!", "", checked = true))
        assertFalse(showsMismatch("Contraseña12!", "Contra", checked = false))
        assertTrue(showsMismatch("Contraseña12!", "Contra", checked = true))
        assertTrue(showsMismatch("Contraseña12!", "Contraseña12?", checked = false))
        assertFalse(showsMismatch("Contraseña12!", "Contraseña12!", checked = true))
    }

    @Test
    fun `correo con formato de correo`() {
        listOf("correodeprueba@gmail.com", " correonuevo@gmail.com ", "a.b+c@sub.dominio.es").forEach {
            assertTrue(it, it.isPlausibleEmail())
        }
        listOf("", "laser", "correodeprueba@gmail", "@gmail.com", "correo@.com", "co rreo@gmail.com", "a@b@c.com").forEach {
            assertFalse(it, it.isPlausibleEmail())
        }
    }

    @Test
    fun `el error del correo sale revisado y con algo escrito que no es un correo`() {
        assertFalse(showsInvalidEmail("laser", checked = false))
        assertFalse(showsInvalidEmail("  ", checked = true))
        assertFalse(showsInvalidEmail("correodeprueba@gmail.com", checked = true))
        assertTrue(showsInvalidEmail("laser", checked = true))
    }
}
