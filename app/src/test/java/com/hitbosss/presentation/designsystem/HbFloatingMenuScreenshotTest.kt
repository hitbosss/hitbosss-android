package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.presentation.designsystem.components.HbFloatingMenu
import com.hitbosss.presentation.designsystem.components.HbFloatingMenuCard
import com.hitbosss.presentation.designsystem.components.HbFloatingMenuItem
import com.hitbosss.presentation.designsystem.components.HbListItemType
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbFloatingMenu` («Menú · Hit», C10 de `profile.md`; instancias de 220 × 186 y 220 × 130 en `Perfil · Android` y
 * `Ajustes · Android` del Figma del 2026-11-28), para `/figma-check`:
 * - `cards*`: las dos tarjetas sueltas (contexto Perfil / Ver Hit con tres opciones y contexto Archivados con dos),
 *   Eliminar en `content/error`.
 * - `anchored*`: la ventana abierta sobre una «miniatura» de la segunda columna (marco 12.1: borde izquierdo con el de
 *   la miniatura y 36 por debajo de su borde superior). Las pantallas reales (Perfil, Ver Hit, fotos de progreso) tienen
 *   sus propias capturas.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbFloatingMenuScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun captureCards() {
        compose.setContent {
            HbTheme {
                Row(
                    Modifier
                        .background(HbTheme.colors.bgCanvas)
                        .padding(24.dp)
                        .testTag(SHEET),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    HbFloatingMenuCard { Items(archived = false) }
                    HbFloatingMenuCard { Items(archived = true) }
                }
            }
        }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    private fun captureAnchored() {
        compose.setContent {
            HbTheme {
                Box(Modifier.fillMaxSize().background(HbTheme.colors.bgCanvas))
                // La segunda miniatura de 12.1 (x 138, y 481, 114 × 203) en píxeles xxhdpi.
                HbFloatingMenu(anchor = IntRect(414, 1443, 756, 2052), onDismissRequest = {}) { Items(archived = false) }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        captureScreenRoboImage()
    }

    @Test @Config(qualifiers = CARDS)
    fun cardsLight() = captureCards()

    @Test @Config(qualifiers = CARDS_NIGHT)
    fun cardsDark() = captureCards()

    @Test @Config(qualifiers = LIGHT)
    fun anchoredLight() = captureAnchored()

    @Test @Config(qualifiers = DARK)
    fun anchoredDark() = captureAnchored()

    private companion object {
        const val SHEET = "sheet"
        const val CARDS = "es-rES-w600dp-h400dp-xxhdpi"
        const val CARDS_NIGHT = "es-rES-w600dp-h400dp-night-xxhdpi"
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}

@Composable
private fun Items(archived: Boolean) {
    if (archived) {
        HbFloatingMenuItem("Mostrar en el perfil", painterResource(HbIcons.UnarchiveFill), onClick = {})
    } else {
        HbFloatingMenuItem("Editar inicio", painterResource(HbIcons.EditFill), onClick = {})
        HbFloatingMenuItem("Archivar", painterResource(HbIcons.ArchiveFill), onClick = {})
    }
    HbFloatingMenuItem("Eliminar", painterResource(HbIcons.DeleteFill), onClick = {}, type = HbListItemType.Destructive)
}
