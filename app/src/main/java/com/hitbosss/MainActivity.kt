package com.hitbosss

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.ui.Modifier
import com.hitbosss.core.deeplink.AppLink
import com.hitbosss.core.deeplink.DeepLinkBus
import com.hitbosss.core.dev.DevLogin
import com.hitbosss.core.dev.devTestTagsAsResourceId
import com.hitbosss.presentation.designsystem.catalog.HbCatalog
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HbWindow
import com.hitbosss.presentation.navigation.AppNavHost
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Entry point. Arranca el grafo de navegación: Launch (splash) -> (ForceUpdate | Welcome | CompleteProfile | pestañas).
 * A sangre (`enableEdgeToEdge`), con el tema de la 4.0 (claro u oscuro según el sistema, A5) en la raíz. El splash del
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

    // Android 13+: sin POST_NOTIFICATIONS concedido, la notificación del foreground service de subida NO se
    // muestra en ningún sitio (ni en la pantalla de bloqueo). Se pide al arrancar.
    private val notificationsPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* si deniega, no bloquea nada */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Catálogo del DS (F1.10, A25): con el extra `dev_ds_catalog` la actividad lo muestra en lugar de la app.
        if (BuildConfig.DEV_HOOKS && HbCatalog.open(this, intent)) return
        // Enlace con el que se abrió la app. Al recrear la actividad (giro, tema) el intent es el mismo: no se reabre.
        if (savedInstanceState == null) deepLinks.post(AppLink.from(intent))
        // Dev login (A25): solo en un arranque nuevo, no al recrear la actividad.
        if (BuildConfig.DEV_HOOKS && savedInstanceState == null) DevLogin.handle(this, intent)
        requestNotificationsPermission()
        enableEdgeToEdge()
        setContent {
            HbTheme {
                // Cada pantalla aplica sus insets y fija los iconos de las barras del sistema (HbSystemBars).
                HbWindow(Modifier.devTestTagsAsResourceId()) {
                    AppNavHost()
                }
            }
        }
    }

    private fun requestNotificationsPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationsPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /**
     * Enlace recibido con la app ya abierta (singleTop). No se guarda con `setIntent`: `intent` sigue siendo el de
     * arranque, el que leen al recrear la actividad el catálogo y el dev login (A25).
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        deepLinks.post(AppLink.from(intent))
    }
}
