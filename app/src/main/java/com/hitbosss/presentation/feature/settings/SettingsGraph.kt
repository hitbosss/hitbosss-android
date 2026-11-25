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
 * Ajustes (4.0, SET-00.1), Editar perfil (4.0, SET-01.1), Privacidad y seguridad con sus documentos (4.0, SET-02.1–02.3),
 * Reglas (4.0, SET-06.1–06.4), Guía para grabar un Hit (4.0, SET-07.1–07.2), Calculadora de HitPoints (4.0, SET-08.1) y
 * lo que cuelga de Ajustes aún de la 3.x (Hits ocultos). Hits pendientes es del grafo de la subida ([Routes.PendingHits]).
 */
fun NavGraphBuilder.settingsGraph(navController: NavController) {
    composable<Routes.Settings> {
        SettingsRoute(
            onBack = { navController.popBackStack() },
            onEditProfile = { navController.navigate(Routes.EditProfile) },
            onPrivacy = { navController.navigate(Routes.Privacy) },
            onPendingHits = { navController.navigate(Routes.PendingHits) },
            onHiddenHits = { navController.navigate(Routes.HiddenHits) },
            onRules = { navController.navigate(Routes.Rules) },
            onRecordGuide = { navController.navigate(Routes.RecordGuide) },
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

    composable<Routes.Rules> {
        RulesScreen(
            onBack = { navController.popBackStack() },
            onOpenBlock = { block -> navController.navigate(Routes.RulesBlock(block.name)) },
        )
    }

    composable<Routes.RulesBlock> { entry ->
        val block = RulesBlock.fromRoute(entry.toRoute<Routes.RulesBlock>().block)
        RulesBlockScreen(block, onBack = { navController.popBackStack() })
    }

    composable<Routes.HiddenHits> {
        LegacyScreen {
            HiddenHitsScreen(
                onBack = { navController.popBackStack() },
                onOpenHit = { hitId -> navController.navigate(Routes.HitDetail(hitId)) },
            )
        }
    }

    composable<Routes.RecordGuide> {
        RecordGuideScreen(
            onBack = { navController.popBackStack() },
            onOpenExercise = { exercise -> navController.navigate(Routes.ExerciseTutorial(exercise.apiName)) },
        )
    }

    // Guía de un ejercicio: desde la Guía para grabar un Hit y desde «Cómo grabar tu Hit» de Subir Hit.
    composable<Routes.ExerciseTutorial> { entry ->
        val apiKey = entry.toRoute<Routes.ExerciseTutorial>().apiKey
        val context = LocalContext.current
        // Al abrirla se marca vista (igual que iOS markTutorialSeen onAppear).
        LaunchedEffect(apiKey) { TutorialTracker.markExerciseTutorialSeen(context, apiKey) }
        ExerciseGuideRoute(onBack = { navController.popBackStack() })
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
        CalculatorRoute(onBack = { navController.popBackStack() })
    }
}
