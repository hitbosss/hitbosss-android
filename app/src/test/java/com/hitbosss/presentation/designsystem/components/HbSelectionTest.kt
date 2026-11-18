package com.hitbosss.presentation.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Comportamiento de los componentes de selección y estado del DS (F1.4): chip, segmented control, tag y badge (también
 * el badge de `HbIconButton`). Con gráficos nativos para que el texto mida de verdad.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbSelectionTest {

    @get:Rule
    val compose = createComposeRule()

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    @Test
    fun `el chip avisa al tocarlo, pinta la etiqueta en mayusculas y anuncia si esta seleccionado`() {
        var clicks = 0
        compose.setContent {
            HbTheme {
                Column {
                    HbChip("Todos", onClick = { clicks++ }, selected = true)
                    HbChip("En ranking", onClick = { clicks++ })
                }
            }
        }

        compose.onNodeWithText("TODOS").assert(hasRole(Role.Button)).assertIsSelected().performClick()
        compose.onNodeWithText("EN RANKING").assertIsNotSelected().performClick()

        assertEquals(2, clicks)
    }

    @Test
    fun `el chip con flecha se anuncia como lista desplegable`() {
        compose.setContent {
            HbTheme { HbChip("Orden", {}, leadingIcon = painterResource(HbIcons.SwapVert), dropdown = true) }
        }

        compose.onNodeWithText("ORDEN").assert(hasRole(Role.DropdownList))
    }

    @Test
    fun `el chip deshabilitado no avisa y se anuncia como desactivado`() {
        var clicks = 0
        compose.setContent { HbTheme { HbChip("Orden", onClick = { clicks++ }, enabled = false) } }

        compose.onNodeWithText("ORDEN").assertIsNotEnabled().performClick()

        assertEquals(0, clicks)
    }

    @Test
    fun `el chip mide 36, reserva 48 de zona tactil y deshabilitado suma el borde al ancho`() {
        compose.setContent {
            HbTheme {
                Column {
                    Box(Modifier.testTag("layout")) { HbChip("Orden", {}) }
                    HbChip("Orden", {}, Modifier.testTag("on"))
                    HbChip("Orden", {}, Modifier.testTag("off"), enabled = false)
                }
            }
        }

        compose.onNodeWithTag("layout").assertHeightIsEqualTo(48.dp)
        val on = compose.onNodeWithTag("on").assertHeightIsEqualTo(36.dp).fetchSemanticsNode()
        val off = compose.onNodeWithTag("off").assertHeightIsEqualTo(36.dp).fetchSemanticsNode()
        assertEquals(on.size.width + with(compose.density) { 2.dp.roundToPx() }, off.size.width)
    }

    @Test
    fun `el segmented avisa con el indice tocado y marca la opcion seleccionada como pestana`() {
        val picked = mutableListOf<Int>()
        compose.setContent {
            HbTheme {
                HbSegmentedControl(listOf("Global", "España", "Amigos"), selectedIndex = 1, onSelect = { picked += it })
            }
        }

        compose.onNodeWithText("ESPAÑA").assert(hasRole(Role.Tab)).assertIsSelected()
        compose.onNodeWithText("GLOBAL").assertIsNotSelected().performClick()
        compose.onNodeWithText("AMIGOS").performClick()

        assertEquals(listOf(0, 2), picked)
    }

    @Test
    fun `el segmented da a TalkBack la posicion de cada opcion y el total`() {
        compose.setContent {
            HbTheme { HbSegmentedControl(listOf("KG", "HP"), 0, {}, type = HbSegmentedType.Underline) }
        }

        compose.onNodeWithText("HP").assert(
            SemanticsMatcher("columna 1") { it.config[SemanticsProperties.CollectionItemInfo].columnIndex == 1 },
        )
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.CollectionInfo)).assert(
            SemanticsMatcher("2 columnas") { it.config[SemanticsProperties.CollectionInfo].columnCount == 2 },
        )
    }

    @Test
    fun `el segmented mide 40 en Segment y 45 en Underline, con opciones que se tocan en 48`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbSegmentedControl(listOf("KG", "HP"), 0, {}, Modifier.testTag("segment"))
                    HbSegmentedControl(listOf("Fuerza", "Físico"), 0, {}, Modifier.testTag("underline"), HbSegmentedType.Underline)
                }
            }
        }

        compose.onNodeWithTag("segment").assertHeightIsEqualTo(40.dp).assertWidthIsEqualTo(390.dp)
        compose.onNodeWithTag("underline").assertHeightIsEqualTo(45.dp)
        compose.onNodeWithText("KG").assertHeightIsEqualTo(32.dp).assertTouchHeightIsEqualTo(48.dp)
        compose.onNodeWithText("FUERZA").assertHeightIsEqualTo(44.dp).assertTouchHeightIsEqualTo(48.dp)
    }

    @Test
    fun `el segmented solo admite de 2 a 4 opciones`() {
        assertThrows(IllegalArgumentException::class.java) {
            compose.setContent { HbTheme { HbSegmentedControl(listOf("Solo"), 0, {}) } }
        }
    }

    @Test
    fun `el tag no es interactivo y se lee como texto en mayusculas`() {
        compose.setContent { HbTheme { HbTag("Élite", Modifier.testTag("tag"), type = HbTagType.Inverse) } }

        compose.onNodeWithText("ÉLITE").assertExists()
        compose.onNodeWithTag("tag").assertHeightIsEqualTo(20.dp).assert(!hasClickAction())
    }

    @Test
    fun `el badge mide 16 con una cifra, crece con mas y no se pinta sin avisos`() {
        compose.setContent {
            HbTheme {
                Column {
                    Box(Modifier.testTag("one")) { HbBadge(HbBadgeValue.Count(2)) }
                    Box(Modifier.testTag("many")) { HbBadge(HbBadgeValue.Count(150)) }
                    Box(Modifier.testTag("dot")) { HbBadge(HbBadgeValue.Dot) }
                    Box(Modifier.testTag("none")) { HbBadge(HbBadgeValue.Count(0)) }
                }
            }
        }

        compose.onNodeWithTag("one").assertWidthIsEqualTo(16.dp).assertHeightIsEqualTo(16.dp)
        compose.onNodeWithTag("dot").assertWidthIsEqualTo(8.dp).assertHeightIsEqualTo(8.dp)
        compose.onNodeWithTag("none").assertWidthIsEqualTo(0.dp)
        val many = compose.onNodeWithTag("many").assertHeightIsEqualTo(16.dp).fetchSemanticsNode()
        assertTrue(with(compose.density) { many.size.width.toDp() } > 16.dp)
    }

    @Test
    fun `el badge del boton de solo icono no cambia su tamano ni su etiqueta y no se anuncia solo`() {
        var clicks = 0
        compose.setContent {
            HbTheme {
                Column {
                    Box(Modifier.testTag("plain")) {
                        HbIconButton(painterResource(HbIcons.Add), "Añadir", {}, size = HbButtonSize.S)
                    }
                    Box(Modifier.testTag("badged")) {
                        HbIconButton(
                            icon = painterResource(HbIcons.List),
                            contentDescription = "Filtrar, 1 activo",
                            onClick = { clicks++ },
                            type = HbButtonType.Secondary,
                            size = HbButtonSize.S,
                            badge = HbBadgeValue.Count(1),
                        )
                    }
                }
            }
        }

        val plain = compose.onNodeWithTag("plain").fetchSemanticsNode().size
        val badged = compose.onNodeWithTag("badged").assertHeightIsEqualTo(48.dp).assertWidthIsEqualTo(48.dp)
            .fetchSemanticsNode().size
        assertEquals(plain, badged)
        compose.onNodeWithContentDescription("Filtrar, 1 activo")
            .assert(hasRole(Role.Button))
            .assertIsEnabled()
            .assertWidthIsEqualTo(32.dp)
            .performClick()
        compose.onAllNodesWithText("1").assertCountEquals(0)
        assertEquals(1, clicks)
    }

    @Test
    fun `el modifier del boton de solo icono va al nodo que se toca, con su rol, su etiqueta y su estado`() {
        var clicks = 0
        compose.setContent {
            HbTheme {
                Column {
                    HbIconButton(
                        icon = painterResource(HbIcons.List),
                        contentDescription = "Filtrar",
                        onClick = { clicks++ },
                        modifier = Modifier.testTag("on").semantics { stateDescription = "1 activo" },
                        badge = HbBadgeValue.Count(1),
                    )
                    HbIconButton(
                        icon = painterResource(HbIcons.Add),
                        contentDescription = "Añadir",
                        onClick = { clicks++ },
                        modifier = Modifier.testTag("off"),
                        enabled = false,
                    )
                }
            }
        }

        compose.onNodeWithTag("on")
            .assert(hasClickAction())
            .assert(hasRole(Role.Button))
            .assert(hasContentDescription("Filtrar"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "1 activo"))
            .assertIsEnabled()
            .performClick()
        compose.onNodeWithTag("off").assert(hasClickAction()).assertIsNotEnabled().performClick()

        assertEquals(1, clicks)
    }
}
