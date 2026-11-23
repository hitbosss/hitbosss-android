package com.hitbosss.presentation.feature.ranking

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.hitbosss.presentation.feature.whatsnew.WhatsNewRoute
import com.hitbosss.presentation.navigation.Routes

/**
 * Pestaña Ranking (la de inicio), con las novedades de la actualización encima (LOG-09, [WhatsNewRoute]). El ejercicio
 * que se ve queda en la entrada ([RANKING_UPLOAD_EXERCISE]): con él abre Subir Hit el FAB del shell (UPL-09.1).
 */
fun NavGraphBuilder.rankingGraph(navController: NavController) {
    navigation<Routes.RankingTab>(startDestination = Routes.RankingHome) {
        composable<Routes.RankingHome> { entry ->
            RankingRoute(
                onOpenHit = { hitId -> navController.navigate(Routes.HitDetail(hitId)) },
                onUploadExerciseChange = { exercise -> entry.savedStateHandle[RANKING_UPLOAD_EXERCISE] = exercise.apiName },
            )
            WhatsNewRoute(entry)
        }
    }
}

/** Clave del `SavedStateHandle` de la entrada de Ranking con el ejercicio (`apiName`) para Subir Hit. */
internal const val RANKING_UPLOAD_EXERCISE = "uploadExercise"
