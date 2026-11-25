package com.hitbosss.presentation.feature.metrics

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.hitbosss.presentation.navigation.Routes

/**
 * Pestaña Progreso (Físico y Fuerza) y los detalles de evolución de Físico y de Fuerza. «Convertir en Hit» de un registro
 * de Fuerza abre Subir Hit con su ejercicio y su desglose (MTS-20.2, Ranking F13).
 */
fun NavGraphBuilder.metricsGraph(navController: NavController) {
    navigation<Routes.ProgressTab>(startDestination = Routes.ProgressHome) {
        composable<Routes.ProgressHome> {
            ProgressRoute(
                onOpenEvolution = { metric -> navController.navigate(Routes.PhysicalEvolution(metric.apiKey)) },
                onOpenStrengthDetail = { exercise -> navController.navigate(Routes.StrengthEvolution(exercise.apiName)) },
                onOpenUserProfile = { userId -> navController.navigate(Routes.UserProfile(userId)) },
                onConvertToHit = { record ->
                    navController.navigate(
                        Routes.UploadHit(
                            exercise = record.exercise.apiName,
                            unit = record.total.unit.apiName,
                            bar = record.bar.value.toString(),
                            plates = record.plates.value.toString(),
                        ),
                    ) { launchSingleTop = true }
                },
            )
        }
    }

    // «Evolución de {métrica}» de Físico (MTF-10.2), sin barra de pestañas.
    composable<Routes.PhysicalEvolution> {
        PhysicalEvolutionRoute(onBack = { navController.popBackStack() })
    }

    // «Evolución · {ejercicio}» de Fuerza (MTS-17.1), sin barra de pestañas.
    composable<Routes.StrengthEvolution> {
        StrengthEvolutionRoute(onBack = { navController.popBackStack() })
    }
}
