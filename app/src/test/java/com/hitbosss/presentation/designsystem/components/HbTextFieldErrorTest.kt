package com.hitbosss.presentation.designsystem.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Error del Text Field para TalkBack (F3.2/F1.5 → F9.2): TalkBack anuncia el cambio de `error` del campo tenga o no
 * el foco, así que no hay región viva (lo repetiría). El texto del error va en una línea propia que no se funde en el
 * campo: se lee una sola vez al recorrer.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbTextFieldErrorTest {

    @get:Rule
    val compose = createComposeRule()

    private val error = "El correo o la contraseña no son correctos."
    private val other = FocusRequester()
    private val anyLiveRegion = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)

    private fun assertErrorReadOnce() {
        compose.onAllNodes(anyLiveRegion).assertCountEquals(0)
        compose.onAllNodesWithText(error).assertCountEquals(1)
        val field = compose.onNode(hasSetTextAction()).fetchSemanticsNode()
        assertEquals(error, field.config.getOrNull(SemanticsProperties.Error))
        assertFalse(field.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == error })
    }

    @Test
    fun `el error que aparece sin foco va en el campo y en una linea propia sin region viva`() {
        var errorText by mutableStateOf<String?>(null)
        compose.setContent {
            HbTheme { HbTextField("Contraseña", {}, label = "Contraseña", errorText = errorText) }
        }
        compose.onAllNodesWithText(error).assertCountEquals(0)

        errorText = error

        compose.onNode(hasSetTextAction()).assertIsNotFocused()
        assertErrorReadOnce()
    }

    @Test
    fun `con y sin foco en el campo no hay region viva y el error se lee una vez`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbTextField("Contraseña", {}, label = "Contraseña", errorText = error)
                    // Otro control enfocable (p. ej. el botón «Iniciar sesión») al que pasa el foco.
                    Box(Modifier.size(48.dp).focusRequester(other).focusable())
                }
            }
        }

        compose.onNode(hasSetTextAction()).performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNode(hasSetTextAction()).assertIsFocused()
        assertErrorReadOnce()

        compose.runOnIdle { other.requestFocus() }
        compose.onNode(hasSetTextAction()).assertIsNotFocused()
        assertErrorReadOnce()
    }
}
