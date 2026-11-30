package com.hitbosss.presentation.feature.settings

import android.content.res.Configuration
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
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
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbErrorState
import com.hitbosss.presentation.designsystem.components.HbGhostContent
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.hit.OwnHitAction
import com.hitbosss.presentation.feature.hit.OwnHitActionsHost
import com.hitbosss.presentation.feature.hit.OwnHitActionsViewModel
import com.hitbosss.presentation.feature.hit.toOwnHitTarget
import com.hitbosss.presentation.feature.profile.HitCell
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/**
 * Hits archivados conectado a sus ViewModels: la navegación (atrás; tocar una miniatura abre Ver Hit), el «Menú · Hit»
 * del contexto Archivados con su Dialog de eliminar y sus Toast ([OwnHitActionsHost]: «Hit visible en tu perfil», «Hit
 * eliminado»), el Toast de error de la página siguiente y la recarga al volver a la pantalla (desde Ver Hit se puede
 * mostrar o eliminar el Hit).
 */
@Composable
fun ArchivedHitsRoute(
    onBack: () -> Unit,
    onOpenHit: (hitId: Int) -> Unit,
    viewModel: ArchivedHitsViewModel = hiltViewModel(),
    actionsViewModel: OwnHitActionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val errors = rememberHbErrorToasts()
    val scope = rememberCoroutineScope()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ArchivedHitsEvent.ShowError -> scope.launch { errors.show(event.error) }
            }
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onAction(ArchivedHitsAction.Resumed)
        onPauseOrDispose { }
    }
    val back by rememberUpdatedState(onBack)
    val openHit by rememberUpdatedState(onOpenHit)
    ArchivedHitsScreen(state = state, onAction = { action ->
        when (action) {
            ArchivedHitsAction.Back -> back()
            is ArchivedHitsAction.OpenHit -> openHit(action.hitId)
            is ArchivedHitsAction.OpenMenu ->
                actionsViewModel.onAction(OwnHitAction.OpenMenu(action.hit.toOwnHitTarget(), action.anchor))
            else -> viewModel.onAction(action)
        }
    })
    // Un archivado solo ofrece Mostrar en el perfil y Eliminar: «Editar inicio» no llega aquí.
    OwnHitActionsHost(
        viewModel = actionsViewModel,
        onEditStart = {},
        onDeleted = { hitId -> viewModel.onAction(ArchivedHitsAction.Deleted(hitId)) },
    )
}

/**
 * Hits archivados (Ajustes · Flujo 09, 09.2 y 09.5), pasiva. Header Nav «Hits archivados» y, sobre el gris de Ajustes,
 * el recuento («6 Hits archivados») y la explicación en Body/S `content/secondary`, y la cuadrícula de 3 de
 * [HbHitThumbnail][com.hitbosss.presentation.feature.profile.HbHitThumbnail] del perfil (8 entre columnas, 16 entre
 * filas) con su Tag de estado. Tocar una miniatura abre Ver Hit; mantenerla pulsada, «Menú · Hit» (Mostrar en el
 * perfil · Eliminar). Cargando: Spinner; error: Empty State de error con «Reintentar»; sin Hits: Empty State Vacío
 * (09.5). Al acercarse al final se pide la página siguiente (pie con Spinner).
 */
@Composable
fun ArchivedHitsScreen(
    state: ArchivedHitsUiState,
    onAction: (ArchivedHitsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsFrame(
        title = stringResource(R.string.settings_archived_hits),
        onBack = { onAction(ArchivedHitsAction.Back) },
        modifier = modifier,
    ) {
        val error = state.error
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { HbSpinner() }
            error != null -> HbErrorState(error, onRetry = { onAction(ArchivedHitsAction.Retry) })
            state.hits.isEmpty() -> EmptyArchived()
            else -> ArchivedGrid(state, onAction)
        }
    }
}

