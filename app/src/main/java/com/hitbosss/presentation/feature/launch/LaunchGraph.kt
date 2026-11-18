package com.hitbosss.presentation.feature.launch

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.feature.forceupdate.ForceUpdateScreen
import com.hitbosss.presentation.navigation.LegacyScreen
import com.hitbosss.presentation.navigation.Routes

/** Arranque: Launch decide el destino (versión mínima → sesión → `GET /login`) y se quita de la pila. */
fun NavGraphBuilder.launchGraph(navController: NavController) {
    composable<Routes.Launch> {
        val viewModel: LaunchViewModel = hiltViewModel()
        val target by viewModel.target.collectAsStateWithLifecycle()
        LegacyScreen(edgeToEdge = true, navigationBarStyle = HbStatusBarStyle.Light) { LaunchScreen() }
        LaunchedEffect(target) {
            val route: Any = when (target) {
                LaunchTarget.LOADING -> return@LaunchedEffect
                LaunchTarget.FORCE_UPDATE -> Routes.ForceUpdate
                LaunchTarget.WELCOME -> Routes.Welcome
                LaunchTarget.COMPLETE_PROFILE -> Routes.CompleteProfile
                LaunchTarget.MAIN -> Routes.RankingTab
            }
            navController.navigate(route) { popUpTo<Routes.Launch> { inclusive = true } }
        }
    }

    composable<Routes.ForceUpdate> { LegacyScreen { ForceUpdateScreen() } }
}
