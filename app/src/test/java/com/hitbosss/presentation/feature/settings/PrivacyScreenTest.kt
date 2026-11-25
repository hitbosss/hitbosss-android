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

/** Privacidad y seguridad (SET-02.1 + «Hits ocultos», B5): cada fila abre lo suyo y la flecha vuelve a Ajustes. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class PrivacyScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show() = compose.setContent {
        HbTheme {
            PrivacyScreen(
                onBack = { calls += "back" },
                onPrivacyPolicy = { calls += "policy" },
                onTerms = { calls += "terms" },
                onHiddenHits = { calls += "hidden" },
            )
        }
    }

    @Test
    fun `cada fila abre su documento`() {
        show()

        compose.onNodeWithTag(PRIVACY_POLICY_ROW_TAG).performClick()
        compose.onNodeWithTag(PRIVACY_TERMS_ROW_TAG).performClick()
        compose.onNodeWithTag(PRIVACY_HIDDEN_HITS_ROW_TAG).performClick()

        assertEquals(listOf("policy", "terms", "hidden"), calls)
    }

    @Test
    fun `la flecha vuelve y los textos son los del Figma`() {
        show()

        compose.onNodeWithText("Consulta cómo tratamos tus datos y las condiciones de uso de HitBosss.").assertExists()
        compose.onNodeWithText("Política de privacidad").assertExists()
        compose.onNodeWithText("Términos y condiciones de uso").assertExists()
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(listOf("back"), calls)
    }
}
