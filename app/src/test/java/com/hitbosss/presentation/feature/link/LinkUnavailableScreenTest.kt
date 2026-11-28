package com.hitbosss.presentation.feature.link

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.network.UiError
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.hit.HitDetailAction
import com.hitbosss.presentation.feature.hit.HitDetailPage
import com.hitbosss.presentation.feature.hit.HitDetailScreen
import com.hitbosss.presentation.feature.hit.HitDetailUiState
import com.hitbosss.presentation.feature.hit.HitDetailContent
import com.hitbosss.presentation.feature.profile.ProfileAction
import com.hitbosss.presentation.feature.profile.ProfileContent
import com.hitbosss.presentation.feature.profile.ProfileScreen
import com.hitbosss.presentation.feature.profile.ProfileUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * «Enlace no disponible» dentro de Perfil y Ver Hit (F15.7): textos del Figma (04.2, 04.7, 18.2), «Ir al ranking», la
 * flecha y el atrás del sistema llevan al ranking, y «Reintentar» vuelve a cargar. Desde la app, lo de siempre.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class LinkUnavailableScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val profileActions = mutableListOf<ProfileAction>()
    private val hitActions = mutableListOf<HitDetailAction>()

    private val offline = UiError("Sin conexión", "Sin red", offline = true)

    private fun profile(state: ProfileUiState) =
        compose.setContent { HbTheme { ProfileScreen(state = state, onAction = { profileActions += it }) } }

    private fun hit(state: HitDetailUiState) = compose.setContent {
        HbTheme { HitDetailScreen(state = state, onAction = { hitActions += it }, onBack = { error("atrás de Ver Hit") }) }
    }

    private fun linkedProfile(content: ProfileContent) =
        ProfileUiState(ownRoute = false, stacked = true, fromLink = true, content = content)

    private fun systemBack() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun `perfil no disponible, Ir al ranking, la flecha y el atras del sistema llevan al ranking`() {
        profile(linkedProfile(ProfileContent.NotFound))

        compose.onNodeWithText("Perfil", ignoreCase = true).assertExists()
        compose.onNodeWithText("Perfil no disponible", ignoreCase = true).assertExists()
        compose.onNodeWithText("No podemos mostrar este perfil. Comprueba el enlace o busca al competidor.").assertExists()
        compose.onNodeWithText("Este perfil ya no existe", ignoreCase = true).assertDoesNotExist()

        compose.onNodeWithText("Ir al ranking", ignoreCase = true).performClick()
        compose.onNodeWithContentDescription("Volver").performClick()
        systemBack()

        assertEquals(List(3) { ProfileAction.GoToRanking }, profileActions)
    }

    @Test
    fun `perfil sin conexion por enlace, Reintentar recarga`() {
        profile(linkedProfile(ProfileContent.Error(offline)))

        compose.onNodeWithText("Enlace", ignoreCase = true).assertExists()
        compose.onNodeWithText("Sin conexión", ignoreCase = true).assertExists()
        compose.onNodeWithText("No hemos podido abrir el enlace. Revisa tu internet.").assertExists()
        compose.onNodeWithText("Reintentar", ignoreCase = true).performClick()
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(listOf(ProfileAction.Retry, ProfileAction.GoToRanking), profileActions)
    }

    @Test
    fun `desde la app el perfil que no existe sigue con su estado y la flecha vuelve`() {
        profile(linkedProfile(ProfileContent.NotFound).copy(fromLink = false))

        compose.onNodeWithText("Este perfil ya no existe", ignoreCase = true).assertExists()
        compose.onNodeWithText("Perfil no disponible", ignoreCase = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(listOf(ProfileAction.Back), profileActions)
    }

    @Test
    fun `Hit no disponible por enlace, sin Dialog, e Ir al ranking`() {
        hit(HitDetailUiState(pages = listOf(HitDetailPage(812)), fromLink = true, linkUnavailable = true))

        compose.onNodeWithText("Hit", ignoreCase = true).assertExists()
        compose.onNodeWithText("Hit no disponible", ignoreCase = true).assertExists()
        compose.onNodeWithText("No podemos mostrar este Hit. Comprueba el enlace o descubre otros Hits en el ranking.").assertExists()

        compose.onNodeWithText("Ir al ranking", ignoreCase = true).performClick()
        compose.onNodeWithContentDescription("Volver").performClick()
        systemBack()

        assertEquals(List(3) { HitDetailAction.GoToRanking }, hitActions)
    }

    @Test
    fun `Hit sin conexion por enlace, Reintentar recarga`() {
        val page = HitDetailPage(812, HitDetailContent.Error(offline))
        hit(HitDetailUiState(pages = listOf(page), fromLink = true))

        compose.onNodeWithText("No hemos podido abrir el enlace. Revisa tu internet.").assertExists()
        compose.onNodeWithText("Reintentar", ignoreCase = true).performClick()

        assertEquals(listOf(HitDetailAction.Retry), hitActions)
    }
}
