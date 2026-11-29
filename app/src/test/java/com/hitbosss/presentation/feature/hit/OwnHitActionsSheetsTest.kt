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
 * «Menú · Hit» y su Dialog (Perfil · Flujos 11–13): Editar inicio · Archivar · Eliminar en un Hit del perfil, Mostrar
 * en el perfil · Eliminar en uno archivado; cada opción manda su acción; el Dialog Destructive lleva el ejercicio y el
 * peso (y la frase del ranking si es el que cuenta) y confirma o cancela (dónde va el menú: `HbFloatingMenuTest`).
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

    /** El menú y el Dialog son otra ventana: se tocan con la acción de la semántica (Robolectric no les inyecta toques). */
    private fun SemanticsNodeInteraction.tap() {
        performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    @Test
    fun `un Hit del perfil ofrece Editar inicio, Archivar y Eliminar`() {
        show(OwnHitActionsUiState(menu = ownTarget(hidden = false)))
        compose.onNodeWithText("Editar inicio").assertExists()
        compose.onNodeWithText("Eliminar").assertExists()
        compose.onNodeWithText("Mostrar en el perfil").assertDoesNotExist()
        compose.onNodeWithText("Archivar").tap()
        assertEquals(listOf<OwnHitAction>(OwnHitAction.ToggleVisibility), actions)
    }

    @Test
    fun `un Hit archivado ofrece Mostrar en el perfil y Eliminar`() {
        show(OwnHitActionsUiState(menu = ownTarget(hidden = true)))
        compose.onNodeWithText("Archivar").assertDoesNotExist()
        compose.onNodeWithText("Editar inicio").assertDoesNotExist()
        compose.onNodeWithText("Eliminar").assertExists()
        compose.onNodeWithText("Mostrar en el perfil").tap()
        assertEquals(listOf<OwnHitAction>(OwnHitAction.ToggleVisibility), actions)
    }

    @Test
    fun `Editar inicio manda su accion`() {
        show(OwnHitActionsUiState(menu = ownTarget()))
        compose.onNodeWithTag(OWN_HIT_EDIT_TAG).tap()
        assertEquals(listOf<OwnHitAction>(OwnHitAction.EditStart), actions)
    }

    @Test
    fun `Eliminar pide confirmacion`() {
        show(OwnHitActionsUiState(menu = ownTarget()))
        compose.onNodeWithTag(OWN_HIT_DELETE_TAG).tap()
        assertEquals(listOf<OwnHitAction>(OwnHitAction.AskDelete), actions)
    }

    @Test
    fun `el Dialog dice el ejercicio y el peso, confirma con Eliminar y cancela con Cancelar`() {
        show(OwnHitActionsUiState(confirmDelete = ownTarget(ranked = false)))
        compose.onNodeWithText("¿ELIMINAR ESTE HIT?").assertExists()
        compose.onNodeWithText(
            "Se borrará el vídeo de tu Sentadilla de 205\u00A0kg y dejará de contar en tus métricas. No se puede deshacer.",
        ).assertExists()
        compose.onNodeWithText("ELIMINAR").tap()
        compose.onNodeWithText("CANCELAR").tap()
        assertEquals(listOf(OwnHitAction.ConfirmDelete, OwnHitAction.DismissDelete), actions)
    }

    @Test
    fun `si es el Hit que cuenta en el ranking el Dialog lo avisa`() {
        show(OwnHitActionsUiState(confirmDelete = ownTarget(ranked = true)))
        compose.onNodeWithText("Saldrás del ranking de Sentadilla o contará tu siguiente mejor Hit.", substring = true)
            .assertExists()
    }
}
