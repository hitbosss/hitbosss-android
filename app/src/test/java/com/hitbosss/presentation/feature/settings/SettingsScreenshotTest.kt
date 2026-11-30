package com.hitbosss.presentation.feature.settings

import androidx.activity.ComponentActivity
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.R
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.ThemeMode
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
 * Ajustes (Perfil/Flujo 04 y Ajustes/Flujos 03, 04, 12 y 13) con los insets del Figma Android (barra de estado de 40 y
 * gestos de 16), en claro y oscuro, con los datos del Figma (Español, Métrico, 3 Hits pendientes, versión 2.4):
 * - SET-00.1 en 390 × 844 y entera (marco largo de Perfil/F04, 390 × 1071);
 * - SET-03.1 «Cambia el idioma»; SET-04.1 la hoja con Métrico marcado y con Imperial recién elegido; SET-04.2 el diálogo
 *   y el resultado («Imperial»); SET-12.1 y SET-13.1 sobre la lista desplazada hasta Sesión; el Toast de error de
 *   SET-13.1;
 * - SET-09.1, SET-10.1 y SET-11.1, las hojas de «Comunidad y ayuda»;
 * - sin dibujo: la hoja «Elige la apariencia» (F15.25), borrando la cuenta (velo y Spinner) y «Enlace copiado» en Compartir app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val figma = SettingsUiState(system = MeasureSystem.Metric, pendingHits = 3, versionName = "2.4")

    private fun capture(state: SettingsUiState, screen: Boolean = false, scrollDp: Int = 0, toast: Boolean = false) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    if (toast) {
                        val host = remember { SnackbarHostState() }
                        val message = stringResource(R.string.err_delete_account)
                        val retry = stringResource(R.string.ds_empty_retry)
                        LaunchedEffect(Unit) {
                            host.showSnackbar(HbToastVisuals(HbToastType.Error, message, retry, duration = SnackbarDuration.Indefinite))
                        }
                        MainScaffold(
                            selectedTab = null,
                            onSelectTab = {},
                            showUploadHit = false,
                            onUploadHit = {},
                            toastHostState = host,
                        ) { SettingsScreen(state, onAction = {}) }
                    } else {
                        SettingsScreen(state, onAction = {})
                    }
                }
            }
        }
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            val density = decor.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
                .build()
            ViewCompat.dispatchApplyWindowInsets(decor, insets)
        }
        compose.mainClock.advanceTimeBy(2_000)
        if (scrollDp > 0) {
            val density = compose.activity.resources.displayMetrics.density
            compose.onNodeWithTag(SETTINGS_LIST_TAG)
                .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, scrollDp * density) }
            compose.mainClock.advanceTimeBy(1_000)
        }
        compose.waitForIdle()
        if (screen) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    // SET-00.1

    @Test @Config(qualifiers = LIGHT)
    fun settingsLight() = capture(figma)

    @Test @Config(qualifiers = DARK)
    fun settingsDark() = capture(figma)

    @Test @Config(qualifiers = LONG_LIGHT)
    fun settingsLongLight() = capture(figma)

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun settings130() = capture(figma)

    @Test
    @Config(qualifiers = "es-rES-w390dp-h1400dp-xxhdpi", fontScale = 1.3f)
    fun settingsLong130() = capture(figma)

    @Test @Config(qualifiers = LONG_DARK)
    fun settingsLongDark() = capture(figma)

    // SET-03.1

    @Test @Config(qualifiers = LIGHT)
    fun languageLight() = capture(figma.copy(dialog = SettingsDialog.Language), screen = true)

    @Test @Config(qualifiers = DARK)
    fun languageDark() = capture(figma.copy(dialog = SettingsDialog.Language), screen = true)

    // SET-04.1

    @Test @Config(qualifiers = LIGHT)
    fun measureSheetLight() = capture(figma.copy(measureSheet = true), screen = true)

    @Test @Config(qualifiers = DARK)
    fun measureSheetDark() = capture(figma.copy(measureSheet = true), screen = true)

    @Test @Config(qualifiers = LIGHT)
    fun measureSheetImperialLight() = capture(chosenImperial.copy(measureSheet = true), screen = true)

    @Test @Config(qualifiers = DARK)
    fun measureSheetImperialDark() = capture(chosenImperial.copy(measureSheet = true), screen = true)

    // F15.25 (sin dibujo): «Elige la apariencia», con Sistema (por defecto) y con Oscuro elegido; y la fila con «Oscuro»

    @Test @Config(qualifiers = LIGHT)
    fun themeSheetLight() = capture(figma.copy(themeSheet = true), screen = true)

    @Test @Config(qualifiers = DARK)
    fun themeSheetDark() = capture(figma.copy(themeSheet = true), screen = true)

    @Test @Config(qualifiers = LIGHT)
    fun themeSheetChosenDarkLight() = capture(figma.copy(theme = ThemeMode.Dark, themeSheet = true), screen = true)

    @Test @Config(qualifiers = DARK)
    fun themeSheetChosenDarkDark() = capture(figma.copy(theme = ThemeMode.Dark, themeSheet = true), screen = true)

    // SET-04.2

    @Test @Config(qualifiers = LIGHT)
    fun measureConfirmLight() = capture(chosenImperial, screen = true)

    @Test @Config(qualifiers = DARK)
    fun measureConfirmDark() = capture(chosenImperial, screen = true)

    @Test @Config(qualifiers = LIGHT)
    fun measureImperialLight() = capture(figma.copy(system = MeasureSystem.Imperial))

    @Test @Config(qualifiers = DARK)
    fun measureImperialDark() = capture(figma.copy(system = MeasureSystem.Imperial))

    // SET-12.1

    @Test @Config(qualifiers = LIGHT)
    fun logoutLight() = capture(figma.copy(dialog = SettingsDialog.Logout), screen = true, scrollDp = SESSION_SCROLL)

    @Test @Config(qualifiers = DARK)
    fun logoutDark() = capture(figma.copy(dialog = SettingsDialog.Logout), screen = true, scrollDp = SESSION_SCROLL)

    // SET-13.1

    @Test @Config(qualifiers = LIGHT)
    fun deleteLight() = capture(figma.copy(dialog = SettingsDialog.DeleteAccount), screen = true, scrollDp = SESSION_SCROLL)

    @Test @Config(qualifiers = DARK)
    fun deleteDark() = capture(figma.copy(dialog = SettingsDialog.DeleteAccount), screen = true, scrollDp = SESSION_SCROLL)

    @Test @Config(qualifiers = LIGHT)
    fun deleteErrorLight() = capture(figma, toast = true)

    @Test @Config(qualifiers = DARK)
    fun deleteErrorDark() = capture(figma, toast = true)

    // SET-09.1, SET-10.1, SET-11.1 (Feedback con la fila de Instagram, como el Figma)

    @Test @Config(qualifiers = LIGHT)
    fun supportLight() = capture(figma.copy(sheet = SettingsSheet.Support), screen = true)

    @Test @Config(qualifiers = DARK)
    fun supportDark() = capture(figma.copy(sheet = SettingsSheet.Support), screen = true)

    @Test @Config(qualifiers = LIGHT)
    fun feedbackLight() = capture(figma.copy(sheet = SettingsSheet.Feedback, instagram = true), screen = true)

    @Test @Config(qualifiers = DARK)
    fun feedbackDark() = capture(figma.copy(sheet = SettingsSheet.Feedback, instagram = true), screen = true)

    @Test @Config(qualifiers = LIGHT)
    fun inviteLight() = capture(figma.copy(sheet = SettingsSheet.Invite), screen = true)

    @Test @Config(qualifiers = DARK)
    fun inviteDark() = capture(figma.copy(sheet = SettingsSheet.Invite), screen = true)

    // Sin dibujo: «Copiar» ya tocado.

    @Test @Config(qualifiers = LIGHT)
    fun inviteCopiedLight() = capture(figma.copy(sheet = SettingsSheet.Invite, inviteCopied = true), screen = true)

    @Test @Config(qualifiers = DARK)
    fun inviteCopiedDark() = capture(figma.copy(sheet = SettingsSheet.Invite, inviteCopied = true), screen = true)

    // Sin dibujo: borrando la cuenta.

    @Test @Config(qualifiers = LIGHT)
    fun deletingLight() = capture(figma.copy(deleting = true), scrollDp = SESSION_SCROLL)

    @Test @Config(qualifiers = DARK)
    fun deletingDark() = capture(figma.copy(deleting = true), scrollDp = SESSION_SCROLL)

    private val chosenImperial = figma.copy(dialog = SettingsDialog.ConfirmSystem(MeasureSystem.Imperial))

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
        const val LONG_LIGHT = "es-rES-w390dp-h1071dp-xxhdpi"
        const val LONG_DARK = "es-rES-w390dp-h1071dp-night-xxhdpi"

        /** Ajustes/Flujos 12 y 13: la lista desplazada 144 pt (la fila «Sistema de medida» queda bajo la cabecera). */
        const val SESSION_SCROLL = 144
    }
}
