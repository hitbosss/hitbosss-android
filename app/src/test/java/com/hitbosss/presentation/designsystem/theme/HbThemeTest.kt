package com.hitbosss.presentation.designsystem.theme

import android.content.Context
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.hitbosss.R
import org.robolectric.annotation.Config

/**
 * `HbTheme` sigue al sistema (A5), se puede forzar a oscuro (B9) y deriva el `MaterialTheme` de los tokens. El tema
 * de la ventana pinta `bg/canvas` del modo antes del primer frame (sin destello blanco en oscuro). Selección de
 * texto y ripple por defecto con los de la app (F15.41).
 */
@OptIn(ExperimentalMaterial3Api::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbThemeTest {

    @get:Rule
    val compose = createComposeRule()

    private class Seen(val colors: HbColors, val background: Color, val surface: Color, val content: Color)

    private fun capture(darkTheme: Boolean? = null): Seen {
        var seen: Seen? = null
        compose.setContent {
            val body = @Composable {
                seen = Seen(
                    colors = HbTheme.colors,
                    background = MaterialTheme.colorScheme.background,
                    surface = MaterialTheme.colorScheme.surface,
                    content = LocalContentColor.current,
                )
            }
            if (darkTheme == null) HbTheme(content = body) else HbTheme(darkTheme = darkTheme, content = body)
        }
        compose.waitForIdle()
        return checkNotNull(seen)
    }

    @Test
    fun `con el sistema en claro usa los tokens claros`() {
        val seen = capture()

        assertSame(LightHbColors, seen.colors)
        assertEquals(LightHbColors.bgCanvas, seen.background)
        assertEquals(LightHbColors.bgSurface, seen.surface)
        assertEquals(LightHbColors.contentPrimary, seen.content)
    }

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun `con el sistema en oscuro usa los tokens oscuros`() {
        val seen = capture()

        assertSame(DarkHbColors, seen.colors)
        assertEquals(DarkHbColors.bgCanvas, seen.background)
        assertEquals(DarkHbColors.bgSurface, seen.surface)
        assertEquals(DarkHbColors.contentPrimary, seen.content)
    }

    @Test
    fun `una pieza de modo fijo se ve en oscuro con el sistema en claro`() {
        val seen = capture(darkTheme = true)

        assertSame(DarkHbColors, seen.colors)
        assertEquals(DarkHbColors.bgCanvas, seen.background)
    }

    private fun windowBackground(): Int {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val attrs = context.obtainStyledAttributes(R.style.Theme_Hitbosss, intArrayOf(android.R.attr.windowBackground))
        try {
            return (checkNotNull(attrs.getDrawable(0)) as ColorDrawable).color
        } finally {
            attrs.recycle()
        }
    }

    @Test
    fun `la ventana en claro tiene el fondo del canvas claro`() {
        assertEquals(LightHbColors.bgCanvas.toArgb(), windowBackground())
    }

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun `la ventana en oscuro tiene el fondo del canvas oscuro`() {
        assertEquals(DarkHbColors.bgCanvas.toArgb(), windowBackground())
    }

    private fun defaults(darkTheme: Boolean): Pair<TextSelectionColors, RippleConfiguration?> {
        var seen: Pair<TextSelectionColors, RippleConfiguration?>? = null
        compose.setContent {
            HbTheme(darkTheme = darkTheme) {
                seen = LocalTextSelectionColors.current to LocalRippleConfiguration.current
            }
        }
        compose.waitForIdle()
        return checkNotNull(seen)
    }

    @Test
    fun `la seleccion de texto va en content brand sobre bg brand subtle`() {
        val (selection, _) = defaults(darkTheme = false)
        assertEquals(TextSelectionColors(LightHbColors.contentBrand, LightHbColors.bgBrandSubtle), selection)
    }

    @Test
    fun `la seleccion de texto en oscuro va con los tokens oscuros`() {
        val (selection, _) = defaults(darkTheme = true)
        assertEquals(TextSelectionColors(DarkHbColors.contentBrand, DarkHbColors.bgBrandSubtle), selection)
    }

    @Test
    fun `el ripple por defecto es el de la app, sin velo de foco`() {
        val (_, ripple) = defaults(darkTheme = false)

        assertEquals(HbRippleAlpha, checkNotNull(ripple).rippleAlpha)
        assertEquals(Color.Unspecified, ripple.color)
    }
}
