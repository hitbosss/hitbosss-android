package com.hitbosss.presentation.feature.settings

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbToastHost
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.HbToastVisuals
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.feature.hit.OwnHitActionsSheets
import com.hitbosss.presentation.feature.hit.OwnHitActionsUiState
import com.hitbosss.presentation.feature.hit.toOwnHitTarget
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Hits archivados (Ajustes · Flujo 09) con los insets del Figma Android (barra de estado de 40 y gestos de 16), en
 * claro y oscuro: la cuadrícula (09.2), el menú del contexto Archivados sobre la segunda miniatura (09.3), el Toast «Hit
 * visible en tu perfil» (09.4), el vacío (09.5) y el Dialog de eliminar.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArchivedHitsScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * @param menuOn descripción de la miniatura que se mantiene pulsada: [ownState] recibe sus límites en la ventana.
     * @param toast Toast de éxito abierto (09.4).
     */
    private fun capture(
        state: ArchivedHitsUiState,
        screen: Boolean = false,
        menuOn: String? = null,
        ownState: ((IntRect?) -> OwnHitActionsUiState)? = null,
        @StringRes toast: Int? = null,
    ) {
        compose.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(compose.activity.window, false) }
        compose.setContent {
            HbTheme {
                HbWindow {
                    val host = remember { SnackbarHostState() }
                    if (toast != null) {
                        val message = stringResource(toast)
                        LaunchedEffect(Unit) {
                            host.showSnackbar(HbToastVisuals(HbToastType.Success, message, duration = SnackbarDuration.Indefinite))
                        }
                    }
                    Box(Modifier.fillMaxSize()) {
                        ArchivedHitsScreen(state, onAction = {})
                        own?.let { OwnHitActionsSheets(state = it, onAction = {}) }
                        HbToastHost(host, Modifier.align(Alignment.BottomCenter))
                    }
                }
            }
        }
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            val density = decor.resources.displayMetrics.density
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (40 * density).toInt(), 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, (16 * density).toInt()))
                .build()
            ViewCompat.dispatchApplyWindowInsets(decor, insets)
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        if (menuOn != null && ownState != null) {
            val bounds = compose.onNodeWithContentDescription(menuOn, substring = true).fetchSemanticsNode().boundsInWindow
            own = ownState(IntRect(bounds.left.toInt(), bounds.top.toInt(), bounds.right.toInt(), bounds.bottom.toInt()))
            compose.mainClock.advanceTimeBy(2_000)
            compose.waitForIdle()
        }
        if (screen) captureScreenRoboImage() else compose.onRoot().captureRoboImage()
    }

    private var own by mutableStateOf<OwnHitActionsUiState?>(null)

    private val loaded = ArchivedHitsTestData.loaded
    /** El de 09.3: «Press de banca · 147,5 KG», la segunda miniatura. */
    private val bench = loaded.hits[1]
    private val menu: (IntRect?) -> OwnHitActionsUiState = { anchor ->
        OwnHitActionsUiState(menu = bench.toOwnHitTarget(), menuAnchor = anchor)
    }
    private val deleting = OwnHitActionsUiState(confirmDelete = bench.toOwnHitTarget())

    // 09.2

    @Test @Config(qualifiers = LIGHT)
    fun gridLight() = capture(loaded)

    @Test @Config(qualifiers = DARK)
    fun gridDark() = capture(loaded)

    // Letra del sistema al 130 % (F9.2): nada cortado.

    @Test
    @Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi", fontScale = 1.3f)
    fun grid130() = capture(loaded)

    // 09.3: «Menú · Hit» del contexto Archivados, sobre la miniatura que se mantiene pulsada.

    @Test @Config(qualifiers = LIGHT)
    fun menuLight() = capture(loaded, screen = true, menuOn = BENCH, ownState = menu)

    @Test @Config(qualifiers = DARK)
    fun menuDark() = capture(loaded, screen = true, menuOn = BENCH, ownState = menu)

    // 09.4: el Hit ya fuera de la cuadrícula y el Toast (el Figma quita la Sentadilla de 215, aunque 09.3 abre el menú
    // sobre el Press de banca).

    @Test @Config(qualifiers = LIGHT)
    fun shownLight() = capture(
        loaded.copy(hits = loaded.hits.drop(1), total = loaded.total - 1),
        toast = R.string.hit_own_shown,
    )

    @Test @Config(qualifiers = DARK)
    fun shownDark() = capture(
        loaded.copy(hits = loaded.hits.drop(1), total = loaded.total - 1),
        toast = R.string.hit_own_shown,
    )

    // 09.5

    @Test @Config(qualifiers = LIGHT)
    fun emptyLight() = capture(ArchivedHitsUiState(loading = false))

    @Test @Config(qualifiers = DARK)
    fun emptyDark() = capture(ArchivedHitsUiState(loading = false))

    // Eliminar desde el menú (el Dialog de Perfil · 13.2; un archivado nunca es el que cuenta, D1).

    @Test @Config(qualifiers = LIGHT)
    fun deleteLight() = capture(loaded, screen = true, ownState = { deleting }, menuOn = BENCH)

    @Test @Config(qualifiers = DARK)
    fun deleteDark() = capture(loaded, screen = true, ownState = { deleting }, menuOn = BENCH)

    private companion object {
        const val BENCH = "Press de banca, 147,5 KG"
        const val LIGHT = "es-rES-w390dp-h844dp-xxhdpi"
        const val DARK = "es-rES-w390dp-h844dp-night-xxhdpi"
    }
}
