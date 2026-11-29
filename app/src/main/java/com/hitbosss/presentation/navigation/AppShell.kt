package com.hitbosss.presentation.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.theme.HbMotion
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlin.math.sign
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * El `NavHost` de la app dentro de [MainScaffold]: la barra y su pestaña salen del destino actual y la pila ([tabOf]: la
 * ficha apilada lleva la pestaña de origen), el FAB solo en la raíz de Ranking (B1) y la cola de Toast global en
 * [LocalHbToastHostState]. Tocar la pestaña activa no hace nada en su raíz y vuelve a ella desde la ficha apilada
 * ([selectTab]).
 *
 * Transiciones (las de la 3.x; el Figma no las define, Q6 de ds-navigation-feedback): entre pestañas, barrido
 * horizontal de 280 ms hacia el lado de la pestaña elegida; el resto, la de «push» de 300 ms (entra por la derecha y la
 * de debajo se aparta un cuarto); Subir Hit entra desde abajo sobre la pantalla quieta (su grafo). Al salir del
 * splash (Launch), la pantalla nueva aparece con un fundido de 220 ms (`motion/duration/fast`, propuesta de login.md)
 * sobre el splash, que se queda entero debajo hasta el final (sin que se vea el fondo del shell entre los dos); la
 * barra y el FAB llegan después, cuando el splash ya no está.
 */
@Composable
internal fun AppShell(
    navController: NavHostController,
    startDestination: Any,
    onUploadHit: () -> Unit,
    modifier: Modifier = Modifier,
    toastHostState: SnackbarHostState = remember { SnackbarHostState() },
    builder: NavGraphBuilder.() -> Unit,
) {
    val currentEntry by navController.currentBackStackEntryAsState()
    // Mientras el splash sigue en pantalla (también durante el fundido de salida) no hay barra ni FAB: entran cuando el
    // splash se ha ido, no encima de él.
    val visibleEntries by navController.visibleEntries.collectAsState()
    val splashShown = visibleEntries.any { it.isLaunch() }
    // La ficha apilada (`Routes.UserProfile`) lleva la barra con la pestaña de origen (la raíz de debajo), salvo que la
    // propia pantalla pida ir sin ella ([HIDE_TAB_BAR]: «Enlace no disponible» y, por enlace, mientras carga; F15.7).
    val barHiddenFlow = remember(currentEntry) {
        currentEntry?.let { it.savedStateHandle.getStateFlow(HIDE_TAB_BAR, it.startsWithoutTabBar()) } ?: MutableStateFlow(false)
    }
    val barHidden by barHiddenFlow.collectAsState()
    val currentTab = currentEntry?.let { navController.tabOf(it.destination) }?.takeUnless { splashShown || barHidden }
    CompositionLocalProvider(LocalHbToastHostState provides toastHostState) {
        MainScaffold(
            selectedTab = currentTab,
            onSelectTab = { tab -> navController.selectTab(tab, currentTab) },
            // El FAB, solo en la raíz de Ranking (B1): no sobre la ficha apilada en ella.
            showUploadHit = currentTab == HbMainTab.Ranking &&
                currentEntry?.destination?.hasRoute(Routes.RankingHome::class) == true,
            onUploadHit = onUploadHit,
            toastHostState = toastHostState,
            modifier = modifier,
            containerColor = HbTheme.colors.bgCanvas,
        ) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                enterTransition = {
                    if (initialState.isLaunch()) launchEnter else tabDirection()?.let(::tabEnter) ?: pushEnter
                },
                exitTransition = {
                    when {
                        initialState.isLaunch() -> ExitTransition.None
                        // Subir Hit sube por encima: la de debajo se queda quieta hasta que la tapa.
                        targetState.isModal() -> ExitTransition.KeepUntilTransitionsFinished
                        else -> tabDirection()?.let(::tabExit) ?: pushExit
                    }
                },
                popEnterTransition = {
                    if (initialState.isModal()) EnterTransition.None else tabDirection()?.let(::tabEnter) ?: popEnter
                },
                popExitTransition = { tabDirection()?.let(::tabExit) ?: popExit },
                builder = builder,
            )
        }
    }
}

/** +1 si se va a una pestaña a la derecha, −1 a la izquierda; `null` si no es un cambio de pestaña. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabDirection(): Int? {
    val from = initialState.destination.mainTab() ?: return null
    val to = targetState.destination.mainTab() ?: return null
    return (to.ordinal - from.ordinal).sign.takeIf { it != 0 }
}

/** Pantalla modal que entra desde abajo con su propia transición (Subir Hit, UPL-09.1). */
private fun NavBackStackEntry.isModal(): Boolean = destination.hasRoute(Routes.UploadHit::class)

/** ¿Es el splash? (también lo usan los enlaces, [AppLinksEffect]: no se abren mientras se vea). */
internal fun NavBackStackEntry.isLaunch(): Boolean = destination.hasRoute(Routes.Launch::class)

private val launchEnter: EnterTransition = fadeIn(tween(HbMotion.durationFastMs))

private const val TAB_MS = 280
/** Duración de la transición «push» (y de la barra al irse o volver con ella, [MainScaffold]). */
internal const val PUSH_TRANSITION_MS = 300

private fun tabEnter(direction: Int): EnterTransition =
    slideInHorizontally(tween<IntOffset>(TAB_MS)) { width -> direction * width } + fadeIn(tween(TAB_MS))

private fun tabExit(direction: Int): ExitTransition =
    slideOutHorizontally(tween<IntOffset>(TAB_MS)) { width -> -direction * width } + fadeOut(tween(TAB_MS))

private val pushEnter: EnterTransition =
    slideInHorizontally(tween(PUSH_TRANSITION_MS)) { width -> width } + fadeIn(tween(PUSH_TRANSITION_MS))
private val pushExit: ExitTransition =
    slideOutHorizontally(tween(PUSH_TRANSITION_MS)) { width -> -width / 4 } + fadeOut(tween(PUSH_TRANSITION_MS))
private val popEnter: EnterTransition =
    slideInHorizontally(tween(PUSH_TRANSITION_MS)) { width -> -width / 4 } + fadeIn(tween(PUSH_TRANSITION_MS))
private val popExit: ExitTransition =
    slideOutHorizontally(tween(PUSH_TRANSITION_MS)) { width -> width } + fadeOut(tween(PUSH_TRANSITION_MS))
