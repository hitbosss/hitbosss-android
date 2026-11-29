package com.hitbosss.presentation.feature.auth

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.HbToastVisuals
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.navigation.MainScaffold
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Recuperar contraseña (Login/Flujo 08, y264), 390 × 844 con los insets del Figma Android (barra de estado de 40 y zona
 * de gestos de 16), en claro y en oscuro, con los datos de ejemplo del Figma:
 * - «Confirma tu correo» vacío (LOG-08.2, x1030) y escrito con el foco (08.3, x1540);
 * - sin dibujo (B6): enviando (Button en carga), correo inválido, aviso «Revisa tu correo» y sin conexión (Toast en el
 *   shell).
 * «Crea una nueva contraseña» (08.8–08.10) no está en la app: solo llegaba por `hitbosss.app`, que no existe (F15.18).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RecoverPasswordScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** [content] con los insets del Figma; los diálogos (otra ventana) se capturan con la pantalla entera. */
    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(dialog: Boolean = false, before: () -> Unit = {}, content: @Composable () -> Unit) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent { HbTheme { HbWindow { content() } } }
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            val density = decor.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
                .build()
            ViewCompat.dispatchApplyWindowInsets(decor, insets)
        }
        compose.waitForIdle()
        before()
        if (dialog) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    private fun recover(state: RecoverPasswordUiState, dialog: Boolean = false) =
        capture(dialog) { RecoverPasswordScreen(state, onAction = {}) }

    /** 08.3: el correo escrito con el foco (borde de 2); el reloj se para para fijar el parpadeo del cursor. */
    private fun recoverFocused() = capture(
        before = {
            compose.onNodeWithTag(RecoverPasswordTags.EMAIL).performTextInput(EMAIL)
            compose.waitForIdle()
            compose.mainClock.autoAdvance = false
        },
    ) {
        var state by remember { mutableStateOf(RecoverPasswordUiState()) }
        RecoverPasswordScreen(state, onAction = {
            if (it is RecoverPasswordAction.EmailChanged) state = state.copy(email = it.value)
        })
    }

    /** Sin conexión al pedir el correo: el Toast de la app encima del botón, en el shell (como LOG-02.B). */
    private fun recoverOffline() = capture {
        val state = remember { SnackbarHostState() }
        val message = stringResource(R.string.err_offline_toast)
        val retry = stringResource(R.string.ds_empty_retry)
        LaunchedEffect(Unit) {
            state.showSnackbar(HbToastVisuals(HbToastType.Error, message, retry, duration = SnackbarDuration.Indefinite))
        }
        MainScaffold(
            selectedTab = null,
            onSelectTab = {},
            showUploadHit = false,
            onUploadHit = {},
            toastHostState = state,
        ) {
            RecoverPasswordScreen(RecoverPasswordUiState(email = EMAIL), onAction = {})
        }
    }

    // Confirma tu correo

    @Test @Config(qualifiers = LIGHT)
    fun emailEmptyLight() = recover(RecoverPasswordUiState())

    @Test @Config(qualifiers = DARK)
    fun emailEmptyDark() = recover(RecoverPasswordUiState())

    @Test @Config(qualifiers = LIGHT)
    fun emailFocusedLight() = recoverFocused()

    @Test @Config(qualifiers = DARK)
    fun emailFocusedDark() = recoverFocused()

    @Test @Config(qualifiers = LIGHT)
    fun emailSendingLight() = recover(RecoverPasswordUiState(email = EMAIL, sending = true))

    @Test @Config(qualifiers = DARK)
    fun emailSendingDark() = recover(RecoverPasswordUiState(email = EMAIL, sending = true))

    @Test @Config(qualifiers = LIGHT)
    fun emailInvalidLight() = recover(INVALID_EMAIL)

    @Test @Config(qualifiers = DARK)
    fun emailInvalidDark() = recover(INVALID_EMAIL)

    @Test @Config(qualifiers = LIGHT)
    fun emailSentLight() = recover(SENT, dialog = true)

    @Test @Config(qualifiers = DARK)
    fun emailSentDark() = recover(SENT, dialog = true)

    @Test @Config(qualifiers = LIGHT)
    fun emailOfflineLight() = recoverOffline()

    @Test @Config(qualifiers = DARK)
    fun emailOfflineDark() = recoverOffline()

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"

        const val EMAIL = "correodeprueba@gmail.com"

        val INVALID_EMAIL = RecoverPasswordUiState(email = "correodeprueba@gmail", invalidEmail = true)
        val SENT = RecoverPasswordUiState(email = EMAIL, sentTo = EMAIL)
    }
}
