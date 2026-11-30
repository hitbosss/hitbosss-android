package com.hitbosss.presentation.feature.upload

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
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
import com.hitbosss.presentation.feature.ranking.nameRes
import java.util.Locale
import kotlin.math.ceil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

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

    /**
     * El valor de Puesto · HitPoints · Nivel nunca se corta (F5.fix-5: «INTERMEDI» en un móvil de 360; F15.37: «1.024,50»): cada nivel, con
     * y sin Puesto, a 360 dp y letra al 130 % (con la letra real: `GraphicsMode.NATIVE`).
     */
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "es-rES-w360dp-h800dp-xxhdpi", fontScale = 1.3f)
    fun `el nivel cabe entero en espanol a 360 dp y letra al 130 por ciento`() = assertLevelsFit(Locale.forLanguageTag("es"))

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers = "en-rUS-w360dp-h800dp-xxhdpi", fontScale = 1.3f)
    fun `el nivel cabe entero en ingles a 360 dp y letra al 130 por ciento`() = assertLevelsFit(Locale.ENGLISH)

    private fun assertLevelsFit(locale: Locale) {
        var hit by mutableStateOf(HIT)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            HbTheme { HbHitPublishedModal(hit, onViewRanking = {}, onShare = {}, onDismiss = {}, reduceMotion = true) }
        }
        for (level in Level.entries) {
            for (withPosition in listOf(true, false)) {
                hit = HIT.copy(
                    improvement = null,
                    personalBest = false,
                    position = if (withPosition) 9 else null,
                    previousPosition = if (withPosition) 16 else null,
                    // F15.37: 2 decimales fijos; 4 cifras para el peor caso.
                    hitPoints = 1024.5,
                    level = level,
                )
                compose.mainClock.advanceTimeBy(500)
                val name = context.getString(level.nameRes()).uppercase(locale)
                val hitPoints = if (locale.language == "es") "1.024,50" else "1,024.50"
                for (text in listOfNotNull(name, hitPoints, "#9".takeIf { withPosition })) {
                    val layouts = mutableListOf<TextLayoutResult>()
                    compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
                        .config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                    // Con `softWrap = false` el párrafo se maqueta al ancho máximo: cabe si su ancho natural cabe en la caja.
                    val layout = layouts.single()
                    val fits = layout.lineCount == 1 && !layout.didOverflowHeight &&
                        ceil(layout.multiParagraph.intrinsics.maxIntrinsicWidth) <= layout.size.width
                    assertTrue("«$text» se corta ($level, puesto: $withPosition)", fits)
                }
            }
        }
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
            personalBest = true,
        )
    }
}
