package com.hitbosss.presentation.feature.auth

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import org.junit.Assert.assertEquals
import org.junit.Rule
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertCountEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lo que hace cada toque en Recuperar contraseña (LOG-08.2/08.3): escribir, el botón activo solo con el correo, «Hecho»
 * del teclado, el error bajo el campo, la flecha y el aviso sin dibujo («Revisa tu correo»).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class RecoverPasswordScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val recoverActions = mutableListOf<RecoverPasswordAction>()

    private fun showRecover(state: RecoverPasswordUiState) {
        compose.setContent { HbTheme { HbWindow { RecoverPasswordScreen(state, onAction = { recoverActions += it }) } } }
        compose.waitForIdle()
    }

    /** El botón principal (la nota de Figma lo llama «Restaurar contraseña»). */
    private fun submitButton() =
        compose.onNode(hasText("RESTAURAR CONTRASEÑA") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Role))

    @Test
    fun `confirma tu correo envia lo escrito y activa el boton`() {
        compose.setContent {
            HbTheme {
                HbWindow {
                    var state by remember { mutableStateOf(RecoverPasswordUiState()) }
                    RecoverPasswordScreen(state, onAction = { action ->
                        recoverActions += action
                        if (action is RecoverPasswordAction.EmailChanged) state = state.copy(email = action.value)
                    })
                }
            }
        }
        compose.waitForIdle()
        submitButton().assertIsNotEnabled()

        compose.onNodeWithTag(RecoverPasswordTags.EMAIL).performTextInput("correodeprueba@gmail.com")

        submitButton().assertIsEnabled().performClick()
        assertEquals(
            listOf(RecoverPasswordAction.EmailChanged("correodeprueba@gmail.com"), RecoverPasswordAction.Submit),
            recoverActions,
        )
    }

    @Test
    fun `hecho en el teclado del correo envia y la flecha vuelve`() {
        showRecover(RecoverPasswordUiState(email = "correodeprueba@gmail.com"))

        compose.onNodeWithTag(RecoverPasswordTags.EMAIL).performImeAction()
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(listOf(RecoverPasswordAction.Submit, RecoverPasswordAction.Back), recoverActions)
    }

    @Test
    fun `mientras se envia el boton no envia otra vez`() {
        showRecover(RecoverPasswordUiState(email = "correodeprueba@gmail.com", sending = true))

        submitButton().performClick()

        assertEquals(emptyList<RecoverPasswordAction>(), recoverActions)
    }

    @Test
    fun `el correo invalido sale bajo el campo`() {
        showRecover(RecoverPasswordUiState(email = "laser", invalidEmail = true))

        compose.onNodeWithTag(RecoverPasswordTags.EMAIL)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "El correo no es válido"))
    }

    @Test
    fun `el aviso de enlace enviado lleva el correo y aceptar vuelve`() {
        showRecover(RecoverPasswordUiState(email = "correodeprueba@gmail.com", sentTo = "correodeprueba@gmail.com"))

        compose.onNodeWithText("REVISA TU CORREO").assertExists()
        compose.onNodeWithText(
            "Si hay una cuenta con correodeprueba@gmail.com, te hemos enviado un enlace para cambiar tu contraseña.",
        ).assertExists()
        compose.onNodeWithText("ACEPTAR").performClick()

        assertEquals(listOf(RecoverPasswordAction.SentAccepted), recoverActions)
    }

}
