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
import com.hitbosss.presentation.feature.profile.ProfileViewModel
import com.hitbosss.presentation.navigation.LegacyScreen
import com.hitbosss.presentation.navigation.Routes

/**
 * Contenido de una pestaña de la 3.x en el shell de la 4.0 (lo que hacía el `MainScreen` viejo; se va cuando F6 y F7
 * rehagan Perfil y Progreso; Ranking ya es de la 4.0, F4.2a):
 * - Los ViewModels de las 2 pestañas viven en la entrada de Ranking (siempre en el fondo de la pila de pestañas), como
 *   antes en la de `MAIN`: se crean los 2 al entrar en cualquiera de ellas, no se recrean al cambiar de pestaña y se
 *   borran al salir (cerrar sesión).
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
        val profile: ProfileViewModel = hiltViewModel()
        LaunchedEffect(Unit) {
            when (tab) {
                HbMainTab.Ranking -> Unit
                HbMainTab.Progress -> metrics.refreshIfStale()
                HbMainTab.Profile -> profile.refreshIfStale()
            }
        }
        LegacyScreen(navigationBarStyle = navigationBarStyle) {
            Box(Modifier.fillMaxSize()) { content() }
        }
    }
}
