package com.hitbosss.presentation.feature.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.network.UiError
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Hits ocultos pasiva (SET-14.1): qué manda cada toque, los dos Dialog, el vacío, el error y el bloqueo en una acción. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HiddenHitsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<HiddenHitsAction>()

    private fun show(state: () -> HiddenHitsUiState) =
        compose.setContent { HbTheme { HiddenHitsScreen(state = state(), onAction = { actions += it }) } }

    private val loaded = HiddenHitsTestData.loaded

    @Test
    fun `la fila abre Ver Hit, Mostrar y la papelera piden su Dialog y la flecha vuelve`() {
        show { loaded }

        compose.onNodeWithText("180 KG").assertExists()
        compose.onNodeWithText("Peso muerto").assertExists()
        compose.onAllNodesWithTag(HIDDEN_ROW_TAG).onFirst().performClick()
        compose.onAllNodesWithTag(HIDDEN_SHOW_TAG).onFirst().performClick()
        compose.onAllNodesWithTag(HIDDEN_DELETE_TAG).onFirst().performClick()
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(
            listOf(
                HiddenHitsAction.OpenHit(790),
                HiddenHitsAction.AskRestore(790),
                HiddenHitsAction.AskDelete(790),
                HiddenHitsAction.Back,
            ),
            actions,
        )
    }

    @Test
    fun `cada Dialog confirma y Cancelar lo cierra`() {
        var state by mutableStateOf(loaded.copy(dialog = HiddenHitsDialog.Restore(790)))
        show { state }

        compose.onNodeWithText("RESTAURAR HIT").assertExists()
        compose.onNode(hasText("MOSTRAR") and hasAnyAncestor(isDialog())).performClick()
        state = loaded.copy(dialog = HiddenHitsDialog.Delete(790))
        compose.waitForIdle()
        compose.onNodeWithText("ELIMINAR HIT OCULTO").assertExists()
        compose.onNodeWithText("CANCELAR").performClick()

        assertEquals(listOf(HiddenHitsAction.Confirm, HiddenHitsAction.Dismiss), actions)
    }

    @Test
    fun `sin Hits ocultos enseña el vacio`() {
        show { HiddenHitsUiState(loading = false) }

        compose.onNodeWithText("NO TIENES HITS OCULTOS").assertExists()
    }

    @Test
    fun `si no carga, Reintentar lo pide de nuevo`() {
        show { HiddenHitsUiState(loading = false, error = UiError("Sin conexión", "Revisa tu red", offline = true)) }

        compose.onNodeWithText("REINTENTAR").performClick()

        assertEquals(listOf<HiddenHitsAction>(HiddenHitsAction.Retry), actions)
    }

    @Test
    fun `con una accion en camino los botones no responden`() {
        show { loaded.copy(busy = true) }

        compose.onAllNodesWithTag(HIDDEN_SHOW_TAG).onFirst().assertIsNotEnabled()
        compose.onAllNodesWithTag(HIDDEN_DELETE_TAG).onFirst().assertIsNotEnabled()
    }
}
