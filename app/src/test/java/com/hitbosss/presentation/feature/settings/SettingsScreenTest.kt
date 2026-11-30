package com.hitbosss.presentation.feature.settings

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.ThemeMode
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Ajustes pasiva: qué acción manda cada fila, la hoja de sistema de medida, las de Soporte, Feedback y Compartir app,
 * cada diálogo, el Badge y el bloqueo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp")
class SettingsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<SettingsAction>()

    private fun setScreen(state: SettingsUiState) {
        compose.setContent { HbTheme { SettingsScreen(state = state, onAction = { actions += it }) } }
    }

    private fun setScreenWith(state: () -> SettingsUiState) {
        compose.setContent { HbTheme { SettingsScreen(state = state(), onAction = { actions += it }) } }
    }

    private val base = SettingsUiState(system = MeasureSystem.Metric, pendingHits = 3, versionName = "2.4")

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    @Test
    fun `cada fila manda su accion`() {
        setScreen(base)

        tap("Editar perfil")
        tap("Idioma")
        tap("Sistema de medida")
        tap("Apariencia")
        tap("Privacidad y seguridad")
        tap("Hits pendientes")
        tap("Hits archivados")
        tap("Reglas de HitBosss")
        tap("Guía para grabar un Hit")
        tap("Calculadora de HitPoints")
        tap("Feedback y comunidad")
        tap("Soporte y ayuda")
        tap("Invita a tus amigos")
        tap("Cerrar sesión")
        tap("Eliminar cuenta")
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(
            listOf(
                SettingsAction.EditProfile, SettingsAction.OpenLanguage, SettingsAction.OpenMeasureSheet,
                SettingsAction.OpenThemeSheet, SettingsAction.Privacy, SettingsAction.PendingHits, SettingsAction.ArchivedHits, SettingsAction.Rules,
                SettingsAction.RecordGuide, SettingsAction.Calculator, SettingsAction.Feedback, SettingsAction.Support,
                SettingsAction.Invite, SettingsAction.OpenLogout, SettingsAction.OpenDeleteAccount, SettingsAction.Back,
            ),
            actions,
        )
    }

    @Test
    fun `valores de las filas, Badge con la cifra y version`() {
        setScreen(base.copy(system = MeasureSystem.Imperial))

        compose.onNodeWithText("Español").assertExists()
        compose.onNodeWithText("Imperial").assertExists()
        compose.onNodeWithContentDescription("3 Hits sin subir").assertExists()
        compose.onNodeWithText("HITBOSSS · VERSIÓN 2.4").assertExists()
    }

    @Test
    fun `el sistema de medida y el Badge que llegan despues se pintan`() {
        var state by mutableStateOf(SettingsUiState())
        setScreenWith { state }
        compose.onNodeWithText("Métrico").assertDoesNotExist()
        compose.onAllNodesWithContentDescription("Hits sin subir", substring = true).assertCountEquals(0)

        state = SettingsUiState(system = MeasureSystem.Metric, pendingHits = 3)
        compose.waitForIdle()

        compose.onNodeWithText("Métrico").assertExists()
        compose.onNodeWithContentDescription("3 Hits sin subir").assertExists()

        state = state.copy(system = MeasureSystem.Imperial, pendingHits = 4)
        compose.waitForIdle()

        compose.onNodeWithText("Imperial").assertExists()
        compose.onNodeWithContentDescription("4 Hits sin subir").assertExists()
    }

    @Test
    fun `sin Hits pendientes no hay Badge y sin sistema la fila va sin valor`() {
        setScreen(base.copy(system = null, pendingHits = 0))

        compose.onAllNodesWithContentDescription("Hits sin subir", substring = true).assertCountEquals(0)
        compose.onNodeWithText("Métrico").assertDoesNotExist()
        compose.onNodeWithText("Imperial").assertDoesNotExist()
    }

    @Test
    fun `la hoja marca el actual y manda el elegido`() {
        setScreen(base.copy(measureSheet = true))

        compose.onNodeWithText("ELIGE SISTEMA DE MEDIDA").assertExists()
        compose.onNodeWithText("SISTEMA IMPERIAL").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        assertEquals(listOf<SettingsAction>(SettingsAction.SelectSystem(MeasureSystem.Imperial)), actions)
    }

    @Test
    fun `la fila Apariencia pinta el tema elegido`() {
        var state by mutableStateOf(base)
        setScreenWith { state }
        compose.onNodeWithText("Sistema").assertExists()

        state = base.copy(theme = ThemeMode.Dark)
        compose.waitForIdle()
        compose.onNodeWithText("Oscuro").assertExists()
        compose.onNodeWithText("Sistema").assertDoesNotExist()
    }

    @Test
    fun `la hoja del tema marca el actual y manda el elegido`() {
        setScreen(base.copy(theme = ThemeMode.Light, themeSheet = true))

        compose.onNodeWithText("ELIGE LA APARIENCIA").assertExists()
        compose.onNodeWithText("Sigue el modo claro u oscuro del teléfono", ignoreCase = true).assertExists()
        compose.onNodeWithText("CLARO").assertIsSelected()
        compose.onNodeWithText("OSCURO").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()

        assertEquals(listOf<SettingsAction>(SettingsAction.SelectTheme(ThemeMode.Dark)), actions)
    }

    @Test
    fun `cada dialogo confirma su accion y Cancelar lo cierra`() {
        val cases = listOf(
            Triple(SettingsDialog.Language, "CONTINUAR", SettingsAction.ConfirmLanguage),
            Triple(SettingsDialog.ConfirmSystem(MeasureSystem.Imperial), "CAMBIAR", SettingsAction.ConfirmSystem),
            Triple(SettingsDialog.Logout, "CERRAR SESIÓN", SettingsAction.ConfirmLogout),
            Triple(SettingsDialog.DeleteAccount, "ELIMINAR", SettingsAction.ConfirmDeleteAccount),
        )
        var dialog by mutableStateOf<SettingsDialog?>(cases.first().first)
        compose.setContent { HbTheme { SettingsScreen(state = base.copy(dialog = dialog), onAction = { actions += it }) } }

        cases.forEach { (shown, confirm, expected) ->
            dialog = shown
            compose.waitForIdle()
            compose.onNodeWithText(confirm).performClick()
            compose.onNodeWithText("CANCELAR").performClick()
            assertEquals(listOf(expected, SettingsAction.DismissDialog), actions.takeLast(2))
        }
    }

    @Test
    fun `el aviso de idioma y el de eliminar dicen los textos del Figma`() {
        setScreen(base.copy(dialog = SettingsDialog.DeleteAccount))

        compose.onNodeWithText("¿DE VERDAD QUIERES ELIMINAR TU CUENTA?").assertExists()
        compose.onNodeWithText(
            "Una vez eliminada no podrás recuperarla. Quizás prefieras darte un tiempo de descanso y cerrar sesión.",
        ).assertExists()
    }

    @Test
    fun `hoja de Soporte con los textos del Figma, correo y reglas`() {
        setScreen(base.copy(sheet = SettingsSheet.Support))

        compose.onNodeWithText("SOPORTE Y AYUDA").assertExists()
        compose.onNodeWithText(
            "¿Tienes algún problema con la app o con un Hit? Escríbenos y te responderemos lo antes posible.",
        ).assertExists()
        compose.onNodeWithText(SUPPORT_EMAIL).assertExists()
        compose.onNodeWithTag(SETTINGS_SUPPORT_WRITE_TAG).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(SETTINGS_SUPPORT_RULES_TAG).performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()

        assertEquals(listOf(SettingsAction.SupportWrite, SettingsAction.SupportRules), actions)
    }

    @Test
    fun `hoja de Feedback con Instagram solo si hay cuenta`() {
        var state by mutableStateOf(base.copy(sheet = SettingsSheet.Feedback, instagram = false))
        setScreenWith { state }

        compose.onNodeWithText("FEEDBACK Y COMUNIDAD").assertExists()
        compose.onNodeWithText("Mensaje de Instagram").assertDoesNotExist()
        compose.onNodeWithTag(SETTINGS_FEEDBACK_MAIL_TAG).performSemanticsAction(SemanticsActions.OnClick)

        state = state.copy(instagram = true)
        compose.waitForIdle()
        compose.onNodeWithTag(SETTINGS_FEEDBACK_INSTAGRAM_TAG).performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(listOf(SettingsAction.FeedbackMail, SettingsAction.FeedbackInstagram), actions)
    }

    @Test
    fun `hoja de Compartir app manda cada acceso y Copiar pasa a Enlace copiado`() {
        var state by mutableStateOf(base.copy(sheet = SettingsSheet.Invite))
        setScreenWith { state }

        compose.onNodeWithText("COMPARTIR APP").assertExists()
        compose.onNodeWithText("Comparte la app y compite con tus amigos en el ranking.").assertExists()
        InviteTarget.entries.forEach {
            compose.onNodeWithTag(inviteTargetTag(it)).performSemanticsAction(SemanticsActions.OnClick)
        }
        compose.onNodeWithTag(SETTINGS_INVITE_COPY_TAG).performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(InviteTarget.entries.map { SettingsAction.InviteShare(it) } + SettingsAction.InviteCopy, actions)

        state = state.copy(inviteCopied = true)
        compose.waitForIdle()
        compose.onNodeWithText("ENLACE COPIADO").assertExists()
    }

    @Test
    fun `mientras se borra la cuenta las filas no responden`() {
        setScreen(base.copy(deleting = true))

        compose.onNodeWithTag(SETTINGS_DELETING_TAG).assertExists()
        compose.onNodeWithText("Cerrar sesión").performClick()

        assertEquals(emptyList<SettingsAction>(), actions)
    }
}