@Composable
private fun ArchivedGrid(state: ArchivedHitsUiState, onAction: (ArchivedHitsAction) -> Unit) {
    val listState = rememberLazyListState()
    LoadMoreEffect(listState, state, onAction)
    val navigation = WindowInsets.navigationBars.asPaddingValues()
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag(ARCHIVED_LIST_TAG),
        contentPadding = PaddingValues(
            start = HbSpacing.screenHorizontal,
            end = HbSpacing.screenHorizontal,
            top = HbSpacing.md,
            bottom = HbSpacing.xl3 + navigation.calculateBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
    ) {
        item(key = HEADER_KEY) { ArchivedHeader(state.total) }
        items(state.hits.chunked(GRID_COLUMNS), key = { row -> row.first().hitId }, contentType = { "hitRow" }) { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .testTag(ARCHIVED_ROW_TAG),
                horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
            ) {
                row.forEach { hit ->
                    HitCell(
                        hit = hit,
                        modifier = Modifier.weight(1f),
                        onLongClick = { anchor -> onAction(ArchivedHitsAction.OpenMenu(hit, anchor)) },
                    ) { onAction(ArchivedHitsAction.OpenHit(hit.hitId)) }
                }
                repeat(GRID_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (state.loadingMore) {
            item(key = LOAD_MORE_KEY) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { HbSpinner() }
            }
        }
    }
}

/** «6 Hits archivados» y, 16 por debajo, la explicación (D1: no cuentan en el ranking). */
@Composable
private fun ArchivedHeader(total: Int) {
    val colors = HbTheme.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
        HbText(
            text = pluralStringResource(R.plurals.settings_archived_count, total, total),
            style = HbTheme.type.bodyS,
            color = colors.contentSecondary,
        )
        HbText(
            text = stringResource(R.string.settings_archived_note),
            style = HbTheme.type.bodyS,
            color = colors.contentSecondary,
        )
    }
}

/** Pide la página siguiente al llegar cerca del final (una vez por llegada: tras un fallo, al volver a llegar). */
@Composable
private fun LoadMoreEffect(listState: LazyListState, state: ArchivedHitsUiState, onAction: (ArchivedHitsAction) -> Unit) {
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
        snapshotFlow { nearEnd }.filter { it }.collect { action(ArchivedHitsAction.LoadMore) }
    }
}

/** 09.5: el Empty State Vacío con el fantasma de fotos (Hits en cuadrícula), arriba: a 16 + 40 de la cabecera. */
@Composable
private fun EmptyArchived() {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(HbSpacing.md))
        HbEmptyState(
            type = HbEmptyStateType.Empty,
            ghost = HbGhostContent.Photos,
            title = stringResource(R.string.settings_archived_empty_title),
            message = stringResource(R.string.settings_archived_empty_message),
        )
    }
}

private const val GRID_COLUMNS = 3

/** Filas de la cuadrícula que faltan por ver cuando se pide la página siguiente (unos 15 Hits). */
private const val LOAD_MORE_THRESHOLD = 5
private const val HEADER_KEY = "header"
private const val LOAD_MORE_KEY = "load_more"

internal const val ARCHIVED_LIST_TAG = "archived_hits_list"
internal const val ARCHIVED_ROW_TAG = "archived_hits_row"

@Preview(name = "Claro", widthDp = 390, heightDp = 844)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ArchivedHitsScreenPreview() {
    HbTheme {
        ArchivedHitsScreen(
            state = ArchivedHitsUiState(
                loading = false,
                total = 2,
                hits = listOf(
                    HitSummary(
                        790, Sport.Powerlifting, ExerciseId.Squat, Weight(215.0, WeightUnit.Kg), 120.06, null,
                        1_785_196_800, 1_785_196_800, HitRankStatus.Beaten, null, isHidden = true,
                    ),
                    HitSummary(
                        412, Sport.Powerlifting, ExerciseId.BenchPress, Weight(147.5, WeightUnit.Kg), 98.4, null,
                        1_785_801_600, 1_785_801_600, HitRankStatus.Beaten, null, isHidden = true,
                    ),
                ),
            ),
            onAction = {},
        )
    }
}
