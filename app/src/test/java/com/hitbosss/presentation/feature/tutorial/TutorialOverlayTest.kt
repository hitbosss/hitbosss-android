package com.hitbosss.presentation.feature.tutorial

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.Tutorial
import com.hitbosss.presentation.designsystem.components.HbCoachMarkTargets
import com.hitbosss.presentation.designsystem.components.LocalHbCoachMarkTargets
import com.hitbosss.presentation.designsystem.components.hbCoachMarkTarget
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * El velo de un paso: espera a que lo que resalta esté en pantalla, «Siguiente»/«Entendido» avanzan y «Saltar» cierra;
 * sin la pantalla en primer plano no se pinta.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp")
class TutorialOverlayTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var next = 0
    private var skip = 0

    private fun show(state: TutorialUiState, visible: Boolean = true, withTargets: () -> Boolean = { true }) {
        compose.setContent {
            CompositionLocalProvider(LocalHbCoachMarkTargets provides remember { HbCoachMarkTargets() }) {
                HbTheme {
                    if (withTargets()) {
                        // La tarjeta de Ver Hit (ancla de la tarjeta de ayuda) con su ancho.
                        Box(Modifier.size(320.dp, 480.dp).hbCoachMarkTarget(TutorialTarget.HitCard))
                        Box(Modifier.size(48.dp).hbCoachMarkTarget(TutorialTarget.HitWeight))
                        Box(Modifier.size(48.dp).hbCoachMarkTarget(TutorialTarget.HitShare))
                    }
                    TutorialOverlay(state, visible, onNext = { next++ }, onSkip = { skip++ })
                }
            }
        }
    }

    @Test
    fun `siguiente avanza y saltar cierra`() {
        show(TutorialUiState(Tutorial.Hit, 0))

        compose.onNodeWithText("SIGUIENTE").performClick()
        compose.onNodeWithText("Saltar").performClick()

        assertEquals(1, next)
        assertEquals(1, skip)
    }

    @Test
    fun `saltar de la bienvenida tiene zona tactil de 48`() {
        show(TutorialUiState(Tutorial.Ranking, 0))

        compose.onNodeWithText("Saltar").assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(1, skip)
    }

    @Test
    fun `saltar de la tarjeta tiene zona tactil de 48`() {
        show(TutorialUiState(Tutorial.Hit, 0))

        compose.onNodeWithText("Saltar").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `el ultimo paso dice entendido`() {
        show(TutorialUiState(Tutorial.Hit, 1))

        compose.onNodeWithText("ENTENDIDO").performClick()

        assertEquals(1, next)
    }

    @Test
    fun `sin lo que resalta en pantalla no sale y sale cuando aparece`() {
        var targets by mutableStateOf(false)
        show(TutorialUiState(Tutorial.Hit, 0)) { targets }
        compose.onAllNodesWithText("COMPRUEBA EL PESO").assertCountEquals(0)

        targets = true
        compose.waitForIdle()

        compose.onAllNodesWithText("COMPRUEBA EL PESO").assertCountEquals(1)
    }

    @Test
    fun `con la pantalla tapada no se pinta`() {
        show(TutorialUiState(Tutorial.Hit, 0), visible = false)

        compose.onAllNodesWithText("COMPRUEBA EL PESO").assertCountEquals(0)
    }

    @Test
    fun `desliza entre hits sale sobre la tarjeta con su texto`() {
        show(TutorialUiState(Tutorial.Hit, 0, carousel = true))

        compose.onNodeWithText("DESLIZA ENTRE HITS").assertExists()
        compose.onNodeWithText("Desliza hacia los lados para ver los demás Hits de este usuario.").assertExists()
        compose.onNodeWithText("SIGUIENTE").performClick()

        assertEquals(1, next)
    }
}
