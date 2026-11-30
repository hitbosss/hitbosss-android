package com.hitbosss.presentation.designsystem.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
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
 * Comportamiento de los controles de formulario del DS (F1.5): foco (al tocar y con teclado), error, deshabilitado,
 * zonas táctiles y lo que anuncia TalkBack. Con gráficos nativos para que el texto mida de verdad.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbFormsTest {

    @get:Rule
    val compose = createComposeRule()

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    // --- Text Field ---

    @Test
    fun `el campo toma el foco al tocarlo y avisa de lo escrito`() {
        var value by mutableStateOf("")
        compose.setContent {
            HbTheme {
                HbTextField(value, { value = it }, Modifier.testTag("campo"), label = "Comentario",
                    placeholder = "Escribe un comentario…")
            }
        }

        compose.onNodeWithTag("campo").assertIsNotFocused().performClick().assertIsFocused()
        compose.onNodeWithTag("campo").performTextInput("Buen Hit")

        assertEquals("Buen Hit", value)
        compose.onNodeWithTag("campo").assert(hasText("Buen Hit"))
    }

    @Test
    fun `tocar la etiqueta tambien da el foco al campo`() {
        compose.setContent { HbTheme { HbTextField("", {}, Modifier.testTag("campo"), label = "Comentario") } }

        compose.onNodeWithText("COMENTARIO", useUnmergedTree = true).performClick()

        compose.onNodeWithTag("campo").assertIsFocused()
    }

    @Test
    fun `el error se anuncia como error y sustituye a la ayuda`() {
        compose.setContent {
            HbTheme {
                HbTextField("Contraseña12", {}, Modifier.testTag("campo"), label = "Contraseña",
                    helperText = "Mínimo 8 caracteres", errorText = "La contraseña no cumple los requisitos.")
            }
        }

        compose.onNodeWithTag("campo")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "La contraseña no cumple los requisitos."))
        compose.onNodeWithText("La contraseña no cumple los requisitos.", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Mínimo 8 caracteres", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `la ayuda es un nodo propio que TalkBack lee tras el campo`() {
        // Fundida en el campo, TalkBack solo lee el texto y la etiqueta (la ayuda se perdía; comprobado en el emulador).
        compose.setContent {
            HbTheme { HbTextField("tester", {}, Modifier.testTag("campo"), label = "Nombre de usuario", helperText = "Visible para todos") }
        }

        compose.onNodeWithTag("campo").assert(!hasText("Visible para todos", substring = true))
        compose.onNodeWithText("Visible para todos").assert(!hasSetTextAction())
    }

    @Test
    fun `sin error no hay error que anunciar`() {
        compose.setContent { HbTheme { HbTextField("", {}, Modifier.testTag("campo"), label = "Comentario") } }

        compose.onNodeWithTag("campo").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
    }

    @Test
    fun `deshabilitado no toma el foco ni deja escribir`() {
        var value by mutableStateOf("")
        compose.setContent {
            HbTheme { HbTextField(value, { value = it }, Modifier.testTag("campo"), label = "Comentario", enabled = false) }
        }

        compose.onNodeWithTag("campo").assertIsNotEnabled().performClick().assert(!isFocused())

        assertEquals("", value)
    }

    @Test
    fun `sin etiqueta visible se anuncia con la accesible y sin ninguna no se puede crear`() {
        compose.setContent {
            HbTheme { HbTextField("", {}, Modifier.testTag("campo"), accessibilityLabel = "Comentario") }
        }

        compose.onNodeWithTag("campo").assert(hasContentDescription("Comentario")).assert(hasSetTextAction())
    }

    @Test
    fun `sin etiqueta ni etiqueta accesible falla`() {
        assertThrows(IllegalArgumentException::class.java) {
            compose.setContent { HbTheme { HbTextField("", {}) } }
        }
    }

    @Test
    fun `el icono final que actua es un boton de 48 con su descripcion`() {
        var sent = 0
        compose.setContent {
            HbTheme {
                HbTextField(
                    value = "Buen Hit",
                    onValueChange = {},
                    label = "Comentario",
                    trailingIcon = painterResource(HbIcons.SendFill),
                    trailingIconContentDescription = "Enviar",
                    onTrailingIconClick = { sent++ },
                )
            }
        }

        compose.onNodeWithContentDescription("Enviar")
            .assert(hasRole(Role.Button))
            .assertWidthIsEqualTo(48.dp)
            .assertHeightIsEqualTo(48.dp)
            .performClick()

        assertEquals(1, sent)
    }

    @Test
    fun `mide etiqueta 16, 12, campo 48, 12 y ayuda 16`() {
        // La caja de la etiqueta y de la ayuda es la de HbText; la del texto editable (Barlow, 1,2 em) cabe en el 48.
        compose.setContent {
            HbTheme {
                Column {
                    HbTextField("", {}, Modifier.testTag("completo"), label = "Comentario",
                        placeholder = "Escribe un comentario…", helperText = "Visible para todos",
                        trailingIcon = painterResource(HbIcons.SendFill))
                    HbTextField("Texto", {}, Modifier.testTag("solo"), accessibilityLabel = "Comentario")
                }
            }
        }

        compose.onNodeWithTag("completo").assertHeightIsEqualTo(104.dp)
        compose.onNodeWithTag("solo").assertHeightIsEqualTo(48.dp)
    }

    // --- Search Field ---

    @Test
    fun `Borrar solo aparece con texto y vacia el campo`() {
        var query by mutableStateOf("")
        compose.setContent {
            HbTheme { HbSearchField(query, { query = it }, "Buscar ejercicio", Modifier.testTag("buscar")) }
        }

        compose.onNodeWithContentDescription("Borrar").assertDoesNotExist()
        compose.onNodeWithTag("buscar").performTextInput("Press de banca")
        compose.onNodeWithContentDescription("Borrar").assert(hasRole(Role.Button)).assertHeightIsEqualTo(48.dp)
            .performClick()

        assertEquals("", query)
        compose.onNodeWithContentDescription("Borrar").assertDoesNotExist()
    }

    @Test
    fun `la accion Buscar del teclado avisa con lo escrito`() {
        var searched: String? = null
        compose.setContent {
            HbTheme {
                HbSearchField("Press de banca", {}, "Buscar ejercicio", Modifier.testTag("buscar"), onSearch = { searched = it })
            }
        }

        compose.onNodeWithTag("buscar").performClick().assertIsFocused().performImeAction()

        assertEquals("Press de banca", searched)
    }

    @Test
    fun `el buscador mide 56 y deshabilitado no toma el foco ni deja borrar`() {
        compose.setContent {
            HbTheme {
                HbSearchField("Press de banca", {}, "Buscar ejercicio", Modifier.testTag("buscar"), enabled = false)
            }
        }

        compose.onNodeWithTag("buscar").assertHeightIsEqualTo(56.dp).assertIsNotEnabled().performClick()
            .assert(!isFocused())
        compose.onNodeWithContentDescription("Borrar").assertDoesNotExist()
    }

    // --- Checkbox ---

    @Test
    fun `toda la fila de la casilla conmuta y se anuncia como casilla con su estado`() {
        var checked by mutableStateOf(false)
        compose.setContent {
            HbTheme {
                HbCheckbox(checked, { checked = it }, "Acepto la Política de privacidad", Modifier.testTag("casilla"))
            }
        }

        compose.onNodeWithTag("casilla").assert(hasRole(Role.Checkbox)).assertIsOff()
        compose.onNodeWithText("Acepto la Política de privacidad").performClick()

        assertTrue(checked)
        compose.onNodeWithTag("casilla").assertIsOn()
    }

    @Test
    fun `la casilla deshabilitada no conmuta`() {
        var checked by mutableStateOf(false)
        compose.setContent {
            HbTheme { HbCheckbox(checked, { checked = it }, "Acepto", Modifier.testTag("casilla"), enabled = false) }
        }

        compose.onNodeWithTag("casilla").assertIsNotEnabled().performClick()

        assertEquals(false, checked)
    }

    @Test
    fun `la casilla mide 20 de alto y se toca en 48`() {
        compose.setContent { HbTheme { HbCheckbox(false, {}, "Acepto", Modifier.testTag("casilla")) } }

        compose.onNodeWithTag("casilla").assertHeightIsEqualTo(20.dp).assertTouchHeightIsEqualTo(48.dp)
    }

    // --- Radio ---

    @Test
    fun `toda la fila del radio selecciona y se anuncia como opcion con su estado`() {
        var selected by mutableStateOf(0)
        compose.setContent {
            HbTheme {
                Column {
                    HbRadioButton(selected == 0, { selected = 0 }, "Hombre")
                    HbRadioButton(selected == 1, { selected = 1 }, "Mujer")
                }
            }
        }

        compose.onNodeWithText("Hombre").assert(hasRole(Role.RadioButton)).assertIsSelected()
        compose.onNodeWithText("Mujer").assertIsNotSelected().performClick()

        assertEquals(1, selected)
        compose.onNodeWithText("Mujer").assertIsSelected()
    }

    @Test
    fun `el radio mide 48 de alto y deshabilitado no selecciona`() {
        var clicks = 0
        compose.setContent {
            HbTheme { HbRadioButton(false, { clicks++ }, "Ambos", Modifier.testTag("radio"), enabled = false) }
        }

        compose.onNodeWithTag("radio").assertHeightIsEqualTo(48.dp).assertIsNotEnabled().performClick()

        assertEquals(0, clicks)
    }

    // --- Switch ---

    @Test
    fun `el interruptor conmuta, se anuncia como interruptor y se toca en 48`() {
        var checked by mutableStateOf(false)
        compose.setContent {
            HbTheme { Box(Modifier.testTag("caja")) { HbSwitch(checked, { checked = it }, Modifier.testTag("switch")) } }
        }

        // La caja mide lo que ocupa en el layout (52 × 48); el nodo del interruptor, la pista (52 × 32).
        compose.onNodeWithTag("caja").assertWidthIsEqualTo(52.dp).assertHeightIsEqualTo(48.dp)
        compose.onNodeWithTag("switch")
            .assert(hasRole(Role.Switch))
            .assertIsOff()
            .assertHeightIsEqualTo(32.dp)
            .assertTouchHeightIsEqualTo(48.dp)
            .performClick()

        assertTrue(checked)
        compose.onNodeWithTag("switch").assertIsOn()
    }

    @Test
    fun `sin onCheckedChange el interruptor solo pinta y deshabilitado no conmuta`() {
        var checked by mutableStateOf(false)
        compose.setContent {
            HbTheme {
                Column {
                    HbSwitch(true, null, Modifier.testTag("pinta"))
                    HbSwitch(checked, { checked = it }, Modifier.testTag("off"), enabled = false)
                }
            }
        }

        compose.onNodeWithTag("pinta").assertHasNoClickAction()
        compose.onNodeWithTag("off").assertIsNotEnabled().performClick()

        assertEquals(false, checked)
    }

    // --- Option Row ---

    @Test
    fun `la opcion de la hoja selecciona al tocarla y se anuncia seleccionada`() {
        var selected by mutableStateOf("Sentadilla")
        compose.setContent {
            HbTheme {
                Column {
                    listOf("Sentadilla", "Press de banca").forEach { name ->
                        HbOptionRow(name, selected == name, { selected = name }, Modifier.testTag(name), note = "Powerhit")
                    }
                }
            }
        }

        compose.onNodeWithTag("Sentadilla").assert(hasRole(Role.RadioButton)).assertIsSelected()
            .assert(hasText("SENTADILLA")).assert(hasText("POWERHIT"))
        compose.onNodeWithTag("Press de banca").assertIsNotSelected().performClick()

        assertEquals("Press de banca", selected)
        compose.onNodeWithTag("Press de banca").assertIsSelected()
    }

    @Test
    fun `la opcion mide 56 con nota y sin ella`() {
        compose.setContent {
            HbTheme {
                Column {
                    HbOptionRow("Sentadilla", true, {}, Modifier.testTag("nota"), note = "Powerhit")
                    HbOptionRow("Hombre", false, {}, Modifier.testTag("sin"))
                }
            }
        }

        compose.onNodeWithTag("nota").assertHeightIsEqualTo(56.dp)
        compose.onNodeWithTag("sin").assertHeightIsEqualTo(56.dp)
    }

    // --- Exercise Selector ---

    @Test
    fun `el selector se anuncia como boton con el ejercicio y la accion de elegirlo`() {
        var clicks = 0
        compose.setContent { HbTheme { HbExerciseSelector("Press de banca", { clicks++ }, Modifier.testTag("selector")) } }

        compose.onNodeWithTag("selector")
            .assert(hasRole(Role.Button))
            .assert(hasContentDescription("Press de banca"))
            .assert(SemanticsMatcher("abre la elección") { it.config[SemanticsActions.OnClick].label == "elegir el ejercicio" })
            .performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun `el selector mide 56 a todo el ancho, 48 junto al nombre y crece con dos lineas`() {
        compose.setContent {
            HbTheme {
                Column(Modifier.width(390.dp)) {
                    HbExerciseSelector("Press de banca", {}, Modifier.testTag("ancho"))
                    HbExerciseSelector("Sentadilla", {}, Modifier.testTag("junto"), fillWidth = false)
                    HbExerciseSelector("Press de banca inclinado con mancuernas", {}, Modifier.width(300.dp).testTag("dos"))
                }
            }
        }

        compose.onNodeWithTag("ancho").assertHeightIsEqualTo(56.dp).assertWidthIsEqualTo(390.dp)
        compose.onNodeWithTag("junto").assertHeightIsEqualTo(48.dp)
        // Dos líneas de Display/M (32) + 12 arriba y abajo.
        compose.onNodeWithTag("dos").assertHeightIsEqualTo(88.dp)
    }

    // --- Foco con teclado ---

    @OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
    @Test
    fun `con el teclado el foco recorre casilla, radio, interruptor, opcion y selector`() {
        val start = FocusRequester()
        lateinit var inputMode: InputModeManager
        compose.setContent {
            inputMode = LocalInputModeManager.current
            HbTheme {
                Column {
                    // Punto de partida con foco: Tab sin nada enfocado falla en Compose 1.7 («Invalid rect»).
                    Box(Modifier.size(1.dp).focusRequester(start).focusable())
                    HbCheckbox(false, {}, "Acepto", Modifier.testTag("casilla"))
                    HbRadioButton(false, {}, "Hombre", Modifier.testTag("radio"))
                    HbSwitch(false, {}, Modifier.testTag("switch"))
                    HbOptionRow("Sentadilla", false, {}, Modifier.testTag("opcion"))
                    HbExerciseSelector("Press de banca", {}, Modifier.testTag("selector"))
                    Box { HbRadioButton(false, {}, "Ambos", Modifier.testTag("deshabilitado"), enabled = false) }
                }
            }
        }

        // Modo teclado (fuera del modo táctil los clicables reciben foco), como con un teclado físico conectado.
        compose.runOnIdle {
            inputMode.requestInputMode(InputMode.Keyboard)
            start.requestFocus()
        }
        compose.runOnIdle { assertEquals(InputMode.Keyboard, inputMode.inputMode) }
        listOf("casilla", "radio", "switch", "opcion", "selector").forEach { tag ->
            compose.onRoot().performKeyInput { pressKey(Key.Tab) }
            compose.onNodeWithTag(tag).assertIsFocused()
        }
        // Lo deshabilitado no recibe foco: el siguiente Tab no llega.
        compose.onRoot().performKeyInput { pressKey(Key.Tab) }
        compose.onNodeWithTag("deshabilitado").assertIsNotEnabled().assert(!isFocused())
    }
}
