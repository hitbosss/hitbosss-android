package com.hitbosss.presentation.feature.upload

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * El chip de la barra de estado se lee una sola vez en TalkBack también en su forma corta: para elegir la forma se
 * miden las dos y la que no se coloca no debe quedar en el árbol de accesibilidad (F5.fix-4 → F9.2).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class UploadChipOverlaySemanticsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val retrying = UploadChip(1f, waiting = false, retrying = true, retryInSeconds = 45)

    private fun show(width: Dp) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent { HbTheme { Box(Modifier.width(width)) { UploadChipOverlay(retrying) } } }
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            val density = decor.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .build()
            ViewCompat.dispatchApplyWindowInsets(decor, insets)
        }
        compose.waitForIdle()
    }

    @Test
    fun `la forma corta se lee una sola vez`() {
        // 64 + el chip entero no caben antes de la reserva de iconos en 200 dp: va la forma corta.
        show(200.dp)

        val chips = compose.onAllNodesWithContentDescription("Reintentando en 0:45")
        chips.assertCountEquals(1)
        // Es la corta (logo + «0:45»), no la entera (≈150 dp).
        assertTrue(chips.onFirst().getBoundsInRoot().let { it.right - it.left } < 100.dp)
    }

    @Test
    fun `la forma entera se lee una sola vez`() {
        show(390.dp)

        val chips = compose.onAllNodesWithContentDescription("Reintentando en 0:45")
        chips.assertCountEquals(1)
        assertTrue(chips.onFirst().getBoundsInRoot().let { it.right - it.left } > 100.dp)
    }
}
