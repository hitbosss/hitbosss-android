package com.hitbosss.presentation.feature.ranking

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.RankingWindow
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Interacción del Ranking (pantalla pasiva): «Ver» pide tu puesto; la petición de scroll lleva la lista a tu fila y avisa
 * al terminar; el scroll avisa de las filas visibles (para pedir páginas); los chips piden su hoja.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class RankingScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<RankingAction>()

    private fun row(position: Int) = RankingRow(
        position = position,
        user = UserRef("u$position", "USER_$position", null, "ES"),
        total = Weight(300.0 - position, WeightUnit.Kg),
        hitPoints = 100.0,
        levelWeight = null,
        levelHitPoints = null,
        hitId = position,
        hits = emptyList(),
    )

    private fun window(me: Int? = 40) = (1..50).map(::row).let { rows ->
        RankingWindow(rows, start = 0, end = 50, total = 130, limit = 50, me = me?.let(::row))
    }

    @Test
    fun `ver de tu posicion pide ir a tu fila`() {
        compose.setContent {
            HbTheme { RankingScreen(RankingUiState(content = RankingContent.Rows(window())), onAction = { actions += it }) }
        }

        compose.onNodeWithContentDescription(SEE).performClick()

        assertTrue(RankingAction.SeeMyPosition in actions)
    }

    @Test
    fun `la peticion de scroll lleva la lista a tu fila y avisa`() {
        // Tu fila en la lista (la tarjeta «Tu posición» también dice «USER_40», pero no «Puesto 40»).
        val myRow = hasContentDescription("Puesto 40, tú, USER_40", substring = true)
        var state by mutableStateOf(RankingUiState(content = RankingContent.Rows(window())))
        compose.setContent {
            HbTheme {
                RankingScreen(state, onAction = { action ->
                    actions += action
                    if (action == RankingAction.ScrollHandled) state = state.copy(scrollRequest = null)
                })
            }
        }
        compose.onNode(myRow).assertDoesNotExist()

        state = state.copy(scrollRequest = RankingScrollRequest(index = 39, animate = true))
        compose.waitForIdle()

        compose.onNode(myRow).assertIsDisplayed()
        assertTrue(RankingAction.ScrollHandled in actions)
    }

    @Test
    fun `al bajar avisa de las filas visibles`() {
        compose.setContent {
            HbTheme { RankingScreen(RankingUiState(content = RankingContent.Rows(window())), onAction = { actions += it }) }
        }

        compose.onNodeWithTag(RANKING_LIST_TAG).performScrollToIndex(45)
        compose.waitForIdle()

        val last = actions.filterIsInstance<RankingAction.ListScrolled>().last()
        assertTrue(last.lastVisibleIndex >= 45)
    }

    @Test
    fun `sin me no hay tu posicion y el chip abre su hoja`() {
        compose.setContent {
            HbTheme {
                RankingScreen(RankingUiState(content = RankingContent.Rows(window(me = null))), onAction = { actions += it })
            }
        }

        compose.onNodeWithContentDescription(SEE).assertDoesNotExist()
        compose.onNodeWithText("GÉNERO").performClick()

        assertEquals(RankingAction.OpenFilter(RankingFilterChip.Gender), actions.last())
    }

    private companion object {
        /** «Ver» de Tu posición (su lectura de TalkBack). */
        const val SEE = "Ver tu puesto en la lista"
    }
}
