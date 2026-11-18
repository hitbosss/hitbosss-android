package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbTextField
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbTextField` con la disposición de sus fichas del Figma, para `/figma-check`:
 * - hoja `Form Controls/Text Field` (claro): X 0 Y 0 W 424 H 482; Default, Focused, Error y Disabled en X 33, cada 112
 *   desde Y 33 (caja de la etiqueta).
 * - `Ficha · Text Field`, sección 04 «Android · Light / Dark»: tarjetas en X 80 / 812, Y 1992, W 708 H 534; los cuatro
 *   estados en X 25, cada 116 desde Y 57.
 * - Correo y contraseña de `Login/Flujo 02` (LOG-02.2): X 1030 Y 360 W 390 H 200.
 * - Combinaciones sin dibujo propio (sin ayuda, sin etiqueta, contraseña, texto largo, error sin ayuda) y letra al 200 %.
 * - La contraseña con el ojo (`password = true`; ds-forms P16, sin dibujo), oculta y visible, en claro y en oscuro.
 * La hoja oscura se revisa contra los tokens (el Figma solo la dibuja en la sección 04).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbTextFieldScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun sheetLight() = capture(424, 482) { Sheet() }

    @Test @Config(qualifiers = DARK)
    fun sheetDark() = capture(424, 482) { Sheet() }

    @Test @Config(qualifiers = LIGHT)
    fun androidCardLight() = capture(708, 534) { AndroidCard("Android · Light") }

    @Test @Config(qualifiers = DARK)
    fun androidCardDark() = capture(708, 534) { AndroidCard("Android · Dark") }

    @Test @Config(qualifiers = LIGHT)
    fun loginLight() = capture(390, 200) { Login() }

    @Test @Config(qualifiers = DARK)
    fun loginDark() = capture(390, 200) { Login() }

    @Test @Config(qualifiers = LIGHT)
    fun contentLight() = capture(390, 520) { Content() }

    @Test @Config(qualifiers = DARK)
    fun contentDark() = capture(390, 520) { Content() }

    @Test @Config(qualifiers = TALL)
    fun largeFontLight() = capture(390, 760) { HbFontScale(2f) { Content() } }

    /** Contraseña con el ojo (sin dibujo, ds-forms P16): oculta y, tras tocar su ojo, visible. */
    @Test @Config(qualifiers = LIGHT)
    fun passwordLight() = capturePassword()

    @Test @Config(qualifiers = DARK)
    fun passwordDark() = capturePassword()

    private fun capturePassword() {
        compose.setContent { HbSheet(390.dp, 212.dp) { Password() } }
        compose.onAllNodesWithContentDescription("Mostrar contraseña")[1].performClick()
        compose.waitForIdle()
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h844dp-night-xxhdpi"
        const val TALL = "es-rES-w720dp-h1000dp-xxhdpi"
    }
}

private const val LABEL = "Comentario"
private const val PLACEHOLDER = "Escribe un comentario…"
private const val HELPER = "Visible para todos"
private val FIELD_WIDTH = 358.dp

/** Estados de la hoja: en Focused y Error el Figma pinta el texto como valor (negro), en Default como placeholder. */
private enum class FieldState { Default, Focused, Error, Disabled }

@Composable
private fun SheetField(state: FieldState) {
    HbTextField(
        value = if (state == FieldState.Focused || state == FieldState.Error) PLACEHOLDER else "",
        onValueChange = {},
        modifier = Modifier.width(FIELD_WIDTH),
        label = LABEL,
        placeholder = PLACEHOLDER,
        helperText = HELPER,
        errorText = if (state == FieldState.Error) HELPER else null,
        enabled = state != FieldState.Disabled,
        trailingIcon = painterResource(HbIcons.SendFill),
        interactionSource = rememberShownInteraction(if (state == FieldState.Focused) Shown.Focused else Shown.Default),
    )
}

@Composable
private fun Sheet() {
    FieldState.entries.forEachIndexed { i, state -> At(33, 33 + i * 112) { SheetField(state) } }
}

@Composable
private fun AndroidCard(label: String) {
    Box {
        ThemeCard(708.dp, 534.dp, label)
        FieldState.entries.forEachIndexed { i, state -> At(25, 57 + i * 116) { SheetField(state) } }
    }
}

/** LOG-02.2: dos campos seguidos de un formulario, 20 entre la caja de uno y la etiqueta del siguiente. */
@Composable
private fun Login() {
    At(16, 12) {
        HbTextField("", {}, Modifier.width(FIELD_WIDTH), label = "Correo electrónico", placeholder = "tucorreo@email.com")
    }
    At(16, 108) {
        HbTextField("", {}, Modifier.width(FIELD_WIDTH), label = "Contraseña", placeholder = "Tu contraseña", password = true)
    }
}

/** Dos contraseñas con el ojo: la primera oculta y la segunda visible (la prueba toca su ojo). */
@Composable
private fun Password() {
    Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.lg)) {
        HbTextField("Contraseña12", {}, Modifier.width(FIELD_WIDTH), label = "Contraseña", password = true)
        HbTextField("Contraseña12", {}, Modifier.width(FIELD_WIDTH), label = "Repite la contraseña", password = true)
    }
}

/** Sin dibujo propio: contraseña, error sin ayuda, texto largo con icono que actúa, sin etiqueta, error con foco. */
@Composable
private fun Content() {
    Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.lg)) {
        HbTextField(
            value = "Contraseña12",
            onValueChange = {},
            modifier = Modifier.width(FIELD_WIDTH),
            label = "Contraseña",
            visualTransformation = PasswordVisualTransformation(),
        )
        HbTextField(
            value = "Contraseña12",
            onValueChange = {},
            modifier = Modifier.width(FIELD_WIDTH),
            label = "Repite la contraseña",
            errorText = "La contraseña no cumple los requisitos.",
        )
        HbTextField(
            value = "Un comentario muy largo que no cabe en una sola línea del campo",
            onValueChange = {},
            modifier = Modifier.width(FIELD_WIDTH),
            accessibilityLabel = LABEL,
            trailingIcon = painterResource(HbIcons.SendFill),
            trailingIconContentDescription = "Enviar",
            onTrailingIconClick = {},
        )
        HbTextField(
            value = "",
            onValueChange = {},
            modifier = Modifier.width(FIELD_WIDTH),
            placeholder = PLACEHOLDER,
            helperText = HELPER,
            accessibilityLabel = LABEL,
        )
        HbTextField(
            value = PLACEHOLDER,
            onValueChange = {},
            modifier = Modifier.width(FIELD_WIDTH),
            label = LABEL,
            errorText = HELPER,
            trailingIcon = painterResource(HbIcons.SendFill),
            interactionSource = rememberShownInteraction(Shown.Focused),
        )
    }
}
