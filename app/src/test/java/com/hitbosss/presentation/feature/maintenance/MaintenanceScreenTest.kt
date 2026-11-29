package com.hitbosss.presentation.feature.maintenance

import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone

/**
 * «Pantalla / Bloqueo» · Mantenimiento (login.md LOG-10.2) con los insets de su marco del Figma Android (barra de
 * estado de 40; «Contenido» llega hasta abajo, sin barra de gestos), en claro y oscuro, con y sin hora de vuelta (hoy, mañana y otro día, F15.16b); «Reintentar» y que los toques no llegan a la app de debajo.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MaintenanceScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var retries = 0
    private var behindClicks = 0

    private fun show(
        returnTime: String?,
        capture: Boolean = true,
        returnDay: MaintenanceReturnDay = MaintenanceReturnDay.Today,
    ) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    Box(Modifier.fillMaxSize()) {
                        // La app de debajo (el shell): no debe recibir ningún toque.
                        Box(Modifier.fillMaxSize().clickable { behindClicks++ })
                        MaintenanceScreen(returnTime = returnTime, onRetry = { retries++ }, returnDay = returnDay)
                    }
                }
            }
        }
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            val density = decor.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .build()
            ViewCompat.dispatchApplyWindowInsets(decor, insets)
        }
        compose.waitForIdle()
        if (capture) compose.onRoot().captureRoboImage()
    }

    // 10.2 tal cual (con la hora de vuelta)

    @Test @Config(qualifiers = LIGHT)
    fun withTimeLight() = show(returnTime = "18:00")

    @Test @Config(qualifiers = DARK)
    fun withTimeDark() = show(returnTime = "18:00")

    // Sin hora («la hora es opcional»)

    @Test @Config(qualifiers = LIGHT)
    fun withoutTimeLight() = show(returnTime = null)

    @Test @Config(qualifiers = DARK)
    fun withoutTimeDark() = show(returnTime = null)

    // La vuelta otro día (F15.16b; sin Figma: el mismo bloque con el mensaje más largo)

    @Test @Config(qualifiers = LIGHT)
    fun tomorrowLight() = show(returnTime = "18:00", returnDay = MaintenanceReturnDay.Tomorrow)

    @Test @Config(qualifiers = DARK)
    fun tomorrowDark() = show(returnTime = "18:00", returnDay = MaintenanceReturnDay.Tomorrow)

    @Test @Config(qualifiers = LIGHT)
    fun laterLight() = show(returnTime = "18:00", returnDay = LATER)

    @Test @Config(qualifiers = DARK)
    fun laterDark() = show(returnTime = "18:00", returnDay = LATER)

    /** Letra al 200 %: el bloque se desplaza en vez de cortarse. */
    @Test @Config(qualifiers = LIGHT, fontScale = 2f)
    fun largeFontLight() = show(returnTime = "18:00")

    @Test @Config(qualifiers = LIGHT)
    fun `muestra los textos del Figma con la hora`() {
        show(returnTime = "18:00", capture = false)
        compose.onNodeWithText("Estamos en mantenimiento", ignoreCase = true).assertExists()
        compose.onNodeWithText("Estamos mejorando HitBosss. Volvemos hacia las 18:00.").assertExists()
    }

    @Test @Config(qualifiers = LIGHT)
    fun `manana lleva el dia en el mensaje`() {
        show(returnTime = "18:00", capture = false, returnDay = MaintenanceReturnDay.Tomorrow)
        compose.onNodeWithText("Estamos mejorando HitBosss. Volvemos mañana hacia las 18:00.").assertExists()
    }

    @Test @Config(qualifiers = LIGHT)
    fun `otro dia lleva el dia de la semana y la fecha en el mensaje`() {
        show(returnTime = "18:00", capture = false, returnDay = LATER)
        compose.onNodeWithText("Estamos mejorando HitBosss. Volvemos el miércoles 2 de diciembre hacia las 18:00.")
            .assertExists()
    }

    @Test @Config(qualifiers = LIGHT)
    fun `otro dia - dia de la semana y fecha en espanol`() = withZone {
        val day = compose.activity.formatReturnDay(WEDNESDAY_18H)
        assertEquals(LATER, day)
    }

    @Test @Config(qualifiers = "en-rUS")
    fun `otro dia - dia de la semana y fecha en ingles`() = withZone {
        assertEquals(MaintenanceReturnDay.On("Wednesday", "December 2"), compose.activity.formatReturnDay(WEDNESDAY_18H))
    }

    private fun withZone(body: () -> Unit) {
        val previous = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone(MADRID))
        try {
            body()
        } finally {
            TimeZone.setDefault(previous)
        }
    }

    @Test @Config(qualifiers = LIGHT)
    fun `Reintentar llama a onRetry`() {
        show(returnTime = null, capture = false)
        compose.onNodeWithText("Reintentar", ignoreCase = true).performClick()
        assertEquals(1, retries)
    }

    @Test @Config(qualifiers = LIGHT)
    fun `los toques fuera del boton no llegan a la app de debajo`() {
        show(returnTime = null, capture = false)
        compose.onRoot().performTouchInput { click(topLeft) }
        compose.onRoot().performTouchInput { click(bottomCenter) }
        compose.waitForIdle()
        assertEquals(0, behindClicks)
    }

    private companion object {
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
        val LATER = MaintenanceReturnDay.On("miércoles", "2 de diciembre")
        val MADRID: ZoneId = ZoneId.of("Europe/Madrid")
        /** Miércoles 2 de diciembre de 2026, 18:00 en Madrid. */
        val WEDNESDAY_18H = ZonedDateTime.of(2026, 12, 2, 18, 0, 0, 0, MADRID).toEpochSecond()
    }
}
