package com.hitbosss.presentation.feature.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.theme.Gray800
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.HitbosssType
import com.hitbosss.presentation.designsystem.theme.Primary500
import com.hitbosss.presentation.feature.metrics.MetricsViewModel
import com.hitbosss.presentation.feature.profile.ProfileViewModel
import com.hitbosss.presentation.feature.ranking.RankingViewModel
import com.hitbosss.presentation.navigation.LegacyScreen
import com.hitbosss.presentation.navigation.Routes
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Contenido de una pestaña de la 3.x en el shell de la 4.0 (lo que hacía el `MainScreen` viejo; se va cuando F4, F6 y
 * F7 rehagan cada pestaña):
 * - Los ViewModels de las 3 pestañas viven en la entrada de Ranking (siempre en el fondo de la pila de pestañas), como
 *   antes en la de `MAIN`: se crean los 3 al entrar (cargan a la vez y la primera visita a cada pestaña ya tiene datos),
 *   no se recrean al cambiar de pestaña y se borran al salir (cerrar sesión).
 * - Al abrir la pestaña, recarga en segundo plano si sus datos son viejos (`refreshIfStale`).
 * - El banner de subida en curso, arriba.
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
        val ranking: RankingViewModel = hiltViewModel()
        val metrics: MetricsViewModel = hiltViewModel()
        val profile: ProfileViewModel = hiltViewModel()
        LaunchedEffect(Unit) {
            when (tab) {
                HbMainTab.Ranking -> ranking.refreshIfStale()
                HbMainTab.Progress -> metrics.refreshIfStale()
                HbMainTab.Profile -> profile.refreshIfStale()
            }
        }
        LegacyScreen(navigationBarStyle = navigationBarStyle) {
            Column(Modifier.fillMaxSize()) {
                LegacyUploadBanner()
                Box(Modifier.weight(1f)) { content() }
            }
        }
    }
}

/** Banner «Subiendo HIT… X %» + barra (iOS MainTabView #649), de la 3.x. */
@Composable
private fun LegacyUploadBanner() {
    val uploadVM: UploadBannerViewModel = hiltViewModel()
    val uploadState by uploadVM.uploadState.collectAsStateWithLifecycle()
    if (!uploadState.inProgress) return
    Row(Modifier.padding(horizontal = 16.dp).padding(top = 4.dp)) {
        Text(stringResource(R.string.upload_notif_title), style = HitbosssType.bodySmallRegular, color = Gray800)
        Spacer(Modifier.weight(1f))
        Text("${(uploadState.progress * 100).toInt()}%", style = HitbosssType.bodySmallRegular, color = Gray800)
    }
    LinearProgressIndicator(
        progress = { uploadState.progress },
        color = Primary500,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    )
}

/**
 * Hasta F5.3 (la pantalla «Subir Hit» nueva), el FAB del shell abre la hoja «Subir hit» de la pantalla de Ranking de la
 * 3.x, que es la que sabe el ejercicio elegido: el FAB pide ([request]) y la pantalla escucha ([requests]). El tutorial
 * de Ranking de la 3.x resalta el FAB en [fabBounds] (coordenadas de la raíz).
 */
@Stable
class LegacyUploadHitRequests {
    private val _requests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val requests: SharedFlow<Unit> = _requests

    var fabBounds by mutableStateOf(Rect.Zero)

    fun request() {
        _requests.tryEmit(Unit)
    }
}
