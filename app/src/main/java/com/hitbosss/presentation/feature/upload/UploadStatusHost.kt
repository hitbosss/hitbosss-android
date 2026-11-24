package com.hitbosss.presentation.feature.upload

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.feature.hit.share.ShareHitHost
import com.hitbosss.presentation.feature.hit.share.ShareHitViewModel
import com.hitbosss.presentation.feature.ranking.showRankingOf
import com.hitbosss.presentation.navigation.Routes
import com.hitbosss.presentation.navigation.isLaunch
import com.hitbosss.presentation.navigation.opensAppLinks
import kotlinx.coroutines.launch

/**
 * La subida en la raíz de la app (encima del shell): el chip de la subida en curso, los Toast de pausa, error y
 * cancelada y el modal «Hit publicado» ([UploadStatusViewModel]) con su «Compartir» ([ShareHitViewModel]). Solo con
 * el usuario en la app (como los enlaces); el modal, además, no se pone encima de la cámara mientras se graba otro Hit
 * (sale al terminar; propuesta) y el chip tampoco (la cámara tiene su HUD arriba).
 *
 * «Ver» de los Toast lleva a Hits pendientes ([Routes.PendingHits]).
 */
@Composable
internal fun UploadStatusHost(
    navController: NavController,
    toastHostState: SnackbarHostState,
    viewModel: UploadStatusViewModel,
    share: ShareHitViewModel,
) {
    val entry by navController.currentBackStackEntryAsState()
    val visibleEntries by navController.visibleEntries.collectAsState()
    val destination = entry?.destination
    val inApp = destination.opensAppLinks() && visibleEntries.none { it.isLaunch() }
    val recording = destination?.hasRoute(Routes.RecordHit::class) == true
    SideEffect { viewModel.onLocationChanged(inApp = inApp, modalAllowed = !recording) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                UploadStatusEvent.Paused -> scope.launch {
                    toastHostState.showHbToast(
                        HbToastType.Info,
                        context.getString(R.string.upload_toast_paused),
                        icon = HbIcons.WifiOff,
                    )
                }
                UploadStatusEvent.Failed, UploadStatusEvent.Cancelled -> scope.launch {
                    val result = toastHostState.showHbToast(
                        if (event == UploadStatusEvent.Failed) HbToastType.Error else HbToastType.Info,
                        context.getString(
                            if (event == UploadStatusEvent.Failed) R.string.upload_toast_failed
                            else R.string.upload_toast_cancelled,
                        ),
                        actionLabel = context.getString(R.string.upload_notif_view),
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        navController.navigate(Routes.PendingHits) { launchSingleTop = true }
                    }
                }
                is UploadStatusEvent.ShowRanking -> navController.showRankingOf(event.sport, event.exercise)
                is UploadStatusEvent.OpenHit -> navController.navigate(Routes.HitDetail(event.hitId))
            }
        }
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    if (!recording) state.chip?.let { UploadChipOverlay(it) }
    state.published?.let { hit ->
        HbHitPublishedModal(
            hit = hit,
            onViewRanking = { viewModel.onPublishedClosed(viewRanking = true) },
            onShare = { share.share(hit.hitId) },
            onDismiss = { viewModel.onPublishedClosed(viewRanking = false) },
        )
    }
    // «Compartir» del modal: la hoja mientras se genera sale encima (es otra ventana).
    ShareHitHost(share, toastHostState)
}

/**
 * Lo que queda debajo del modal «Hit publicado»: con [hidden], fuera del árbol de accesibilidad (TalkBack no lo
 * recorre ni lo activa; los toques ya los para el velo).
 */
@Composable
internal fun BehindPublishedModal(hidden: Boolean, content: @Composable () -> Unit) {
    Box(if (hidden) Modifier.clearAndSetSemantics {} else Modifier) { content() }
}
