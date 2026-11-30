package com.hitbosss.data.repository

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tema elegido (F15.25): por defecto Sistema; lo elegido se publica al momento y lo tiene ya una instancia nueva al
 * crearse (otro arranque: el primer frame sale con él); lo guardado que no se entiende vuelve a Sistema.
 */
@RunWith(AndroidJUnit4::class)
class ThemeRepositoryImplTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `sin nada guardado sigue al sistema`() {
        assertEquals(ThemeMode.System, ThemeRepositoryImpl(context).mode.value)
    }

    @Test
    fun `lo elegido se publica al momento y sobrevive a otro arranque`() {
        val themes = ThemeRepositoryImpl(context)

        themes.setMode(ThemeMode.Dark)
        assertEquals(ThemeMode.Dark, themes.mode.value)
        assertEquals(ThemeMode.Dark, ThemeRepositoryImpl(context).mode.value)

        themes.setMode(ThemeMode.Light)
        assertEquals(ThemeMode.Light, ThemeRepositoryImpl(context).mode.value)

        themes.setMode(ThemeMode.System)
        assertEquals(ThemeMode.System, ThemeRepositoryImpl(context).mode.value)
    }

    @Test
    fun `un valor desconocido vuelve a Sistema`() {
        context.getSharedPreferences("hitbosss_appearance", Context.MODE_PRIVATE).edit { putString("theme_mode", "sepia") }
        assertEquals(ThemeMode.System, ThemeRepositoryImpl(context).mode.value)
    }
}
