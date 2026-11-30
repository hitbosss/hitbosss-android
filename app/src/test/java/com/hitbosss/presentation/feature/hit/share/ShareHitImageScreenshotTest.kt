package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.HbTestImages
import com.hitbosss.presentation.designsystem.hbTestImageLoader
import com.hitbosss.presentation.designsystem.theme.HbPalette
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.hit.figmaHit
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

/**
 * Las imágenes de Compartir Hit (Sharering · «Recursos · Vistas previas»): Tarjeta oscura, Tarjeta clara y Minimal con
 * los datos del Figma (Press de banca, 100 kg, +5 kg, 74,2 HitPoints, #3 de 10.482, Intermedio, 15 nov 2026), al tamaño de
 * sus referencias (`compartir-tarjeta-*` 960 × 945 y `compartir-*minimal*` 820 × 906 px), con el sistema en claro y en
 * oscuro (las tarjetas llevan su propio tema). Minimal, sobre un gris (es transparente) y sobre la cuadrícula de la
 * hoja. Y los casos sin dato: sin foto ni nivel, puesto sin medalla y sin
 * total, y una cifra larga en lbs que se encoge.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareHitImageScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    /** El Hit de las vistas previas del Figma. */
    private val figma: HitDetail = figmaHit().let { hit ->
        hit.copy(
            user = hit.user.copy(ref = hit.user.ref.copy(username = "Marcos Vidal")),
            exercise = ExerciseId.BenchPress,
            total = Weight(100.0, WeightUnit.Kg),
            improvement = Weight(5.0, WeightUnit.Kg),
            hitPoints = 74.2,
            position = 3,
            levelWeight = Level.Intermediate,
            performedAt = 1_794_744_000,
        )
    }

    /** Sin foto ni nivel, #16 (sin medalla) sin total y sin récord. */
    private val sparse: HitDetail = figmaHit().let { hit ->
        hit.copy(user = hit.user.copy(ref = hit.user.ref.copy(profilePic = null)), levelWeight = null, improvement = Weight(0.0, WeightUnit.Kg))
    }

    /** Una cifra larga en lbs con oro. */
    private val heavy: HitDetail = figma.copy(
        total = Weight(1102.3, WeightUnit.Lbs),
        improvement = Weight(12.5, WeightUnit.Lbs),
        position = 1,
        levelWeight = Level.Elite,
        user = figma.user.copy(ref = figma.user.ref.copy(username = "marcos_vidal_1990")),
    )

    private fun capture(format: ShareHitImageFormat, hit: HitDetail, total: Int? = 10_482, checker: Boolean = false) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        compose.setContent {
            HbTheme {
                val content = ShareHitImageContent.from(context, format, hit, total, hbResourceLocale(), ZoneOffset.UTC)
                val (width, height) = if (format == ShareHitImageFormat.Minimal) 820 to 906 else 960 to 945
                val size = with(LocalDensity.current) { Modifier.size(width.toDp(), height.toDp()) }
                // Minimal es transparente: sin la cuadrícula, sobre un gris medio (como pegado sobre una foto).
                val backdrop = if (format == ShareHitImageFormat.Minimal) Modifier.background(HbPalette.Grey500) else Modifier
                Box(size.then(backdrop)) {
                    if (checker) ShareHitCheckerboard(size)
                    ShareHitImage(format, content, size)
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun darkCardLight() = capture(ShareHitImageFormat.DarkCard, figma)

    @Test @Config(qualifiers = DARK)
    fun darkCardDark() = capture(ShareHitImageFormat.DarkCard, figma)

    @Test @Config(qualifiers = LIGHT)
    fun lightCardLight() = capture(ShareHitImageFormat.LightCard, figma)

    @Test @Config(qualifiers = DARK)
    fun lightCardDark() = capture(ShareHitImageFormat.LightCard, figma)

    @Test @Config(qualifiers = LIGHT)
    fun minimalLight() = capture(ShareHitImageFormat.Minimal, figma)

    @Test @Config(qualifiers = DARK)
    fun minimalDark() = capture(ShareHitImageFormat.Minimal, figma)

    @Test @Config(qualifiers = LIGHT)
    fun minimalCheckerLight() = capture(ShareHitImageFormat.Minimal, figma, checker = true)

    // Sin dato y casos límite

    @Test @Config(qualifiers = LIGHT)
    fun darkCardSparse() = capture(ShareHitImageFormat.DarkCard, sparse, total = null)

    @Test @Config(qualifiers = LIGHT)
    fun lightCardSparse() = capture(ShareHitImageFormat.LightCard, sparse, total = null)

    @Test @Config(qualifiers = LIGHT)
    fun minimalSparse() = capture(ShareHitImageFormat.Minimal, sparse.copy(position = null), checker = true)

    @Test @Config(qualifiers = LIGHT)
    fun darkCardHeavy() = capture(ShareHitImageFormat.DarkCard, heavy)

    @Test @Config(qualifiers = LIGHT)
    fun minimalHeavy() = capture(ShareHitImageFormat.Minimal, heavy, checker = true)

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}

