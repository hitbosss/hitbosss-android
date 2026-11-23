package com.hitbosss.presentation.feature.ranking

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.hitbosss.presentation.feature.main.LegacyUploadHitRequests
import com.hitbosss.presentation.feature.whatsnew.WhatsNewRoute
import com.hitbosss.presentation.navigation.Routes

/**
 * Pestaña Ranking (la de inicio), con las novedades de la actualización encima (LOG-09, [WhatsNewRoute]). [uploadHit]:
 * hasta F5.3, el FAB del shell abre la hoja «Subir hit» de la 3.x con el ejercicio del ranking.
 */
fun NavGraphBuilder.rankingGraph(navController: NavController, uploadHit: LegacyUploadHitRequests) {
    navigation<Routes.RankingTab>(startDestination = Routes.RankingHome) {
        composable<Routes.RankingHome> { entry ->
            RankingRoute(
                uploadHitRequests = uploadHit.requests,
                onRecordHit = { exercise, weight -> navController.navigate(Routes.RecordHit(exercise, weight)) },
                onSavedHits = { navController.navigate(Routes.SavedHits) },
                onTutorial = { apiKey -> navController.navigate(Routes.ExerciseTutorial(apiKey)) },
                onOpenHit = { hitId -> navController.navigate(Routes.HitDetail(hitId)) },
            )
            WhatsNewRoute(entry)
        }
    }
}
