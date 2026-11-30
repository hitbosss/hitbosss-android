package com.hitbosss.presentation.feature.settings

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.network.UiError
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Hits archivados pasiva (Ajustes · 09.2, 09.5): recuento y explicación (D1), qué manda tocar y mantener pulsada una
 * miniatura, el vacío, el error y la flecha.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class ArchivedHitsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<ArchivedHitsAction>()

    private fun show(state: ArchivedHitsUiState) =
        compose.setContent { HbTheme { ArchivedHitsScreen(state = state, onAction = { actions += it }) } }

    private val loaded = ArchivedHitsTestData.loaded

    /** La miniatura se lee de una vez: «Sentadilla, 215 KG, 28 jul 2026, Superado». */
    private fun thumbnail(start: String) = compose.onNodeWithContentDescription(start, substring = true)

    @Test
    fun `recuento del servidor, explicacion propia y la etiqueta de cada Hit`() {
        show(loaded.copy(total = 7))

        compose.onNodeWithText("7 Hits archivados").assertExists()
        compose.onNodeWithText("Solo tú los ves. Mientras estén archivados, no cuentan en el ranking.").assertExists()
        // D1: ninguno cuenta en el ranking (el API los da `beaten`): todos «Superado».
        thumbnail("Sentadilla, 215 KG").assertExists()
        compose.onAllNodesWithContentDescription("Superado", substring = true).assertCountEquals(6)
        compose.onAllNodesWithContentDescription("En ranking", substring = true).assertCountEquals(0)
    }

    @Test
    fun `un solo Hit archivado en singular`() {
        show(loaded.copy(hits = loaded.hits.take(1), total = 1))

        compose.onNodeWithText("1 Hit archivado").assertExists()
    }

    @Test
    fun `tocar abre Ver Hit, mantener pulsado abre el menu sobre la miniatura y la flecha vuelve`() {
        show(loaded)

        thumbnail("Sentadilla, 215 KG").performClick()
        thumbnail("Press de banca, 147,5 KG").performTouchInput { longClick() }
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(ArchivedHitsAction.OpenHit(812), actions[0])
        val menu = actions[1] as ArchivedHitsAction.OpenMenu
        assertEquals(806, menu.hit.hitId)
        assertNotNull(menu.anchor)
        assertEquals(ArchivedHitsAction.Back, actions[2])
    }

    @Test
    fun `sin Hits archivados ensena el vacio del Figma`() {
        show(ArchivedHitsUiState(loading = false))

        compose.onNodeWithText("NO TIENES HITS ARCHIVADOS").assertExists()
        compose.onNodeWithText("Cuando archives un Hit desde tu perfil, aparecerá aquí. Solo tú los verás.").assertExists()
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `si no carga, Reintentar lo pide de nuevo`() {
        show(ArchivedHitsUiState(loading = false, error = UiError("Sin conexión", "Revisa tu red", offline = true)))

        compose.onNodeWithText("REINTENTAR").performClick()

        assertEquals(listOf<ArchivedHitsAction>(ArchivedHitsAction.Retry), actions)
    }
}
