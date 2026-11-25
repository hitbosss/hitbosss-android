package com.hitbosss.presentation.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.requestFocus
import org.junit.Assert.assertEquals

/**
 * Con un teclado físico (modo teclado: los clicables, como el ojo de la contraseña, reciben foco), pone [content], da el
 * foco al campo [from], pulsa «Siguiente» y comprueba que el foco llega al campo [to] (y no al ojo de [from]).
 */
@OptIn(ExperimentalComposeUiApi::class)
internal fun ComposeContentTestRule.assertNextMovesFocus(from: String, to: String, content: @Composable () -> Unit) {
    lateinit var inputMode: InputModeManager
    setContent {
        inputMode = LocalInputModeManager.current
        content()
    }
    waitForIdle()
    runOnIdle { inputMode.requestInputMode(InputMode.Keyboard) }
    onNodeWithTag(from).requestFocus()
    runOnIdle { assertEquals(InputMode.Keyboard, inputMode.inputMode) }

    onNodeWithTag(from).performImeAction()

    onNodeWithTag(to).assertIsFocused()
}
