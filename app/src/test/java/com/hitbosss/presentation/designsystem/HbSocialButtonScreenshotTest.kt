package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbSocialButton
import com.hitbosss.presentation.designsystem.components.HbSocialProvider
import com.hitbosss.presentation.designsystem.components.HbSocialStyle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbSocialButton` con la disposición de `Ficha · Botón social`, sección 04 «Light / Dark» (tarjetas en X 79 / 811,
 * Y 1749, W 710 H 296), para `/figma-check`. Solo las dos filas de Google: Apple no se construye en Android (B12).
 * Aparte, el estilo por defecto según el tema, el foco y el deshabilitado (propuestas, sin Figma).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbSocialButtonScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = CARD)
    fun themeCardLight() = capture(710, 296) { ThemeCardContent("Light") }

    @Test @Config(qualifiers = CARD_NIGHT)
    fun themeCardDark() = capture(710, 296) { ThemeCardContent("Dark") }

    @Test @Config(qualifiers = CARD)
    fun statesLight() = capture(390, 196) { States() }

    @Test @Config(qualifiers = CARD_NIGHT)
    fun statesDark() = capture(390, 196) { States() }

    private companion object {
        const val CARD = "es-rES-w720dp-h400dp-xxhdpi"
        const val CARD_NIGHT = "es-rES-w720dp-h400dp-night-xxhdpi"
    }
}

/** Ancho del botón en pantalla (390 − 2 × 16), el de la ficha. */
private val BUTTON_WIDTH = 358.dp

@Composable
private fun ThemeCardContent(label: String) {
    Box {
        ThemeCard(710.dp, 296.dp, label)
        At(26, 58) { Google(HbSocialStyle.Light) }
        At(26, 114) { Google(HbSocialStyle.Dark) }
    }
}

@Composable
private fun Google(style: HbSocialStyle?, shown: Shown = Shown.Default) {
    val modifier = Modifier.width(BUTTON_WIDTH)
    val source = rememberShownInteraction(shown)
    val enabled = shown != Shown.Disabled
    if (style == null) {
        HbSocialButton(HbSocialProvider.Google, {}, modifier, enabled = enabled, interactionSource = source)
    } else {
        HbSocialButton(HbSocialProvider.Google, {}, modifier, style, enabled = enabled, interactionSource = source)
    }
}

/** Estilo por defecto (el del tema), con foco y deshabilitado. */
@Composable
private fun States() {
    At(16, 16) { Google(null) }
    At(16, 76) { Google(null, Shown.Focused) }
    At(16, 136) { Google(null, Shown.Disabled) }
}
