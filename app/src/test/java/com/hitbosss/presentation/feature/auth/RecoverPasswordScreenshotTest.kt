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
 * - «Crea una nueva contraseña» vacía (08.8, x4090) y escrita con el foco en la confirmación (08.9, x4600), con la
 *   cuenta del enlace bajo el texto (sin dibujo, provisional) y un correo largo; el ojo de las contraseñas (sin dibujo);
 * - sin dibujo (B6): enviando (Button en carga), correo inválido, aviso «Revisa tu correo», sin conexión (Toast en el
 *   shell), comprobando el enlace al abrir (Button en carga y el hueco de la cuenta guardado), las dos contraseñas con
 *   error, el aviso de enlace caducado y el de contraseña cambiada con la sesión de otra cuenta.
 * «Contraseña cambiada» (08.10) es de Iniciar sesión: [SignInScreenshotTest].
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

    private fun newPassword(state: NewPasswordUiState, dialog: Boolean = false) =
        capture(dialog) { NewPasswordScreen(state, onAction = {}) }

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

    /** 08.9: las dos escritas (12 puntos) y el foco en la confirmación. */
    private fun newPasswordFocused() = capture(
        before = {
            compose.onNodeWithTag(RecoverPasswordTags.NEW_PASSWORD).performTextInput(PASSWORD)
            compose.onNodeWithTag(RecoverPasswordTags.CONFIRMATION).performTextInput(PASSWORD)
            compose.waitForIdle()
            compose.mainClock.autoAdvance = false
        },
    ) {
        var state by remember { mutableStateOf(NewPasswordUiState(accountEmail = EMAIL)) }
        NewPasswordScreen(state, onAction = { action ->
            state = when (action) {
                is NewPasswordAction.PasswordChanged -> state.copy(password = action.value)
                is NewPasswordAction.ConfirmationChanged -> state.copy(confirmation = action.value)
                else -> state
            }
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

    // Crea una nueva contraseña

    @Test @Config(qualifiers = LIGHT)
    fun newPasswordEmptyLight() = newPassword(NEW_PASSWORD)

    @Test @Config(qualifiers = DARK)
    fun newPasswordEmptyDark() = newPassword(NEW_PASSWORD)

    /** «Cuenta: {correo}» con un correo largo: baja de línea sin romper la maqueta. */
    @Test @Config(qualifiers = LIGHT)
    fun newPasswordLongEmailLight() =
        newPassword(NewPasswordUiState(accountEmail = "marcos.vidal.entrenamientos.powerlifting.2026@hitbosss-correo-largo.example.com"))

    @Test @Config(qualifiers = LIGHT)
    fun newPasswordFocusedLight() = newPasswordFocused()

    @Test @Config(qualifiers = DARK)
    fun newPasswordFocusedDark() = newPasswordFocused()

    /** Comprobando el enlace al abrir (sin dibujo): el botón en carga. */
    @Test @Config(qualifiers = LIGHT)
    fun newPasswordCheckingLight() = newPassword(NewPasswordUiState(checkingLink = true))

    @Test @Config(qualifiers = DARK)
    fun newPasswordCheckingDark() = newPassword(NewPasswordUiState(checkingLink = true))

    @Test @Config(qualifiers = LIGHT)
    fun newPasswordErrorsLight() = newPassword(ERRORS)

    @Test @Config(qualifiers = DARK)
    fun newPasswordErrorsDark() = newPassword(ERRORS)

    /** Sin dibujo: cambiada la de otra cuenta con su sesión abierta en el móvil (texto propio: la sesión no cambia). */
    @Test @Config(qualifiers = LIGHT)
    fun newPasswordChangedOtherAccountLight() = newPassword(CHANGED_OTHER_ACCOUNT, dialog = true)

    @Test @Config(qualifiers = DARK)
    fun newPasswordChangedOtherAccountDark() = newPassword(CHANGED_OTHER_ACCOUNT, dialog = true)

    @Test @Config(qualifiers = LIGHT)
    fun newPasswordLinkExpiredLight() = newPassword(LINK_EXPIRED, dialog = true)

    @Test @Config(qualifiers = DARK)
    fun newPasswordLinkExpiredDark() = newPassword(LINK_EXPIRED, dialog = true)

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"

        const val EMAIL = "correodeprueba@gmail.com"

        /** 12 puntos, como en el Figma. */
        const val PASSWORD = "Contraseña12"

        val INVALID_EMAIL = RecoverPasswordUiState(email = "correodeprueba@gmail", invalidEmail = true)
        val SENT = RecoverPasswordUiState(email = EMAIL, sentTo = EMAIL)
        /** Con el enlace comprobado: la cuenta bajo el texto (sin dibujo, provisional). */
        val NEW_PASSWORD = NewPasswordUiState(accountEmail = EMAIL)
        /** Las reglas de LOG-05.4 (aquí falta el carácter especial, como en 05.4) y que no coinciden. */
        val ERRORS = NEW_PASSWORD.copy(
            password = PASSWORD,
            confirmation = "Contraseña1",
            passwordChecked = true,
            confirmationChecked = true,
        )
        val LINK_EXPIRED = NewPasswordUiState(password = PASSWORD, confirmation = PASSWORD, linkExpired = true, linkRejected = true)
        val CHANGED_OTHER_ACCOUNT = NEW_PASSWORD.copy(password = PASSWORD, confirmation = PASSWORD, changedKeepingSession = true)
    }
}
