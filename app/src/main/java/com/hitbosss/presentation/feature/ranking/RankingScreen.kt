package com.hitbosss.presentation.feature.ranking

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.core.format.formatCount
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.RankingWindow
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbChip
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbErrorState
import com.hitbosss.presentation.designsystem.components.HbFabSize
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderAction
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbHero
import com.hitbosss.presentation.designsystem.components.HbRankingCard
import com.hitbosss.presentation.designsystem.components.HbRankingCardType
import com.hitbosss.presentation.designsystem.components.HbSkeleton
import com.hitbosss.presentation.designsystem.components.HbSkeletonType
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbYourPosition
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.hit.UploadHitFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Ranking conectado a su ViewModel: Toast de los errores con la lista en pantalla y, hasta F5.3, la hoja «Subir hit» de
 * la 3.x que abre el FAB del shell ([uploadHitRequests]) con el ejercicio del ranking.
 */
@Composable
fun RankingRoute(
    uploadHitRequests: Flow<Unit>,
    onRecordHit: (exercise: String, weight: Double) -> Unit,
    onSavedHits: () -> Unit,
    onTutorial: (apiKey: String) -> Unit,
    viewModel: RankingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val errors = rememberHbErrorToasts()
    val scope = rememberCoroutineScope()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is RankingEvent.ShowError -> scope.launch {
                    errors.show(event.error, onRetry = event.retry?.let { retry -> { viewModel.onAction(retry) } })
                }
            }
        }
    }
    RankingScreen(state = state, onAction = viewModel::onAction)

    val query = state.query
    val uploadExercise = query.exercise.takeUnless { it == ExerciseId.Official }
        ?: ExerciseId.forSport(query.sport).first()
    UploadHitFlow(
        requests = uploadHitRequests,
        sport = query.sport,
        isOfficial = query.exercise == ExerciseId.Official,
        exerciseKey = uploadExercise.apiName,
        onRecordHit = onRecordHit,
        onTutorial = onTutorial,
        onSavedHits = onSavedHits,
    )
}

/**
 * Ranking (ranking.md RNK-01.1–01.6, RNK-06.1–06.2), pasiva. De arriba abajo: Header Large «Ranking» con la lupa, hero
 * del ejercicio, fila de chips deslizable, divisor y, debajo, el contenido: skeleton (RNK-01.2), «Todavía no hay Hits»
 * (01.3), sin conexión (01.5), error (01.6) o «Tu posición» (si hay `me`, B46) y la lista en un contenedor con borde
 * (Ranking Cards contiguas, sin cabeceras de nivel en el ranking mixto). Pull-to-refresh salvo mientras carga.
 *
 * La cabecera no se colapsa todavía (barra compacta y franjas de nivel: F4.2b). El FAB y la barra son del shell.
 *
 * @param listState de la lista; «Ver» la lleva a tu fila con [RankingUiState.scrollRequest].
 */
@Composable
fun RankingScreen(
    state: RankingUiState,
    onAction: (RankingAction) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    HbSystemBars()
    Column(modifier.fillMaxSize().background(HbTheme.colors.bgCanvas)) {
        HbHeader(
            title = stringResource(R.string.ranking_title),
            type = HbHeaderType.Large,
            actions = listOf(
                HbHeaderAction(
                    icon = painterResource(HbIcons.Search),
                    contentDescription = stringResource(R.string.ranking_search_action),
                    onClick = { onAction(RankingAction.OpenSearch) },
                ),
            ),
        )
        RankingHero(state, onAction)
        RankingFilterRow(state, onAction)
        HbDivider()
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (val content = state.content) {
                RankingContent.Loading -> RankingListSkeleton()
                else -> RankingRefreshable(state.refreshing, onRefresh = { onAction(RankingAction.Refresh) }) {
                    when (content) {
                        is RankingContent.Error -> HbErrorState(
                            error = content.error,
                            onRetry = { onAction(RankingAction.Retry) },
                            message = stringResource(
                                if (content.error.offline) R.string.ranking_offline_message else R.string.ranking_error_message,
                            ),
                        )
                        RankingContent.Empty -> RankingEmpty()
                        is RankingContent.Rows -> RankingRows(state, content.window, listState, onAction)
                        RankingContent.Loading -> Unit
                    }
                }
            }
        }
    }
}

/** Hero del ejercicio activo (una página; el carrusel es de F4.2b). Skeleton hasta que llega la primera página. */
@Composable
private fun RankingHero(state: RankingUiState, onAction: (RankingAction) -> Unit) {
    val competitors = state.competitors
    if (competitors == null && state.content == RankingContent.Loading) {
        HbSkeleton(HbSkeletonType.Hero)
        return
    }
    val query = state.query
    HbHero(
        overline = stringResource(heroOverlineRes(query.sport, query.exercise)),
        title = stringResource(heroTitleRes(query.sport, query.exercise)),
        // Sin ninguna página recibida (error al entrar) no hay cifra: la línea queda vacía.
        subtitle = competitors?.let {
            pluralStringResource(R.plurals.ranking_competitors, it, formatCount(it, hbResourceLocale()))
        }.orEmpty(),
        onSeeAll = { onAction(RankingAction.SeeAllExercises) },
    )
}

