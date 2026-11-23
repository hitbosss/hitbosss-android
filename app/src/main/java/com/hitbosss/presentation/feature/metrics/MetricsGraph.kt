package com.hitbosss.presentation.feature.metrics

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.feature.main.LegacyMainTab
import com.hitbosss.presentation.navigation.LegacyScreen
import com.hitbosss.presentation.navigation.Routes

/** Pestaña Progreso (la antigua «Métricas») y el detalle de cada métrica. */
fun NavGraphBuilder.metricsGraph(navController: NavController) {
    navigation<Routes.ProgressTab>(startDestination = Routes.ProgressHome) {
        composable<Routes.ProgressHome> { entry ->
            LegacyMainTab(navController, entry, HbMainTab.Progress) {
                MetricsScreen(
                    onOpenDetail = { type -> navController.navigate(Routes.MetricDetail(type)) },
                    onOpenUserProfile = { userId -> navController.navigate(Routes.UserProfile(userId)) },
                    onOpenHit = { hitId -> navController.navigate(Routes.HitDetail(hitId)) },
                )
            }
        }
    }

    composable<Routes.MetricDetail> { entry ->
        // Físico (weight/fat/muscle) → detalle de composición; cualquier otro type = ejercicio → detalle de fuerza.
        val type = entry.toRoute<Routes.MetricDetail>().type
        LegacyScreen {
            if (type in listOf("weight", "fat", "muscle")) {
                MetricDetailScreen(onBack = { navController.popBackStack() })
            } else {
                StrengthDetailScreen(
                    onBack = { navController.popBackStack() },
                    onOpenHit = { hitId -> navController.navigate(Routes.HitDetail(hitId)) },
                )
            }
        }
    }
}
