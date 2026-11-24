package com.hitbosss.presentation.feature.profile

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.hitbosss.domain.model.UserRef
import com.hitbosss.presentation.navigation.Routes

/** Pestaña Perfil (mi ficha) y el perfil de otro competidor (la misma ficha, apilada en la pestaña de origen). */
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
            onEditHitStart = { hitId -> navController.navigate(Routes.EditHitStart(hitId)) },
            )
        }
    }

    // El ViewModel lee `userId`, `username`, `origin` y la cabecera de reserva de la ruta.
    composable<Routes.UserProfile> {
        ProfileRoute(
            onShare = {},
            onEditProfile = { navController.navigate(Routes.EditProfile) },
            onOpenSettings = { navController.navigate(Routes.Settings) },
            onBack = { navController.popBackStack() },
            onOpenHit = { hitId -> navController.navigate(Routes.HitDetail(hitId)) },
            onEditHitStart = { hitId -> navController.navigate(Routes.EditHitStart(hitId)) },
        )
    }
}

/**
 * La ficha de [user] apilada encima de lo que haya (profile.md PRF-06.1), con la etiqueta de [origin] y lo que ya se sabe
 * de él para la cabecera si la ficha no carga (H13).
 */
fun NavController.openUserProfile(user: UserRef, origin: ProfileOrigin) {
    navigate(
        Routes.UserProfile(
            userId = user.id,
            username = user.username,
            origin = origin.name,
            profilePic = user.profilePic,
            countryCode = user.countryCode,
        ),
    )
}
