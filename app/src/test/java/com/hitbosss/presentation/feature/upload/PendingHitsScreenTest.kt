package com.hitbosss.presentation.feature.upload

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Hits pendientes pasiva: qué acción manda cada toque (fila, «Subir», papelera, Dialog, visor) y el vacío. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp")
class PendingHitsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<PendingHitsAction>()
    private var backs = 0

    private fun setScreen(state: PendingHitsUiState, video: BlankHitVideo = BlankHitVideo()) {
        compose.setContent {
            HbTheme {
                PendingHitsScreen(state = state, onAction = { actions += it }, onBack = { backs++ }, video = { _, _ -> video })
            }
        }
    }

    private val list = PendingHitsUiState(loading = false, hits = figmaPendingHits())

    @Test
    fun `fila, Subir y papelera mandan su accion con su Hit`() {
        setScreen(list)

        compose.onNodeWithText("3 Hits sin subir").assertExists()
        compose.onAllNodesWithTag(PENDING_ROW_TAG).assertCountEquals(3)
        compose.onAllNodesWithTag(PENDING_ROW_TAG)[1].performClick()
        compose.onAllNodesWithTag(PENDING_UPLOAD_TAG)[0].performClick()
        compose.onAllNodesWithTag(PENDING_DELETE_TAG)[2].performClick()
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(
            listOf(PendingHitsAction.Play("b"), PendingHitsAction.Upload("a"), PendingHitsAction.AskDelete("c")),
            actions,
        )
        assertEquals(1, backs)
    }

    @Test
    fun `el Dialog confirma o cancela el borrado`() {
        setScreen(list.copy(confirmDelete = "a"))

        compose.onNodeWithText("¿BORRAR ESTE HIT?").assertExists()
        compose.onNodeWithText("BORRAR").performClick()
        compose.onNodeWithText("CANCELAR").performClick()

        assertEquals(listOf(PendingHitsAction.ConfirmDelete, PendingHitsAction.DismissDelete), actions)
    }

    @Test
    fun `el visor reproduce al tocar y se cierra con la X`() {
        val video = BlankHitVideo()
        setScreen(list.copy(playing = list.hits.first()), video)

        compose.onNodeWithContentDescription("Reproducir").performClick()
        assertEquals(1, video.toggles)
        compose.onNodeWithContentDescription("Cerrar").performClick()

        assertEquals(listOf<PendingHitsAction>(PendingHitsAction.ClosePlayer), actions)
    }

    @Test
    fun `sin Hits sale el estado vacio`() {
        setScreen(PendingHitsUiState(loading = false))

        compose.onNodeWithText("NO TIENES HITS PENDIENTES").assertExists()
        compose.onNodeWithTag(PENDING_ROW_TAG).assertDoesNotExist()
    }
}
