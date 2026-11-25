package com.hitbosss.presentation.designsystem.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Badge y botón de icono con letra grande (F1.4 → F9.2): la cifra no se recorta (el alto crece con la letra y una
 * cifra sigue siendo un círculo) y el badge no ensancha la zona táctil ni el nodo de TalkBack del botón.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.5f)
class HbBadgeLargeFontTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `con letra grande el badge crece en alto y una cifra sigue redonda`() {
        compose.setContent { HbTheme { HbBadge(HbBadgeValue.Count(3), Modifier.testTag("badge")) } }

        val bounds = compose.onNodeWithTag("badge").getBoundsInRoot()
        val width = bounds.right - bounds.left
        val height = bounds.bottom - bounds.top
        // Label S: línea de 16 sp → 24 dp al 150 %.
        assertTrue("alto $height", height >= 24.dp)
        assertEquals(height.value, width.value, 0.5f)
    }

    @Test
    fun `el badge 99+ no ensancha el boton de icono`() {
        compose.setContent {
            HbTheme {
                HbIconButton(
                    icon = painterResource(HbIcons.FilterList),
                    contentDescription = "Filtrar",
                    onClick = {},
                    size = HbButtonSize.S,
                    badge = HbBadgeValue.Count(120),
                )
            }
        }

        // El nodo es el círculo de 32 (S), centrado en su zona táctil de 48: la píldora sobresale sin contar.
        val bounds = compose.onNodeWithContentDescription("Filtrar").getBoundsInRoot()
        assertEquals(32f, (bounds.right - bounds.left).value, 0.5f)
        assertEquals(32f, (bounds.bottom - bounds.top).value, 0.5f)
    }
}
