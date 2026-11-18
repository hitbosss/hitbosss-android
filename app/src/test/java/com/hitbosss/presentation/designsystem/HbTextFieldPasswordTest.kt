package com.hitbosss.presentation.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.components.HbTextField
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * `HbTextField(password = true)` (ds-forms P16): puntos de entrada y un ojo que la muestra y la vuelve a ocultar, con
 * su descripción para TalkBack («Mostrar contraseña» / «Ocultar contraseña», botón), sin perder lo escrito ni el cursor.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class HbTextFieldPasswordTest {

    @get:Rule
    val compose = createComposeRule()

    private var value = ""

    private fun show() {
        compose.setContent {
            HbTheme {
                var text by remember { mutableStateOf("") }
                HbTextField(
                    value = text,
                    onValueChange = { text = it; value = it },
                    modifier = Modifier.testTag(FIELD),
                    label = "Contraseña",
                    password = true,
                )
            }
        }
    }

    private val field get() = compose.onNodeWithTag(FIELD)

    private fun shows(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(text))

    @Test
    fun `tocar el ojo cambia de puntos a texto y al reves`() {
        show()
        field.performTextInput("Contraseña12")
        field.assert(shows("•".repeat(12))).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))

        compose.onNodeWithContentDescription("Mostrar contraseña").performClick()
        field.assert(shows("Contraseña12")).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Password))

        compose.onNodeWithContentDescription("Ocultar contraseña").performClick()
        field.assert(shows("•".repeat(12))).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        assertEquals("Contraseña12", value)
    }

    @Test
    fun `el ojo es un boton que anuncia lo que va a hacer`() {
        show()

        compose.onNodeWithContentDescription("Mostrar contraseña")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performClick()
        compose.onNodeWithContentDescription("Ocultar contraseña")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `mostrarla y ocultarla no cambia lo escrito ni el cursor`() {
        show()
        field.performTextInput("Contraseña12")
        field.performTextInputSelection(TextRange(4))

        compose.onNodeWithContentDescription("Mostrar contraseña").performClick()
        field.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(4)))
        compose.onNodeWithContentDescription("Ocultar contraseña").performClick()

        field.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(4)))
        assertEquals("Contraseña12", value)
    }

    private companion object {
        const val FIELD = "password"
    }
}
