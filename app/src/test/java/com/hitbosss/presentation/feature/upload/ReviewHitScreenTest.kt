package com.hitbosss.presentation.feature.upload

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Revisar Hit pasiva: qué acción manda cada toque, que arrastrar las asas y el marcador mande el segundo nuevo, que
 * mover el «Inicio» lleve la previsualización a ese fotograma y que sin borrador no se pueda publicar.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp")
class ReviewHitScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<ReviewHitAction>()
    private val video = StillReviewVideo()
    private var state by mutableStateOf(figmaReview())
    private val clips = mutableListOf<Pair<Double, Double>>()

    private fun setScreen(initial: ReviewHitUiState = figmaReview()) {
        state = initial
        compose.setContent {
            HbTheme {
                ReviewHitScreen(
                    state = state,
                    onAction = { actions += it },
                    video = { _, start, end -> video.also { clips += start to end } },
                )
            }
        }
    }

    @Test
    fun `cada toque manda su accion`() {
        setScreen()

        compose.onNodeWithTag("review_minus").performClick()
        compose.onNodeWithTag("review_plus").performClick()
        compose.onNodeWithTag("review_action_weight").performClick()
        compose.onNodeWithTag("review_publish").performClick()
        compose.onNodeWithContentDescription("Volver").performClick()

        assertEquals(
            listOf(
                ReviewHitAction.StepLiftStart(-1),
                ReviewHitAction.StepLiftStart(1),
                ReviewHitAction.OpenCheckWeight,
                ReviewHitAction.Publish,
                ReviewHitAction.Back,
            ),
            actions,
        )
    }

    @Test
    fun `Inicio enseña el segundo del marcador`() {
        setScreen()

        compose.onNodeWithTag("review_start_value", useUnmergedTree = true).assertTextEquals("0:14")
    }

    @Test
    fun `tocar el video lo reproduce`() {
        setScreen()

        compose.onNodeWithTag("review_preview").performClick()

        assertEquals(1, video.toggles)
    }

    @Test
    fun `arrastrar el marcador y las asas manda el segundo nuevo de la grabacion`() {
        setScreen()

        compose.onNodeWithTag("trim_marker").performTouchInput { swipeRight() }
        compose.onNodeWithTag("trim_start").performTouchInput { swipeLeft() }
        compose.onNodeWithTag("trim_end").performTouchInput { swipeRight() }

        val lift = actions.filterIsInstance<ReviewHitAction.MoveLiftStart>()
        assertTrue(lift.isNotEmpty() && lift.all { it.seconds > 14.0 })
        val start = actions.filterIsInstance<ReviewHitAction.MoveTrimStart>()
        assertTrue(start.isNotEmpty() && start.all { it.seconds < 4.3 })
        val end = actions.filterIsInstance<ReviewHitAction.MoveTrimEnd>()
        assertTrue(end.isNotEmpty() && end.all { it.seconds > 38.3 })
    }

    @Test
    fun `mover el Inicio lleva la previsualizacion a su fotograma, no al entrar`() {
        setScreen()
        compose.waitForIdle()
        assertTrue(video.seeks.isEmpty())

        state = state.copy(timeline = state.timeline!!.withLiftStart(16.0))
        compose.waitForIdle()

        assertEquals(listOf(16.0 - 4.3), video.seeks.map { Math.round(it * 1000) / 1000.0 })
    }

    @Test
    fun `abrir Peso pausa la previsualizacion`() {
        setScreen()

        state = state.copy(checkWeight = true)
        compose.waitForIdle()

        assertTrue(video.pauses >= 1)
    }

    @Test
    fun `Comprobar peso reproduce del inicio del recorte al Inicio del ejercicio`() {
        setScreen()
        val timeline = state.timeline!!

        state = state.copy(checkWeight = true)
        compose.waitForIdle()

        assertEquals(timeline.trimStart to timeline.liftStart, clips.last())
    }

    @Test
    fun `con un pesaje de menos de medio segundo Comprobar peso llega al fin del recorte`() {
        setScreen()
        val timeline = state.timeline!!.let { it.copy(liftStart = it.trimStart + 0.3) }

        state = state.copy(timeline = timeline, checkWeight = true)
        compose.waitForIdle()

        assertEquals(timeline.trimStart to timeline.trimEnd, clips.last())
    }

    @Test
    fun `las asas se mueven 1 s con TalkBack`() {
        setScreen()

        listOf("trim_start", "trim_end").forEach { tag ->
            compose.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsActions.CustomActions].forEach { it.action() }
        }

        assertEquals(
            listOf(
                ReviewHitAction.MoveTrimStart(4.3 - 1.0),
                ReviewHitAction.MoveTrimStart(4.3 + 1.0),
                ReviewHitAction.MoveTrimEnd(38.3 - 1.0),
                ReviewHitAction.MoveTrimEnd(38.3 + 1.0),
            ),
            actions,
        )
    }

    @Test
    fun `cargando no se puede publicar ni mover el Inicio`() {
        setScreen(figmaReview(timeline = null).copy(video = null))

        compose.onNodeWithTag("review_publish").assertIsNotEnabled()
        compose.onNodeWithTag("review_minus").assertIsNotEnabled()
        compose.onNodeWithTag("review_plus").assertIsNotEnabled()
    }
}
