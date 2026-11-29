package com.hitbosss.presentation.feature.hit

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarResult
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
import com.hitbosss.core.format.formatWeight
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbFloatingMenu
import com.hitbosss.presentation.designsystem.components.HbFloatingMenuCard
import com.hitbosss.presentation.designsystem.components.HbFloatingMenuItem
import com.hitbosss.presentation.designsystem.components.HbListItemType
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.profile.exerciseName
import kotlinx.coroutines.launch

/**
 * El menú de un HIT propio, su Dialog de borrar y sus avisos, conectados a [viewModel]: Toast de éxito («Hit archivado»
 * con «Deshacer», «Hit visible en tu perfil», «Hit eliminado»), de error y «Este Hit ya no existe» ([notFoundToast];
 * Ver Hit no lo enseña: ya sale su Dialog al recargar). [onEditStart] abre Revisar Hit en modo edición; [onDeleted], lo que haga quien
 * lo aloja (Ver Hit se cierra).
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
    val archivedMessage = stringResource(R.string.hit_own_archived)
    val undoLabel = stringResource(R.string.hit_own_undo)
    val shownMessage = stringResource(R.string.hit_own_shown)
    val deletedMessage = stringResource(R.string.hit_own_deleted)
    val notFoundMessage = stringResource(R.string.hit_own_not_found)
    val editStart by rememberUpdatedState(onEditStart)
    val deleted by rememberUpdatedState(onDeleted)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is OwnHitEvent.VisibilityChanged -> scope.launch {
                    if (!event.hidden) {
                        toasts.showHbToast(HbToastType.Success, shownMessage)
                        return@launch
                    }
                    // 11.3: «Deshacer» lo vuelve a mostrar en el perfil.
                    val result = toasts.showHbToast(HbToastType.Success, archivedMessage, undoLabel)
                    if (result == SnackbarResult.ActionPerformed) viewModel.onAction(OwnHitAction.UndoArchive(event.hitId))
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
 * «Menú · Hit» y el Dialog de borrar, pasivos (Perfil · Flujos 11–13).
 *
 * - [HbFloatingMenu] sobre lo que lo abrió ([OwnHitActionsUiState.menuAnchor]: la miniatura que se mantuvo pulsada o el
 *   ⋯ de Ver Hit): su borde izquierdo con el de la miniatura y 36 por debajo de su borde superior (12.1), dentro de la
 *   pantalla con 16 de margen. Contexto Perfil: Editar inicio · Archivar · Eliminar; un Hit archivado (contexto
 *   Archivados): Mostrar en el perfil · Eliminar. Eliminar, texto e icono en `content/error`. Tocar fuera o atrás lo
 *   cierra.
 * - Borrar (13.2): [HbDialog] Destructive «¿Eliminar este Hit?» con el ejercicio y el peso; si es el Hit que cuenta en
 *   el ranking, con «Saldrás del ranking de … o contará tu siguiente mejor Hit».
 */
@Composable
fun OwnHitActionsSheets(state: OwnHitActionsUiState, onAction: (OwnHitAction) -> Unit) {
    state.menu?.let { target ->
        HbFloatingMenu(
            anchor = state.menuAnchor,
            onDismissRequest = { onAction(OwnHitAction.CloseMenu) },
            modifier = Modifier.testTag(OWN_HIT_MENU_POPUP_TAG),
        ) {
            OwnHitMenuItems(target, onAction)
        }
    }
    state.confirmDelete?.let { target ->
        val exercise = stringResource(target.exercise.exerciseName())
        // «205 kg» sin partir entre líneas: espacio duro solo en este mensaje.
        val weight = formatWeight(target.total, hbResourceLocale()).replace(' ', '\u00A0')
        HbDialog(
            type = HbDialogType.Destructive,
            title = stringResource(R.string.hit_own_delete_title),
            message = stringResource(
                if (target.ranked) R.string.hit_own_delete_message_ranked else R.string.hit_own_delete_message,
                exercise,
                weight,
            ),
            confirmText = stringResource(R.string.common_delete),
            onConfirm = { onAction(OwnHitAction.ConfirmDelete) },
            onDismissRequest = { onAction(OwnHitAction.DismissDelete) },
        )
    }
}

/** Las opciones del menú: contexto Perfil (Editar inicio · Archivar · Eliminar) o Archivados (Mostrar · Eliminar). */
@Composable
private fun OwnHitMenuItems(target: OwnHitTarget, onAction: (OwnHitAction) -> Unit) {
    if (!target.hidden) {
        OwnHitMenuItem(R.string.hit_own_edit_start, HbIcons.EditFill, OWN_HIT_EDIT_TAG) { onAction(OwnHitAction.EditStart) }
        OwnHitMenuItem(R.string.hit_own_archive, HbIcons.ArchiveFill, OWN_HIT_VISIBILITY_TAG) {
            onAction(OwnHitAction.ToggleVisibility)
        }
    } else {
        OwnHitMenuItem(R.string.hit_own_unarchive, HbIcons.UnarchiveFill, OWN_HIT_VISIBILITY_TAG) {
            onAction(OwnHitAction.ToggleVisibility)
        }
    }
    OwnHitMenuItem(R.string.common_delete, HbIcons.DeleteFill, OWN_HIT_DELETE_TAG, destructive = true) {
        onAction(OwnHitAction.AskDelete)
    }
}

@Composable
private fun OwnHitMenuItem(label: Int, icon: Int, tag: String, destructive: Boolean = false, onClick: () -> Unit) {
    HbFloatingMenuItem(
        label = stringResource(label),
        icon = painterResource(icon),
        onClick = onClick,
        type = if (destructive) HbListItemType.Destructive else HbListItemType.Default,
        modifier = Modifier.testTag(tag),
    )
}

/** Etiquetas de prueba (tests de interacción y `emu.py`). */
const val OWN_HIT_MENU_TAG = "own_hit_menu"
internal const val OWN_HIT_MENU_POPUP_TAG = "own_hit_menu_popup"
internal const val OWN_HIT_VISIBILITY_TAG = "own_hit_visibility"
internal const val OWN_HIT_EDIT_TAG = "own_hit_edit_start"
internal const val OWN_HIT_DELETE_TAG = "own_hit_delete"

@Preview(name = "Claro", widthDp = 260)
@Preview(name = "Oscuro", widthDp = 260, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OwnHitMenuPreview() {
    HbTheme {
        Box(Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md)) {
            HbFloatingMenuCard {
                OwnHitMenuItems(OwnHitTarget(812, hidden = false, ExerciseId.Squat, Weight(205.0, WeightUnit.Kg), ranked = true)) {}
            }
        }
    }
}
