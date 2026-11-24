package com.hitbosss.presentation.feature.metrics

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.hitbosss.presentation.navigation.LegacyScreen
import com.hitbosss.presentation.navigation.Routes

/** Pestaña Progreso (Físico y Fuerza), el detalle de evolución de Físico y el de Fuerza de la 3.x (hasta F7.7). */
fun NavGraphBuilder.metricsGraph(navController: NavController) {
    navigation<Routes.ProgressTab>(startDestination = Routes.ProgressHome) {
        composable<Routes.ProgressHome> {
            ProgressRoute(
                onOpenEvolution = { metric -> navController.navigate(Routes.PhysicalEvolution(metric.apiKey)) },
                onOpenStrengthDetail = { exercise -> navController.navigate(Routes.MetricDetail(exercise.apiName)) },
                onOpenUserProfile = { userId -> navController.navigate(Routes.UserProfile(userId)) },
            )
        }
    }

    // «Evolución de {métrica}» de Físico (MTF-10.2), sin barra de pestañas.
    composable<Routes.PhysicalEvolution> {
        PhysicalEvolutionRoute(onBack = { navController.popBackStack() })
    }

    // Detalle de un ejercicio de Fuerza (3.x hasta F7.7).
    composable<Routes.MetricDetail> {
        LegacyScreen {
            StrengthDetailScreen(
                onBack = { navController.popBackStack() },
                onOpenHit = { hitId -> navController.navigate(Routes.HitDetail(hitId)) },
            )
        }
    }
}
