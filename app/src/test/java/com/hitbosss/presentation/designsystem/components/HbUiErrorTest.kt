package com.hitbosss.presentation.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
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

/**
 * Pintar un [UiError] (F2.3): a pantalla completa ([HbErrorState]) elige «Sin conexión» o «Algo ha fallado» por el
 * propio error y su texto; como Toast ([HbErrorToasts]) usa el texto del Figma sin conexión y «Reintentar» solo si hay
 * con qué reintentar.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbUiErrorTest {

    @get:Rule
    val compose = createComposeRule()

    private var retries = 0

    private val offline = UiError("Sin conexión", "No hay conexión. Comprueba tu internet e inténtalo de nuevo.", offline = true)
    private val failure = UiError("Error inesperado", "Ha ocurrido un problema al procesar tu solicitud.")

    private fun text(value: String) = compose.onNodeWithText(value, ignoreCase = true)

    private fun showState(error: UiError, message: String? = null) {
        compose.setContent { HbTheme { HbErrorState(error, onRetry = { retries++ }, message = message) } }
    }

    private fun showToast(error: UiError, retry: Boolean, message: String? = null) {
        compose.setContent {
            HbTheme {
                val host = remember { SnackbarHostState() }
                val toasts = rememberHbErrorToasts(host)
                Box(Modifier.fillMaxSize()) { HbToastHost(host, Modifier.align(Alignment.BottomCenter)) }
                LaunchedEffect(Unit) {
                    toasts.show(error, onRetry = if (retry) ({ retries++ }) else null, message = message)
                }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `sin conexion a pantalla completa lleva los textos del DS y Reintentar`() {
        showState(offline)

        text("Sin conexión").assertExists()
        text("Revisa tu conexión a internet. Te mostraremos los datos en cuanto vuelvas.").assertExists()
        text("Reintentar").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `sin conexion a pantalla completa con el texto de la pantalla`() {
        showState(offline, message = "Necesitamos internet para cargar el ranking la primera vez. Revisa tu conexión.")

        text("Sin conexión").assertExists()
        text("Necesitamos internet para cargar el ranking la primera vez. Revisa tu conexión.").assertExists()
    }

    @Test
    fun `otro error a pantalla completa es Algo ha fallado con el texto del error o el de la pantalla`() {
        showState(failure)

        text("Algo ha fallado").assertExists()
        text("Ha ocurrido un problema al procesar tu solicitud.").assertExists()
        text("Reintentar").performClick()
        assertEquals(1, retries)
    }

    @Test
    fun `otro error a pantalla completa con el texto de la pantalla`() {
        showState(failure, message = "No hemos podido cargar el ranking. Inténtalo de nuevo en unos segundos.")

        text("No hemos podido cargar el ranking. Inténtalo de nuevo en unos segundos.").assertExists()
        text("Ha ocurrido un problema al procesar tu solicitud.").assertDoesNotExist()
    }

    @Test
    fun `el Toast sin conexion lleva el texto del Figma y Reintentar reintenta`() {
        showToast(offline, retry = true, message = "No se ha podido guardar el peso")

        text("Sin conexión. Revisa tu red e inténtalo de nuevo").assertExists()
        text("Reintentar").performClick()
        compose.waitForIdle()

        assertEquals(1, retries)
        text("Sin conexión. Revisa tu red e inténtalo de nuevo").assertDoesNotExist()
    }

    @Test
    fun `el Toast de otro error lleva el texto de la pantalla o el del error`() {
        showToast(failure, retry = true, message = "No se ha podido guardar el peso")
        text("No se ha podido guardar el peso").assertExists()
    }

    @Test
    fun `sin reintento el Toast no tiene accion`() {
        showToast(failure, retry = false)

        text("Ha ocurrido un problema al procesar tu solicitud.").assertExists()
        text("Reintentar").assertDoesNotExist()
    }
}
