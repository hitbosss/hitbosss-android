package com.hitbosss.presentation.feature.settings

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Reglas de HitBosss (SET-06.1–06.4): cada fila abre su bloque y cada bloque trae sus 7 reglas numeradas del Figma. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class RulesScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `cada fila abre su bloque y la flecha vuelve`() {
        val calls = mutableListOf<String>()
        compose.setContent {
            HbTheme { RulesScreen(onBack = { calls += "back" }, onOpenBlock = { calls += it.name }) }
        }

        compose.onNodeWithText("Compite con honestidad, respeta a la comunidad y alcanza tu mejor versión.").assertExists()
        compose.onNodeWithText("Lo que tiene consecuencias").assertExists()
        RulesBlock.entries.forEach { compose.onNodeWithTag(rulesBlockRowTag(it)).performClick() }
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(listOf("Norms", "Errors", "Tips", "back"), calls)
    }

    @Test
    fun `un bloque pinta su titulo, su subtitulo y las 7 reglas`() {
        compose.setContent { HbTheme { RulesBlockScreen(RulesBlock.Errors, onBack = {}) } }

        compose.onNodeWithText("Reglas de HitBosss", ignoreCase = true).assertExists()
        compose.onNodeWithText("Los 7 errores que no debes cometer", ignoreCase = true).assertExists()
        compose.onNodeWithText("Queremos una comunidad que sea justa y respetuosa.").assertExists()
        (1..7).forEach { compose.onNodeWithText("$it").assertExists() }
        compose.onNodeWithText("Si abusas, te vetamos para siempre").assertExists()
        compose.onNodeWithText("Respetar las normas es lo que te mantiene compitiendo.").assertExists()
    }

    @Test
    fun `un bloque desconocido en la ruta abre las normas`() {
        assertEquals(RulesBlock.Tips, RulesBlock.fromRoute("Tips"))
        assertEquals(RulesBlock.Norms, RulesBlock.fromRoute("x"))
    }
}
