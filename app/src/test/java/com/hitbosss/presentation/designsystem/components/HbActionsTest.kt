package com.hitbosss.presentation.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Comportamiento de los botones del DS (F1.3): clic, deshabilitado, carga, zona táctil y accesibilidad. Con gráficos
 * nativos: con los de por defecto de Robolectric el texto mide casi 0 y los tamaños no son reales.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbActionsTest {

    @get:Rule
    val compose = createComposeRule()

    private fun isButton() = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    @Test
    fun `el boton avisa al pulsarlo y pinta la etiqueta en mayusculas`() {
        var clicks = 0
        compose.setContent { HbTheme { HbButton("Grabar Hit", onClick = { clicks++ }) } }

        compose.onNodeWithText("GRABAR HIT").assert(isButton()).assertIsEnabled().performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun `deshabilitado no avisa y se anuncia como desactivado`() {
        var clicks = 0
        compose.setContent { HbTheme { HbButton("Grabar Hit", onClick = { clicks++ }, enabled = false) } }

        compose.onNodeWithText("GRABAR HIT").assertIsNotEnabled().performClick()

        assertEquals(0, clicks)
    }

    @Test
    fun `cargando no avisa pero sigue habilitado, con su etiqueta y anunciando que carga`() {
        var clicks = 0
        compose.setContent { HbTheme { HbButton("Grabar Hit", onClick = { clicks++ }, loading = true) } }

        compose.onNodeWithText("GRABAR HIT")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Cargando"))
            .assertIsEnabled()
            .performClick()

        assertEquals(0, clicks)
    }

    @Test
    fun `cargando no cambia el tamano del boton`() {
        compose.setContent {
            HbTheme {
                Column {
                    Box(Modifier.testTag("normal")) { HbButton("Grabar Hit", {}) }
                    Box(Modifier.testTag("loading")) { HbButton("Grabar Hit", {}, loading = true) }
                }
            }
        }
        val normal = compose.onNodeWithTag("normal").fetchSemanticsNode().size
        val loading = compose.onNodeWithTag("loading").fetchSemanticsNode().size

        assertEquals(normal, loading)
    }

    @Test
    fun `M y S reservan 48 dp de zona tactil y L mide sus 44`() {
        // La caja que envuelve mide lo que ocupa el botón en el layout; el nodo del botón, su caja visual.
        compose.setContent {
            HbTheme {
                Column {
                    Box(Modifier.testTag("L")) { HbButton("Ok", {}, size = HbButtonSize.L) }
                    Box(Modifier.testTag("M")) { HbButton("Ok", {}, size = HbButtonSize.M) }
                    Box(Modifier.testTag("S")) { HbButton("Ok", {}, size = HbButtonSize.S) }
                    Box(Modifier.testTag("iconS")) {
                        HbIconButton(painterResource(HbIcons.Add), "Añadir", {}, size = HbButtonSize.S)
                    }
                }
            }
        }

        compose.onNodeWithTag("L").assertHeightIsEqualTo(44.dp)
        compose.onNodeWithTag("M").assertHeightIsEqualTo(48.dp)
        compose.onNodeWithTag("S").assertHeightIsEqualTo(48.dp)
        compose.onNodeWithTag("iconS").assertHeightIsEqualTo(48.dp).assertWidthIsEqualTo(48.dp)
        compose.onNodeWithContentDescription("Añadir").assertHeightIsEqualTo(32.dp).assertTouchHeightIsEqualTo(48.dp)
    }

    @Test
    fun `el boton L y el social miden 44 pero se tocan en 48`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbButton("Grabar Hit", {}, Modifier.testTag("L"))
                    HbSocialButton(HbSocialProvider.Google, {}, Modifier.testTag("social"))
                }
            }
        }

        compose.onNodeWithTag("L").assertHeightIsEqualTo(44.dp).assertTouchHeightIsEqualTo(48.dp)
        compose.onNodeWithTag("social").assertHeightIsEqualTo(44.dp).assertTouchHeightIsEqualTo(48.dp)
    }

    @Test
    fun `el boton de solo icono se anuncia con su descripcion`() {
        var clicks = 0
        compose.setContent {
            HbTheme { HbIconButton(painterResource(HbIcons.Add), "Añadir", onClick = { clicks++ }) }
        }

        compose.onNodeWithContentDescription("Añadir").assert(isButton()).performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun `el boton de solo icono no admite Link`() {
        assertThrows(IllegalArgumentException::class.java) {
            compose.setContent {
                HbTheme { HbIconButton(painterResource(HbIcons.Add), "Añadir", {}, type = HbButtonType.Link) }
            }
        }
    }

    @Test
    fun `el FAB Icon se anuncia como Subir Hit y el Extended pinta la etiqueta`() {
        var clicks = 0
        compose.setContent {
            HbTheme {
                Column {
                    HbFab(onClick = { clicks++ })
                    HbFab(onClick = { clicks++ }, type = HbFabType.Extended)
                }
            }
        }

        compose.onNodeWithContentDescription("Subir Hit").assert(isButton()).performClick()
        compose.onNodeWithText("SUBIR HIT").assert(isButton()).performClick()

        assertEquals(2, clicks)
    }

    @Test
    fun `el boton de grabar se llama como su paso y avisa al pulsarlo`() {
        var clicks = 0
        compose.setContent {
            HbTheme {
                Column {
                    HbRecordButton(HbRecordState.Start, onClick = { clicks++ })
                    HbRecordButton(HbRecordState.Lift, onClick = { clicks++ }, onCamera = false)
                    HbRecordButton(HbRecordState.Stop, onClick = { clicks++ })
                }
            }
        }

        compose.onNodeWithText("EMPEZAR GRABACIÓN").assert(isButton()).performClick()
        compose.onNodeWithText("PASAR AL LEVANTAMIENTO").assert(isButton()).performClick()
        compose.onNodeWithText("TERMINAR GRABACIÓN").assert(isButton()).performClick()

        assertEquals(3, clicks)
    }

    @Test
    fun `el boton de Google nombra al proveedor sin mayusculas y respeta el deshabilitado`() {
        var clicks = 0
        compose.setContent {
            HbTheme {
                Column {
                    HbSocialButton(HbSocialProvider.Google, onClick = { clicks++ }, Modifier.testTag("on"))
                    HbSocialButton(HbSocialProvider.Google, { clicks++ }, Modifier.testTag("off"), enabled = false)
                }
            }
        }

        compose.onNodeWithTag("on").assert(isButton()).assert(hasText("Continuar con Google")).performClick()
        compose.onNodeWithTag("off").assertIsNotEnabled().assert(hasClickAction()).performClick()

        assertEquals(1, clicks)
    }
}
