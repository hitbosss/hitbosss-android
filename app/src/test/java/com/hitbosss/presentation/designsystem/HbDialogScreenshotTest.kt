package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbDialog` abierto en su ventana (`captureScreenRoboImage`), sobre una pantalla vacía, para `/figma-check` de la
 * tarjeta (centrada: Default en X 32 Y 336, Destructive en X 32 Y 314):
 * - Claro contra `Feedback/Dialog` (tarjetas Android en X 24, Y 24 y Y 212, sobre el velo) y la pantalla de Ajustes/
 *   Flujo 12 «Cerrar sesión» (X 1030 Y 264 W 390 H 844, tarjeta en Y 336).
 * - Oscuro contra `Feedback/Ficha · Dialog`, sección 04, tarjeta Android · Dark (diálogos en X 837, Y 2367 y Y 2551).
 * - Sin dibujo: un solo botón (Preguntas 16), letra al 200 % (`@Config(fontScale)`: el ejemplo cabe; un mensaje largo
 *   se desplaza y los botones se quedan) y pantalla ancha (como mucho 360).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbDialogScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(content: @Composable () -> Unit) {
        compose.setContent {
            HbTheme { Box(Modifier.fillMaxSize().background(HbTheme.colors.bgCanvas)) }
            HbTheme { content() }
        }
        compose.waitForIdle()
        captureScreenRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun defaultLight() = capture { Example(HbDialogType.Default) }

    @Test @Config(qualifiers = DARK)
    fun defaultDark() = capture { Example(HbDialogType.Default) }

    @Test @Config(qualifiers = LIGHT)
    fun destructiveLight() = capture { Example(HbDialogType.Destructive) }

    @Test @Config(qualifiers = DARK)
    fun destructiveDark() = capture { Example(HbDialogType.Destructive) }

    @Test @Config(qualifiers = LIGHT)
    fun logoutLight() = capture { Example(HbDialogType.Default, confirmText = "Cerrar sesión") }

    @Test @Config(qualifiers = LIGHT)
    fun singleButtonLight() = capture {
        HbDialog(
            type = HbDialogType.Default,
            title = "Hit enviado",
            message = "Lo revisaremos y te avisaremos cuando esté en el ranking.",
            confirmText = "Entendido",
            onConfirm = {},
            onDismissRequest = {},
            dismissText = null,
        )
    }

    // La ventana del diálogo toma la letra de la configuración: `HbFontScale` no llega a ella.
    @Test @Config(qualifiers = LIGHT, fontScale = 2f)
    fun largeFontLight() = capture {
        HbDialog(
            type = HbDialogType.Destructive,
            title = "¿De verdad quieres eliminar tu cuenta?",
            message = LONG_MESSAGE,
            confirmText = "Eliminar",
            onConfirm = {},
            onDismissRequest = {},
        )
    }

    // El ejemplo de la ficha al 200 %: cabe sin desplazarse.
    @Test @Config(qualifiers = LIGHT, fontScale = 2f)
    fun largeFontShortLight() = capture { Example(HbDialogType.Default) }

    @Test @Config(qualifiers = TABLET)
    fun wideScreenLight() = capture { Example(HbDialogType.Default) }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
        const val TABLET = "es-rES-w800dp-h1280dp-xhdpi"
    }
}

/** Mensaje largo de eliminar la cuenta (no es el del Figma): con letra grande no cabe y se desplaza. */
private const val LONG_MESSAGE = "Se borrarán tu perfil, tus Hits y tu posición en el ranking. Esta acción no se " +
    "puede deshacer. Si solo quieres descansar, puedes cerrar sesión y volver cuando quieras: tus marcas seguirán " +
    "aquí esperándote. Si sigues adelante, perderás también el historial de progreso, las fotos de tus registros y " +
    "los objetivos que hayas marcado."

/** El diálogo de la ficha: «¿Quieres cerrar sesión?» con «Confirmar» (Default) o «Eliminar» (Destructive). */
@Composable
private fun Example(type: HbDialogType, confirmText: String? = null) {
    HbDialog(
        type = type,
        title = "¿Quieres cerrar sesión?",
        message = "Si mantienes tu sesión iniciada, podrás consultar el ranking más rápido.",
        confirmText = confirmText ?: if (type == HbDialogType.Destructive) "Eliminar" else "Confirmar",
        onConfirm = {},
        onDismissRequest = {},
    )
}
