package com.hitbosss.presentation.feature.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.feature.legal.LegalDocumentScreen
import com.hitbosss.presentation.feature.legal.LegalSheet
import com.hitbosss.presentation.feature.legal.LegalSheetHost
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/**
 * Privacidad y seguridad (Ajustes/Flujo 02) con los insets del Figma Android (barra de estado de 40 y gestos de 16), en
 * claro y oscuro: SET-02.1 el índice, SET-02.2 la política y SET-02.3 los términos (con el texto completo de iOS, B28, en
 * vez del resumen del Figma), y los términos abiertos desde Login (el mismo documento en un diálogo a sangre).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PrivacyScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(screen: Boolean = false, content: @Composable () -> Unit) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent { HbTheme { HbWindow { content() } } }
        compose.waitForIdle()
        compose.runOnUiThread {
            val density = compose.activity.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
                .build()
            // La actividad y, si lo hay, el diálogo a sangre del documento abierto desde Login.
            listOfNotNull(compose.activity.window.decorView, ShadowDialog.getLatestDialog()?.window?.decorView)
                .forEach { ViewCompat.dispatchApplyWindowInsets(it, insets) }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        if (screen) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    private fun privacy() = capture { PrivacyScreen(onBack = {}, onPrivacyPolicy = {}, onTerms = {}, onHiddenHits = {}) }

    // SET-02.1

    @Test @Config(qualifiers = LIGHT)
    fun privacyLight() = privacy()

    @Test @Config(qualifiers = DARK)
    fun privacyDark() = privacy()

    // SET-02.2

    @Test @Config(qualifiers = LIGHT)
    fun policyLight() = capture { LegalDocumentScreen(LegalSheet.Privacy, onBack = {}) }

    @Test @Config(qualifiers = DARK)
    fun policyDark() = capture { LegalDocumentScreen(LegalSheet.Privacy, onBack = {}) }

    // SET-02.3

    @Test @Config(qualifiers = LIGHT)
    fun termsLight() = capture { LegalDocumentScreen(LegalSheet.Terms, onBack = {}) }

    @Test @Config(qualifiers = DARK)
    fun termsDark() = capture { LegalDocumentScreen(LegalSheet.Terms, onBack = {}) }

    // Desde Login (sin dibujo propio: el mismo SET-02.3).

    @Test @Config(qualifiers = LIGHT)
    fun termsFromLoginLight() = capture(screen = true) { LegalSheetHost(LegalSheet.Terms, onDismiss = {}) }

    @Test @Config(qualifiers = DARK)
    fun termsFromLoginDark() = capture(screen = true) { LegalSheetHost(LegalSheet.Terms, onDismiss = {}) }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}
