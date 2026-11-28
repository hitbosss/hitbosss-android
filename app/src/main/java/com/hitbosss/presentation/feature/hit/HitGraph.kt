package com.hitbosss.presentation.feature.hit

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.hitbosss.presentation.feature.profile.ProfileOrigin
import com.hitbosss.presentation.feature.profile.openUserProfile
import com.hitbosss.presentation.navigation.Routes
import com.hitbosss.presentation.navigation.leaveLinkToRanking

/** Ver Hit y Editar inicio de un Hit propio. */
fun NavGraphBuilder.hitGraph(navController: NavController) {
    // Ver Hit (RNK-07.1): a pantalla completa, sin barra; su ViewModel lee `hitId` de la ruta. «Ver perfil» apila la
    // ficha del dueño (B48). En tu Hit, el ⋯ (B5) abre Editar inicio encima y, tras eliminarlo, vuelve atrás.
    composable<Routes.HitDetail> { entry ->
        HitDetailRoute(
            // El HIT visible del carrusel, para los enlaces (`openAppLink`): uno al que ya se ve no apila otro.
            onVisibleHit = { entry.savedStateHandle[VISIBLE_HIT_ID] = it },
            onBack = { navController.popBackStack() },
            onOpenProfile = { user -> navController.openUserProfile(user, ProfileOrigin.Hit) },
            onEditStart = { hitId -> navController.navigate(Routes.EditHitStart(hitId)) },
            // Abierto por un enlace que no se puede mostrar (F15.7).
            onGoToRanking = { navController.leaveLinkToRanking() },
        )
    }

    // Editar inicio (B5, provisional): Revisar Hit sobre el vídeo publicado; al guardar o salir, atrás.
    composable<Routes.EditHitStart> {
        EditHitStartRoute(onClose = { navController.popBackStack() })
    }
}
