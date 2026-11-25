package com.hitbosss.presentation.feature.settings

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitRankStatus
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbErrorState
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbIconButton
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.profile.HbHitVideoFrame
import com.hitbosss.presentation.feature.profile.exerciseName
import com.hitbosss.presentation.feature.profile.hitDate
import com.hitbosss.presentation.feature.profile.hitWeightLabel
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/**
 * Hits ocultos conectado a su ViewModel: la navegación (atrás; tocar una fila abre Ver Hit), los Toast de resultado y de
 * error en la cola global y la recarga al volver a la pantalla (desde Ver Hit se puede mostrar o borrar el Hit).
 */
@Composable
fun HiddenHitsRoute(
    onBack: () -> Unit,
    onOpenHit: (hitId: Int) -> Unit,
    viewModel: HiddenHitsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toasts = LocalHbToastHostState.current
    val errors = rememberHbErrorToasts()
    val scope = rememberCoroutineScope()
    val shownMessage = stringResource(R.string.hit_own_shown)
    val deletedMessage = stringResource(R.string.hit_own_deleted)
    val notFoundMessage = stringResource(R.string.hit_own_not_found)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                HiddenHitsEvent.Restored -> scope.launch { toasts.showHbToast(HbToastType.Success, shownMessage) }
                HiddenHitsEvent.Deleted -> scope.launch { toasts.showHbToast(HbToastType.Success, deletedMessage) }
                HiddenHitsEvent.NotFound -> scope.launch { toasts.showHbToast(HbToastType.Error, notFoundMessage) }
                is HiddenHitsEvent.ShowError -> scope.launch { errors.show(event.error) }
            }
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onAction(HiddenHitsAction.Resumed)
        onPauseOrDispose { }
    }
    val back by rememberUpdatedState(onBack)
    val openHit by rememberUpdatedState(onOpenHit)
    HiddenHitsScreen(state = state, onAction = { action ->
        when (action) {
            HiddenHitsAction.Back -> back()
            is HiddenHitsAction.OpenHit -> openHit(action.hitId)
            else -> viewModel.onAction(action)
        }
    })
}

/**
 * Hits ocultos (settings.md SET-14.1, **propuesta sin Figma**, B5, GA-DESIGN), pasiva. Header Nav «Hits ocultos» y,
 * sobre el gris de Ajustes, una tarjeta de filas con el patrón de Hits pendientes (SET-05.1): miniatura del vídeo
 * (fotograma al 50 %, C5), «180 KG» y el ejercicio, la fecha de publicación, «Mostrar» (Button Secondary S) y la
 * papelera. Tocar la fila abre Ver Hit. Cargando: Spinner; error: Empty State de error con «Reintentar»; sin Hits: Empty
 * State Vacío. «Mostrar» abre el Dialog Default y la papelera el Destructive (textos de la 3.x). Al acercarse al final
 * se pide la página siguiente (pie con Spinner).
 */
@Composable
fun HiddenHitsScreen(
    state: HiddenHitsUiState,
    onAction: (HiddenHitsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    val colors = HbTheme.colors
    Column(
        modifier
            .fillMaxSize()
            .background(if (colors.isDark) colors.bgCanvas else colors.bgSubtle),
    ) {
        HbHeader(
            title = stringResource(R.string.settings_hidden_hits),
            type = HbHeaderType.Nav,
            onBack = { onAction(HiddenHitsAction.Back) },
        )
        val error = state.error
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { HbSpinner() }
            error != null -> HbErrorState(error, onRetry = { onAction(HiddenHitsAction.Retry) })
            state.hits.isEmpty() -> EmptyHidden()
            else -> HiddenList(state, onAction)
        }
    }
    when (state.dialog) {
        is HiddenHitsDialog.Restore -> HbDialog(
            type = HbDialogType.Default,
            title = stringResource(R.string.settings_hidden_restore_title),
            message = stringResource(R.string.settings_hidden_restore_message),
            confirmText = stringResource(R.string.settings_hidden_show),
            onConfirm = { onAction(HiddenHitsAction.Confirm) },
            onDismissRequest = { onAction(HiddenHitsAction.Dismiss) },
        )
        is HiddenHitsDialog.Delete -> HbDialog(
            type = HbDialogType.Destructive,
            title = stringResource(R.string.settings_hidden_delete_title),
            message = stringResource(R.string.settings_hidden_delete_message),
            confirmText = stringResource(R.string.common_delete),
            onConfirm = { onAction(HiddenHitsAction.Confirm) },
            onDismissRequest = { onAction(HiddenHitsAction.Dismiss) },
        )
        null -> Unit
    }
}

