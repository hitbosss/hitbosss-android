package com.hitbosss.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.hitbosss.presentation.designsystem.components.HbCoachMarkTargets
import com.hitbosss.presentation.designsystem.components.LocalHbCoachMarkTargets
import com.hitbosss.presentation.feature.auth.authGraph
import com.hitbosss.presentation.feature.forceupdate.ForceUpdateEffect
import com.hitbosss.presentation.feature.hit.hitGraph
import com.hitbosss.presentation.feature.hit.share.ShareHitViewModel
import com.hitbosss.presentation.feature.launch.launchGraph
import com.hitbosss.presentation.feature.maintenance.MaintenanceHost
import com.hitbosss.presentation.feature.maintenance.MaintenanceViewModel
import com.hitbosss.presentation.feature.maintenance.maintenanceShown
import com.hitbosss.presentation.feature.metrics.metricsGraph
import com.hitbosss.presentation.feature.profile.profileGraph
import com.hitbosss.presentation.feature.ranking.rankingGraph
import com.hitbosss.presentation.feature.settings.settingsGraph
import com.hitbosss.presentation.feature.upload.BehindPublishedModal
import com.hitbosss.presentation.feature.upload.UploadStatusHost
import com.hitbosss.presentation.feature.upload.UploadStatusViewModel
import com.hitbosss.presentation.feature.upload.openUploadHit
import com.hitbosss.presentation.feature.upload.uploadGraph

/**
 * Grafo de la app: el shell ([AppShell]: barra, FAB, Toast) con un grafo por área (A6). Arranca en Launch, que decide
 * el destino. Si caduca la sesión, el diálogo «Tu sesión ha caducado» lleva a Iniciar sesión ([SessionExpiryEffect]).
 * Los enlaces (`hitbosss://`) se abren con el usuario en la app ([AppLinksEffect]). La subida en segundo plano se ve
 * encima del shell ([UploadStatusHost]) y, con el API en mantenimiento, la pantalla de mantenimiento encima de todo
 * ([MaintenanceHost]). Si al volver a la app la versión ya no vale, a la actualización obligatoria ([ForceUpdateEffect]).
 */
@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    session: SessionViewModel = hiltViewModel(),
    links: AppLinksViewModel = hiltViewModel(),
    uploads: UploadStatusViewModel = hiltViewModel(),
    shareHit: ShareHitViewModel = hiltViewModel(),
    maintenance: MaintenanceViewModel = hiltViewModel(),
) {
    val toastHostState = remember { SnackbarHostState() }
    AppLinksEffect(navController, links, onPublishedHit = uploads::onOpenPublished)
    SessionExpiryEffect(navController, session)
    val uploadState by uploads.state.collectAsStateWithLifecycle()
    val maintenanceShown = maintenanceShown(navController, maintenance)
    // Versión mínima al volver del segundo plano (Login/Flujo 10.1): la consulta es la del mantenimiento.
    val forceUpdate by maintenance.forceUpdate.collectAsStateWithLifecycle()
    ForceUpdateEffect(navController, forceUpdate)
    // Lo que pueden resaltar los tutoriales (TUT): la pantalla, el FAB del shell y las hojas.
    val coachMarkTargets = remember { HbCoachMarkTargets() }
    CompositionLocalProvider(LocalHbCoachMarkTargets provides coachMarkTargets) {
        Box {
            // Con el modal «Hit publicado» abierto, TalkBack no recorre ni activa lo de debajo.
            BehindPublishedModal(hidden = uploadState.published != null || maintenanceShown) {
                AppShell(
                    navController = navController,
                    startDestination = Routes.Launch,
                    onUploadHit = navController::openUploadHit,
                    toastHostState = toastHostState,
                ) {
                    appGraph(navController, publishedHitShown = { uploadState.published != null })
                }
            }
            // Encima del shell (01-architecture §3, upload.md UPL-09.9): chip de la subida y modal «Hit publicado».
            BehindPublishedModal(hidden = maintenanceShown) {
                UploadStatusHost(navController, toastHostState, uploads, shareHit)
            }
            // Encima de todo (Login/Flujo 10.2): la pantalla de mantenimiento mientras el API lo esté.
            MaintenanceHost(maintenance, shown = maintenanceShown)
        }
    }
}

/** Los grafos de las áreas (A6: uno por área, en su paquete). */
/**
 * @param publishedHitShown el modal «Hit publicado» está abierto encima de todo (el tutorial del Ranking espera).
 */
internal fun NavGraphBuilder.appGraph(navController: NavController, publishedHitShown: () -> Boolean = { false }) {
    launchGraph(navController)
    authGraph(navController)
    rankingGraph(navController, publishedHitShown)
    metricsGraph(navController)
    profileGraph(navController)
    hitGraph(navController)
    uploadGraph(navController)
    settingsGraph(navController)
}
