package com.hitbosss.presentation.feature.hit

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.hitbosss.presentation.navigation.LegacyScreen
import com.hitbosss.presentation.navigation.Routes

/**
 * Subida de la 3.x (grabar, revisar el vídeo y HITs guardados; sus ViewModels leen los argumentos de la ruta) y Ver Hit.
 */
fun NavGraphBuilder.hitGraph(navController: NavController) {
    composable<Routes.RecordHit> { entry ->
        val route = entry.toRoute<Routes.RecordHit>()
        LegacyScreen {
            RecordHitScreen(
                onClose = { navController.popBackStack() },
                // Tras grabar se va a "Divide el vídeo en dos partes" (no sube directo, igual que iOS).
                onRecorded = { path -> navController.navigate(Routes.EditVideo.newHit(route.exercise, route.weight, path)) },
            )
        }
    }

    composable<Routes.EditVideo> { entry ->
        // En modo edición (desde el perfil) no hay RecordHit en la pila: se vuelve atrás directamente.
        val isEdit = entry.toRoute<Routes.EditVideo>().context.startsWith("edit")
        LegacyScreen {
            EditVideoScreen(
                onClose = { navController.popBackStack() },
                // Un Hit nuevo vuelve al Ranking (UPL-09.7): se quita también Subir Hit si se llegó desde allí.
                onUploaded = {
                    when {
                        isEdit -> navController.popBackStack()
                        !navController.popBackStack<Routes.UploadHit>(inclusive = true) ->
                            navController.popBackStack<Routes.RecordHit>(inclusive = true)
                    }
                },
            )
        }
    }

    composable<Routes.SavedHits> {
        LegacyScreen { SavedHitsScreen(onBack = { navController.popBackStack() }) }
    }

    // Ver Hit (RNK-07.1): a pantalla completa, sin barra; su ViewModel lee `hitId` de la ruta.
    composable<Routes.HitDetail> {
        HitDetailRoute(onBack = { navController.popBackStack() })
    }
}
