package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbSocialNetwork
import com.hitbosss.presentation.designsystem.components.HbSocialNetworkButton
import com.hitbosss.presentation.designsystem.components.HbSocialNetworkColor
import com.hitbosss.presentation.designsystem.components.HbSocialNetworkSize
import com.hitbosss.presentation.designsystem.theme.HbPalette
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbSocialNetworkButton` con la disposición de `Ficha · Botón red social` (LIBRARY, 02 · Buttons) para `/figma-check`:
 * - sección 03, tabla «Variantes y estados»: fila Blanco (celdas `#111111` de 358 × 72, radio 8) y fila Según tema,
 *   columnas S · M · L con el botón centrado (las celdas, sin la columna de rótulos: X 0 / 382 / 764);
 * - sección 03, «Red · 10 opciones» (L, Según tema, 80 entre orígenes; sin los nombres de debajo);
 * - sección 04, tarjetas Light y Dark (708 × 294): filas L, M y S de Instagram · WhatsApp · Telegram · X.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbSocialNetworkButtonScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = WIDE)
    fun variantsLight() = capture(1122, 184) { Variants() }

    @Test @Config(qualifiers = WIDE_NIGHT)
    fun variantsDark() = capture(1122, 184) { Variants() }

    @Test @Config(qualifiers = WIDE)
    fun networksLight() = capture(776, 56) { Networks() }

    @Test @Config(qualifiers = WIDE_NIGHT)
    fun networksDark() = capture(776, 56) { Networks() }

    @Test @Config(qualifiers = WIDE)
    fun themeCardLight() = capture(708, 294) { ThemeCardContent("Light") }

    @Test @Config(qualifiers = WIDE_NIGHT)
    fun themeCardDark() = capture(708, 294) { ThemeCardContent("Dark") }

    private companion object {
        const val WIDE = "es-rES-w1200dp-h400dp-xxhdpi"
        const val WIDE_NIGHT = "es-rES-w1200dp-h400dp-night-xxhdpi"
    }
}

private val CELL_X = listOf(0, 382, 764)

@Composable
private fun Variants() {
    listOf(HbSocialNetworkColor.White to 0, HbSocialNetworkColor.Theme to 112).forEach { (color, y) ->
        HbSocialNetworkSize.entries.forEachIndexed { index, size ->
            At(CELL_X[index], y + 20) {
                val cell = if (color == HbSocialNetworkColor.White) HbPalette.Black else Color.Transparent
                Box(
                    Modifier.size(358.dp, 72.dp).background(cell, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    HbSocialNetworkButton(HbSocialNetwork.Instagram, null, onClick = {}, size = size, color = color)
                }
            }
        }
    }
}

@Composable
private fun Networks() {
    HbSocialNetwork.entries.forEachIndexed { index, network ->
        At(index * 80, 0) {
            HbSocialNetworkButton(network, network.name, onClick = {}, size = HbSocialNetworkSize.L)
        }
    }
}

private val CARD_NETWORKS = listOf(HbSocialNetwork.Instagram, HbSocialNetwork.WhatsApp, HbSocialNetwork.Telegram, HbSocialNetwork.X)

@Composable
private fun ThemeCardContent(label: String) {
    Box {
        ThemeCard(708.dp, 294.dp, label)
        // Instancias en (25, 57); filas L (193, 0, paso 72), M (209, 72, paso 64) y S (249, 136, paso 44).
        listOf(
            Triple(HbSocialNetworkSize.L, 193 to 0, 72),
            Triple(HbSocialNetworkSize.M, 209 to 72, 64),
            Triple(HbSocialNetworkSize.S, 249 to 136, 44),
        ).forEach { (size, origin, step) ->
            CARD_NETWORKS.forEachIndexed { index, network ->
                At(25 + origin.first + index * step, 57 + origin.second) {
                    HbSocialNetworkButton(network, null, onClick = {}, size = size)
                }
            }
        }
    }
}