@Composable
private fun HiddenList(state: HiddenHitsUiState, onAction: (HiddenHitsAction) -> Unit) {
    val listState = rememberLazyListState()
    LoadMoreEffect(listState, state, onAction)
    val navigation = WindowInsets.navigationBars.asPaddingValues()
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag(HIDDEN_LIST_TAG),
        contentPadding = PaddingValues(
            start = HbSpacing.screenHorizontal,
            end = HbSpacing.screenHorizontal,
            top = HbSpacing.md,
            bottom = HbSpacing.xl + navigation.calculateBottomPadding(),
        ),
    ) {
        val last = state.hits.lastIndex
        itemsIndexed(state.hits, key = { _, hit -> hit.hitId }) { index, hit ->
            val colors = HbTheme.colors
            Column(Modifier.cardSegment(index == 0, index == last, colors.bgSurface, colors.borderDefault)) {
                HiddenHitRow(hit, enabled = !state.busy, onAction = onAction)
                if (index != last) HbDivider()
            }
        }
        if (state.loadingMore) {
            item(key = LOAD_MORE_KEY) {
                Box(Modifier.fillMaxWidth().padding(vertical = HbSpacing.md), contentAlignment = Alignment.Center) {
                    HbSpinner()
                }
            }
        }
    }
}

/** Pide la página siguiente al llegar cerca del final (una vez por llegada: tras un fallo, al volver a llegar). */
@Composable
private fun LoadMoreEffect(listState: LazyListState, state: HiddenHitsUiState, onAction: (HiddenHitsAction) -> Unit) {
    val action by rememberUpdatedState(onAction)
    val nearEnd by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 1 - LOAD_MORE_THRESHOLD
        }
    }
    LaunchedEffect(listState, state.canLoadMore, state.hits.size) {
        if (!state.canLoadMore) return@LaunchedEffect
        snapshotFlow { nearEnd }.filter { it }.collect { action(HiddenHitsAction.LoadMore) }
    }
}

/** «180 KG  Peso muerto» / fecha de publicación, con la miniatura delante y «Mostrar» y la papelera detrás. */
@Composable
private fun HiddenHitRow(hit: HitSummary, enabled: Boolean, onAction: (HiddenHitsAction) -> Unit) {
    val colors = HbTheme.colors
    val locale = hbResourceLocale()
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.hit_detail_play)) {
                onAction(HiddenHitsAction.OpenHit(hit.hitId))
            }
            .padding(start = HbSpacing.sm, end = HbSpacing.xs, top = HbSpacing.sm, bottom = HbSpacing.sm)
            .testTag(HIDDEN_ROW_TAG),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Sobre el vídeo, los colores del tema claro en los dos temas (como la miniatura del perfil, C5).
        HbTheme(darkTheme = false) {
            Box(
                Modifier
                    .size(THUMB_WIDTH, THUMB_HEIGHT)
                    .clip(RoundedCornerShape(HbRadius.xs))
                    .background(HbTheme.colors.bgInverse),
            ) {
                hit.videoUrl?.let { HbHitVideoFrame(it, Modifier.fillMaxSize()) }
            }
        }
        Spacer(Modifier.width(HbSpacing.sm))
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                HbText(hitWeightLabel(hit.total, locale), HbTheme.type.bodyMBold, maxLines = 1)
                HbText(stringResource(hit.exercise.exerciseName()), HbTheme.type.bodyM, maxLines = 1)
            }
            Spacer(Modifier.height(HbSpacing.xs3))
            HbText(hitDate(hit.publishedAt, locale), HbTheme.type.bodyS, color = colors.contentSecondary, maxLines = 1)
        }
        Spacer(Modifier.width(HbSpacing.xs))
        HbButton(
            text = stringResource(R.string.settings_hidden_show),
            onClick = { onAction(HiddenHitsAction.AskRestore(hit.hitId)) },
            type = HbButtonType.Secondary,
            size = HbButtonSize.S,
            enabled = enabled,
            modifier = Modifier.testTag(HIDDEN_SHOW_TAG),
        )
        HbIconButton(
            icon = painterResource(HbIcons.DeleteFill),
            contentDescription = stringResource(R.string.settings_hidden_delete),
            onClick = { onAction(HiddenHitsAction.AskDelete(hit.hitId)) },
            enabled = enabled,
            modifier = Modifier.testTag(HIDDEN_DELETE_TAG),
        )
    }
}

