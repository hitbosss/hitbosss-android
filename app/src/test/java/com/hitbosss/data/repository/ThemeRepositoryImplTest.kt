package com.hitbosss.data.repository

import android.app.UiModeManager
import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/**
 * Tema elegido (F15.25): por defecto Sistema; lo elegido se publica al momento y lo tiene ya una instancia nueva al
 * crearse (otro arranque: el primer frame sale con él); lo guardado que no se entiende vuelve a Sistema. Lo nativo
 * (barra de copiar/pegar, autocompletar) lo sigue: en API 31+ se fija el modo noche de la app (F15.41).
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

    private fun appNightMode(): Int =
        shadowOf(context.getSystemService(UiModeManager::class.java)).applicationNightMode

    @Test
    fun `elegir tema fija el modo noche de la app para lo nativo`() {
        val themes = ThemeRepositoryImpl(context)

        themes.setMode(ThemeMode.Dark)
        assertEquals(UiModeManager.MODE_NIGHT_YES, appNightMode())

        themes.setMode(ThemeMode.Light)
        assertEquals(UiModeManager.MODE_NIGHT_NO, appNightMode())

        themes.setMode(ThemeMode.System)
        assertEquals(UiModeManager.MODE_NIGHT_AUTO, appNightMode())
    }

    @Test
    fun `al arrancar aplica el modo noche de lo guardado`() {
        val prefs = context.getSharedPreferences("hitbosss_appearance", Context.MODE_PRIVATE)
        prefs.edit { putString("theme_mode", "dark") }

        ThemeRepositoryImpl(context)

        assertEquals(UiModeManager.MODE_NIGHT_YES, appNightMode())
    }

    @Test
    fun `si el sistema pierde el modo (copia restaurada) el arranque lo vuelve a aplicar`() {
        ThemeRepositoryImpl(context).setMode(ThemeMode.Dark)
        context.getSystemService(UiModeManager::class.java).setApplicationNightMode(UiModeManager.MODE_NIGHT_AUTO)

        ThemeRepositoryImpl(context)

        assertEquals(UiModeManager.MODE_NIGHT_YES, appNightMode())
    }
}
