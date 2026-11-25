package com.hitbosss.presentation.feature.settings

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.hitbosss.presentation.feature.legal.LegalDocumentScreen
import com.hitbosss.presentation.feature.legal.LegalSheet
import com.hitbosss.presentation.feature.profile.HiddenHitsScreen
import com.hitbosss.presentation.feature.ranking.TutorialTracker
import com.hitbosss.presentation.navigation.LegacyScreen
import com.hitbosss.presentation.navigation.Routes
import com.hitbosss.presentation.navigation.leaveMainTo

/**
 * Ajustes (4.0, SET-00.1), Editar perfil (4.0, SET-01.1), Privacidad y seguridad con sus documentos (4.0, SET-02.1–02.3)
 * y lo que cuelga de Ajustes aún de la 3.x (calculadora, normas, Hits ocultos, tutoriales). Hits pendientes es del grafo
 * de la subida ([Routes.PendingHits]).
 */
fun NavGraphBuilder.settingsGraph(navController: NavController) {
    composable<Routes.Settings> {
        SettingsRoute(
            onBack = { navController.popBackStack() },
            onEditProfile = { navController.navigate(Routes.EditProfile) },
            onPrivacy = { navController.navigate(Routes.Privacy) },
            onPendingHits = { navController.navigate(Routes.PendingHits) },
            onHiddenHits = { navController.navigate(Routes.HiddenHits) },
            onRules = { navController.navigate(Routes.CommunityRules) },
            onRecordGuide = { navController.navigate(Routes.Tutorials) },
            onCalculator = { navController.navigate(Routes.Calculator) },
            onLeaveToAccess = { navController.leaveMainTo(Routes.Access()) },
        )
    }

    composable<Routes.EditProfile> {
        EditProfileRoute(
            onBack = { navController.popBackStack() },
            // Al guardar, vuelve al perfil (que ya se recarga vía RefreshCoordinator), también si se entró por Ajustes.
            onSaved = {
                if (!navController.popBackStack<Routes.ProfileHome>(inclusive = false)) navController.popBackStack()
            },
        )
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

    composable<Routes.Privacy> {
        PrivacyScreen(
            onBack = { navController.popBackStack() },
            onPrivacyPolicy = { navController.navigate(Routes.PrivacyPolicy) },
            onTerms = { navController.navigate(Routes.Terms) },
        )
    }

    composable<Routes.PrivacyPolicy> {
        LegalDocumentScreen(LegalSheet.Privacy, onBack = { navController.popBackStack() })
    }

    composable<Routes.Terms> {
        LegalDocumentScreen(LegalSheet.Terms, onBack = { navController.popBackStack() })
    }

    composable<Routes.Calculator> {
        LegacyScreen { CalculatorScreen(onBack = { navController.popBackStack() }) }
    }
}
