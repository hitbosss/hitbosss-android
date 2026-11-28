package com.hitbosss.presentation.feature.hit

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.core.format.formatWeight
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbListItem
import com.hitbosss.presentation.designsystem.components.HbListItemType
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbMotion
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.designsystem.theme.hbShadow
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
 * - Menú flotante sobre lo que lo abrió ([OwnHitActionsUiState.menuAnchor]: la miniatura que se mantuvo pulsada o el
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
        val density = LocalDensity.current
        val position = remember(state.menuAnchor, density) { OwnHitMenuPosition(state.menuAnchor, density) }
        Popup(
            popupPositionProvider = position,
            onDismissRequest = { onAction(OwnHitAction.CloseMenu) },
            properties = PopupProperties(focusable = true),
        ) {
            val appear = remember { MutableTransitionState(false).apply { targetState = true } }
            AnimatedVisibility(
                visibleState = appear,
                enter = fadeIn(tween(HbMotion.durationFastMs)) +
                    scaleIn(tween(HbMotion.durationFastMs), initialScale = MENU_INITIAL_SCALE, transformOrigin = TransformOrigin(0f, 0f)),
            ) {
                OwnHitMenu(target, onAction)
            }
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

/** La tarjeta del menú (ficha «Menú · Hit», Android): 220 de ancho, `bg/surface`, borde `border/default`, radio 12. */
@Composable
private fun OwnHitMenu(target: OwnHitTarget, onAction: (OwnHitAction) -> Unit) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.sm)
    Column(
        Modifier
            .width(MENU_WIDTH)
            .hbShadow(HbElevation.Floating, shape)
            .background(colors.bgSurface, shape)
            .border(HbBorder.thin, colors.borderDefault, shape)
            // Las opciones van dentro del borde (218 de ancho, la primera a 1 + 8 del borde superior).
            .padding(HbBorder.thin)
            .padding(vertical = HbSpacing.xs)
            .testTag(OWN_HIT_MENU_POPUP_TAG),
    ) {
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
}

/** Una opción: la `List Item` de la ficha sin chevron ni divisor (56 de alto, icono de 20, Body/M SemiBold). */
@Composable
private fun OwnHitMenuItem(label: Int, icon: Int, tag: String, destructive: Boolean = false, onClick: () -> Unit) {
    HbListItem(
        label = stringResource(label),
        onClick = onClick,
        icon = painterResource(icon),
        type = if (destructive) HbListItemType.Destructive else HbListItemType.Default,
        iconTint = if (destructive) HbTheme.colors.contentError else null,
        showChevron = false,
        showDivider = false,
        modifier = Modifier.testTag(tag),
    )
}

/**
 * Dónde va el menú (en coordenadas de la ventana, como [anchor]): a la izquierda de lo que lo abrió (a la derecha en
 * RTL) y [MENU_ANCHOR_DROP] por debajo de su borde superior, sin salirse de la ventana (margen de pantalla). Sin
 * [anchor], centrado.
 */
internal class OwnHitMenuPosition(private val anchor: IntRect?, private val density: Density) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val margin = with(density) { HbSpacing.screenHorizontal.roundToPx() }
        val maxX = (windowSize.width - margin - popupContentSize.width).coerceAtLeast(margin)
        val maxY = (windowSize.height - margin - popupContentSize.height).coerceAtLeast(margin)
        if (anchor == null) {
            return IntOffset(
                (windowSize.width - popupContentSize.width) / 2,
                (windowSize.height - popupContentSize.height) / 2,
            )
        }
        val x = if (layoutDirection == LayoutDirection.Ltr) anchor.left else anchor.right - popupContentSize.width
        val y = anchor.top + with(density) { MENU_ANCHOR_DROP.roundToPx() }
        return IntOffset(x.coerceIn(margin, maxX), y.coerceIn(margin, maxY))
    }
}

/** Etiquetas de prueba (tests de interacción y `emu.py`). */
const val OWN_HIT_MENU_TAG = "own_hit_menu"
internal const val OWN_HIT_MENU_POPUP_TAG = "own_hit_menu_popup"
internal const val OWN_HIT_VISIBILITY_TAG = "own_hit_visibility"
internal const val OWN_HIT_EDIT_TAG = "own_hit_edit_start"
internal const val OWN_HIT_DELETE_TAG = "own_hit_delete"

/** Medidas de la ficha «Menú · Hit» y del marco 12.1 (el menú, 36 por debajo del borde superior de la miniatura). */
private val MENU_WIDTH = 220.dp
internal val MENU_ANCHOR_DROP = 36.dp
private const val MENU_INITIAL_SCALE = 0.9f

@Preview(name = "Claro", widthDp = 260)
@Preview(name = "Oscuro", widthDp = 260, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun OwnHitMenuPreview() {
    HbTheme {
        Box(Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md)) {
            OwnHitMenu(OwnHitTarget(812, hidden = false, ExerciseId.Squat, Weight(205.0, WeightUnit.Kg), ranked = true)) {}
        }
    }
}
