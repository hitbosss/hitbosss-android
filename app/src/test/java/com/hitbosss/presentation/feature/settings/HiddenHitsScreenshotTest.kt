package com.hitbosss.presentation.feature.settings

import androidx.activity.ComponentActivity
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Hits ocultos (SET-14.1, propuesta sin Figma: se revisa contra las fichas del DS) con los insets del Figma Android
 * (barra de estado de 40 y gestos de 16), en claro y oscuro: la lista, vacía, y los Dialog de mostrar y borrar.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HiddenHitsScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(state: HiddenHitsUiState, screen: Boolean = false) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent { HbTheme { HbWindow { HiddenHitsScreen(state, onAction = {}) } } }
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
        compose.waitForIdle()
        if (screen) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    private val loaded = HiddenHitsTestData.loaded

    @Test @Config(qualifiers = LIGHT)
    fun listLight() = capture(loaded)

    @Test @Config(qualifiers = DARK)
    fun listDark() = capture(loaded)

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun list130() = capture(loaded)

    @Test @Config(qualifiers = LIGHT)
    fun emptyLight() = capture(HiddenHitsUiState(loading = false))

    @Test @Config(qualifiers = DARK)
    fun emptyDark() = capture(HiddenHitsUiState(loading = false))

    @Test @Config(qualifiers = LIGHT)
    fun restoreLight() = capture(loaded.copy(dialog = HiddenHitsDialog.Restore(790)), screen = true)

    @Test @Config(qualifiers = DARK)
    fun restoreDark() = capture(loaded.copy(dialog = HiddenHitsDialog.Restore(790)), screen = true)

    @Test @Config(qualifiers = LIGHT)
    fun deleteLight() = capture(loaded.copy(dialog = HiddenHitsDialog.Delete(790)), screen = true)

    @Test @Config(qualifiers = DARK)
    fun deleteDark() = capture(loaded.copy(dialog = HiddenHitsDialog.Delete(790)), screen = true)

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}
