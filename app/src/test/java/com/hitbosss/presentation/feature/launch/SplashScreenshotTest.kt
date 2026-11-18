package com.hitbosss.presentation.feature.launch

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Los 12 fotogramas de «Storyboard · Splash» (fila 1 en x = 160 + 450·i, y 260; fila 2 en y 1434; 390 × 844) pintados
 * en su instante exacto de la línea de tiempo; la composición final (LOG-01.1, Flujo 01 · x520 y264) en claro y en
 * oscuro del sistema (el splash es siempre oscuro); sin animación («Quitar animaciones»); con la letra al 200 %; y en
 * una ventana ancha (columna de 480 con los lados del negro del splash, B32) y en un móvil en horizontal. Versión
 * «2.4», como el Figma.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SplashScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun frame(ms: Float, motion: SplashMotion = SplashMotion.Full) {
        compose.setContent {
            HbTheme {
                HbWindow {
                    SplashScreen(timeMs = { ms }, motion = motion, version = "2.4")
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }

    @Test @Config(qualifiers = LIGHT)
    fun frame01Podium() = frame(0f)

    @Test @Config(qualifiers = LIGHT)
    fun frame02StripeEnters() = frame(120f)

    @Test @Config(qualifiers = LIGHT)
    fun frame03Sweep() = frame(250f)

    @Test @Config(qualifiers = LIGHT)
    fun frame04StripeLeaves() = frame(340f)

    @Test @Config(qualifiers = LIGHT)
    fun frame05Isotipo() = frame(450f)

    @Test @Config(qualifiers = LIGHT)
    fun frame06Impact() = frame(620f)

    @Test @Config(qualifiers = LIGHT)
    fun frame07Shake() = frame(700f)

    @Test @Config(qualifiers = LIGHT)
    fun frame08Settles() = frame(790f)

    @Test @Config(qualifiers = LIGHT)
    fun frame09Rest() = frame(880f)

    @Test @Config(qualifiers = LIGHT)
    fun frame10Slogan() = frame(1250f)

    @Test @Config(qualifiers = LIGHT)
    fun frame11Final() = frame(1650f)

    @Test @Config(qualifiers = LIGHT)
    fun frame12Hold() = frame(3100f)

    /** Composición final con el sistema en oscuro: igual que en claro. */
    @Test @Config(qualifiers = DARK)
    fun finalDark() = frame(1700f)

    /** Ya visto en este proceso: la composición final quieta, sea cual sea el reloj. */
    @Test @Config(qualifiers = LIGHT)
    fun withoutAnimation() = frame(0f, SplashMotion.None)

    /** «Quitar animaciones»: isotipo, nombre y lema quietos, sin franjas ni cuña (B15). */
    @Test @Config(qualifiers = LIGHT)
    fun reducedMotion() = frame(0f, SplashMotion.Reduced)

    /** Letra del sistema al 200 %: el lema crece como mucho ×1,3 y cabe entero; la versión crece entera. */
    @Test @Config(qualifiers = LIGHT, fontScale = 2f)
    fun finalLargeFont() = frame(1700f)

    @Test @Config(qualifiers = "es-rES-w800dp-h1280dp-xhdpi")
    fun finalWideWindow() = frame(1700f)

    @Test @Config(qualifiers = "es-rES-w915dp-h412dp-xxhdpi")
    fun finalPhoneLandscape() = frame(1700f)

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}
