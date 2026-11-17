package com.hitbosss.infra

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HitButton
import com.hitbosss.presentation.designsystem.components.HitButtonType
import com.hitbosss.presentation.designsystem.theme.HitbosssTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Prueba de humo de la infraestructura de capturas (Robolectric + Roborazzi) con el DS viejo:
 * idioma español en los qualifiers, modo noche, y diálogos en su propia ventana.
 * Se borra en F10 junto al DS viejo.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class ScreenshotInfraTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun hitButtonsLight() {
        var dark: Boolean? = null
        compose.setContent {
            dark = isSystemInDarkTheme()
            Buttons()
        }

        assertEquals(false, dark)
        compose.onNodeWithText("Continuar").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")
    fun hitButtonsDark() {
        var dark: Boolean? = null
        compose.setContent {
            dark = isSystemInDarkTheme()
            Buttons()
        }

        assertEquals(true, dark)
        compose.onNodeWithText("Continuar").assertIsDisplayed()
        compose.onRoot().captureRoboImage()
    }

    @Test
    fun alertDialog() {
        compose.setContent {
            HitbosssTheme {
                AlertDialog(
                    onDismissRequest = {},
                    title = { Text(stringResource(R.string.settings_logout_title)) },
                    text = { Text(stringResource(R.string.settings_logout_message)) },
                    confirmButton = {
                        TextButton(onClick = {}) { Text(stringResource(R.string.common_accept)) }
                    },
                    dismissButton = {
                        TextButton(onClick = {}) { Text(stringResource(R.string.common_cancel)) }
                    },
                )
            }
        }
        compose.mainClock.advanceTimeBy(DIALOG_OPEN_MS)
        compose.waitForIdle()

        compose.onNodeWithText("¿Quieres cerrar sesión?").assertIsDisplayed()
        captureScreenRoboImage()
    }

    @Composable
    private fun Buttons() {
        HitbosssTheme {
            Surface {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HitButton(text = stringResource(R.string.common_continue), onClick = {})
                    HitButton(
                        text = stringResource(R.string.common_cancel),
                        onClick = {},
                        type = HitButtonType.Tertiary,
                    )
                }
            }
        }
    }

    private companion object {
        const val DIALOG_OPEN_MS = 1_000L
    }
}
