package com.hitbosss.presentation.feature.upload

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Accesibilidad e interacción del modal «Hit publicado» (ANI-HP §9, §11): lo de debajo sale del árbol de TalkBack; con
 * TalkBack, el foco va a «Ver mi Hit en el ranking» al terminar la animación (o el fundido con «Quitar animaciones»);
 * sin TalkBack no se pone el foco (no se ve el anillo); la acción cierra tras su fundido.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class HbHitPublishedModalTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var shares = 0

    private fun talkBack(enabled: Boolean) {
        shadowOf(context.getSystemService(AccessibilityManager::class.java)).setTouchExplorationEnabled(enabled)
        shadowOf(compose.activity.getSystemService(AccessibilityManager::class.java)).setTouchExplorationEnabled(enabled)
    }

    private fun show(reduceMotion: Boolean = false, onViewRanking: () -> Unit = {}) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            HbTheme { HbHitPublishedModal(HIT, onViewRanking = onViewRanking, onShare = { shares++ }, onDismiss = {}, reduceMotion = reduceMotion) }
        }
    }

    @Test
    fun `con TalkBack el foco va a la accion al terminar la animacion, no antes`() {
        talkBack(true)
        show()

        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("VER MI HIT EN EL RANKING").assertIsNotFocused()

        compose.mainClock.advanceTimeBy(1_500)
        compose.onNodeWithText("VER MI HIT EN EL RANKING").assertIsFocused()
    }

    @Test
    fun `con Quitar animaciones el foco va a la accion tras el fundido`() {
        talkBack(true)
        show(reduceMotion = true)

        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("VER MI HIT EN EL RANKING").assertIsFocused()
    }

    @Test
    fun `sin TalkBack no se pone el foco`() {
        talkBack(false)
        show()

        compose.mainClock.advanceTimeBy(3_500)
        compose.onNodeWithText("VER MI HIT EN EL RANKING").assertIsNotFocused()
    }

    @Test
    fun `Ver mi Hit en el ranking cierra tras el fundido de 220 ms`() {
        var opened = 0
        show(onViewRanking = { opened++ })
        compose.mainClock.advanceTimeBy(3_500)

        compose.onNodeWithText("VER MI HIT EN EL RANKING").performClick()
        compose.mainClock.advanceTimeBy(100)
        assertEquals(0, opened)
        compose.mainClock.advanceTimeBy(300)
        assertEquals(1, opened)
    }

    @Test
    fun `Compartir pide el video sin cerrar el modal`() {
        var opened = 0
        show(onViewRanking = { opened++ })
        compose.mainClock.advanceTimeBy(3_500)

        compose.onNodeWithText("COMPARTIR").performClick()
        compose.mainClock.advanceTimeBy(400)
        assertEquals(1, shares)
        assertEquals(0, opened)
        compose.onNodeWithText("VER MI HIT EN EL RANKING").assertExists()
    }

    @Test
    fun `lo que queda debajo del modal sale del arbol de accesibilidad`() {
        compose.setContent {
            HbTheme {
                BehindPublishedModal(hidden = true) { Text("ranking de debajo") }
            }
        }
        compose.onNodeWithText("ranking de debajo").assertDoesNotExist()
    }

    @Test
    fun `sin modal lo de debajo sigue en el arbol`() {
        compose.setContent {
            HbTheme {
                BehindPublishedModal(hidden = false) { Text("ranking de debajo") }
            }
        }
        compose.onNodeWithText("ranking de debajo").assertExists()
    }

    private companion object {
        val HIT = PublishedHitUi(
            key = "k",
            clientHitId = "k",
            hitId = 812,
            username = "marcos_vidal",
            profilePic = null,
            sport = Sport.Powerlifting,
            exercise = ExerciseId.Squat,
            total = Weight(180.0, WeightUnit.Kg),
            improvement = Weight(7.5, WeightUnit.Kg),
            position = 9,
            previousPosition = 16,
            hitPoints = 96.4,
            level = Level.Advanced,
        )
    }
}
