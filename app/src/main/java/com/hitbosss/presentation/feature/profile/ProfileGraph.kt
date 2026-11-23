package com.hitbosss.presentation.feature.profile

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.feature.main.LegacyMainTab
import com.hitbosss.presentation.navigation.LegacyScreen
import com.hitbosss.presentation.navigation.Routes

/** Pestaña Perfil (mi ficha) y el perfil de otro competidor. */
fun NavGraphBuilder.profileGraph(navController: NavController) {
    navigation<Routes.ProfileTab>(startDestination = Routes.ProfileHome) {
        composable<Routes.ProfileHome> { entry ->
            LegacyMainTab(navController, entry, HbMainTab.Profile) {
                ProfileScreen(
                    onOpenSettings = { navController.navigate(Routes.Settings) },
                    onEditProfile = { navController.navigate(Routes.EditProfile) },
                    onEditHit = { e ->
                        navController.navigate(
                            Routes.EditVideo.uploadedHit(e.exercise, e.weight, e.hitId, e.performedAt, e.localPath),
                        )
                    },
                    onOpenHit = { hitId -> navController.navigate(Routes.HitDetail(hitId)) },
                )
            }
        }
    }

    // El ViewModel lee `userId` de la ruta.
    composable<Routes.UserProfile> {
        LegacyScreen {
            ProfileScreen(
                onBack = { navController.popBackStack() },
                onOpenHit = { hitId -> navController.navigate(Routes.HitDetail(hitId)) },
            )
        }
    }
}
