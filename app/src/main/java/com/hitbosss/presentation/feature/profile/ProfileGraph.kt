package com.hitbosss.presentation.feature.profile

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.hitbosss.presentation.navigation.Routes

/** Pestaña Perfil (mi ficha) y el perfil de otro competidor (la misma ficha; sus opciones llegan con F6.3). */
fun NavGraphBuilder.profileGraph(navController: NavController) {
    navigation<Routes.ProfileTab>(startDestination = Routes.ProfileHome) {
        composable<Routes.ProfileHome> {
            ProfileRoute(
                // Compartir perfil (hoja del cromo, PRF-03.1) llega con F6.5: el icono se ve y no hace nada.
                onShare = {},
                onEditProfile = { navController.navigate(Routes.EditProfile) },
                onOpenSettings = { navController.navigate(Routes.Settings) },
                onBack = { navController.popBackStack() },
                onOpenHit = { hitId -> navController.navigate(Routes.HitDetail(hitId)) },
            )
        }
    }

    // El ViewModel lee `userId` de la ruta.
    composable<Routes.UserProfile> {
        ProfileRoute(
            onShare = {},
            onEditProfile = { navController.navigate(Routes.EditProfile) },
            onOpenSettings = { navController.navigate(Routes.Settings) },
            onBack = { navController.popBackStack() },
            onOpenHit = { hitId -> navController.navigate(Routes.HitDetail(hitId)) },
        )
    }
}
