package com.hitbosss.presentation.feature.hit

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbListItem
import com.hitbosss.presentation.designsystem.components.HbListItemType
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlinx.coroutines.launch

/**
 * El menú ⋯ de un HIT propio, su Dialog de borrar y sus avisos, conectados a [viewModel]: Toast de éxito («Hit oculto»,
 * «Hit visible de nuevo», «Hit eliminado»), de error y «Este Hit ya no existe» ([notFoundToast]; Ver Hit no lo enseña:
 * ya sale su Dialog al recargar). [onEditStart] abre «Editar inicio»; [onDeleted], lo que haga quien lo aloja (Ver Hit
 * se cierra).
 */
@Composable
fun OwnHitActionsHost(
    viewModel: OwnHitActionsViewModel,
    onEditStart: (Int) -> Unit,
    onDeleted: (Int) -> Unit = {},
    notFoundToast: Boolean = true,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toasts = LocalHbToastHostState.current
    val errors = rememberHbErrorToasts()
    val scope = rememberCoroutineScope()
    val hiddenMessage = stringResource(R.string.hit_own_hidden)
    val shownMessage = stringResource(R.string.hit_own_shown)
    val deletedMessage = stringResource(R.string.hit_own_deleted)
    val notFoundMessage = stringResource(R.string.hit_own_not_found)
    val editStart by rememberUpdatedState(onEditStart)
    val deleted by rememberUpdatedState(onDeleted)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is OwnHitEvent.VisibilityChanged -> scope.launch {
                    toasts.showHbToast(HbToastType.Success, if (event.hidden) hiddenMessage else shownMessage)
                }
                is OwnHitEvent.Deleted -> {
                    scope.launch { toasts.showHbToast(HbToastType.Success, deletedMessage) }
                    deleted(event.hitId)
                }
                is OwnHitEvent.OpenEditStart -> editStart(event.hitId)
                is OwnHitEvent.ShowError -> scope.launch { errors.show(event.error) }
                OwnHitEvent.NotFound -> if (notFoundToast) scope.launch { toasts.showHbToast(HbToastType.Error, notFoundMessage) }
            }
        }
    }
    OwnHitActionsSheets(state = state, onAction = viewModel::onAction)
}

/**
 * Menú ⋯ de un HIT propio y el Dialog de borrar, pasivos (B5, **provisional: sin diseño**, GA-DESIGN). Menú: Bottom Sheet
 * del DS «Opciones del Hit» + «Cerrar» con tres [HbListItem] sin chevron: «Ocultar Hit» / «Mostrar Hit», «Editar inicio»
 * y «Eliminar Hit» (Destructive), cada uno con su nota. Elegir una fila cierra la hoja animando y después actúa.
 * Borrar: [HbDialog] Destructive «¿Eliminar este Hit?» · «Eliminar».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnHitActionsSheets(state: OwnHitActionsUiState, onAction: (OwnHitAction) -> Unit) {
    state.menu?.let { target ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        val choose: (OwnHitAction) -> Unit = { action ->
            scope.launch { sheetState.hide() }.invokeOnCompletion { onAction(action) }
        }
        HbModalSheet(
            onDismissRequest = { onAction(OwnHitAction.CloseMenu) },
            title = stringResource(R.string.hit_own_menu_title),
            sheetState = sheetState,
        ) {
            OwnHitMenuRows(target, choose)
        }
    }
    if (state.confirmDelete != null) {
        HbDialog(
            type = HbDialogType.Destructive,
            title = stringResource(R.string.hit_own_delete_title),
            message = stringResource(R.string.hit_own_delete_message),
            confirmText = stringResource(R.string.hit_own_delete_confirm),
            onConfirm = { onAction(OwnHitAction.ConfirmDelete) },
            onDismissRequest = { onAction(OwnHitAction.DismissDelete) },
        )
    }
}

/** Las tres filas del menú, a todo el ancho (como las filas de Ajustes). */
@Composable
private fun OwnHitMenuRows(target: OwnHitTarget, onAction: (OwnHitAction) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = HbSpacing.md)) {
        HbListItem(
            label = stringResource(if (target.hidden) R.string.hit_own_show else R.string.hit_own_hide),
            note = stringResource(if (target.hidden) R.string.hit_own_show_note else R.string.hit_own_hide_note),
            icon = painterResource(if (target.hidden) HbIcons.Visibility else HbIcons.VisibilityOff),
            onClick = { onAction(OwnHitAction.ToggleVisibility) },
            showChevron = false,
            modifier = Modifier.testTag(OWN_HIT_VISIBILITY_TAG),
        )
        HbListItem(
            label = stringResource(R.string.hit_own_edit_start),
            note = stringResource(R.string.hit_own_edit_start_note),
            icon = painterResource(HbIcons.EditFill),
            onClick = { onAction(OwnHitAction.EditStart) },
            showChevron = false,
            modifier = Modifier.testTag(OWN_HIT_EDIT_TAG),
        )
        HbListItem(
            label = stringResource(R.string.hit_own_delete),
            note = stringResource(R.string.hit_own_delete_note),
            icon = painterResource(HbIcons.DeleteFill),
            onClick = { onAction(OwnHitAction.AskDelete) },
            type = HbListItemType.Destructive,
            showChevron = false,
            showDivider = false,
            modifier = Modifier.testTag(OWN_HIT_DELETE_TAG),
        )
    }
}

/** Etiquetas de prueba (tests de interacción y `emu.py`). */
const val OWN_HIT_MENU_TAG = "own_hit_menu"
internal const val OWN_HIT_VISIBILITY_TAG = "own_hit_visibility"
internal const val OWN_HIT_EDIT_TAG = "own_hit_edit_start"
internal const val OWN_HIT_DELETE_TAG = "own_hit_delete"

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OwnHitMenuRowsPreview() {
    HbTheme {
        Column(Modifier.background(HbTheme.colors.bgSurface)) {
            OwnHitMenuRows(OwnHitTarget(812, hidden = false)) {}
        }
    }
}
