package com.hitbosss.presentation.feature.hit

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.hitbosss.presentation.navigation.LegacyScreen
import com.hitbosss.presentation.navigation.Routes

/**
 * Pantallas de la 3.x que siguen (editar un HIT subido desde el perfil, HITs guardados; sus ViewModels leen los
 * argumentos de la ruta) y Ver Hit.
 */
fun NavGraphBuilder.hitGraph(navController: NavController) {
    composable<Routes.EditVideo> {
        LegacyScreen {
            EditVideoScreen(
                onClose = { navController.popBackStack() },
                onUploaded = { navController.popBackStack() },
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