/** Sin Hits ocultos: el Empty State Vacío con el fantasma de filas, arriba como en Hits pendientes (UPL-14.5). */
@Composable
private fun EmptyHidden() {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(HbSpacing.xl5))
        HbEmptyState(
            type = HbEmptyStateType.Empty,
            title = stringResource(R.string.settings_hidden_empty_title),
            message = stringResource(R.string.settings_hidden_empty_message),
        )
    }
}

/**
 * Un tramo de la tarjeta de filas (fondo `bg/surface` y borde fino `border/default`, radio 12, como Flat) partida en
 * elementos de una lista perezosa: cada fila pinta su trozo del contorno (la primera, las esquinas de arriba; la última,
 * las de abajo; las del medio, solo los lados).
 */
private fun Modifier.cardSegment(
    first: Boolean,
    last: Boolean,
    fill: Color,
    line: Color,
    radius: Dp = HbRadius.sm,
    stroke: Dp = HbBorder.thin,
): Modifier {
    val shape = RoundedCornerShape(
        topStart = if (first) radius else 0.dp,
        topEnd = if (first) radius else 0.dp,
        bottomStart = if (last) radius else 0.dp,
        bottomEnd = if (last) radius else 0.dp,
    )
    return background(fill, shape).drawBehind {
        val width = stroke.toPx()
        val r = radius.toPx()
        // El contorno entero, alargado por fuera de este tramo donde sigue la tarjeta, y recortado al tramo.
        val top = if (first) 0f else -2 * r
        val bottom = if (last) size.height else size.height + 2 * r
        clipRect {
            drawRoundRect(
                color = line,
                topLeft = Offset(width / 2, top + width / 2),
                size = Size(size.width - width, bottom - top - width),
                cornerRadius = CornerRadius(r - width / 2),
                style = Stroke(width),
            )
        }
    }
}

/** Miniatura de la fila: 9:16 (C5) a 36 de ancho. */
private val THUMB_WIDTH = 36.dp
private val THUMB_HEIGHT = 64.dp
private const val LOAD_MORE_THRESHOLD = 5
private const val LOAD_MORE_KEY = "load_more"

internal const val HIDDEN_LIST_TAG = "hidden_hits_list"
internal const val HIDDEN_ROW_TAG = "hidden_hits_row"
internal const val HIDDEN_SHOW_TAG = "hidden_hits_show"
internal const val HIDDEN_DELETE_TAG = "hidden_hits_delete"

@Preview(name = "Claro", widthDp = 390, heightDp = 844)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HiddenHitsScreenPreview() {
    HbTheme {
        HiddenHitsScreen(
            state = HiddenHitsUiState(
                loading = false,
                total = 2,
                hits = listOf(
                    HitSummary(
                        790, Sport.Powerlifting, ExerciseId.Deadlift, Weight(180.0, WeightUnit.Kg), 120.06, null,
                        1_696_000_500, 1_696_000_500, HitRankStatus.Beaten, null, isHidden = true,
                    ),
                    HitSummary(
                        412, Sport.Powerlifting, ExerciseId.Squat, Weight(150.0, WeightUnit.Kg), 98.4, null,
                        1_690_000_000, 1_690_000_000, HitRankStatus.Beaten, null, isHidden = true,
                    ),
                ),
            ),
            onAction = {},
        )
    }
}