/**
 * Fila de chips (RNK-01.1 / RNK-04): 12 arriba y abajo, 16 a los lados, 8 entre chips, deslizable. El chip (36) reserva
 * una zona táctil de 48, que ya pone 6 por arriba y por abajo: aquí van los 6 que faltan.
 */
@Composable
private fun RankingFilterRow(state: RankingUiState, onAction: (RankingAction) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = HbSpacing.screenHorizontal, vertical = CHIP_ROW_VERTICAL),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
    ) {
        RankingFilterChip.entries.forEach { chip ->
            HbChip(
                text = stringResource(chip.labelRes()),
                onClick = { onAction(RankingAction.OpenFilter(chip)) },
                selected = state.isActive(chip),
                leadingIcon = painterResource(chip.iconRes()),
                dropdown = true,
            )
        }
    }
}

private fun RankingFilterChip.labelRes(): Int = when (this) {
    RankingFilterChip.Order -> R.string.ranking_filter_order
    RankingFilterChip.Gender -> R.string.ranking_filter_gender
    RankingFilterChip.Level -> R.string.ranking_filter_level
    RankingFilterChip.Age -> R.string.ranking_filter_age
    RankingFilterChip.Place -> R.string.ranking_filter_place
}

/** Iconos de ranking.md RNK-01.1 «Chip de filtro» (Material Symbols Sharp). */
private fun RankingFilterChip.iconRes(): Int = when (this) {
    RankingFilterChip.Order -> HbIcons.SwapVert
    RankingFilterChip.Gender -> HbIcons.Wc
    RankingFilterChip.Level -> HbIcons.MilitaryTechFill
    RankingFilterChip.Age -> HbIcons.CakeFill
    RankingFilterChip.Place -> HbIcons.LocationOnFill
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RankingRefreshable(refreshing: Boolean, onRefresh: () -> Unit, content: @Composable () -> Unit) {
    PullToRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        content()
    }
}

/** RNK-01.2: el contenedor de la lista con filas skeleton (sin «Tu posición»), cortado por abajo. */
@Composable
private fun RankingListSkeleton() {
    val shape = RoundedCornerShape(HbRadius.sm)
    Box(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .padding(horizontal = HbSpacing.screenHorizontal)
            .padding(top = HbSpacing.md),
    ) {
        Column(
            Modifier
                .wrapContentHeight(Alignment.Top, unbounded = true)
                .clip(shape)
                .border(HbBorder.thin, HbTheme.colors.borderDefault, shape)
                .background(HbTheme.colors.bgSurface),
        ) {
            repeat(SKELETON_ROWS) { HbSkeleton(HbSkeletonType.RankingRow) }
        }
    }
}

/** RNK-01.3: Empty State «Todavía no hay Hits» sin botón (la acción es el FAB), centrado y desplazable. */
@Composable
private fun RankingEmpty() {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = HbSpacing.screenHorizontal),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HbEmptyState(
                type = HbEmptyStateType.Empty,
                title = stringResource(R.string.ranking_empty_title),
                message = stringResource(R.string.ranking_empty_message),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * «Tu posición» (si hay `me`) y la lista. Las filas van dentro de un contenedor de 358 con borde y radio `radius/sm`
 * que se desplaza con ellas; tu fila es Mine (también tras «Ver», RNK-06.2). Clave = usuario (la ventana no repite
 * usuarios; al añadir páginas delante la lista no salta). Al final, sitio para el FAB y, cargando la página siguiente,
 * el Spinner del DS.
 */
@Composable
private fun RankingRows(
    state: RankingUiState,
    window: RankingWindow,
    listState: LazyListState,
    onAction: (RankingAction) -> Unit,
) {
    val locale = hbResourceLocale()
    val order = state.query.order
    val me = window.me
    val currentOnAction by rememberUpdatedState(onAction)

    // Páginas por scroll: la ventana decide si toca pedir (RankingWindow.shouldLoadNext/Previous).
    LaunchedEffect(listState) {
        snapshotFlow {
            val rows = listState.layoutInfo.visibleItemsInfo.filter { it.contentType == ROW_TYPE }
            Triple(rows.firstOrNull()?.index, rows.lastOrNull()?.index, listState.layoutInfo.totalItemsCount)
        }
            .distinctUntilChanged()
            .collect { (first, last, _) ->
                if (first != null && last != null) currentOnAction(RankingAction.ListScrolled(first, last))
            }
    }
    // «Ver»: cuando la fila ya está en la lista (tras cargar su página, al siguiente pase de layout).
    val request = state.scrollRequest
    LaunchedEffect(request, listState) {
        if (request == null) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > request.index }
        if (request.animate) listState.animateScrollToItem(request.index) else listState.scrollToItem(request.index)
        currentOnAction(RankingAction.ScrollHandled)
    }

    Column(Modifier.fillMaxSize()) {
        if (me != null) {
            val figures = me.figures(order, locale)
            HbYourPosition(
                position = me.position,
                username = me.user.username,
                profilePicUrl = me.user.profilePic,
                countryCode = me.user.countryCode,
                primaryValue = figures.primaryValue,
                primaryUnit = figures.primaryUnit,
                secondaryValue = figures.secondaryValue,
                secondaryUnit = figures.secondaryUnit,
                pinned = false,
                onSeeClick = { onAction(RankingAction.SeeMyPosition) },
            )
        }
        val outline = HbTheme.colors.borderDefault
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().testTag(RANKING_LIST_TAG),
            contentPadding = PaddingValues(
                start = HbSpacing.screenHorizontal,
                end = HbSpacing.screenHorizontal,
                top = HbSpacing.md,
                // Sin tapar la última fila con el FAB (16 + 56 + 16 sobre la barra).
                bottom = HbFabSize.L.side + HbSpacing.md * 2,
            ),
        ) {
            itemsIndexed(window.rows, key = { _, row -> row.user.id }, contentType = { _, _ -> ROW_TYPE }) { index, row ->
                val figures = row.figures(order, locale)
                HbRankingCard(
                    position = row.position,
                    username = row.user.username,
                    profilePicUrl = row.user.profilePic,
                    countryCode = row.user.countryCode,
                    primaryValue = figures.primaryValue,
                    primaryUnit = figures.primaryUnit,
                    secondaryValue = figures.secondaryValue,
                    secondaryUnit = figures.secondaryUnit,
                    onClick = { onAction(RankingAction.OpenHit(row)) },
                    modifier = Modifier.listSegment(
                        first = index == 0,
                        last = index == window.rows.lastIndex,
                        color = outline,
                    ),
                    type = if (row.user.id == me?.user?.id) {
                        HbRankingCardType.Mine
                    } else {
                        HbRankingCardType.fromPosition(row.position)
                    },
                )
            }
            if (state.loadingPage == RankingPageDirection.Next) {
                item(key = LOADING_NEXT_KEY) {
                    Box(Modifier.fillMaxWidth().padding(vertical = HbSpacing.md), contentAlignment = Alignment.Center) {
                        HbSpinner()
                    }
                }
            }
        }
    }
}

