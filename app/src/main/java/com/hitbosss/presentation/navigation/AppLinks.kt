package com.hitbosss.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.toRoute
import com.hitbosss.core.deeplink.AppLink
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.feature.hit.VISIBLE_HIT_ID

/**
 * La parte del shell de los enlaces (F2.4): le dice a [links] dónde está el usuario y abre el enlace cuando toca. El
 * splash cuenta mientras se vea (en frío, el enlace espera a que acabe su fundido, en vez de navegar encima de él). Con
 * la actividad parada no se abre: espera a que vuelva a verse (si hay otra ventana de la app delante, la abre ella).
 */
@Composable
internal fun AppLinksEffect(
    navController: NavController,
    links: AppLinksViewModel,
    onPublishedHit: (AppLink.PublishedHit) -> Unit = { navController.openAppLink(it) },
) {
    val entry by navController.currentBackStackEntryAsState()
    val visibleEntries by navController.visibleEntries.collectAsState()
    val destination = entry?.destination
    val area = destination.sessionArea()
    val splashGone = visibleEntries.none { it.isLaunch() }
    val inApp = destination.opensAppLinks() && splashGone
    val inAccess = area == SessionArea.Access && splashGone
    // En cada composición, para que el paso por la app no se pierda aunque dure un frame (salir de la sesión).
    SideEffect { links.onLocationChanged(area, inApp, inAccess) }

    val link by links.toOpen.collectAsStateWithLifecycle(initialValue = null)
    LaunchedEffect(link) {
        val open = link ?: return@LaunchedEffect
        if (!links.take(open)) return@LaunchedEffect
        // «Ver Hit» de la notificación: el modal «Hit publicado» lo pone el shell encima de lo que haya (UPL-09.9).
        if (open is AppLink.PublishedHit) onPublishedHit(open) else navController.openAppLink(open)
    }
}

/**
 * ¿Se puede abrir un enlace en este destino? En la app, sí; en el splash, Acceso, la ficha de competición y la
 * actualización obligatoria, no (espera). Las rutas nuevas de la app no hace falta añadirlas.
 */
internal fun NavDestination?.opensAppLinks(): Boolean =
    sessionArea() == SessionArea.Session && this?.hasRoute(Routes.CompleteProfile::class) != true

/**
 * Lleva a [link]. El Hit abre Ver Hit apilado encima de lo que haya, sin sacar nada (si ya está abierto ese mismo Hit,
 * no se repite; el formato del enlace de Hit está por confirmar, [AppLink.Hit]). El perfil por nombre abre su ficha
 * apilada encima de lo que haya (`GET /v2/users/by-username/{username}`; si ya se ve esa misma, nada). Un enlace
 * desconocido va a Ranking. El de recuperar contraseña abre «Crea una nueva contraseña» encima de lo que haya; un enlace
 * nuevo sustituye a la que ya estuviera abierta.
 */
internal fun NavController.openAppLink(link: AppLink) {
    when (link) {
        is AppLink.Hit -> openHit(link.hitId, fromLink = true)
        // Sin el modal (lo abre el shell, [AppLinksEffect]): Ver Hit. No es un enlace compartido: es tu Hit recién publicado.
        is AppLink.PublishedHit -> openHit(link.hitId, fromLink = false)
        is AppLink.Profile -> openProfile(link.username)
        AppLink.Ranking -> openRanking()
        is AppLink.LegacyProfile -> navigate(Routes.UserProfile(link.userId, fromLink = true))
        AppLink.PendingHits -> navigate(Routes.PendingHits) { launchSingleTop = true }
        is AppLink.ResetPassword -> navigate(Routes.NewPassword(link.oobCode)) {
            popUpTo<Routes.NewPassword> { inclusive = true }
        }
    }
}

/** La ficha de [username] encima de lo que haya; si es la que ya se ve (abierta por ese nombre), nada. */
private fun NavController.openProfile(username: String) {
    val current = currentBackStackEntry
    val showing = current?.destination?.hasRoute(Routes.UserProfile::class) == true &&
        current.toRoute<Routes.UserProfile>().username == username
    if (!showing) navigate(Routes.UserProfile(username = username, fromLink = true))
}

/**
 * Ver Hit de [hitId] encima de lo que haya; si es el que ya se ve, nada. Con el carrusel (F13.2) cuenta el Hit de la
 * página visible ([VISIBLE_HIT_ID] en la entrada de la pila), no el que abrió la ruta.
 */
private fun NavController.openHit(hitId: Int, fromLink: Boolean) {
    val current = currentBackStackEntry
    val showing = current?.destination?.hasRoute(Routes.HitDetail::class) == true &&
        (current.savedStateHandle.get<Int>(VISIBLE_HIT_ID) ?: current.toRoute<Routes.HitDetail>().hitId) == hitId
    if (!showing) navigate(Routes.HitDetail(hitId, fromLink = fromLink))
}

/**
 * «Ir al ranking» y la flecha atrás de «Enlace no disponible» (F15.7; Perfil · Flujo 04 y Compartir · Flujo 18): quita
 * la pantalla del enlace y va a Ranking como un enlace desconocido ([openRanking]).
 */
internal fun NavController.leaveLinkToRanking() {
    // Sin Ranking debajo (no debería pasar: la app siempre entra por Ranking), se abre la pestaña quitando la pila.
    if (runCatching { getBackStackEntry<Routes.RankingHome>() }.isFailure) {
        navigate(Routes.RankingTab) { popUpTo(graph.id) { inclusive = true } }
        return
    }
    popBackStack()
    openRanking()
}

/**
 * La pestaña Ranking como se cambia de pestaña ([navigateToTab]): las otras guardan su pila y Ranking restaura la suya.
 * Si el usuario ya está en la pestaña Ranking (en su raíz o con una pantalla apilada encima: grabar un Hit, revisar el
 * vídeo, un perfil…), no se toca nada: ni se pierde lo que haya a medias ni se recrean sus pantallas (cámara,
 * reproductor). La pestaña se mira en la pila (raíces de pestaña), no en el destino actual.
 */
private fun NavController.openRanking() {
    // Ranking siempre está al fondo de la pila: la pestaña actual es otra si su raíz está apilada encima.
    val inOtherTab = runCatching { getBackStackEntry<Routes.ProgressHome>() }.isSuccess ||
        runCatching { getBackStackEntry<Routes.ProfileHome>() }.isSuccess
    if (inOtherTab) navigateToTab(HbMainTab.Ranking)
}
