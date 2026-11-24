package com.hitbosss.presentation.feature.hit

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.feature.upload.ReviewHitAction
import com.hitbosss.presentation.feature.upload.ReviewHitMode
import com.hitbosss.presentation.feature.upload.ReviewHitScreen
import kotlinx.coroutines.launch

/**
 * Editar inicio (B5, provisional) conectado a [EditHitStartViewModel]: la pantalla de Revisar Hit en modo
 * [ReviewHitMode.EditStart]. Guardado → Toast «Inicio guardado» y [onClose]; no se puede abrir o ya no existe → Toast
 * y [onClose]; no se pudo guardar → Toast de error y se sigue aquí. Atrás sale sin guardar. La pone el grafo.
 */
@Composable
fun EditHitStartRoute(
    onClose: () -> Unit,
    viewModel: EditHitStartViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val close by rememberUpdatedState(onClose)
    val toasts = LocalHbToastHostState.current
    val errors = rememberHbErrorToasts()
    val scope = rememberCoroutineScope()
    val savedMessage = stringResource(R.string.hit_edit_start_saved)
    val notFoundMessage = stringResource(R.string.hit_own_not_found)
    LaunchedEffect(viewModel) {
        viewModel.start()
        viewModel.events.collect { event ->
            when (event) {
                EditHitStartEvent.Saved -> {
                    scope.launch { toasts.showHbToast(HbToastType.Success, savedMessage) }
                    close()
                }
                EditHitStartEvent.Close -> close()
                is EditHitStartEvent.SaveFailed -> scope.launch { errors.show(event.error) }
                is EditHitStartEvent.LoadFailed -> {
                    scope.launch { errors.show(event.error) }
                    close()
                }
                EditHitStartEvent.NotFound -> {
                    scope.launch { toasts.showHbToast(HbToastType.Error, notFoundMessage) }
                    close()
                }
            }
        }
    }
    BackHandler { viewModel.onAction(ReviewHitAction.Back) }
    ReviewHitScreen(state = state, onAction = viewModel::onAction, mode = ReviewHitMode.EditStart)
}
