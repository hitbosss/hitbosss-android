package com.hitbosss.presentation.designsystem.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * `HbFloatingMenu` («Menú · Hit», C10): la tarjeta mide como la ficha (220 de ancho; 186 con tres opciones), cada
 * opción manda su toque, y el menú se coloca sobre lo que lo abrió sin salirse de la ventana.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbFloatingMenuTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `la tarjeta mide como la ficha y cada opcion manda su toque`() {
        val taps = mutableListOf<String>()
        compose.setContent {
            HbTheme {
                HbFloatingMenu(anchor = IntRect(48, 600, 390, 1200), onDismissRequest = { taps += "fuera" }, modifier = Modifier.testTag(CARD)) {
                    HbFloatingMenuItem("Editar inicio", painterResource(HbIcons.EditFill), onClick = { taps += "editar" })
                    HbFloatingMenuItem("Archivar", painterResource(HbIcons.ArchiveFill), onClick = { taps += "archivar" })
                    HbFloatingMenuItem(
                        "Eliminar",
                        painterResource(HbIcons.DeleteFill),
                        onClick = { taps += "eliminar" },
                        type = HbListItemType.Destructive,
                    )
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onNodeWithTag(CARD).assertWidthIsEqualTo(220.dp).assertHeightIsEqualTo(186.dp)
        // Otra ventana: se toca con la acción de la semántica (Robolectric no le inyecta toques).
        compose.onNodeWithText("Archivar").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("Eliminar").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("archivar", "eliminar"), taps)
    }

    @Test
    fun `el menu va al borde izquierdo de lo que lo abrio, 36 por debajo de su borde superior y dentro de la ventana`() {
        val density = Density(3f)
        val window = IntSize(1170, 2532)
        val menu = IntSize(660, 558)
        fun at(anchor: IntRect?, direction: LayoutDirection = LayoutDirection.Ltr) =
            HbFloatingMenuPosition(anchor, density).calculatePosition(IntRect.Zero, window, direction, menu)

        // 12.1: la segunda miniatura (138, 481) → el menú en (138, 517).
        assertEquals(IntOffset(414, 1551), at(IntRect(414, 1443, 756, 2052)))
        // La tercera columna: pegado al margen derecho (16).
        assertEquals(IntOffset(1170 - 48 - 660, 1551), at(IntRect(780, 1443, 1122, 2052)))
        // Abajo del todo: sube hasta caber.
        assertEquals(IntOffset(414, 2532 - 48 - 558), at(IntRect(414, 2300, 756, 2500)))
        // El ⋯ de Ver Hit, arriba a la derecha.
        assertEquals(IntOffset(1170 - 48 - 660, 132 + 108), at(IntRect(1026, 132, 1170, 276)))
        // RTL: alineado por la derecha.
        assertEquals(IntOffset(756 - 660, 1551), at(IntRect(414, 1443, 756, 2052), LayoutDirection.Rtl))
        // Sin dónde: centrado.
        assertEquals(IntOffset((1170 - 660) / 2, (2532 - 558) / 2), at(null))
    }

    private companion object {
        const val CARD = "menu_card"
    }
}
