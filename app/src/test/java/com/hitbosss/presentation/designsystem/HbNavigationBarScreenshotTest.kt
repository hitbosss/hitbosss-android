package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.components.HbNavigationBar
import com.hitbosss.presentation.designsystem.components.HbNavigationBarItem
import com.hitbosss.presentation.designsystem.components.HbNavigationBarRow
import com.hitbosss.presentation.designsystem.icons.HbIcons
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * `HbNavigationBar` contra las fichas del Figma, para `/figma-check`. El Figma solo dibuja barras de 4 pestañas con
 * Comunidad (B1): para comparar medida a medida se monta aquí una réplica de 4 con el mismo contenedor y la misma
 * pestaña ([HbNavigationBarRow] + [HbNavigationBarItem]; «Comunidad» con `groups` solo existe en este test, B2), y
 * aparte la barra real de 3.
 * - `Navigation/Tab Bar` (hoja, Android): X 0 Y 0 W 456 H 465; barras de 390 × 96 (80 + 16 de inset) en (33, 33 + 112·i)
 *   con Ranking, Comunidad, Progreso y Perfil activas por orden.
 * - `Navigation/Ficha · Tab Bar`, sección 04: tarjetas Light X 80 / Dark X 812, Y 2188, W 708 H 502; barras desde (25,
 *   57 + 108·i) con Ranking, Perfil, Comunidad y Progreso activas.
 * - La barra de la 4.0 (Ranking · Progreso · Perfil), cada pestaña activa: sin dibujo (B1, GA-DESIGN).
 * El indicador de inicio (108 × 4) lo pinta el sistema y no sale.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbNavigationBarScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(width: Int, height: Int, content: @Composable () -> Unit) {
        compose.setContent { HbSheet(width.dp, height.dp) { content() } }
        compose.onNodeWithTag(SHEET).captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun figmaBarsLight() = capture(456, 465) { FigmaBars(33, 33, step = 112, order = listOf(0, 1, 2, 3)) }

    @Test @Config(qualifiers = DARK)
    fun figmaBarsDark() = capture(456, 465) { FigmaBars(33, 33, step = 112, order = listOf(0, 1, 2, 3)) }

    @Test @Config(qualifiers = LIGHT)
    fun cardLight() = capture(708, 502) {
        Box { ThemeCard(708.dp, 502.dp, "Android · Light"); FigmaBars(25, 57, step = 108, order = listOf(0, 3, 1, 2)) }
    }

    @Test @Config(qualifiers = DARK)
    fun cardDark() = capture(708, 502) {
        Box { ThemeCard(708.dp, 502.dp, "Android · Dark"); FigmaBars(25, 57, step = 108, order = listOf(0, 3, 1, 2)) }
    }

    @Test @Config(qualifiers = LIGHT)
    fun threeTabsLight() = capture(456, 353) { ThreeTabs() }

    @Test @Config(qualifiers = DARK)
    fun threeTabsDark() = capture(456, 353) { ThreeTabs() }

    private companion object {
        const val LIGHT = "es-rES-w720dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w720dp-h844dp-night-xxhdpi"
    }
}

private val bottomInset = WindowInsets(bottom = 16.dp)

/** Las 4 pestañas que dibuja el Figma; la activa de cada barra, por su índice en [order]. */
@Composable
private fun FigmaBars(x: Int, y: Int, step: Int, order: List<Int>) {
    val tabs = listOf(
        "Ranking" to HbIcons.LeaderboardFill,
        "Comunidad" to HbIcons.GroupsFill,
        "Progreso" to HbIcons.Monitoring,
        "Perfil" to HbIcons.AccountCircleFill,
    )
    order.forEachIndexed { row, active ->
        At(x, y + row * step) {
            HbNavigationBarRow(itemCount = tabs.size, modifier = Modifier.width(390.dp), windowInsets = bottomInset) {
                tabs.forEachIndexed { index, (label, icon) ->
                    HbNavigationBarItem(selected = index == active, onClick = {}, icon = painterResource(icon), label = label)
                }
            }
        }
    }
}

/** La barra de la 4.0 con cada pestaña activa, donde la hoja pinta las tres primeras. */
@Composable
private fun ThreeTabs() {
    HbMainTab.entries.forEachIndexed { row, tab ->
        At(33, 33 + row * 112) {
            HbNavigationBar(selected = tab, onSelect = {}, modifier = Modifier.width(390.dp), windowInsets = bottomInset)
        }
    }
}
