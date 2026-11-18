package com.hitbosss.presentation.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.showHbToast
import kotlinx.coroutines.launch

/** Dónde está el usuario, para saber qué hacer si caduca la sesión ([SessionViewModel]). */
enum class SessionArea {
    /** El splash decide el destino (o la navegación aún no ha empezado). */
    Launch,

    /**
     * Acceso (crear cuenta o iniciar sesión), iniciar sesión, crear cuenta, recuperar contraseña y crear una nueva. Sin
     * sesión que cerrar.
     */
    Access,

    /** Actualización obligatoria: bloquea la app; no se sale de ella. */
    Blocking,

    /** Todo lo demás pide sesión (pestañas, ficha de competición, ajustes, subir…). */
    Session,
}

/** El área de este destino; sin destino, [SessionArea.Launch]. Las rutas nuevas con sesión no hace falta añadirlas. */
internal fun NavDestination?.sessionArea(): SessionArea = when {
    this == null || hasRoute(Routes.Launch::class) -> SessionArea.Launch
    hasRoute(Routes.ForceUpdate::class) -> SessionArea.Blocking
    hasRoute(Routes.Access::class) || hasRoute(Routes.SignIn::class) || hasRoute(Routes.SignUp::class) ||
        hasRoute(Routes.RecoverPassword::class) || hasRoute(Routes.NewPassword::class) -> SessionArea.Access
    else -> SessionArea.Session
}

/**
 * La parte del shell de la sesión caducada (F2.3): le dice a [session] dónde está el usuario y, cuando pide volver a
 * Acceso, sale de la sesión ([leaveMainTo]: pila limpia y sin el estado de las pestañas) y pone el Toast «Tu sesión ha
 * expirado. Vuelve a iniciar sesión.» en la cola global ([toastHostState]). El Figma no dibuja la sesión caducada
 * (Login/Flujo 10, no exportado): Toast Info con su icono, sin acción (B6). Con la actividad parada, la salida espera a
 * que vuelva a estar visible, para que se vea el aviso.
 */
@Composable
internal fun SessionExpiryEffect(
    navController: NavController,
    session: SessionViewModel,
    toastHostState: SnackbarHostState,
) {
    val entry by navController.currentBackStackEntryAsState()
    val area = entry?.destination.sessionArea()
    LaunchedEffect(session, area) { session.onAreaChanged(area) }

    val message = stringResource(R.string.err_session_expired)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(session, navController, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            session.leaveToAccess.collect {
                navController.leaveMainTo(Routes.Access())
                launch { toastHostState.showHbToast(HbToastType.Info, message) }
            }
        }
    }
}
