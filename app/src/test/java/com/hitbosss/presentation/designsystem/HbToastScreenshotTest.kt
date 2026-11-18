package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.components.HbNavigationBar
import com.hitbosss.presentation.designsystem.components.HbToastContent
import com.hitbosss.presentation.designsystem.components.HbToastHost
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.HbToastVisuals
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbToast` (Android) con la disposición de sus hojas, para `/figma-check`:
 * - `Feedback/Toast` (hoja de variantes, 408 × 464): Éxito, Error e Info de 358 × 48 en X 25, Y 25 + 146·i (entre medias,
 *   los de iOS, que no se construyen).
 * - `Feedback/Ficha · Toast`, sección 04: tarjetas Android · Light (X 80) y Android · Dark (X 812), Y 1991, 708 × 274, con
 *   los Toast en (25, 57 + 68·i). La ficha los dibuja de 56 (Preguntas 11): aquí miden 48 y van centrados en los suyos.
 * - El host sobre la barra de pestañas (pantalla de 390 × 844 con la barra de 80 + 16 de gestos), como el error de
 *   Metricas/Fisico/Flujo 01 (X 3070 Y 264 W 390 H 844; el Figma tiene 4 pestañas, B1).
 * - Sin dibujo: éxito sin acción, mensaje de tres líneas y letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbToastScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = WIDE_LIGHT)
    fun variantsLight() = capture(408, 464) { Variants() }

    @Test @Config(qualifiers = WIDE_DARK)
    fun variantsDark() = capture(408, 464) { Variants() }

    @Test @Config(qualifiers = WIDE_LIGHT)
    fun cardLight() = capture(708, 274) { Card("Android · Light") }

    @Test @Config(qualifiers = WIDE_DARK)
    fun cardDark() = capture(708, 274) { Card("Android · Dark") }

    @Test @Config(qualifiers = WIDE_LIGHT)
    fun undrawnLight() = capture(390, 260) { Undrawn() }

    @Test @Config(qualifiers = WIDE_DARK)
    fun undrawnDark() = capture(390, 260) { Undrawn() }

    @Test @Config(qualifiers = WIDE_LIGHT)
    fun largeFontLight() = capture(390, 300) {
        HbFontScale(2f) {
            Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
                HbToastContent(HbToastType.Error, "No se ha podido subir el vídeo", actionLabel = "Reintentar")
                HbToastContent(HbToastType.Success, "Registro actualizado")
            }
        }
    }

    @Test @Config(qualifiers = PHONE_LIGHT)
    fun hostAboveTabBarLight() = captureHost()

    @Test @Config(qualifiers = PHONE_DARK)
    fun hostAboveTabBarDark() = captureHost()

    /** Pantalla con la barra de pestañas y un error con «Reintentar» en el host del `Scaffold`. */
    private fun captureHost() {
        compose.setContent {
            HbTheme {
                val state = remember { SnackbarHostState() }
                LaunchedEffect(Unit) {
                    state.showSnackbar(
                        HbToastVisuals(
                            type = HbToastType.Error,
                            message = "No se ha podido guardar el peso",
                            actionLabel = "Reintentar",
                            // Sin plazo: que siga en pantalla al capturar.
                            duration = SnackbarDuration.Indefinite,
                        ),
                    )
                }
                Scaffold(
                    bottomBar = {
                        HbNavigationBar(
                            selected = HbMainTab.Progress,
                            onSelect = {},
                            windowInsets = WindowInsets(bottom = GESTURE_AREA),
                        )
                    },
                    snackbarHost = { HbToastHost(state, windowInsets = WindowInsets(bottom = GESTURE_AREA)) },
                    containerColor = HbTheme.colors.bgCanvas,
                    contentWindowInsets = WindowInsets(bottom = GESTURE_AREA),
                ) { padding ->
                    Box(Modifier.fillMaxSize().padding(padding))
                }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    private companion object {
        const val WIDE_LIGHT = "es-rES-w720dp-h844dp-xxhdpi"
        const val WIDE_DARK = "es-rES-w720dp-h844dp-night-xxhdpi"
        const val PHONE_LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val PHONE_DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
        val GESTURE_AREA = 16.dp
    }
}

private val TOAST_WIDTH = 358.dp

/** Los tres Toast de Android de la ficha, con sus textos e iconos. */
@Composable
private fun Example(index: Int) {
    val modifier = Modifier.width(TOAST_WIDTH)
    when (index) {
        0 -> HbToastContent(HbToastType.Success, "Hit publicado en el ranking", modifier, actionLabel = "Ver")
        1 -> HbToastContent(HbToastType.Error, "No se ha podido subir el vídeo", modifier, actionLabel = "Reintentar")
        else -> HbToastContent(
            type = HbToastType.Info,
            message = "Sin conexión. Guardaremos tus cambios",
            modifier = modifier,
            actionLabel = "OK",
            icon = HbIcons.WifiOff,
        )
    }
}

@Composable
private fun Variants() {
    repeat(3) { i -> At(25, 25 + 146 * i) { Example(i) } }
}

@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 274.dp, label)
        // Centrados en los de la ficha (56): 4 más abajo.
        repeat(3) { i -> At(25, 61 + 68 * i) { Example(i) } }
    }
}

@Composable
private fun Undrawn() {
    Column(Modifier.padding(HbSpacing.md), verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
        HbToastContent(HbToastType.Success, "Registro actualizado")
        HbToastContent(
            type = HbToastType.Error,
            message = "No se ha podido eliminar la cuenta. Inténtalo más tarde o escríbenos desde Soporte y ayuda",
            actionLabel = "Reintentar",
        )
        HbToastContent(HbToastType.Info, "Enlace copiado")
    }
}
