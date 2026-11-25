package com.hitbosss.presentation.feature.settings

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.Gender
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.auth.UsernameStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Editar perfil pasiva: qué acción manda cada control, los textos de cada estado del nombre, las hojas y el diálogo. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp")
class EditProfileScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<EditProfileAction>()
    private val figma = editProfilePreviewState()

    private fun setScreen(state: EditProfileUiState) {
        compose.setContent { HbTheme { EditProfileScreen(state = state, onAction = { actions += it }) } }
    }

    private fun tapTag(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()

    @Test
    fun `cada control manda su accion`() {
        setScreen(figma)

        tapTag(EDIT_PROFILE_PHOTO_TAG)
        compose.onNodeWithContentDescription("Quitar TikTok").performScrollTo().performClick()
        tapTag(EDIT_PROFILE_ADD_SOCIAL_TAG)
        compose.onNodeWithText("Mujer", ignoreCase = true).performScrollTo().performClick()
        tapTag(EDIT_PROFILE_BIRTH_TAG)
        tapTag(EDIT_PROFILE_COUNTRY_TAG)
        tapTag(EDIT_PROFILE_SAVE_TAG)
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(
            listOf(
                EditProfileAction.OpenPhotoSheet,
                EditProfileAction.RemoveSocial(SocialPlatform.TikTok),
                EditProfileAction.OpenSocialSheet,
                EditProfileAction.GenderSelected(Gender.Female),
                EditProfileAction.OpenDatePicker,
                EditProfileAction.OpenCountrySheet,
                EditProfileAction.Save,
                EditProfileAction.Back,
            ),
            actions,
        )
    }

    @Test
    fun `escribir en el nombre y en una red manda el texto`() {
        setScreen(figma)
        compose.onNodeWithTag(EDIT_PROFILE_USERNAME_TAG).performTextInput("x")
        compose.onNodeWithTag(socialFieldTag(SocialPlatform.Instagram)).performScrollTo().performTextInput("y")

        assertTrue(actions.any { it is EditProfileAction.UsernameChanged })
        assertTrue(actions.any { it is EditProfileAction.SocialChanged && it.platform == SocialPlatform.Instagram })
    }

    @Test
    fun `datos del Figma, foto y estados del nombre`() {
        setScreen(figma)
        // Los campos de fecha y país los lee TalkBack desde la capa tocable: etiqueta y valor.
        compose.onNodeWithTag(EDIT_PROFILE_BIRTH_TAG).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "14/03/1999"))
        compose.onNodeWithTag(EDIT_PROFILE_COUNTRY_TAG).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "ES (España)"))
        compose.onNodeWithText("Añadir foto", ignoreCase = true).assertExists()
        compose.onNodeWithText("Es lo que verán los demás en tu perfil y en el ranking").assertExists()
    }

    @Test
    fun `nombre cogido y formato no valido salen como error`() {
        var state by androidx.compose.runtime.mutableStateOf(figma.copy(usernameStatus = UsernameStatus.Taken))
        compose.setContent { HbTheme { EditProfileScreen(state = state, onAction = {}) } }
        compose.onNodeWithText("Ese nombre de usuario ya existe").assertExists()

        state = figma.copy(usernameStatus = UsernameStatus.Invalid)
        compose.onNodeWithText("Usa de 3 a 16 letras o números. Puedes poner . o _ en medio, sin repetirlos.").assertExists()
    }

    @Test
    fun `hoja de redes marca las anadidas y elegir una la anade`() {
        setScreen(figma.copy(sheet = EditProfileSheet.Social))
        compose.onAllNodesWithText("YA AÑADIDA").assertCountEquals(2)
        compose.onNodeWithText("FACEBOOK").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        assertTrue(EditProfileAction.AddSocial(SocialPlatform.Facebook) in actions)
    }

    @Test
    fun `salir sin guardar confirma o cancela`() {
        setScreen(figma.copy(leaveDialog = true))
        compose.onNodeWithText("No guardar", ignoreCase = true).performClick()
        compose.onNodeWithText("Cancelar", ignoreCase = true).performClick()

        assertEquals(listOf(EditProfileAction.ConfirmLeave, EditProfileAction.DismissLeave), actions)
    }

    @Test
    fun `el atras del sistema solo se intercepta si hay algo que decidir`() {
        var dispatcher: OnBackPressedDispatcher? = null
        var state by mutableStateOf(figma)
        compose.setContent {
            dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            HbTheme { EditProfileScreen(state = state, onAction = { actions += it }) }
        }

        // Sin cambios: nadie intercepta, el sistema sale (atrás predictivo).
        compose.runOnIdle { assertFalse(dispatcher!!.hasEnabledCallbacks()) }

        state = figma.copy(form = figma.form.copy(username = "otro"))
        compose.runOnIdle { dispatcher!!.onBackPressed() }
        state = figma.copy(saving = true, form = figma.form.copy(username = "otro"))
        compose.runOnIdle { dispatcher!!.onBackPressed() }
        state = figma.copy(sheet = EditProfileSheet.Social)
        compose.runOnIdle { assertTrue(dispatcher!!.hasEnabledCallbacks()) }

        assertEquals(listOf(EditProfileAction.Back, EditProfileAction.Back), actions)
    }
}
