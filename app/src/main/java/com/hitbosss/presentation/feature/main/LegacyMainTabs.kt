package com.hitbosss.presentation.feature.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.metrics.MetricsViewModel
import com.hitbosss.presentation.navigation.LegacyScreen
import com.hitbosss.presentation.navigation.Routes

/**
 * Contenido de una pestaña de la 3.x en el shell de la 4.0 (lo que hacía el `MainScreen` viejo; se va cuando F7
 * rehaga Progreso; Ranking ya es de la 4.0, F4.2a, y Perfil, F6.2a):
 * - El ViewModel de la pestaña vive en la entrada de Ranking (siempre en el fondo de la pila de pestañas), como antes en
 *   la de `MAIN`: se crea al entrar en ella, no se recrea al cambiar de pestaña y se borra al salir (cerrar sesión).
 * - Al abrir la pestaña, recarga en segundo plano si sus datos son viejos (`refreshIfStale`).
 */
@Composable
fun LegacyMainTab(
    navController: NavController,
    entry: NavBackStackEntry,
    tab: HbMainTab,
    content: @Composable () -> Unit,
) {
    val mainEntry = remember(entry) { navController.getBackStackEntry<Routes.RankingHome>() }
    // Los iconos de la barra de navegación del sistema van sobre la barra de pestañas, que sigue el tema del sistema.
    val navigationBarStyle = if (HbTheme.colors.isDark) HbStatusBarStyle.Light else HbStatusBarStyle.Default
    CompositionLocalProvider(LocalViewModelStoreOwner provides mainEntry) {
        val metrics: MetricsViewModel = hiltViewModel()
        LaunchedEffect(Unit) {
            when (tab) {
                HbMainTab.Ranking, HbMainTab.Profile -> Unit
                HbMainTab.Progress -> metrics.refreshIfStale()
            }
        }
        LegacyScreen(navigationBarStyle = navigationBarStyle) {
            Box(Modifier.fillMaxSize()) { content() }
        }
    }
}
