package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.core.network.UiError
import com.hitbosss.presentation.designsystem.components.HbErrorAlert
import com.hitbosss.presentation.designsystem.components.HbErrorState
import com.hitbosss.presentation.designsystem.components.HbToastHost
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Los estados comunes de error (F2.3) en una pantalla de 390 × 844 sobre `bg/canvas`, para `/figma-check`:
 * - Sin conexión a pantalla completa con el texto de LOG-01.A: Login/Flujo 01, marco (1540, 264, 390, 844).
 * - Sin conexión con el texto del DS y Algo ha fallado con el del DS (el de RNK-01.6): el bloque, contra la hoja
 *   `Feedback/Empty State` (Sin conexión en (25, 748), Error en (407, 364), 358 de ancho).
 * - Algo ha fallado con el texto genérico de un [UiError] (sin dibujo).
 * - Toast sin conexión (con «Reintentar») en el host, abajo: LOG-02.B, Login/Flujo 02, Toast en (3596, 918, 358, 48).
 * - Alert de error (sin dibujo en pantalla; ficha Alert, tipo Error).
 * El oscuro se revisa contra los tokens (las pantallas solo están en claro, A23).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbUiErrorScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(content: @Composable () -> Unit) {
        compose.setContent {
            HbTheme { Box(Modifier.fillMaxSize().background(HbTheme.colors.bgCanvas)) { content() } }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun offlineScreenLight() = capture { HbErrorState(OFFLINE, onRetry = {}, message = FIRST_TIME_OFFLINE) }

    @Test @Config(qualifiers = DARK)
    fun offlineScreenDark() = capture { HbErrorState(OFFLINE, onRetry = {}, message = FIRST_TIME_OFFLINE) }

    @Test @Config(qualifiers = LIGHT)
    fun offlineDefaultLight() = capture { HbErrorState(OFFLINE, onRetry = {}) }

    @Test @Config(qualifiers = LIGHT)
    fun errorScreenLight() = capture { HbErrorState(FAILURE, onRetry = {}, message = RANKING_ERROR) }

    @Test @Config(qualifiers = DARK)
    fun errorScreenDark() = capture { HbErrorState(FAILURE, onRetry = {}, message = RANKING_ERROR) }

    @Test @Config(qualifiers = LIGHT)
    fun errorGenericLight() = capture { HbErrorState(FAILURE, onRetry = {}) }

    @Test @Config(qualifiers = LIGHT)
    fun offlineToastLight() = capture { ToastAtBottom() }

    @Test @Config(qualifiers = DARK)
    fun offlineToastDark() = capture { ToastAtBottom() }

    @Test @Config(qualifiers = LIGHT)
    fun alertsLight() = capture { Alerts() }

    @Test @Config(qualifiers = DARK)
    fun alertsDark() = capture { Alerts() }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}

private const val FIRST_TIME_OFFLINE = "Necesitamos internet para cargar el ranking la primera vez. Revisa tu conexión."
private const val RANKING_ERROR = "No hemos podido cargar el ranking. Inténtalo de nuevo en unos segundos."

private val OFFLINE = UiError(
    title = "Sin conexión",
    message = "No hay conexión. Comprueba tu internet e inténtalo de nuevo.",
    offline = true,
)
private val FAILURE = UiError(
    title = "Error inesperado",
    message = "Ha ocurrido un problema al procesar tu solicitud. Por favor, vuelve a intentarlo más tarde.",
)

/** El Toast de sin conexión con «Reintentar» en el host global, abajo (sin barra de pestañas debajo). */
@Composable
private fun ToastAtBottom() {
    val host = remember { SnackbarHostState() }
    val toasts = rememberHbErrorToasts(host)
    LaunchedEffect(Unit) { toasts.show(OFFLINE, onRetry = {}) }
    Box(Modifier.fillMaxSize()) { HbToastHost(host, Modifier.align(Alignment.BottomCenter)) }
}

@Composable
private fun Alerts() {
    Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
        HbErrorAlert(OFFLINE)
        HbErrorAlert(FAILURE, onClose = {})
    }
}
