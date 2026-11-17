package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbRecordButton
import com.hitbosss.presentation.designsystem.components.HbRecordState
import com.hitbosss.presentation.designsystem.theme.DarkHbColors
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbRecordButton` con la disposición de `Ficha · Botón grabar`, sección 04 «Light / Dark» (tarjetas en X 79 / 811,
 * Y 1720, W 710 H 408; anillos centrados en x 221 de la tarjeta, cada 112), para `/figma-check`. Aparte, sobre la
 * cámara (`onCamera`, siempre blanco; el máster del Figma es blanco sobre blanco) y con foco (sin Figma, P11).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbRecordButtonScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = CARD)
    fun themeCardLight() = capture(710, 408) { ThemeCardContent("Light") }

    @Test @Config(qualifiers = CARD_NIGHT)
    fun themeCardDark() = capture(710, 408) { ThemeCardContent("Dark") }

    @Test @Config(qualifiers = CARD)
    fun onCameraLight() = capture(710, 140) { OnCamera() }

    @Test @Config(qualifiers = CARD_NIGHT)
    fun onCameraDark() = capture(710, 140) { OnCamera() }

    private companion object {
        const val CARD = "es-rES-w720dp-h420dp-xxhdpi"
        const val CARD_NIGHT = "es-rES-w720dp-h420dp-night-xxhdpi"
    }
}

/** Centra el botón (anillo arriba) en [centerX], con el anillo empezando en [top]. */
@Composable
private fun RecordAt(centerX: Int, top: Int, state: HbRecordState, onCamera: Boolean, shown: Shown = Shown.Default) {
    Box(
        Modifier.offset((centerX - SLOT / 2).dp, top.dp).width(SLOT.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        HbRecordButton(state, onClick = {}, onCamera = onCamera, interactionSource = rememberShownInteraction(shown))
    }
}

private const val SLOT = 220

@Composable
private fun ThemeCardContent(label: String) {
    Box {
        ThemeCard(710.dp, 408.dp, label)
        HbRecordState.entries.forEachIndexed { i, state -> RecordAt(221, 58 + i * 112, state, onCamera = false) }
    }
}

/** Sobre la cámara (vídeo oscuro, aquí `bg/canvas` del oscuro en los dos temas): los tres pasos y con foco. */
@Composable
private fun OnCamera() {
    Box(Modifier.fillMaxSize().background(DarkHbColors.bgCanvas)) {
        HbRecordState.entries.forEachIndexed { i, state -> RecordAt(120 + i * 160, 20, state, onCamera = true) }
        RecordAt(600, 20, HbRecordState.Start, onCamera = true, shown = Shown.Focused)
    }
}
