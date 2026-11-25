package com.hitbosss.presentation.feature.ranking

import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Sport
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.feature.profile.ProfileOrigin
import com.hitbosss.presentation.feature.profile.openUserProfile
import com.hitbosss.presentation.feature.whatsnew.WhatsNewRoute
import com.hitbosss.presentation.feature.whatsnew.WhatsNewViewModel
import com.hitbosss.presentation.navigation.Routes
import com.hitbosss.presentation.navigation.navigateToTab

/**
 * Pestaña Ranking (la de inicio), con las novedades de la actualización encima (LOG-09, [WhatsNewRoute]) y, cuando no
 * quedan, el tutorial del Ranking (TUT-01, en [RankingRoute]). El ejercicio
 * que se ve queda en la entrada ([RANKING_UPLOAD_EXERCISE]): con él abre Subir Hit el FAB del shell (UPL-09.1).
 */
fun NavGraphBuilder.rankingGraph(navController: NavController, publishedHitShown: () -> Boolean = { false }) {
    navigation<Routes.RankingTab>(startDestination = Routes.RankingHome) {
        composable<Routes.RankingHome> { entry ->
            val requested by entry.savedStateHandle.getStateFlow<String?>(RANKING_SHOW_EXERCISE, null)
                .collectAsStateWithLifecycle()
            val whatsNew: WhatsNewViewModel = hiltViewModel()
            val pendingNews by whatsNew.state.collectAsStateWithLifecycle()
            RankingRoute(
                onOpenHit = { hitId -> navController.navigate(Routes.HitDetail(hitId)) },
                onOpenProfile = { user -> navController.openUserProfile(user, ProfileOrigin.Ranking) },
                onUploadExerciseChange = { exercise -> entry.savedStateHandle[RANKING_UPLOAD_EXERCISE] = exercise.apiName },
                requestedExercise = requested?.let(::parseRankingExercise),
                onRequestedExerciseShown = { entry.savedStateHandle[RANKING_SHOW_EXERCISE] = null },
                // Novedades primero y TUT-01 al cerrarla (F3.6 → F9.1); con «Hit publicado» abierto, tampoco.
                tutorialAllowed = pendingNews == null && !publishedHitShown(),
                // Si «Hit publicado» sale con TUT-01 en marcha, el velo se aparta sin perder el paso.
                tutorialHidden = publishedHitShown(),
            )
            WhatsNewRoute(entry, whatsNew)
        }
    }
}

/** Clave del `SavedStateHandle` de la entrada de Ranking con el ejercicio (`apiName`) para Subir Hit. */
internal const val RANKING_UPLOAD_EXERCISE = "uploadExercise"

/** Clave del `SavedStateHandle` de la entrada de Ranking con el ejercicio que hay que enseñar (`sport/exercise`). */
internal const val RANKING_SHOW_EXERCISE = "showExercise"

/**
 * «Ver mi Hit en el ranking» (UPL-09.10): la pestaña Ranking en su raíz (quita lo que haya encima) con el ranking de
 * ese ejercicio, que ya se recarga solo al publicar ([com.hitbosss.core.RefreshCoordinator]).
 */
fun NavController.showRankingOf(sport: Sport, exercise: ExerciseId) {
    val inOtherTab = runCatching { getBackStackEntry<Routes.ProgressHome>() }.isSuccess ||
        runCatching { getBackStackEntry<Routes.ProfileHome>() }.isSuccess
    if (inOtherTab) navigateToTab(HbMainTab.Ranking)
    popBackStack<Routes.RankingHome>(inclusive = false)
    runCatching { getBackStackEntry<Routes.RankingHome>() }.getOrNull()
        ?.savedStateHandle?.set(RANKING_SHOW_EXERCISE, "${sport.apiName}/${exercise.apiName}")
}

private fun parseRankingExercise(value: String): RankingExercise? {
    val (sport, exercise) = value.split('/').takeIf { it.size == 2 } ?: return null
    return RankingExercise(Sport.fromApi(sport) ?: return null, ExerciseId.fromApi(exercise) ?: return null)
}
