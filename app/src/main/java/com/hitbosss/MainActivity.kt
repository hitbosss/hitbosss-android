package com.hitbosss

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.core.SessionEvents
import com.hitbosss.core.deeplink.AppLink
import com.hitbosss.core.deeplink.DeepLinkBus
import com.hitbosss.core.dev.DevLogin
import com.hitbosss.core.dev.DevSessionExpiry
import com.hitbosss.core.dev.DevShareHitSample
import com.hitbosss.core.dev.devTestTagsAsResourceId
import com.hitbosss.domain.repository.ThemeRepository
import com.hitbosss.presentation.designsystem.catalog.HbCatalog
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.designsystem.theme.applyHbWindowTheme
import com.hitbosss.presentation.navigation.AppNavHost
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Entry point. Arranca el grafo de navegación: Launch (splash) -> (ForceUpdate | Access | CompleteProfile | pestañas).
 * A sangre (`enableEdgeToEdge`), con el tema de la 4.0 en la raíz: el elegido en Ajustes (Sistema, por defecto, Claro u
 * Oscuro; A5, F15.25), leído antes del primer frame y aplicado al momento cuando cambia, también a la ventana. El splash del
 * sistema (Splash Screen API, tema `Theme.Hitbosss.Starting`) solo pinta el fondo: se suelta con el primer frame y la
 * animación la hace el splash de Compose (login.md ANI-SPL, B15).
 *
 * `launchMode="singleTop"`: un enlace que llega con la app abierta (desde otra app, `adb`, la notificación de la
 * subida) va a esta misma instancia ([onNewIntent]) en vez de abrir otra encima. Los enlaces van a [DeepLinkBus] y
 * los abre el shell cuando el usuario está en la app (F2.4).
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var deepLinks: DeepLinkBus

    @Inject lateinit var sessionEvents: SessionEvents

    @Inject lateinit var themes: ThemeRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Catálogo del DS (F1.10, A25): con el extra `dev_ds_catalog` la actividad lo muestra en lugar de la app.
        if (BuildConfig.DEV_HOOKS && HbCatalog.open(this, intent)) return
        // Enlace con el que se abrió la app. Al recrear la actividad (giro, tema) el intent es el mismo: no se reabre.
        if (savedInstanceState == null) deepLinks.post(AppLink.from(intent))
        // Dev login (A25): solo en un arranque nuevo, no al recrear la actividad.
        if (BuildConfig.DEV_HOOKS && savedInstanceState == null) DevLogin.handle(this, intent)
        // Vídeo de Compartir Hit con un MP4 local (A25, F6.6): sin red ni API.
        if (BuildConfig.DEV_HOOKS && savedInstanceState == null) DevShareHitSample.handle(this, intent)
        val appDark = { systemDark: Boolean -> themes.mode.value.isDark(systemDark) }
        applyHbWindowTheme(appDark)
        setContent {
            val mode by themes.mode.collectAsStateWithLifecycle()
            val dark = mode.isDark(isSystemInDarkTheme())
            // Tema elegido en Ajustes: la ventana cambia con él. Este efecto va antes que los de las pantallas, que
            // después vuelven a fijar los iconos de las barras (HbSystemBars).
            val applied = remember { WindowThemeApplied(dark) }
            SideEffect {
                if (applied.dark != dark) {
                    applied.dark = dark
                    applyHbWindowTheme(appDark)
                }
            }
            HbTheme(darkTheme = dark) {
                // Cada pantalla aplica sus insets y fija los iconos de las barras del sistema (HbSystemBars).
                HbWindow(Modifier.devTestTagsAsResourceId()) {
                    AppNavHost()
                }
            }
        }
    }

    /**
     * Enlace recibido con la app ya abierta (singleTop). No se guarda con `setIntent`: `intent` sigue siendo el de
     * arranque, el que leen al recrear la actividad el catálogo y el dev login (A25).
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Sesión caducada a la fuerza para el e2e (A25, F15.5): con la app ya abierta.
        if (BuildConfig.DEV_HOOKS) DevSessionExpiry.handle(intent, sessionEvents)
        deepLinks.post(AppLink.from(intent))
    }
}

/** Si la ventana está puesta en oscuro ([applyHbWindowTheme]), para no repetirlo en cada recomposición. */
private class WindowThemeApplied(var dark: Boolean)
