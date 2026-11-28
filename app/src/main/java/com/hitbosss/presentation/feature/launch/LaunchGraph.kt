package com.hitbosss.presentation.feature.launch

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.hitbosss.presentation.feature.forceupdate.ForceUpdateRoute
import com.hitbosss.presentation.navigation.ExpiredSession
import com.hitbosss.presentation.navigation.Routes
import com.hitbosss.presentation.navigation.openSignInAtLaunchExpired

/**
 * Arranque: el splash (Launch) decide el destino (versión mínima → sesión → `GET /login`) mientras anima la marca y se
 * quita de la pila; con la sesión caducada, Iniciar sesión con el aviso y Acceso debajo (Login/Flujo 10.4). La
 * transición de salida (fundido de la pantalla nueva sobre el splash) está en `AppShell`.
 */
fun NavGraphBuilder.launchGraph(navController: NavController) {
    composable<Routes.Launch> {
        SplashRoute(
            onFinished = { target, expired ->
                val route: Any = when (target) {
                    LaunchTarget.LOADING -> return@SplashRoute
                    LaunchTarget.FORCE_UPDATE -> Routes.ForceUpdate
                    LaunchTarget.ACCESS -> Routes.Access()
                    LaunchTarget.ACCESS_OFFLINE -> Routes.Access(offline = true)
                    LaunchTarget.COMPLETE_PROFILE -> Routes.CompleteProfile
                    LaunchTarget.MAIN -> Routes.RankingTab
                    LaunchTarget.SIGN_IN_EXPIRED -> {
                        navController.openSignInAtLaunchExpired(
                            expired ?: ExpiredSession(uid = null, email = "", google = false),
                        )
                        return@SplashRoute
                    }
                }
                navController.navigate(route) { popUpTo<Routes.Launch> { inclusive = true } }
            },
        )
    }

    composable<Routes.ForceUpdate> { ForceUpdateRoute() }
}
