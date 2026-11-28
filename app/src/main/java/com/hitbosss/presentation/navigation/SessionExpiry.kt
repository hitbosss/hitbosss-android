package com.hitbosss.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import com.hitbosss.R
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType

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
 * La cuenta cuya sesión caducó: lo que necesita Iniciar sesión para el aviso en línea (Login/Flujo 10.4). [uid] `null`
 * si no se llegó a saber (no se vuelve a ninguna pantalla).
 */
data class ExpiredSession(val uid: String?, val email: String, val google: Boolean)

internal fun AuthUser.toExpiredSession() = ExpiredSession(uid = uid, email = email.orEmpty(), google = google)

/**
 * La parte del shell de la sesión caducada en mitad del uso (Login/Flujo 10.3): le dice a [session] dónde está el
 * usuario, pinta el diálogo «Tu sesión ha caducado» (Dialog Default con un solo botón; atrás y tocar fuera no lo
 * cierran: el usuario tiene que actuar) y, tras «Iniciar sesión», abre Iniciar sesión encima de la pantalla donde
 * estaba ([openSignInAfterExpiry]). Mientras se graba un Hit (Grabar), el diálogo espera a que se deje de grabar. Con la
 * actividad parada, la navegación espera a que vuelva a estar visible.
 */
@Composable
internal fun SessionExpiryEffect(navController: NavController, session: SessionViewModel) {
    val entry by navController.currentBackStackEntryAsState()
    val area = entry?.destination.sessionArea()
    val recording = entry?.destination?.hasRoute(Routes.RecordHit::class) == true
    LaunchedEffect(session, area, recording) { session.onAreaChanged(area, dialogAllowed = !recording) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(session, navController, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            session.openSignIn.collect { navController.openSignInAfterExpiry(it) }
        }
    }

    val dialog by session.dialog.collectAsStateWithLifecycle()
    if (dialog) SessionExpiredDialog(onSignIn = session::onSignInFromDialog)
}

/** 10.3: «Tu sesión ha caducado» con «Iniciar sesión» como única acción. */
@Composable
internal fun SessionExpiredDialog(onSignIn: () -> Unit) {
    HbDialog(
        type = HbDialogType.Default,
        title = stringResource(R.string.auth_session_expired_title),
        message = stringResource(R.string.auth_session_expired_dialog_message),
        confirmText = stringResource(R.string.auth_sign_in),
        onConfirm = onSignIn,
        onDismissRequest = {},
        dismissText = null,
        dismissOnClickOutside = false,
    )
}

/**
 * Tras el diálogo de 10.3: Iniciar sesión con el aviso y el correo de [session], **encima** de la pantalla donde
 * estaba. Si vuelve a entrar con la misma cuenta, vuelve a ella; si no, la pila se limpia (`AuthGraph`). Sin la cuenta
 * ([ExpiredSession.uid] `null`) no se sabría si volver: como al abrir la app ([openSignInAtLaunchExpired]).
 */
internal fun NavController.openSignInAfterExpiry(session: ExpiredSession) {
    if (session.uid == null) {
        leaveMainTo(Routes.Access())
        navigate(Routes.SignIn(email = session.email, sessionExpired = true, expiredWithGoogle = session.google))
        return
    }
    navigate(
        Routes.SignIn(
            email = session.email,
            sessionExpired = true,
            expiredWithGoogle = session.google,
            returnUid = session.uid.orEmpty(),
        ),
    ) { launchSingleTop = true }
}

/**
 * Al abrir la app con la sesión caducada (10.4): directo a Iniciar sesión con el aviso y el correo, con Acceso debajo
 * (atrás vuelve a Acceso, como al llegar desde él). El splash sale de la pila.
 */
internal fun NavController.openSignInAtLaunchExpired(session: ExpiredSession) {
    navigate(Routes.Access()) { popUpTo<Routes.Launch> { inclusive = true } }
    navigate(Routes.SignIn(email = session.email, sessionExpired = true, expiredWithGoogle = session.google))
}
