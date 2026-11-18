package com.hitbosss

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertiesAndroid
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.dev.devTestTagsAsResourceId
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** La raíz de la UI expone los testTag como resource-id con DEV_HOOKS (A25), para `emu.py`. */
@OptIn(ExperimentalComposeUiApi::class)
@RunWith(AndroidJUnit4::class)
class DevRootSemanticsTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `con DEV_HOOKS la raiz pone testTagsAsResourceId`() {
        assertTrue(BuildConfig.DEV_HOOKS)
        compose.setContent {
            Box(Modifier.testTag("root").devTestTagsAsResourceId()) {
                Box(Modifier.testTag("child"))
            }
        }

        compose.onNodeWithTag("root", useUnmergedTree = true)
            .assert(SemanticsMatcher.expectValue(SemanticsPropertiesAndroid.TestTagsAsResourceId, true))
    }
}
