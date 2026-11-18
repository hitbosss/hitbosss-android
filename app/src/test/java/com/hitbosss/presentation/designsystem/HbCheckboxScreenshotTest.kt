package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbCheckbox
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbCheckbox` con la disposición de sus fichas del Figma, para `/figma-check`:
 * - hoja `Form Controls/Checkbox`: X 0 Y 0 W 255 H 176; Unchecked, Checked, Unchecked con foco y Checked con foco en
 *   X 24, cada 36 desde Y 24.
 * - `Ficha · Checkbox`, sección 04 «Android · Light / Dark»: tarjetas en X 80 / 812, Y 1530, W 708 H 102; Unchecked en
 *   (25, 57) y Checked en (244, 57).
 * - Sin dibujo: deshabilitada (Preguntas 7), las dos casillas de Crear cuenta a 32 de paso y una etiqueta de dos líneas;
 *   y letra al 200 %.
 * - Sin dibujo: la etiqueta con un enlace subrayado (`AnnotatedString`, F3.3: «Acepto la [Política de privacidad]»),
 *   activa y deshabilitada.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbCheckboxScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun sheetLight() = capture(255, 176) { Sheet() }

    @Test @Config(qualifiers = DARK)
    fun sheetDark() = capture(255, 176) { Sheet() }

    @Test @Config(qualifiers = LIGHT)
    fun androidCardLight() = capture(708, 102) { AndroidCard("Android · Light") }

    @Test @Config(qualifiers = DARK)
    fun androidCardDark() = capture(708, 102) { AndroidCard("Android · Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun contentLight() = capture(390, 200) { Content() }

    @Test @Config(qualifiers = DARK)
    fun contentDark() = capture(390, 200) { Content() }

    @Test @Config(qualifiers = LIGHT)
    fun largeFontLight() = capture(390, 560) { HbFontScale(2f) { Content() } }

    @Test @Config(qualifiers = LIGHT)
    fun linkLight() = capture(390, 120) { Links() }

    @Test @Config(qualifiers = DARK)
    fun linkDark() = capture(390, 120) { Links() }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h600dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h600dp-night-xxhdpi"
    }
}

private const val LABEL = "Acepto la Política de privacidad"

@Composable
private fun SheetCheckbox(checked: Boolean, focused: Boolean = false) {
    HbCheckbox(
        checked = checked,
        onCheckedChange = {},
        label = LABEL,
        interactionSource = rememberShownInteraction(if (focused) Shown.Focused else Shown.Default),
    )
}

@Composable
private fun Sheet() {
    At(24, 24) { SheetCheckbox(checked = false) }
    At(24, 60) { SheetCheckbox(checked = true) }
    At(24, 96) { SheetCheckbox(checked = false, focused = true) }
    At(24, 132) { SheetCheckbox(checked = true, focused = true) }
}

@Composable
private fun AndroidCard(label: String) {
    Box {
        ThemeCard(708.dp, 102.dp, label)
        At(25, 57) { SheetCheckbox(checked = false) }
        At(244, 57) { SheetCheckbox(checked = true) }
    }
}

/** Crear cuenta (dos casillas a 32 de paso), deshabilitadas y una etiqueta que salta a dos líneas. */
@Composable
private fun Content() {
    Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
        HbCheckbox(checked = true, onCheckedChange = {}, label = LABEL)
        HbCheckbox(checked = false, onCheckedChange = {}, label = "Acepto los Términos y condiciones de uso")
        HbCheckbox(checked = false, onCheckedChange = {}, label = LABEL, enabled = false)
        HbCheckbox(checked = true, onCheckedChange = {}, label = LABEL, enabled = false)
        HbCheckbox(
            checked = false,
            onCheckedChange = {},
            label = "Acepto recibir avisos de mis Hits y de los rankings en los que compito",
            modifier = Modifier.width(240.dp),
        )
    }
}

/** La etiqueta con un enlace (subrayado, del color de la etiqueta), marcada, sin marcar y deshabilitada. */
@Composable
private fun Links() {
    val label = buildAnnotatedString {
        append("Acepto la ")
        withLink(LinkAnnotation.Clickable("privacy", TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))) {}) {
            append("Política de privacidad")
        }
    }
    Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
        HbCheckbox(checked = true, onCheckedChange = {}, label = label)
        HbCheckbox(checked = false, onCheckedChange = {}, label = label)
        HbCheckbox(checked = false, onCheckedChange = {}, label = label, enabled = false)
    }
}
