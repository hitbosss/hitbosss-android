package com.hitbosss.presentation.feature.upload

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
 * Hits pendientes (Ajustes/Flujo 05 = Ranking/Flujo 14; UPL-14.2–14.5; marco de 390 × 844) con los insets del Figma
 * Android (barra de estado de 40 y gestos de 16), en claro y oscuro: la lista con los tres Hits del Figma, su vídeo,
 * «¿Borrar este Hit?», sin Hits y, sin dibujo, los motivos (falta el peso corporal, fallo, cancelada).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PendingHitsScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(state: PendingHitsUiState, screen: Boolean = false) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    PendingHitsScreen(state = state, onAction = {}, onBack = {}, video = { _, _ -> BlankHitVideo() })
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
        compose.waitForIdle()
        if (screen) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    private val list = PendingHitsUiState(loading = false, hits = figmaPendingHits())

    // 14.2

    @Test @Config(qualifiers = LIGHT)
    fun listLight() = capture(list)

    @Test @Config(qualifiers = DARK)
    fun listDark() = capture(list)

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun list130() = capture(list)

    // 14.3

    @Test @Config(qualifiers = LIGHT)
    fun videoLight() = capture(list.copy(playing = list.hits.first()))

    @Test @Config(qualifiers = DARK)
    fun videoDark() = capture(list.copy(playing = list.hits.first()))

    // 14.4

    @Test @Config(qualifiers = LIGHT)
    fun deleteLight() = capture(list.copy(confirmDelete = "a"), screen = true)

    @Test @Config(qualifiers = DARK)
    fun deleteDark() = capture(list.copy(confirmDelete = "a"), screen = true)

    // 14.5

    @Test @Config(qualifiers = LIGHT)
    fun emptyLight() = capture(PendingHitsUiState(loading = false))

    @Test @Config(qualifiers = DARK)
    fun emptyDark() = capture(PendingHitsUiState(loading = false))

    // Sin dibujo (B6): el motivo de cada Hit.

    @Test @Config(qualifiers = LIGHT)
    fun issuesLight() = capture(PendingHitsUiState(loading = false, hits = pendingHitsWithIssues()))

    @Test @Config(qualifiers = DARK)
    fun issuesDark() = capture(PendingHitsUiState(loading = false, hits = pendingHitsWithIssues()))

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}
