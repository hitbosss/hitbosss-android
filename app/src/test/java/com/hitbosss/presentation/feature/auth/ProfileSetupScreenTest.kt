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
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lo que hace cada toque en la ficha (LOG-06.1–06.4 y la hoja LOG-07.3 encima): escribir el nombre, «Continuar» solo con
 * el nombre libre (B45) y «Hecho» del teclado, el foco en el nombre al cerrar la bienvenida, la flecha y atrás del sistema,
 * el error del nombre para TalkBack y los botones de la hoja de términos.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class ProfileSetupScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val actions = mutableListOf<ProfileSetupAction>()

    private var state by mutableStateOf(ProfileSetupUiState())
    private var shown = false

    /** La pantalla con [newState] (la primera vez la monta; después cambia su estado). */
    private fun show(newState: ProfileSetupUiState) {
        state = newState
        if (!shown) {
            shown = true
            compose.setContent { HbTheme { HbWindow { ProfileSetupScreen(state, onAction = { actions += it }) } } }
        }
        compose.waitForIdle()
    }

    @Test
    fun `escribir manda cada cambio del nombre tal cual`() {
        show(ProfileSetupUiState())

        compose.onNodeWithTag(ProfileSetupTags.USERNAME).performTextInput("Marcos_82")

        assertEquals(ProfileSetupAction.UsernameChanged("Marcos_82"), actions.last())
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `un caracter rechazado no mueve el cursor`() {
        show(ProfileSetupUiState(username = "marcos"))
        val field = compose.onNodeWithTag(ProfileSetupTags.USERNAME)
        field.performTextInputSelection(TextRange(3))
        actions.clear()

        field.performTextInput(" ")

        assertTrue(actions.isEmpty())
        field.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(3)))
    }

    @Test
    fun `continuar solo con el nombre libre`() {
        listOf(
            UsernameStatus.Editing, UsernameStatus.Checking, UsernameStatus.Invalid,
            UsernameStatus.Taken, UsernameStatus.Failed,
        ).forEach { status ->
            show(ProfileSetupUiState(username = "marcos_82", status = status))
            compose.onNodeWithTag(ProfileSetupTags.CONTINUE).assertIsNotEnabled()
        }

        show(ProfileSetupUiState(username = "marcos_82", status = UsernameStatus.Available))
        compose.onNodeWithTag(ProfileSetupTags.CONTINUE).assertIsEnabled().performClick()

        assertEquals(ProfileSetupAction.Continue, actions.last())
    }

    @Test
    fun `hecho en el teclado con el nombre libre continua`() {
        show(ProfileSetupUiState(username = "marcos_82", status = UsernameStatus.Available))

        compose.onNodeWithTag(ProfileSetupTags.USERNAME).performImeAction()

        assertEquals(ProfileSetupAction.Continue, actions.last())
    }

    @Test
    fun `hecho en el teclado sin el nombre libre no continua`() {
        show(ProfileSetupUiState(username = "marcos_82", status = UsernameStatus.Taken))

        compose.onNodeWithTag(ProfileSetupTags.USERNAME).performImeAction()

        assertFalse(actions.contains(ProfileSetupAction.Continue))
    }

    /** LOG-06.1: «Completar mi ficha» cierra el modal y deja 06.2 con el foco en el nombre. */
    @Test
    fun `el boton de la bienvenida la cierra y el foco queda en el nombre`() {
        compose.setContent {
            HbTheme {
                HbWindow {
                    var state by remember { mutableStateOf(ProfileSetupUiState(welcome = true)) }
                    ProfileSetupScreen(state, onAction = { action ->
                        actions += action
                        if (action == ProfileSetupAction.WelcomeContinue) state = state.copy(welcome = false)
                    })
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("COMPLETAR MI FICHA").performClick()
        compose.waitForIdle()

        assertTrue(actions.contains(ProfileSetupAction.WelcomeContinue))
        compose.onNodeWithTag(ProfileSetupTags.USERNAME).assertIsFocused()
    }

    @Test
    fun `la flecha y atras del sistema piden salir`() {
        show(ProfileSetupUiState())

        compose.onNodeWithContentDescription("Volver").performClick()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

        assertEquals(listOf(ProfileSetupAction.Back, ProfileSetupAction.Back), actions)
    }

    @Test
    fun `el nombre cogido o con formato no valido se anuncia como error`() {
        show(ProfileSetupUiState(username = "marcos_82", status = UsernameStatus.Taken))
        compose.onNodeWithTag(ProfileSetupTags.USERNAME)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "Ese nombre de usuario ya existe"))

        show(ProfileSetupUiState(username = "ma", status = UsernameStatus.Invalid))
        compose.onNodeWithTag(ProfileSetupTags.USERNAME).assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.Error,
                "Usa de 3 a 16 letras o números. Puedes poner . o _ en medio, sin repetirlos.",
            ),
        )

        show(ProfileSetupUiState(username = "marcos_82", status = UsernameStatus.Available))
        compose.onNodeWithTag(ProfileSetupTags.USERNAME).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
        compose.onNodeWithText("Nombre disponible").assert(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
        )
    }

    /** LOG-07.3 sobre el nombre: sus casillas, «Continuar» y «Cerrar» van al ViewModel. */
    @Test
    fun `la hoja de terminos manda sus casillas, continuar y cerrar`() {
        show(ProfileSetupUiState(termsSheet = true, consent = TermsConsent(privacy = true, terms = true)))

        // La casilla (no el enlace de su etiqueta).
        compose.onNodeWithTag(ConsentTags.PRIVACY).performTouchInput { click(centerLeft + Offset(12.dp.toPx(), 0f)) }
        compose.waitForIdle()
        compose.onNodeWithText("CERRAR").performClick()
        compose.waitForIdle()

        assertTrue(actions.contains(ProfileSetupAction.PrivacyChanged(false)))
        assertTrue(actions.contains(ProfileSetupAction.TermsClose))
    }
}
