package com.hitbosss.presentation.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil.Coil
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.presentation.designsystem.components.HbAvatarRing
import com.hitbosss.presentation.designsystem.components.HbPhotoViewerOrigin
import com.hitbosss.presentation.designsystem.components.HbProfilePhotoViewer
import com.hitbosss.presentation.designsystem.theme.HbTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/**
 * `HbProfilePhotoViewer` a pantalla completa (390 × 844), para `/figma-check` contra `Cards/Visor · Foto de perfil`:
 * Ranking en X 40 Y 40 W 390 H 844 y Perfil en X 470 Y 40 W 390 H 844. Con las barras del sistema del Figma (estado 48
 * arriba, 34 abajo), metidas en la ventana del diálogo para que las medidas casen. Oscuro fijo: claro y oscuro salen
 * iguales (la columna Dark de la ficha pinta el visor claro: P3, manda B9).
 * La foto es la sintética de [hbTestImageLoader] (no se usa la foto de persona del Figma).
 * - Sin dibujo: anillo de marca sin «Ver perfil», foto que falla, pantalla baja (se desplaza), letra al 200 %.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HbProfilePhotoViewerScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUpCoil() = Coil.setImageLoader(hbTestImageLoader(ApplicationProvider.getApplicationContext()))

    @After
    fun resetCoil() = Coil.reset()

    private fun capture(insets: Boolean = true, content: @Composable () -> Unit) {
        compose.setContent {
            // La pantalla de debajo (clara u oscura según el tema), tapada entera por el visor.
            // El visor, dentro del tema de la app (su fondo `bg/media` sale del tema claro u oscuro).
            HbTheme {
                Box(Modifier.fillMaxSize().background(HbTheme.colors.bgCanvas))
                content()
            }
        }
        compose.waitForIdle()
        if (insets) {
            val decor = ShadowDialog.getLatestDialog().window!!.decorView
            val density = decor.resources.displayMetrics.density
            val systemBars = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (48 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (34 * density).toInt()))
                .build()
            ViewCompat.dispatchApplyWindowInsets(decor, systemBars)
            compose.waitForIdle()
        }
        captureScreenRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun rankingLight() = capture { Ranking() }

    @Test @Config(qualifiers = DARK)
    fun rankingDark() = capture { Ranking() }

    @Test @Config(qualifiers = LIGHT)
    fun profileLight() = capture { Profile() }

    @Test @Config(qualifiers = DARK)
    fun profileDark() = capture { Profile() }

    @Test @Config(qualifiers = LIGHT)
    fun rankingBrandNoButtonLight() = capture {
        HbProfilePhotoViewer(
            photoUrl = HbTestImages.PHOTO,
            origin = HbPhotoViewerOrigin.Ranking,
            onClose = {},
            username = "OWEN_LIFTS",
            detail = "US · Avanzado · #4 en Peso muerto sumo con una línea de detalle muy larga",
            ring = HbAvatarRing.Brand,
        )
    }

    @Test @Config(qualifiers = LIGHT)
    fun errorLight() = capture {
        HbProfilePhotoViewer(photoUrl = HbTestImages.BROKEN, origin = HbPhotoViewerOrigin.Profile, onClose = {}, username = "LASER")
    }

    @Test @Config(qualifiers = SHORT_LIGHT)
    fun shortScreenLight() = capture { Ranking() }

    // La ventana del diálogo toma la letra de la configuración (no hereda `HbFontScale`).
    @Test @Config(qualifiers = LIGHT, fontScale = 2f)
    fun largeFontLight() = capture { Ranking() }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
        const val SHORT_LIGHT = "es-rES-w390dp-h600dp-xxhdpi"
    }
}

@Composable
private fun Ranking() = HbProfilePhotoViewer(
    photoUrl = HbTestImages.PHOTO,
    origin = HbPhotoViewerOrigin.Ranking,
    onClose = {},
    username = "TOMAS_REY",
    detail = "ES · Principiante · #1 en Sentadilla",
    ring = HbAvatarRing.Gold,
    onViewProfile = {},
)

@Composable
private fun Profile() = HbProfilePhotoViewer(
    photoUrl = HbTestImages.PHOTO,
    origin = HbPhotoViewerOrigin.Profile,
    onClose = {},
    username = "TOMAS_REY",
)
