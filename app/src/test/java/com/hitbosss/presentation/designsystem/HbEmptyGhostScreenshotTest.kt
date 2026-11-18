package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbEmptyGhost
import com.hitbosss.presentation.designsystem.components.HbGhostContent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbEmptyGhost` con la disposición de sus hojas, para `/figma-check`:
 * - `Feedback/Empty State · Fantasma` (hoja de variantes, 1152 × 184): Filas en (23, 23), Filas · Primero en (307, 23),
 *   Fotos en (603, 43) y Tarjetas en (875, 31).
 * - `Feedback/Ficha · Empty State · Fantasma`, sección 04: tarjetas Light (X 80) y Dark (X 812), Y 1757, 708 × 366, con
 *   Filas en (24, 56), Filas · Primero en (288, 56), Fotos en (36, 224) y Tarjetas en (288, 212).
 * - Sin dibujo: la lupa de «Sin resultados» sobre Fotos y Tarjetas (sobre Filas la dibuja el Empty State).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbEmptyGhostScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = WIDE)
    fun sheetLight() = capture(1152, 184) { Sheet() }

    @Test @Config(qualifiers = WIDE_NIGHT)
    fun sheetDark() = capture(1152, 184) { Sheet() }

    @Test @Config(qualifiers = WIDE)
    fun cardLight() = capture(708, 366) { Card("Light") }

    @Test @Config(qualifiers = WIDE_NIGHT)
    fun cardDark() = capture(708, 366) { Card("Dark") }

    @Test @Config(qualifiers = WIDE)
    fun searchBadgeLight() = capture(600, 200) { SearchBadges() }

    @Test @Config(qualifiers = WIDE_NIGHT)
    fun searchBadgeDark() = capture(600, 200) { SearchBadges() }

    private companion object {
        const val WIDE = "es-rES-w1160dp-h844dp-xxhdpi"
        const val WIDE_NIGHT = "es-rES-w1160dp-h844dp-night-xxhdpi"
    }
}

@Composable
private fun Sheet() {
    At(23, 23) { HbEmptyGhost(HbGhostContent.Rows) }
    At(307, 23) { HbEmptyGhost(HbGhostContent.RowsFirst) }
    At(603, 43) { HbEmptyGhost(HbGhostContent.Photos) }
    At(875, 31) { HbEmptyGhost(HbGhostContent.Cards) }
}

@Composable
private fun Card(label: String) {
    Box {
        ThemeCard(708.dp, 366.dp, label)
        At(24, 56) { HbEmptyGhost(HbGhostContent.Rows) }
        At(288, 56) { HbEmptyGhost(HbGhostContent.RowsFirst) }
        At(36, 224) { HbEmptyGhost(HbGhostContent.Photos) }
        At(288, 212) { HbEmptyGhost(HbGhostContent.Cards) }
    }
}

@Composable
private fun SearchBadges() {
    At(24, 51) { HbEmptyGhost(HbGhostContent.Photos, showSearchBadge = true) }
    At(310, 35) { HbEmptyGhost(HbGhostContent.Cards, showSearchBadge = true) }
}
