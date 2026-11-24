package com.hitbosss.presentation.feature.metrics

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.hitbosss.presentation.navigation.LegacyScreen
import com.hitbosss.presentation.navigation.Routes

/** Pestaña Progreso (la antigua «Métricas») y el detalle de Fuerza de la 3.x. */
fun NavGraphBuilder.metricsGraph(navController: NavController) {
    navigation<Routes.ProgressTab>(startDestination = Routes.ProgressHome) {
        composable<Routes.ProgressHome> {
            ProgressRoute(
                onOpenStrengthDetail = { exercise -> navController.navigate(Routes.MetricDetail(exercise)) },
                onOpenUserProfile = { userId -> navController.navigate(Routes.UserProfile(userId)) },
                onOpenHit = { hitId -> navController.navigate(Routes.HitDetail(hitId)) },
            )
        }
    }

    // Detalle de un ejercicio de Fuerza (3.x hasta F7.7). El de Físico llega con F7.4a.
    composable<Routes.MetricDetail> {
        LegacyScreen {
            StrengthDetailScreen(
                onBack = { navController.popBackStack() },
                onOpenHit = { hitId -> navController.navigate(Routes.HitDetail(hitId)) },
            )
        }
    }
}
