package com.hitbosss.presentation.feature.profile

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.network.UiError
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Mi ficha pasiva: qué acción manda cada toque (Compartir, Editar, Ajustes, KG/HP, pestañas, una red, Reintentar), que
 * «Mejores marcas» solo está en la mía y que el perfil de otro lleva volver en lugar de las acciones propias.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class ProfileScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<ProfileAction>()

    private fun show(state: ProfileUiState) {
        compose.setContent {
            HbTheme {
                CompositionLocalProvider(LocalHbToastHostState provides remember { SnackbarHostState() }) {
                    ProfileScreen(state = state, onAction = { actions += it })
                }
            }
        }
    }

    private val loaded = ProfileUiState(content = ProfileContent.Loaded(ProfileFixtures.data()))

    @Test
    fun `la cabecera de mi ficha comparte, edita y abre Ajustes`() {
        show(loaded)

        compose.onNodeWithContentDescription("Compartir perfil").performClick()
        compose.onNodeWithContentDescription("Editar perfil").performClick()
        compose.onNodeWithContentDescription("Ajustes").performClick()

        assertEquals(listOf(ProfileAction.Share, ProfileAction.EditProfile, ProfileAction.OpenSettings), actions)
    }

    @Test
    fun `el segmentado pide HP y KG y las pestañas cambian de sección`() {
        show(loaded)

        compose.onNodeWithText("HP").performClick()
        compose.onNodeWithText("KG").performClick()
        compose.onNodeWithText("HITS").performClick()
        compose.onNodeWithText("PROGRESO").performClick()

        assertEquals(
            listOf(
                ProfileAction.SelectStatsMode(ProfileStatsMode.HitPoints),
                ProfileAction.SelectStatsMode(ProfileStatsMode.Weight),
                ProfileAction.SelectTab(ProfileTab.Hits),
                ProfileAction.SelectTab(ProfileTab.Progress),
            ),
            actions,
        )
    }

    @Test
    fun `una red abre su enlace`() {
        show(loaded)

        compose.onNodeWithContentDescription("Abrir Instagram").performClick()

        assertEquals(listOf(ProfileAction.OpenSocial("https://instagram.com/marcos_vidal")), actions)
    }

    @Test
    fun `Mejores marcas solo sale en mi ficha y el perfil de otro lleva volver`() {
        show(loaded)
        compose.onNodeWithText("MEJORES MARCAS").assertExists()
        compose.onAllNodesWithContentDescription("Volver").assertCountEquals(0)
    }

    @Test
    fun `el perfil de otro lleva volver y no tiene acciones propias ni Mejores marcas`() {
        val other = ProfileUiState(
            ownRoute = false,
            content = ProfileContent.Loaded(ProfileFixtures.data(ProfileFixtures.user(isOwn = false), emptyMap())),
        )
        show(other)

        compose.onAllNodesWithText("MEJORES MARCAS").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Ajustes").assertCountEquals(0)
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(listOf(ProfileAction.Back), actions)
    }

    @Test
    fun `con error Reintentar vuelve a pedir y Ajustes sigue a mano`() {
        show(ProfileUiState(content = ProfileContent.Error(UiError("Algo ha fallado", "Inténtalo de nuevo."))))

        compose.onNodeWithText("REINTENTAR").performClick()
        compose.onNodeWithContentDescription("Ajustes").performClick()

        assertEquals(listOf(ProfileAction.Retry, ProfileAction.OpenSettings), actions)
    }
}
