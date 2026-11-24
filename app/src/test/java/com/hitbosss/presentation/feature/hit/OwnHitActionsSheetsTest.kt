package com.hitbosss.presentation.feature.hit

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Menú ⋯ de tu Hit y su Dialog (B5): «Ocultar»/«Mostrar» según la visibilidad, cada fila manda su acción (tras cerrar la
 * hoja) y el Dialog Destructive confirma o cancela.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class OwnHitActionsSheetsTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<OwnHitAction>()

    private fun show(state: OwnHitActionsUiState) {
        compose.setContent { HbTheme { OwnHitActionsSheets(state = state, onAction = { actions += it }) } }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    /** La hoja es otra ventana: se toca con la acción de la semántica (Robolectric no le inyecta toques). */
    private fun SemanticsNodeInteraction.tap() {
        performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    @Test
    fun `un Hit visible ofrece Ocultar y manda la accion al tocarla`() {
        show(OwnHitActionsUiState(menu = OwnHitTarget(812, hidden = false)))
        compose.onNodeWithText("Mostrar Hit").assertDoesNotExist()
        compose.onNodeWithText("Ocultar Hit").tap()
        assertEquals(listOf<OwnHitAction>(OwnHitAction.ToggleVisibility), actions)
    }

    @Test
    fun `un Hit oculto ofrece Mostrar`() {
        show(OwnHitActionsUiState(menu = OwnHitTarget(812, hidden = true)))
        compose.onNodeWithText("Ocultar Hit").assertDoesNotExist()
        compose.onNodeWithText("Mostrar Hit").assertExists()
    }

    @Test
    fun `Editar inicio manda su accion`() {
        show(OwnHitActionsUiState(menu = OwnHitTarget(812, hidden = false)))
        compose.onNodeWithTag(OWN_HIT_EDIT_TAG).tap()
        assertEquals(listOf<OwnHitAction>(OwnHitAction.EditStart), actions)
    }

    @Test
    fun `Eliminar pide confirmacion`() {
        show(OwnHitActionsUiState(menu = OwnHitTarget(812, hidden = false)))
        compose.onNodeWithTag(OWN_HIT_DELETE_TAG).tap()
        assertEquals(listOf<OwnHitAction>(OwnHitAction.AskDelete), actions)
    }

    @Test
    fun `el Dialog confirma con Eliminar y cancela con Cancelar`() {
        show(OwnHitActionsUiState(confirmDelete = OwnHitTarget(812, hidden = false)))
        compose.onNodeWithText("¿ELIMINAR ESTE HIT?").assertExists()
        compose.onNodeWithText("ELIMINAR").tap()
        compose.onNodeWithText("CANCELAR").tap()
        assertEquals(listOf(OwnHitAction.ConfirmDelete, OwnHitAction.DismissDelete), actions)
    }
}
