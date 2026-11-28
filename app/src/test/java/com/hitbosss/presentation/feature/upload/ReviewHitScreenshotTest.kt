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
 * Revisar Hit (Ranking/Flujo 09 r0c4, UPL-09.6; marco de 390 × 844) con los insets del Figma Android (barra de estado
 * de 40 y gestos de 16), en claro y oscuro: el Hit del Figma (Sentadilla, 180 kg, «Inicio» 0:14, recorte de 0:34),
 * publicando (botón cargando) y, sin dibujo, «Peso» (H11: Comprobar peso con el vídeo local). El vídeo es un fotograma
 * fijo.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReviewHitScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        state: (android.content.Context) -> ReviewHitUiState,
        screen: Boolean = false,
        mode: ReviewHitMode = ReviewHitMode.Publish,
    ) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        val content = state(compose.activity)
        compose.setContent {
            HbTheme {
                HbWindow {
                    ReviewHitScreen(state = content, onAction = {}, mode = mode, video = { _, _, _ -> StillReviewVideo() })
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

    // 09.6

    @Test @Config(qualifiers = LIGHT)
    fun reviewLight() = capture({ figmaReview(frames = stillFrames(it)) })

    @Test @Config(qualifiers = DARK)
    fun reviewDark() = capture({ figmaReview(frames = stillFrames(it)) })

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun review130() = capture({ figmaReview(frames = stillFrames(it)) })

    // Sin dibujo: publicando (B54, el botón cargando mientras se guarda y se encola).

    @Test @Config(qualifiers = LIGHT)
    fun publishingLight() = capture({ figmaReview(frames = stillFrames(it), publishing = true) })

    // Sin dibujo: cargando el borrador (sin línea de tiempo ni vídeo).

    @Test @Config(qualifiers = LIGHT)
    fun loadingLight() = capture({ figmaReview(timeline = null).copy(video = null) })

    // H11: «Peso» → Comprobar peso con el vídeo local.

    @Test @Config(qualifiers = LIGHT)
    fun checkWeightLight() = capture({ figmaReview(frames = stillFrames(it), checkWeight = true) }, screen = true)

    @Test @Config(qualifiers = DARK)
    fun checkWeightDark() = capture({ figmaReview(frames = stillFrames(it), checkWeight = true) }, screen = true)

    // Perfil · Flujo 12.2: Editar inicio de un Hit publicado («Guardar cambios»), sin recorte (el vídeo entero de 0:34), y bajando el vídeo.

    @Test @Config(qualifiers = LIGHT)
    fun editStartLight() = capture({ editStart(stillFrames(it)) }, mode = ReviewHitMode.EditStart)

    @Test @Config(qualifiers = DARK)
    fun editStartDark() = capture({ editStart(stillFrames(it)) }, mode = ReviewHitMode.EditStart)

    @Test @Config(qualifiers = LIGHT)
    fun editStartLoadingLight() =
        capture({ figmaReview(timeline = null).copy(video = null) }, mode = ReviewHitMode.EditStart)

    private fun editStart(frames: List<androidx.compose.ui.graphics.ImageBitmap>) =
        figmaReview(frames = frames, timeline = ReviewTimeline(duration = 34.0, trimStart = 0.0, trimEnd = 34.0, liftStart = 9.7))

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}
