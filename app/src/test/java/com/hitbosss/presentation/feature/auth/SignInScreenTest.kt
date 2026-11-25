package com.hitbosss.presentation.feature.auth

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.HbToastVisuals
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lo que hace cada toque en Iniciar sesión (LOG-02, LOG-03.A, LOG-04): escribir, el botón activo solo con el formulario
 * válido (B45), «Entrando…», el error bajo la contraseña, los enlaces, Google, la flecha, «Hecho» del teclado y dónde
 * sale un Toast de la app (LOG-02.B).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class SignInScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<SignInAction>()

    private fun show(state: SignInUiState) {
        compose.setContent { HbTheme { HbWindow { SignInScreen(state, onAction = { actions += it }) } } }
        compose.waitForIdle()
    }

    /** El botón principal (la cabecera también dice «Iniciar sesión», pero no es un botón). */
    private fun submitButton(text: String = "INICIAR SESIÓN") =
        compose.onNode(hasText(text) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Role))

    /** La pantalla con su estado actualizado por lo escrito (como hace el ViewModel). */
    private fun showControlled() {
        compose.setContent {
            HbTheme {
                HbWindow {
                    var state by remember { mutableStateOf(SignInUiState()) }
                    SignInScreen(state, onAction = { action ->
                        actions += action
                        when (action) {
                            is SignInAction.EmailChanged -> state = state.copy(email = action.value)
                            is SignInAction.PasswordChanged -> state = state.copy(password = action.value)
                            else -> Unit
                        }
                    })
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `escribir en los campos envia el correo y la contrasena`() {
        showControlled()

        compose.onNodeWithTag(SignInTags.EMAIL).performTextInput("correodeprueba@gmail.com")
        compose.onNodeWithTag(SignInTags.PASSWORD).performTextInput("Contraseña12")

        assertEquals(
            listOf(SignInAction.EmailChanged("correodeprueba@gmail.com"), SignInAction.PasswordChanged("Contraseña12")),
            actions,
        )
    }

    @Test
    fun `con el formulario vacio el boton esta deshabilitado`() {
        show(SignInUiState())

        submitButton().assertIsNotEnabled()
    }

    @Test
    fun `con el formulario relleno el boton envia`() {
        show(SignInUiState(email = "correodeprueba@gmail.com", password = "Contraseña12"))

        submitButton().assertIsEnabled().performClick()

        assertEquals(listOf(SignInAction.Submit), actions)
    }

    @Test
    fun `hecho en el teclado de la contrasena envia`() {
        show(SignInUiState(email = "correodeprueba@gmail.com", password = "Contraseña12"))

        compose.onNodeWithTag(SignInTags.PASSWORD).performImeAction()

        assertEquals(listOf(SignInAction.Submit), actions)
    }

    @Test
    fun `con teclado fisico siguiente en el correo va a la contrasena`() {
        compose.assertNextMovesFocus(SignInTags.EMAIL, SignInTags.PASSWORD) {
            HbTheme { HbWindow { SignInScreen(SignInUiState(), onAction = { actions += it }) } }
        }
    }

    @Test
    fun `entrando el boton dice Entrando y esta deshabilitado`() {
        show(SignInUiState(email = "rafabruto@gmail.com", password = "Contraseña", submitting = true))

        submitButton("ENTRANDO…").assertIsNotEnabled()
        // Los campos conservan lo escrito (el valor está en el campo, la contraseña con puntos).
        compose.onNodeWithTag(SignInTags.EMAIL).assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.EditableText,
                AnnotatedString("rafabruto@gmail.com"),
            ),
        )
    }

    @Test
    fun `el error de credenciales sale bajo la contrasena`() {
        show(SignInUiState(email = "correodeprueba@gmail.com", password = "Contraseña12", credentialsError = true))

        compose.onNodeWithTag(SignInTags.PASSWORD).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Error, "El correo o la contraseña no son correctos."),
        )
        compose.onNodeWithTag(SignInTags.EMAIL).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
    }

    @Test
    fun `los enlaces, google y la flecha piden lo suyo`() {
        show(SignInUiState())

        compose.onNodeWithText("¿HAS OLVIDADO TU CONTRASEÑA?").performClick()
        compose.onNodeWithText("CREAR CUENTA").performClick()
        compose.onNodeWithText("Continuar con Google").performClick()
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(
            listOf(SignInAction.ForgotPassword, SignInAction.CreateAccount, SignInAction.Google, SignInAction.Back),
            actions,
        )
    }

    /** LOG-02.B: en el shell, un Toast de la app sale 30 por encima de «Iniciar sesión» (Toast 654–702, botón 732). */
    @Test
    fun `en el shell un Toast sale 30 por encima del boton`() {
        compose.setContent {
            HbTheme {
                HbWindow {
                    val state = remember { SnackbarHostState() }
                    LaunchedEffect(Unit) {
                        state.showSnackbar(
                            HbToastVisuals(HbToastType.Error, "Sin conexión", "Reintentar", duration = SnackbarDuration.Indefinite),
                        )
                    }
                    MainScaffold(
                        selectedTab = null,
                        onSelectTab = {},
                        showUploadHit = false,
                        onUploadHit = {},
                        toastHostState = state,
                    ) {
                        SignInScreen(SignInUiState(), onAction = {})
                    }
                }
            }
        }
        compose.waitForIdle()

        val button = submitButton().fetchSemanticsNode().boundsInRoot
        val toast = compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite), true)
            .fetchSemanticsNode().boundsInRoot
        val density = compose.activity.resources.displayMetrics.density
        assertEquals(button.top - 30 * density, toast.bottom, 1f)
    }

    /** El ojo de la contraseña (sin dibujo, ds-forms P16): la muestra y la vuelve a ocultar sin tocar el estado. */
    @Test
    fun `el ojo muestra la contrasena y la vuelve a ocultar`() {
        show(SignInUiState(email = "correodeprueba@gmail.com", password = "Contraseña12"))
        val password = compose.onNodeWithTag(SignInTags.PASSWORD)
        password.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))

        compose.onNodeWithContentDescription("Mostrar contraseña").performClick()
        password.assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("Contraseña12")))
        compose.onNodeWithContentDescription("Ocultar contraseña").performClick()

        password.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        assertEquals(emptyList<SignInAction>(), actions)
    }

    /** LOG-08.10: al llegar de cambiar la contraseña, el aviso con un solo botón; «Aceptar» lo cierra. */
    @Test
    fun `el aviso de contrasena cambiada sale encima y aceptar lo cierra`() {
        show(SignInUiState(passwordChanged = true))

        compose.onNodeWithText("CONTRASEÑA CAMBIADA").assertExists()
        compose.onNodeWithText("¡Listo! Ya has cambiado tu contraseña. Inicia sesión y sigue compitiendo.").assertExists()
        compose.onNodeWithText("CANCELAR").assertDoesNotExist()
        compose.onNodeWithText("ACEPTAR").performClick()

        assertEquals(listOf(SignInAction.DismissPasswordChanged), actions)
    }

    /** Lo escrito se ve en el campo, y con los dos campos escritos el botón se activa. */
    @Test
    fun `lo escrito se ve en el campo y activa el boton`() {
        showControlled()
        submitButton().assertIsNotEnabled()

        compose.onNodeWithTag(SignInTags.EMAIL).performTextInput("laser@email.com")
        compose.onNodeWithTag(SignInTags.PASSWORD).performTextInput("123")

        assertTrue(compose.onNodeWithText("laser@email.com").fetchSemanticsNode().config.contains(SemanticsProperties.EditableText))
        submitButton().assertIsEnabled()
    }
}
