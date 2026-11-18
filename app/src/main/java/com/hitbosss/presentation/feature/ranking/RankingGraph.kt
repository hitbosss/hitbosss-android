package com.hitbosss.presentation.feature.ranking

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.feature.main.LegacyMainTab
import com.hitbosss.presentation.feature.main.LegacyUploadHitRequests
import com.hitbosss.presentation.feature.whatsnew.WhatsNewRoute
import com.hitbosss.presentation.navigation.Routes

/**
 * Pestaña Ranking (la de inicio), con las novedades de la actualización encima (LOG-09, [WhatsNewRoute]). [uploadHit]: el
 * FAB del shell abre la subida de la pantalla de la 3.x.
 */
fun NavGraphBuilder.rankingGraph(navController: NavController, uploadHit: LegacyUploadHitRequests) {
    navigation<Routes.RankingTab>(startDestination = Routes.RankingHome) {
        composable<Routes.RankingHome> { entry ->
            LegacyMainTab(navController, entry, HbMainTab.Ranking) {
                RankingScreen(
                    onRecordHit = { exercise, weight -> navController.navigate(Routes.RecordHit(exercise, weight)) },
                    onSavedHits = { navController.navigate(Routes.SavedHits) },
                    onTutorial = { apiKey -> navController.navigate(Routes.ExerciseTutorial(apiKey)) },
                    onOpenUserProfile = { userId -> navController.navigate(Routes.UserProfile(userId)) },
                    uploadHitRequests = uploadHit.requests,
                    uploadHitFabBounds = { uploadHit.fabBounds },
                )
            }
            WhatsNewRoute(entry)
        }
    }
}
