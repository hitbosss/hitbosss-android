package com.hitbosss.presentation.feature.upload

import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.LoadType
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.feature.ranking.RANKING_UPLOAD_EXERCISE
import com.hitbosss.presentation.navigation.PUSH_TRANSITION_MS
import com.hitbosss.presentation.navigation.Routes
import com.hitbosss.presentation.navigation.navigateToTab

/**
 * Subir Hit (UPL-09.1): pantalla completa sin barra que entra desde abajo (upload.md: «propuesta: deslizar desde
 * abajo») y sale hacia abajo al cerrar. «Grabar Hit» → la grabación en dos pasos ([Routes.RecordHit], con el ejercicio,
 * la unidad, el desglose y, si convierte un registro, su `trainingId`) y, con el borrador guardado, «Revisar Hit»
 * ([Routes.ReviewHit]; la grabación sale de la pila: atrás desde la revisión vuelve a Subir Hit). «Publicar Hit» vuelve al Ranking (UPL-09.7) quitando Subir Hit, la
 * cámara y la revisión de la pila. «Hits pendientes» ([Routes.PendingHits], también desde Ajustes y los avisos de la
 * subida) apila la lista; «Subir» de un borrador de la 3.x abre Revisar Hit encima. «Ver en mi progreso» de un registro
 * (UPL-11.1, P32) → pestaña Progreso y la evolución de Fuerza del ejercicio ([Routes.StrengthEvolution], con el registro
 * en su lista). Destinos provisionales hasta sus
 * tareas:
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
            onPendingHits = { navController.navigate(Routes.PendingHits) { launchSingleTop = true } },
            onRecord = { exercise, total, load, trainingId ->
                navController.navigate(
                    Routes.RecordHit(
                        exercise = exercise.apiName,
                        unit = total.unit.apiName,
                        bar = load.firstOrNull { it.type == LoadType.Bar }?.weight?.value ?: 0.0,
                        plates = load.firstOrNull { it.type == LoadType.Plates }?.weight?.value ?: 0.0,
                        trainingId = trainingId,
                    ),
                )
            },
            onViewProgress = { exercise ->
                navController.popBackStack()
                navController.navigateToTab(HbMainTab.Progress)
                navController.navigate(Routes.StrengthEvolution(exercise.apiName))
            },
            onAddBodyWeight = {
                navController.popBackStack()
                navController.navigateToTab(HbMainTab.Progress)
            },
        )
    }

    // Grabar el Hit (UPL-09.3–09.5, 09.A1): a pantalla completa, sin barra.
    composable<Routes.RecordHit> {
        RecordHitRoute(
            onClose = { navController.popBackStack() },
            onRecorded = { clientHitId ->
                navController.navigate(Routes.ReviewHit(clientHitId)) {
                    popUpTo<Routes.RecordHit> { inclusive = true }
                }
            },
        )
    }

    // Hits pendientes (UPL-14.2–14.5): atrás vuelve a donde se vino (Subir Hit, Ajustes o la pantalla del aviso).
    composable<Routes.PendingHits> {
        PendingHitsRoute(
            onBack = { navController.popBackStack() },
            onOpenReview = { clientHitId -> navController.navigate(Routes.ReviewHit(clientHitId)) },
        )
    }

    // Revisar Hit (UPL-09.6): a pantalla completa, sin barra.
    composable<Routes.ReviewHit> {
        ReviewHitRoute(
            onPublished = {
                if (!navController.popBackStack<Routes.UploadHit>(inclusive = true)) navController.popBackStack()
                navController.navigateToTab(HbMainTab.Ranking)
            },
            onClose = { navController.popBackStack() },
        )
    }
}

/** El FAB del shell: abre Subir Hit con el ejercicio que se ve en Ranking (en el sumatorio, el primero del deporte). */
fun NavController.openUploadHit() {
    val exercise = runCatching { getBackStackEntry<Routes.RankingHome>().savedStateHandle.get<String>(RANKING_UPLOAD_EXERCISE) }
        .getOrNull() ?: ExerciseId.Squat.apiName
    navigate(Routes.UploadHit(exercise)) { launchSingleTop = true }
}
