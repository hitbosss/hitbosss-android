package com.hitbosss.presentation.feature.auth

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.HbToastVisuals
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.feature.legal.LegalSheet
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lo que hace cada toque en Crear cuenta (LOG-05.2–05.5, LOG-07.2–07.4): escribir y salir de cada campo (validación en
 * vivo), el botón activo solo con el formulario válido (B45) y girando mientras se crea, cada error bajo su campo, la
 * lista de requisitos, las casillas y sus enlaces a los textos legales, Google, «Iniciar sesión», la flecha, «Hecho» del
 * teclado, dónde sale un Toast de la app y la hoja de términos.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class SignUpScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<SignUpAction>()

    private fun show(state: SignUpUiState) {
        compose.setContent { HbTheme { HbWindow { SignUpScreen(state, onAction = { actions += it }) } } }
        compose.waitForIdle()
    }

    /** La pantalla con su estado actualizado por lo escrito y las casillas (como hace el ViewModel). */
    private fun showControlled() {
        compose.setContent {
            HbTheme {
                HbWindow {
                    var state by remember { mutableStateOf(SignUpUiState()) }
                    SignUpScreen(state, onAction = { action ->
                        actions += action
                        state = when (action) {
                            is SignUpAction.EmailChanged -> state.copy(email = action.value)
                            is SignUpAction.PasswordChanged -> state.copy(password = action.value)
                            is SignUpAction.ConfirmationChanged -> state.copy(confirmation = action.value)
                            is SignUpAction.PrivacyChanged -> state.copy(consent = state.consent.copy(privacy = action.accepted))
                            is SignUpAction.TermsChanged -> state.copy(consent = state.consent.copy(terms = action.accepted))
                            else -> state
                        }
                    })
                }
            }
        }
        compose.waitForIdle()
    }

    /** El botón principal (la cabecera también dice «Crear cuenta», pero no es un botón). */
    private fun submitButton() =
        compose.onNode(hasText("CREAR CUENTA") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Role))

    /**
     * Toca la casilla [tag] (el cuadrado, a la izquierda de la fila). El centro de la fila cae en el enlace de la
     * etiqueta («Política de privacidad»), que abre el texto legal en vez de marcarla.
     */
    private fun tapBox(tag: String) {
        compose.onNodeWithTag(tag).performTouchInput { click(centerLeft + Offset(BOX_CENTER.toPx(), 0f)) }
        compose.waitForIdle()
    }

    /** Toca la palabra [word] dentro de la etiqueta de una casilla (un enlace de `LinkAnnotation`). */
    private fun tapInLabel(label: String, word: String) {
        val text = compose.onNodeWithText(label, useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        text.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
        val layout = layouts.first()
        val box = layout.getBoundingBox(layout.layoutInput.text.text.indexOf(word) + word.length / 2)
        text.performTouchInput { click(box.center) }
        compose.waitForIdle()
    }

    @Test
    fun `escribir y salir de cada campo envia lo escrito y que se ha salido`() {
        showControlled()

        compose.onNodeWithTag(SignUpTags.EMAIL).performTextInput("correonuevo@gmail.com")
        compose.onNodeWithTag(SignUpTags.PASSWORD).performTextInput("Contraseña12!")
        compose.onNodeWithTag(SignUpTags.CONFIRMATION).performTextInput("Contraseña12!")

        assertEquals(
            listOf(
                SignUpAction.EmailChanged("correonuevo@gmail.com"),
                SignUpAction.FieldLeft(SignUpField.Email),
                SignUpAction.PasswordChanged("Contraseña12!"),
                SignUpAction.FieldLeft(SignUpField.Password),
                SignUpAction.ConfirmationChanged("Contraseña12!"),
            ),
            actions,
        )
    }

    @Test
    fun `el boton se activa solo con todo relleno y las dos casillas marcadas`() {
        showControlled()
        submitButton().assertIsNotEnabled()

        compose.onNodeWithTag(SignUpTags.EMAIL).performTextInput("correonuevo@gmail.com")
        compose.onNodeWithTag(SignUpTags.PASSWORD).performTextInput("Contraseña12!")
        compose.onNodeWithTag(SignUpTags.CONFIRMATION).performTextInput("Contraseña12!")
        submitButton().assertIsNotEnabled()

        tapBox(ConsentTags.PRIVACY)
        submitButton().assertIsNotEnabled()
        tapBox(ConsentTags.TERMS)

        submitButton().assertIsEnabled().performClick()
        assertEquals(SignUpAction.Submit, actions.last())
    }

    @Test
    fun `hecho en el teclado de la confirmacion envia`() {
        show(SignUpUiState())

        compose.onNodeWithTag(SignUpTags.CONFIRMATION).performImeAction()

        assertEquals(listOf(SignUpAction.Submit), actions)
    }

    @Test
    fun `con teclado fisico siguiente en la contrasena va a la confirmacion y no al ojo`() {
        compose.assertNextMovesFocus(SignUpTags.PASSWORD, SignUpTags.CONFIRMATION) {
            HbTheme { HbWindow { SignUpScreen(SignUpUiState(), onAction = { actions += it }) } }
        }
    }

    @Test
    fun `con teclado fisico siguiente en el correo va a la contrasena`() {
        compose.assertNextMovesFocus(SignUpTags.EMAIL, SignUpTags.PASSWORD) {
            HbTheme { HbWindow { SignUpScreen(SignUpUiState(), onAction = { actions += it }) } }
        }
    }

    @Test
    fun `creando el boton gira y no envia otra vez`() {
        show(VALID.copy(submitting = true))

        submitButton().assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription)).performClick()

        assertEquals(emptyList<SignUpAction>(), actions)
    }

    @Test
    fun `sin forma de correo el error sale bajo el correo`() {
        show(SignUpUiState(email = "correodeprueba@gmail", emailChecked = true))

        compose.onNodeWithTag(SignUpTags.EMAIL)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "El correo no es válido"))
    }

    /** LOG-05.3 (hueco 7): sin decir si el correo ya tiene cuenta; hay que cambiarlo para seguir. */
    @Test
    fun `el correo que firebase no acepta sale bajo el correo y el boton queda deshabilitado`() {
        show(VALID.copy(emailRejected = true))

        compose.onNodeWithTag(SignUpTags.EMAIL).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Error, "No hemos podido usar este correo. Prueba con otro."),
        )
        submitButton().assertIsNotEnabled()
    }

    /** LOG-05.2: sin revisar, la ayuda gris; LOG-05.4: el error y la lista, cada requisito con su estado para TalkBack. */
    @Test
    fun `la contrasena lleva la ayuda gris`() {
        show(SignUpUiState())

        compose.onNodeWithText("Mínimo 8 caracteres, con mayúscula, número y carácter especial").assertExists()
        compose.onNodeWithText("Debe contener:").assertDoesNotExist()
    }

    @Test
    fun `sin cumplir las reglas salen el error y la lista de requisitos con su estado`() {
        show(SignUpUiState(password = "Contraseña12", passwordChecked = true))
        compose.onNodeWithTag(SignUpTags.PASSWORD).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Error, "La contraseña no cumple los requisitos."),
        )
        compose.onNodeWithText("Debe contener:").assertExists()
        compose.onNodeWithText("Al menos 8 caracteres")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Cumplido"))
        compose.onNodeWithText("Al menos un carácter especial")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Pendiente"))
    }

    @Test
    fun `que no coinciden sale bajo la confirmacion`() {
        show(SignUpUiState(password = "Contraseña12!", confirmation = "Contra", confirmationChecked = true))

        compose.onNodeWithTag(SignUpTags.CONFIRMATION)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Las contraseñas no coinciden"))
        compose.onNodeWithTag(SignUpTags.PASSWORD).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
    }

    @Test
    fun `las dos contrasenas llevan el ojo`() {
        show(VALID)

        assertEquals(2, compose.onAllNodesWithContentDescription("Mostrar contraseña").fetchSemanticsNodes().size)
    }

    /** Tocar la fila marca la casilla; tocar «Política de privacidad» o «Términos…» abre el texto sin marcarla. */
    @Test
    fun `las casillas se marcan y sus enlaces abren los textos legales`() {
        show(SignUpUiState())

        compose.onNodeWithTag(ConsentTags.PRIVACY).assertIsOff()
        tapBox(ConsentTags.PRIVACY)
        tapBox(ConsentTags.TERMS)
        tapInLabel("Acepto la Política de privacidad", "Política de privacidad")
        tapInLabel("Acepto los Términos y condiciones de uso", "Términos y condiciones de uso")

        assertEquals(
            listOf(
                SignUpAction.PrivacyChanged(true),
                SignUpAction.TermsChanged(true),
                SignUpAction.OpenLegal(LegalSheet.Privacy),
                SignUpAction.OpenLegal(LegalSheet.Terms),
            ),
            actions,
        )
    }

    @Test
    fun `google, iniciar sesion y la flecha piden lo suyo`() {
        show(SignUpUiState())

        compose.onNodeWithText("Registrarse con Google").performClick()
        compose.onNodeWithText("INICIAR SESIÓN").performClick()
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(listOf(SignUpAction.Google, SignUpAction.SignIn, SignUpAction.Back), actions)
    }

    /** Como en Iniciar sesión (LOG-02.B): en el shell, un Toast de la app sale 30 por encima de «Crear cuenta». */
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
                        SignUpScreen(SignUpUiState(), onAction = {})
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

    /** LOG-07.3/07.4: «Continuar» solo con las dos casillas (B45); «Cerrar» cierra sin aceptar. */
    @Test
    fun `la hoja de terminos activa continuar con las dos casillas y cerrar la cierra`() {
        var state by mutableStateOf(SignUpUiState(termsSheet = true))
        compose.setContent { HbTheme { HbWindow { SignUpScreen(state, onAction = { actions += it }) } } }
        compose.waitForIdle()

        compose.onNodeWithText("TÉRMINOS Y CONDICIONES").assertExists()
        compose.onNodeWithText(
            "Para continuar, acepta nuestra Política de privacidad y nuestros Términos y condiciones de uso.",
        ).assertExists()
        compose.onNodeWithText("CONTINUAR").assertIsNotEnabled()

        state = state.copy(consent = TermsConsent(privacy = true, terms = true))
        compose.waitForIdle()
        compose.onNodeWithText("CONTINUAR").assertIsEnabled().performClick()
        compose.onNodeWithText("CERRAR").performClick()
        compose.waitForIdle()

        assertEquals(listOf(SignUpAction.TermsContinue, SignUpAction.TermsClose), actions)
    }

    private companion object {
        /** Centro del cuadrado de la casilla (20 dp) desde el borde izquierdo de la fila. */
        val BOX_CENTER = 10.dp

        val VALID = SignUpUiState(
            email = "correonuevo@gmail.com",
            password = "Contraseña12!",
            confirmation = "Contraseña12!",
            consent = TermsConsent(privacy = true, terms = true),
        )
    }
}
