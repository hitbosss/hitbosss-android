package com.hitbosss.presentation.designsystem.catalog

import androidx.activity.ComponentActivity
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Catálogo de depuración (F1.10) en claro y oscuro: el índice y el principio de cada sección, tal como se abre en el
 * emulador (390 × 844). No hay marco del Figma para el catálogo: cada componente ya tiene su captura y su comparación
 * con la ficha; estas sirven para revisar la composición y proteger de regresiones. Con «Quitar animaciones» (Spinner y
 * Skeleton quietos) y las imágenes de prueba (la «foto» del catálogo falla y quedan las iniciales).
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbCatalogScreenshotTest {

    private val motion = object : MotionDurationScale {
        override var scaleFactor = 0f
    }

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>(effectContext = motion)

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private fun capture(section: CatalogSection? = null) {
        compose.setContent { HbCatalogScreen() }
        if (section != null) compose.onNodeWithTag(CatalogTags.section(section)).performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun indexLight() = capture()

    @Test @Config(qualifiers = DARK)
    fun indexDark() = capture()

    @Test @Config(qualifiers = LIGHT)
    fun buttonsLight() = capture(CatalogSection.Buttons)

    @Test @Config(qualifiers = DARK)
    fun buttonsDark() = capture(CatalogSection.Buttons)

    @Test @Config(qualifiers = LIGHT)
    fun chipsAndTabsLight() = capture(CatalogSection.ChipsAndTabs)

    @Test @Config(qualifiers = DARK)
    fun chipsAndTabsDark() = capture(CatalogSection.ChipsAndTabs)

    @Test @Config(qualifiers = LIGHT)
    fun tagsAndBadgesLight() = capture(CatalogSection.TagsAndBadges)

    @Test @Config(qualifiers = DARK)
    fun tagsAndBadgesDark() = capture(CatalogSection.TagsAndBadges)

    @Test @Config(qualifiers = LIGHT)
    fun formControlsLight() = capture(CatalogSection.FormControls)

    @Test @Config(qualifiers = DARK)
    fun formControlsDark() = capture(CatalogSection.FormControls)

    @Test @Config(qualifiers = LIGHT)
    fun listsLight() = capture(CatalogSection.Lists)

    @Test @Config(qualifiers = DARK)
    fun listsDark() = capture(CatalogSection.Lists)

    @Test @Config(qualifiers = LIGHT)
    fun cardsLight() = capture(CatalogSection.Cards)

    @Test @Config(qualifiers = DARK)
    fun cardsDark() = capture(CatalogSection.Cards)

    @Test @Config(qualifiers = LIGHT)
    fun navigationLight() = capture(CatalogSection.Navigation)

    @Test @Config(qualifiers = DARK)
    fun navigationDark() = capture(CatalogSection.Navigation)

    @Test @Config(qualifiers = LIGHT)
    fun feedbackLight() = capture(CatalogSection.Feedback)

    @Test @Config(qualifiers = DARK)
    fun feedbackDark() = capture(CatalogSection.Feedback)

    @Test @Config(qualifiers = LIGHT)
    fun rankingLight() = capture(CatalogSection.Ranking)

    @Test @Config(qualifiers = DARK)
    fun rankingDark() = capture(CatalogSection.Ranking)

    @Test @Config(qualifiers = LIGHT)
    fun brandLight() = capture(CatalogSection.Brand)

    @Test @Config(qualifiers = DARK)
    fun brandDark() = capture(CatalogSection.Brand)

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}
