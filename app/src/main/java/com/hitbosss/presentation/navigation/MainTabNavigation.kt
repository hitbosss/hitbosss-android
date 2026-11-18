package com.hitbosss.presentation.navigation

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

/**
 * La pestaña de la barra si este destino la muestra; `null` en las pantallas a pantalla completa (sin barra). Hoy, las
 * tres pantallas raíz de las pestañas; las fases que apilen pantallas con barra dentro de una pestaña las añaden aquí.
 */
fun NavDestination.mainTab(): HbMainTab? = when {
    hasRoute(Routes.RankingHome::class) -> HbMainTab.Ranking
    hasRoute(Routes.ProgressHome::class) -> HbMainTab.Progress
    hasRoute(Routes.ProfileHome::class) -> HbMainTab.Profile
    else -> null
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
