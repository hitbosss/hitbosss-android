package com.hitbosss.presentation.feature.settings

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.hitbosss.presentation.feature.profile.HiddenHitsScreen
import com.hitbosss.presentation.feature.ranking.TutorialTracker
import com.hitbosss.presentation.navigation.LegacyScreen
import com.hitbosss.presentation.navigation.Routes
import com.hitbosss.presentation.navigation.leaveMainTo

/**
 * Ajustes y lo que cuelga de ellos (editar perfil, calculadora, normas, Hits ocultos, tutoriales, privacidad). Hits
 * pendientes es del grafo de la subida ([Routes.PendingHits]).
 */
fun NavGraphBuilder.settingsGraph(navController: NavController) {
    composable<Routes.Settings> {
        LegacyScreen {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenCalculator = { navController.navigate(Routes.Calculator) },
                onEditProfile = { navController.navigate(Routes.EditProfile) },
                onCommunityRules = { navController.navigate(Routes.CommunityRules) },
                onTutorials = { navController.navigate(Routes.Tutorials) },
                onHiddenHits = { navController.navigate(Routes.HiddenHits) },
                onPendingHits = { navController.navigate(Routes.PendingHits) },
                onPrivacyPolicy = { navController.navigate(Routes.PrivacyPolicy) },
                onLoggedOut = { navController.leaveMainTo(Routes.Access()) },
            )
        }
    }

    composable<Routes.EditProfile> {
        LegacyScreen {
            EditProfileScreen(
                onBack = { navController.popBackStack() },
                // Al guardar, vuelve al perfil (que ya se recarga vía RefreshCoordinator), saltándose Ajustes.
                onSaved = {
                    if (!navController.popBackStack<Routes.ProfileHome>(inclusive = false)) navController.popBackStack()
                },
            )
        }
    }

    composable<Routes.CommunityRules> {
        LegacyScreen { CommunityRulesScreen(onBack = { navController.popBackStack() }) }
    }

    composable<Routes.HiddenHits> {
        LegacyScreen {
            HiddenHitsScreen(
                onBack = { navController.popBackStack() },
                onOpenHit = { hitId -> navController.navigate(Routes.HitDetail(hitId)) },
            )
        }
    }

    composable<Routes.Tutorials> {
        LegacyScreen {
            TutorialScreen(
                onBack = { navController.popBackStack() },
                onOpenExercise = { apiKey -> navController.navigate(Routes.ExerciseTutorial(apiKey)) },
            )
        }
    }

    // Tutorial "Cómo grabar tu HIT" enfocado a un ejercicio (desde el modal de subir).
    composable<Routes.ExerciseTutorial> { entry ->
        val apiKey = entry.toRoute<Routes.ExerciseTutorial>().apiKey
        val context = LocalContext.current
        // Al abrirlo se marca visto (igual que iOS markTutorialSeen onAppear).
        LaunchedEffect(apiKey) { TutorialTracker.markExerciseTutorialSeen(context, apiKey) }
        LegacyScreen { ExerciseTutorialScreen(apiKey = apiKey, onBack = { navController.popBackStack() }) }
    }

    composable<Routes.PrivacyPolicy> {
        LegacyScreen { PrivacyPolicyScreen(onBack = { navController.popBackStack() }) }
    }

    composable<Routes.Calculator> {
        LegacyScreen { CalculatorScreen(onBack = { navController.popBackStack() }) }
    }
}
