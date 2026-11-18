package com.hitbosss.core.dev

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.hitbosss.BuildConfig

/**
 * Con DEV_HOOKS (A25), los `testTag` salen como resource-id para uiautomator (`emu.py ui`, `tap --id`). Va en la raíz
 * de cada ventana: la actividad y las ventanas propias del DS (diálogo, hoja, catálogo).
 */
@OptIn(ExperimentalComposeUiApi::class)
internal fun Modifier.devTestTagsAsResourceId(): Modifier =
    if (BuildConfig.DEV_HOOKS) semantics { testTagsAsResourceId = true } else this
