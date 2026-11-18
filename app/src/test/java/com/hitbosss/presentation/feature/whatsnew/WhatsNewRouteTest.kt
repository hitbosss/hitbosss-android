package com.hitbosss.presentation.feature.whatsnew

import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.deeplink.DeepLinkBus
import com.hitbosss.domain.model.WhatsNew
import com.hitbosss.domain.repository.WhatsNewRepository
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/**
 * El aviso sobre el Ranking (LOG-09.1): solo con el Ranking en primer plano (`RESUMED`), con los textos del Figma y un
 * solo botón; «Aceptar», atrás y tocar fuera lo cierran y cuentan como visto; si se va sin cerrarlo, no cuenta.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class WhatsNewRouteTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private class FakeWhatsNew(private var pending: WhatsNew?) : WhatsNewRepository {
        var markedSeen = 0
        override fun recordInstall() = Unit
        override fun pending(): WhatsNew? = pending
        override fun markSeen() {
            markedSeen++
            pending = null
        }
    }

    /** La entrada del Ranking en la pila, con su ciclo de vida a mano. */
    private class RankingEntry : LifecycleOwner {
        val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
    }

    private val repository = FakeWhatsNew(WhatsNew.Progress)
    private val entry = RankingEntry()

    private fun moveTo(state: Lifecycle.State) {
        compose.runOnUiThread { entry.registry.currentState = state }
        compose.waitForIdle()
    }

    private fun show(state: Lifecycle.State = Lifecycle.State.RESUMED) {
        moveTo(state)
        val viewModel = WhatsNewViewModel(repository, DeepLinkBus())
        compose.setContent { HbTheme { WhatsNewRoute(entry, viewModel) } }
        compose.waitForIdle()
    }

    @Test
    fun `con el Ranking en primer plano sale el aviso y Aceptar lo cierra y lo marca visto`() {
        show()

        compose.onNodeWithText("DESCUBRE «PROGRESO»").assertExists()
        compose.onNodeWithText("Mide cómo mejoras en cada ejercicio, semana a semana.").assertExists()
        compose.onNodeWithText("CANCELAR").assertDoesNotExist()
        compose.onNodeWithText("ACEPTAR").performClick()
        compose.waitForIdle()

        assertEquals(1, repository.markedSeen)
        compose.onNodeWithText("DESCUBRE «PROGRESO»").assertDoesNotExist()
    }

    @Test
    fun `espera a que el Ranking este en primer plano y se quita sin contar como visto si deja de estarlo`() {
        show(Lifecycle.State.STARTED) // el splash aún se va, o hay una pantalla o un diálogo del sistema delante
        compose.onNodeWithText("DESCUBRE «PROGRESO»").assertDoesNotExist()

        moveTo(Lifecycle.State.RESUMED)
        compose.onNodeWithText("DESCUBRE «PROGRESO»").assertExists()

        moveTo(Lifecycle.State.CREATED) // otra pantalla encima (un enlace)
        compose.onNodeWithText("DESCUBRE «PROGRESO»").assertDoesNotExist()
        assertEquals(0, repository.markedSeen)

        moveTo(Lifecycle.State.RESUMED)
        compose.onNodeWithText("DESCUBRE «PROGRESO»").assertExists()
    }

    @Test
    fun `atras lo cierra y cuenta como visto`() {
        show()

        compose.runOnUiThread { (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()

        assertEquals(1, repository.markedSeen)
        compose.onNodeWithText("DESCUBRE «PROGRESO»").assertDoesNotExist()
    }

    @Test
    fun `tocar fuera lo cierra y cuenta como visto`() {
        show()

        compose.onNode(isDialog()).performTouchInput { click(Offset(30f, 30f)) }
        compose.waitForIdle()

        assertEquals(1, repository.markedSeen)
    }
}
