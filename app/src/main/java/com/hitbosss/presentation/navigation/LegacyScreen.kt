package com.hitbosss.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.theme.Gray100
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HitbosssTheme

/**
 * Una pantalla de la 3.x dentro del shell de la 4.0, como se veía antes (A4: vive hasta que se rehace su área; F10 borra
 * esto): siempre en claro (`HitbosssTheme`, también con el sistema en oscuro), sobre su fondo blanco y con la barra de
 * estado reservada arriba (lo que antes hacía la raíz) con iconos oscuros.
 *
 * @param edgeToEdge pantallas oscuras a sangre (Launch, Welcome): sin reserva arriba e iconos claros en la barra de
 *   estado.
 * @param navigationBarStyle iconos de la barra de navegación del sistema según lo que haya debajo (con la pantalla en
 *   claro: `Default` = oscuros, `Light` = claros).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LegacyScreen(
    edgeToEdge: Boolean = false,
    navigationBarStyle: HbStatusBarStyle = HbStatusBarStyle.Default,
    content: @Composable () -> Unit,
) {
    val legacyScreens = LocalLegacyScreens.current
    DisposableEffect(legacyScreens) {
        legacyScreens?.let { it.count++ }
        onDispose { legacyScreens?.let { it.count-- } }
    }
    HbTheme(darkTheme = false) {
        HbSystemBars(
            style = if (edgeToEdge) HbStatusBarStyle.Light else HbStatusBarStyle.Default,
            navigationBarStyle = navigationBarStyle,
        )
        HitbosssTheme {
            Surface(Modifier.fillMaxSize(), color = Gray100) {
                val insets = if (edgeToEdge) Modifier else Modifier.windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
                Box(insets) { content() }
            }
        }
    }
}

/**
 * Cuántas pantallas de la 3.x hay compuestas (en una transición, la que entra y la que sale). Mientras haya alguna, el
 * fondo del shell es el blanco de la 3.x: con el sistema en oscuro, el `bg/canvas` se vería a través del fundido de la
 * transición entre dos pantallas claras.
 */
@Stable
internal class LegacyScreensState {
    var count by mutableIntStateOf(0)
}

internal val LocalLegacyScreens = staticCompositionLocalOf<LegacyScreensState?> { null }