/**
 * Tramo del contenedor de la lista (borde 1 `border/default`, radio `radius/sm`) que le toca a una fila: arriba las
 * esquinas en la primera, abajo en la última y solo los lados en las demás. Se dibuja el rectángulo redondeado entero
 * desplazado fuera de la fila y se recorta a ella, para que el contenedor se desplace con las filas.
 */
private fun Modifier.listSegment(first: Boolean, last: Boolean, color: Color): Modifier {
    val radius = HbRadius.sm
    val shape = RoundedCornerShape(
        topStart = if (first) radius else 0.dp,
        topEnd = if (first) radius else 0.dp,
        bottomStart = if (last) radius else 0.dp,
        bottomEnd = if (last) radius else 0.dp,
    )
    return clip(shape).drawWithContent {
        drawContent()
        val stroke = HbBorder.thin.toPx()
        val corner = radius.toPx()
        val top = if (first) 0f else -corner - stroke
        val bottom = if (last) size.height else size.height + corner + stroke
        drawRoundRect(
            color = color,
            topLeft = Offset(stroke / 2, top + stroke / 2),
            size = Size(size.width - stroke, bottom - top - stroke),
            cornerRadius = CornerRadius(corner - stroke / 2),
            style = Stroke(stroke),
        )
    }
}

/** Alto del chip (ficha 3.01). */
private val CHIP_HEIGHT = 36.dp

/** 12 del Figma menos los 6 de la zona táctil de 48 del chip de 36. */
private val CHIP_ROW_VERTICAL = HbSpacing.sm - (HbSpacing.xl4 - CHIP_HEIGHT) / 2

/** Filas skeleton de RNK-01.2 («≥ 6 filas»). */
private const val SKELETON_ROWS = 6
private const val ROW_TYPE = "row"
private const val LOADING_NEXT_KEY = "loading-next"

/** Lista del ranking (tests de interacción). */
internal const val RANKING_LIST_TAG = "ranking_list"

@Preview(name = "Claro", widthDp = 390, heightDp = 844)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RankingScreenPreview() {
    val rows = listOf("RAFABRUTO" to 220.0, "LUKA_BERG" to 205.0, "KUBA_NOWAK" to 197.5, "OWEN_LIFTS" to 190.0)
        .mapIndexed { index, (name, kg) ->
            RankingRow(
                position = index + 1,
                user = UserRef(name, name, null, "ES"),
                total = Weight(kg, WeightUnit.Kg),
                hitPoints = kg * 0.65,
                levelWeight = null,
                levelHitPoints = null,
                hitId = index + 1,
                hits = emptyList(),
            )
        }
    val window = RankingWindow(rows, start = 0, end = rows.size, total = 1412, limit = 50, me = rows[1])
    HbTheme {
        RankingScreen(
            state = RankingUiState(content = RankingContent.Rows(window), competitors = 1412),
            onAction = {},
        )
    }
}

