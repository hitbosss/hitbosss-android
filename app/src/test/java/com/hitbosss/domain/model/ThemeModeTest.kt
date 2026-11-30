package com.hitbosss.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Elección del tema (F15.25): Sistema sigue al teléfono; Claro y Oscuro lo fijan. */
class ThemeModeTest {

    @Test
    fun `sistema sigue al telefono y claro u oscuro lo fijan`() {
        assertTrue(ThemeMode.System.isDark(systemDark = true))
        assertFalse(ThemeMode.System.isDark(systemDark = false))
        assertFalse(ThemeMode.Light.isDark(systemDark = true))
        assertFalse(ThemeMode.Light.isDark(systemDark = false))
        assertTrue(ThemeMode.Dark.isDark(systemDark = true))
        assertTrue(ThemeMode.Dark.isDark(systemDark = false))
    }

    @Test
    fun `las claves guardadas van y vuelven y lo demas es Sistema`() {
        ThemeMode.entries.forEach { assertEquals(it, ThemeMode.fromKey(it.key)) }
        assertEquals(ThemeMode.System, ThemeMode.fromKey(null))
        assertEquals(ThemeMode.System, ThemeMode.fromKey(""))
        assertEquals(ThemeMode.System, ThemeMode.fromKey("DARK"))
    }
}
