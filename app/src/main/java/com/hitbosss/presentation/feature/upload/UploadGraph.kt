package com.hitbosss.presentation.feature.upload

import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.feature.ranking.RANKING_UPLOAD_EXERCISE
import com.hitbosss.presentation.navigation.PUSH_TRANSITION_MS
import com.hitbosss.presentation.navigation.Routes
import com.hitbosss.presentation.navigation.navigateToTab

/**
 * Subir Hit (UPL-09.1): pantalla completa sin barra que entra desde abajo (upload.md: «propuesta: deslizar desde
 * abajo») y sale hacia abajo al cerrar. Destinos provisionales hasta sus tareas:
 * - «Grabar Hit» → la grabación de la 3.x (`Routes.RecordHit`, con el total) hasta F5.4.
 * - «Hits pendientes» → «HITS guardados» de la 3.x (`Routes.SavedHits`) hasta F5.7.
 * - «Guardar como registro» → nada hasta F5.8.
 * - «Cómo grabar tu Hit» → la guía del ejercicio de Ajustes (`Routes.ExerciseTutorial`, P22).
 * - Sin peso corporal (B40) → la pestaña Progreso (su Físico es aún el de la 3.x; F7).
 */
fun NavGraphBuilder.uploadGraph(navController: NavController) {
    composable<Routes.UploadHit>(
        enterTransition = { slideInVertically(tween(PUSH_TRANSITION_MS)) { it } },
        popExitTransition = { slideOutVertically(tween(PUSH_TRANSITION_MS)) { it } },
    ) {
        UploadHitRoute(
            onClose = { navController.popBackStack() },
            onHowToRecord = { exercise -> navController.navigate(Routes.ExerciseTutorial(exercise.apiName)) },
            onPendingHits = { navController.navigate(Routes.SavedHits) },
            onRecord = { exercise, total, _ -> navController.navigate(Routes.RecordHit(exercise.apiName, total.value)) },
            onSaveAsRecord = { _, _ -> },
            onAddBodyWeight = {
                navController.popBackStack()
                navController.navigateToTab(HbMainTab.Progress)
            },
        )
    }
}

/** El FAB del shell: abre Subir Hit con el ejercicio que se ve en Ranking (en el sumatorio, el primero del deporte). */
fun NavController.openUploadHit() {
    val exercise = runCatching { getBackStackEntry<Routes.RankingHome>().savedStateHandle.get<String>(RANKING_UPLOAD_EXERCISE) }
        .getOrNull() ?: ExerciseId.Squat.apiName
    navigate(Routes.UploadHit(exercise)) { launchSingleTop = true }
}
