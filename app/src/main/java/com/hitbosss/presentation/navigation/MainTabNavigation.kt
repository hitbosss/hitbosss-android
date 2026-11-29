package com.hitbosss.presentation.navigation

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.hitbosss.presentation.designsystem.components.HbMainTab

/** Grafo anidado de la pestaña (lo que se guarda y restaura al cambiar de pestaña). */
internal val HbMainTab.graphRoute: Any
    get() = when (this) {
        HbMainTab.Ranking -> Routes.RankingTab
        HbMainTab.Progress -> Routes.ProgressTab
        HbMainTab.Profile -> Routes.ProfileTab
    }

/** Pantalla raíz de la pestaña. */
internal val HbMainTab.homeRoute: Any
    get() = when (this) {
        HbMainTab.Ranking -> Routes.RankingHome
        HbMainTab.Progress -> Routes.ProgressHome
        HbMainTab.Profile -> Routes.ProfileHome
    }

/**
 * La pestaña de la barra si este destino la muestra por sí mismo; `null` en el resto. Son las tres pantallas raíz de
 * las pestañas; las que se apilan con barra dentro de una pestaña (la ficha, `Routes.UserProfile`) toman la de debajo,
 * [tabOf].
 */
fun NavDestination.mainTab(): HbMainTab? = when {
    hasRoute(Routes.RankingHome::class) -> HbMainTab.Ranking
    hasRoute(Routes.ProgressHome::class) -> HbMainTab.Progress
    hasRoute(Routes.ProfileHome::class) -> HbMainTab.Profile
    else -> null
}

/**
 * Clave del `SavedStateHandle` de una entrada de la pila: `true` = esa pantalla va sin barra aunque se apile en una
 * pestaña ([stacksInTab]). La pone la ficha abierta por un enlace mientras enseña «Enlace no disponible» (F15.7; el
 * Figma, 04.2 y 04.7, la dibuja sin barra) y, abierta por un enlace, desde el principio ([startsWithoutTabBar]). La lee
 * el shell ([AppShell]).
 */
const val HIDE_TAB_BAR = "hideTabBar"

/**
 * Valor de partida de [HIDE_TAB_BAR]: la ficha abierta por un enlace (`Routes.UserProfile.fromLink`) empieza sin barra,
 * para que no se vea mientras carga; la quita la propia ficha cuando se ve (F15.7).
 */
internal fun NavBackStackEntry.startsWithoutTabBar(): Boolean =
    destination.stacksInTab() && arguments?.getBoolean(Routes.UserProfile.FROM_LINK) == true

/** Pantallas que se apilan dentro de la pestaña de origen con su barra (profile.md PRF-06.1, PRF-07.1). */
internal fun NavDestination.stacksInTab(): Boolean = hasRoute(Routes.UserProfile::class)

/**
 * La pestaña que muestra la barra en [destination]: la suya si es una raíz ([mainTab]); en una pantalla que se apila en
 * la pestaña ([stacksInTab]), la de la raíz que haya debajo (Ranking está siempre al fondo y, encima, como mucho
 * Progreso o Perfil, [navigateToTab]), o Ranking si no hay ninguna (abierta en frío por un enlace); `null` = a pantalla
 * completa, sin barra. Sin leer la pila entera (`currentBackStack` es API restringida, F2.fix-1).
 */
internal fun NavController.tabOf(destination: NavDestination): HbMainTab? {
    destination.mainTab()?.let { return it }
    if (!destination.stacksInTab()) return null
    return when {
        hasEntry<Routes.ProfileHome>() -> HbMainTab.Profile
        hasEntry<Routes.ProgressHome>() -> HbMainTab.Progress
        else -> HbMainTab.Ranking
    }
}

private inline fun <reified T : Any> NavController.hasEntry(): Boolean = runCatching { getBackStackEntry<T>() }.isSuccess

/**
 * Tocar en la barra [tab] estando en [current] (la pestaña que se ve, [tabOf]): otra pestaña la abre
 * ([navigateToTab]); la misma, en su raíz, no hace nada, y en una pantalla apilada en ella vuelve a su raíz. Si la raíz
 * no está en la pila (ficha abierta en frío), abre la pestaña quitando todo lo de debajo: atrás no vuelve a la ficha.
 */
fun NavController.selectTab(tab: HbMainTab, current: HbMainTab?) {
    when {
        tab != current -> navigateToTab(tab)
        currentDestination?.mainTab() == tab -> Unit
        popBackStack(tab.homeRoute, inclusive = false) -> Unit
        else -> navigate(tab.graphRoute) { popUpTo(graph.id) { inclusive = true } }
    }
}

/**
 * Abre [tab] conservando el estado de cada pestaña: la pila de la pestaña que se deja se guarda (`saveState`) y la de
 * la que se abre se restaura. Ranking queda siempre en el fondo de la pila: «atrás» desde Progreso o Perfil vuelve a
 * Ranking y desde Ranking sale de la app.
 */
fun NavController.navigateToTab(tab: HbMainTab) {
    navigate(tab.graphRoute) {
        popUpTo<Routes.RankingHome> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Sale de la sesión a [route] (cerrar sesión, borrar la cuenta, sesión caducada): quita toda la pila, esté donde esté
 * (pestañas, ficha de competición…), y olvida el estado guardado de cada pestaña, para que la siguiente sesión empiece
 * de cero.
 */
fun NavController.leaveMainTo(route: Any) {
    navigate(route) { popUpTo(graph.id) { inclusive = true } }
    clearBackStack<Routes.RankingTab>()
    clearBackStack<Routes.ProgressTab>()
    clearBackStack<Routes.ProfileTab>()
}
