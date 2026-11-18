package com.hitbosss.presentation.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.hitbosss.presentation.feature.auth.authGraph
import com.hitbosss.presentation.feature.hit.hitGraph
import com.hitbosss.presentation.feature.launch.launchGraph
import com.hitbosss.presentation.feature.main.LegacyUploadHitRequests
import com.hitbosss.presentation.feature.metrics.metricsGraph
import com.hitbosss.presentation.feature.profile.profileGraph
import com.hitbosss.presentation.feature.ranking.rankingGraph
import com.hitbosss.presentation.feature.settings.settingsGraph

/**
 * Grafo de la app: el shell ([AppShell]: barra, FAB, Toast) con un grafo por área (A6). Arranca en Launch, que decide
 * el destino. Si caduca la sesión, vuelve a Acceso con un aviso ([SessionExpiryEffect]). Los enlaces (`hitbosss.app` y
 * los `hitbosss://` de la 3.x) se abren con el usuario en la app ([AppLinksEffect]).
 */
@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    session: SessionViewModel = hiltViewModel(),
    links: AppLinksViewModel = hiltViewModel(),
) {
    // Hasta F5.3, el FAB abre la hoja de subida de la pantalla de Ranking de la 3.x.
    val uploadHit = remember { LegacyUploadHitRequests() }
    val toastHostState = remember { SnackbarHostState() }
    AppLinksEffect(navController, links)
    SessionExpiryEffect(navController, session, toastHostState)
    AppShell(
        navController = navController,
        startDestination = Routes.Launch,
        onUploadHit = uploadHit::request,
        toastHostState = toastHostState,
        // 3.x: deja libre la fila «Tú»; se quita en F4.2a. El padding va antes para que el tutorial resalte el FAB.
        uploadHitModifier = Modifier
            .padding(bottom = 72.dp)
            .onGloballyPositioned { uploadHit.fabBounds = it.boundsInRoot() },
    ) {
        appGraph(navController, uploadHit)
    }
}

/** Los grafos de las áreas (A6: uno por área, en su paquete). */
internal fun NavGraphBuilder.appGraph(navController: NavController, uploadHit: LegacyUploadHitRequests) {
    launchGraph(navController)
    authGraph(navController)
    rankingGraph(navController, uploadHit)
    metricsGraph(navController)
    profileGraph(navController)
    hitGraph(navController)
    settingsGraph(navController)
}
