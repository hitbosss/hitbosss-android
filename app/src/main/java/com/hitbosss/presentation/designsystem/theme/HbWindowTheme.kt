package com.hitbosss.presentation.designsystem.theme

import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb

/**
 * La ventana de la actividad con el tema de la app (A5, F15.25), que puede no ser el del sistema: a sangre
 * (`enableEdgeToEdge`) con barras transparentes y, en la barra de 3 botones de Android 8–9 (que no fuerza el contraste),
 * el velo claro u oscuro de androidx según [isDark]; y el fondo de la ventana = `bg/canvas` del tema (lo que asoma en
 * una transición o al cambiar de tamaño, sin destello del otro tema). Los iconos de las barras los fija después cada
 * pantalla con `HbSystemBars`. Se llama en `onCreate` antes de `setContent` y cada vez que cambia el tema elegido.
 *
 * @param isDark si la app va en oscuro, sabiendo si el sistema lo está.
 */
fun ComponentActivity.applyHbWindowTheme(isDark: (systemDark: Boolean) -> Boolean) {
    val detect: (Resources) -> Boolean = { res -> isDark(res.isSystemNight()) }
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT, detect),
        navigationBarStyle = SystemBarStyle.auto(NAVIGATION_LIGHT_SCRIM, NAVIGATION_DARK_SCRIM, detect),
    )
    val colors = if (detect(resources)) DarkHbColors else LightHbColors
    window.setBackgroundDrawable(ColorDrawable(colors.bgCanvas.toArgb()))
}

private fun Resources.isSystemNight(): Boolean =
    (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

// Los velos por defecto de `enableEdgeToEdge()` (androidx.activity 1.9, internos): los mismos que sin elegir tema.
private val NAVIGATION_LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val NAVIGATION_DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
