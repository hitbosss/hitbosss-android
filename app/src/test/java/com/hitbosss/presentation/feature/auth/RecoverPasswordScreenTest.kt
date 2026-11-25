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
 * Lo que hace cada toque en Recuperar contraseña (LOG-08.2/08.3 y 08.8/08.9): escribir, el botón activo solo con el
 * formulario completo (B45), «Hecho» del teclado, los errores bajo su campo, la flecha y los avisos sin dibujo («Revisa
 * tu correo», enlace caducado).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class RecoverPasswordScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val recoverActions = mutableListOf<RecoverPasswordAction>()
    private val newPasswordActions = mutableListOf<NewPasswordAction>()

    private fun showRecover(state: RecoverPasswordUiState) {
        compose.setContent { HbTheme { HbWindow { RecoverPasswordScreen(state, onAction = { recoverActions += it }) } } }
        compose.waitForIdle()
    }

    private fun showNewPassword(state: NewPasswordUiState) {
        compose.setContent { HbTheme { HbWindow { NewPasswordScreen(state, onAction = { newPasswordActions += it }) } } }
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
    fun `con teclado fisico siguiente en la nueva contrasena va a la confirmacion y no al ojo`() {
        compose.assertNextMovesFocus(RecoverPasswordTags.NEW_PASSWORD, RecoverPasswordTags.CONFIRMATION) {
            HbTheme { HbWindow { NewPasswordScreen(NewPasswordUiState(), onAction = { newPasswordActions += it }) } }
        }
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

    @Test
    fun `nueva contrasena activa el boton con una valida y su confirmacion y hecho envia`() {
        compose.setContent {
            HbTheme {
                HbWindow {
                    var state by remember { mutableStateOf(NewPasswordUiState()) }
                    NewPasswordScreen(state, onAction = { action ->
                        newPasswordActions += action
                        state = when (action) {
                            is NewPasswordAction.PasswordChanged -> state.copy(password = action.value)
                            is NewPasswordAction.ConfirmationChanged -> state.copy(confirmation = action.value)
                            else -> state
                        }
                    })
                }
            }
        }
        compose.waitForIdle()
        submitButton().assertIsNotEnabled()

        compose.onNodeWithTag(RecoverPasswordTags.NEW_PASSWORD).performTextInput("Contraseña12!")
        submitButton().assertIsNotEnabled()
        compose.onNodeWithTag(RecoverPasswordTags.CONFIRMATION).performTextInput("Contraseña12!")
        submitButton().assertIsEnabled()
        compose.onNodeWithTag(RecoverPasswordTags.CONFIRMATION).performImeAction()

        assertEquals(
            listOf(
                NewPasswordAction.PasswordChanged("Contraseña12!"),
                NewPasswordAction.FieldLeft(NewPasswordField.Password),
                NewPasswordAction.ConfirmationChanged("Contraseña12!"),
                NewPasswordAction.Submit,
            ),
            newPasswordActions,
        )
    }

    @Test
    fun `cada error de la nueva contrasena sale bajo su campo con la lista de requisitos`() {
        showNewPassword(
            NewPasswordUiState(password = "Contraseña12", confirmation = "Contra", passwordChecked = true, confirmationChecked = true),
        )

        compose.onNodeWithTag(RecoverPasswordTags.NEW_PASSWORD)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "La contraseña no cumple los requisitos."))
        compose.onNodeWithText("Debe contener:").assertExists()
        compose.onNodeWithText("Al menos un carácter especial").assertExists()
        compose.onNodeWithTag(RecoverPasswordTags.CONFIRMATION)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Las contraseñas no coinciden"))
    }

    @Test
    fun `la nueva contrasena lleva la ayuda de las reglas`() {
        showNewPassword(NewPasswordUiState())

        compose.onNodeWithText("Mínimo 8 caracteres, con mayúscula, número y carácter especial").assertExists()
        compose.onNodeWithText("Debe contener:").assertDoesNotExist()
    }

    @Test
    fun `con el enlace comprobado la cuenta sale bajo el texto`() {
        var state by mutableStateOf(NewPasswordUiState(checkingLink = true))
        compose.setContent { HbTheme { HbWindow { NewPasswordScreen(state, onAction = {}) } } }
        compose.onNodeWithText("Cuenta:", substring = true).assertDoesNotExist()

        state = NewPasswordUiState(accountEmail = "correodeprueba@gmail.com")

        compose.onNodeWithText("Cuenta: correodeprueba@gmail.com").assertExists()
    }

    /** El hueco de «Cuenta: …» está guardado mientras se comprueba el enlace: al aparecer, los campos no se mueven. */
    @Test
    fun `al llegar la cuenta los campos no se mueven`() {
        var state by mutableStateOf(NewPasswordUiState(checkingLink = true))
        compose.setContent { HbTheme { HbWindow { NewPasswordScreen(state, onAction = {}) } } }
        val password = compose.onNodeWithTag(RecoverPasswordTags.NEW_PASSWORD)
        val confirmation = compose.onNodeWithTag(RecoverPasswordTags.CONFIRMATION)
        val before = password.fetchSemanticsNode().boundsInRoot.top to confirmation.fetchSemanticsNode().boundsInRoot.top

        state = NewPasswordUiState(accountEmail = "correodeprueba@gmail.com")
        compose.waitForIdle()

        assertEquals(before, password.fetchSemanticsNode().boundsInRoot.top to confirmation.fetchSemanticsNode().boundsInRoot.top)
        compose.onNodeWithText("Cuenta: correodeprueba@gmail.com").assertExists()
    }

    @Test
    fun `las dos contrasenas llevan el ojo`() {
        showNewPassword(NewPasswordUiState(password = "Contraseña12!", confirmation = "Contraseña12!"))

        assertEquals(2, compose.onAllNodesWithContentDescription("Mostrar contraseña").fetchSemanticsNodes().size)
    }

    @Test
    fun `mientras se comprueba el enlace el boton gira y no envia`() {
        showNewPassword(NewPasswordUiState(password = "Contraseña12!", confirmation = "Contraseña12!", checkingLink = true))

        submitButton().performClick()

        assertEquals(emptyList<NewPasswordAction>(), newPasswordActions)
    }

    /** La sesión del móvil es de otra cuenta: «Contraseña cambiada» sale aquí y «Aceptar» lo cierra. */
    @Test
    fun `el aviso de contrasena cambiada con otra sesion dice que la sesion no cambia y se cierra con aceptar`() {
        showNewPassword(NewPasswordUiState(accountEmail = "correodeprueba@gmail.com", changedKeepingSession = true))

        compose.onNodeWithText("CONTRASEÑA CAMBIADA").assertExists()
        compose.onNodeWithText(
            "¡Listo! Ya has cambiado la contraseña de correodeprueba@gmail.com. La sesión abierta en este móvil no cambia.",
        ).assertExists()
        compose.onNodeWithText("Inicia sesión y sigue compitiendo", substring = true).assertDoesNotExist()
        compose.onNodeWithText("ACEPTAR").performClick()

        assertEquals(listOf(NewPasswordAction.DismissPasswordChanged), newPasswordActions)
    }

    @Test
    fun `el aviso de enlace caducado pide otro enlace`() {
        showNewPassword(NewPasswordUiState(password = "Contraseña12!", confirmation = "Contraseña12!", linkExpired = true, linkRejected = true))

        compose.onNodeWithText("ENLACE CADUCADO").assertExists()
        compose.onNodeWithText("PEDIR OTRO ENLACE").performClick()

        assertEquals(listOf(NewPasswordAction.RequestNewLink), newPasswordActions)
    }

    @Test
    fun `el hueco de la cuenta mientras se comprueba no llega a TalkBack`() {
        showNewPassword(NewPasswordUiState(checkingLink = true))

        compose.onAllNodes(
            SemanticsMatcher("texto vacío") { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.isEmpty() } == true
            },
            useUnmergedTree = true,
        ).assertCountEquals(0)
    }
}
