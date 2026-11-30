package com.hitbosss.presentation.feature.ranking

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Place
import com.hitbosss.domain.model.RankingQuery
import com.hitbosss.domain.model.RankingRow
import com.hitbosss.domain.model.RankingWindow
import com.hitbosss.domain.model.Tutorial
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbAvatarRing
import com.hitbosss.presentation.designsystem.components.HbChip
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbErrorState
import com.hitbosss.presentation.designsystem.components.HbFabSize
import com.hitbosss.presentation.designsystem.components.HbFlag
import com.hitbosss.presentation.designsystem.components.HbPhotoViewerOrigin
import com.hitbosss.presentation.designsystem.components.HbProfilePhotoViewer
import com.hitbosss.presentation.designsystem.components.HbRankingCard
import com.hitbosss.presentation.designsystem.components.HbRankingCardType
import com.hitbosss.presentation.designsystem.components.HbSectionHeader
import com.hitbosss.presentation.designsystem.components.HbSectionHeaderType
import com.hitbosss.presentation.designsystem.components.HbSkeleton
import com.hitbosss.presentation.designsystem.components.HbSkeletonType
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbYourPosition
import com.hitbosss.presentation.designsystem.components.hbCoachMarkTarget
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.icons.HbFlags
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.tutorial.TutorialOverlay
import com.hitbosss.presentation.feature.tutorial.TutorialTarget
import com.hitbosss.presentation.feature.tutorial.TutorialViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Ranking conectado a su ViewModel: Toast de los errores con la lista en pantalla, Ver Hit al tocar una fila
 * ([onOpenHit]), el permiso de ubicación de «Actual»
 * (aproximada basta, RNK-04.10; si ya está concedido no se pregunta) y el ejercicio con el que el FAB del shell abre
 * Subir Hit ([onUploadExerciseChange]: el del ranking; en el sumatorio, el primero del deporte).
 */
@Composable
fun RankingRoute(
    onOpenHit: (hitId: Int) -> Unit,
    onOpenProfile: (UserRef) -> Unit,
    onUploadExerciseChange: (ExerciseId) -> Unit,
    requestedExercise: RankingExercise? = null,
    onRequestedExerciseShown: () -> Unit = {},
    tutorialAllowed: Boolean = true,
    tutorialHidden: Boolean = false,
    viewModel: RankingViewModel = hiltViewModel(),
    tutorial: TutorialViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val errors = rememberHbErrorToasts()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.onAction(RankingAction.LocationPermissionResult(granted))
    }
    val currentOnOpenHit by rememberUpdatedState(onOpenHit)
    val currentOnOpenProfile by rememberUpdatedState(onOpenProfile)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is RankingEvent.ShowError -> scope.launch {
                    errors.show(event.error, onRetry = event.retry?.let { retry -> { viewModel.onAction(retry) } })
                }
                is RankingEvent.OpenHit -> currentOnOpenHit(event.hitId)
                is RankingEvent.OpenProfile -> currentOnOpenProfile(event.user)
                RankingEvent.RequestLocationPermission ->
                    if (context.hasLocationPermission()) {
                        viewModel.onAction(RankingAction.LocationPermissionResult(granted = true))
                    } else {
                        locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
            }
        }
    }
    // «Ver mi Hit en el ranking» (UPL-09.10): el ejercicio del Hit publicado.
    val currentOnRequestedShown by rememberUpdatedState(onRequestedExerciseShown)
    LaunchedEffect(requestedExercise) {
        val exercise = requestedExercise ?: return@LaunchedEffect
        viewModel.onAction(RankingAction.SelectExercise(exercise))
        currentOnRequestedShown()
    }
    val tour by tutorial.state.collectAsStateWithLifecycle()
    RankingScreen(state = state, onAction = viewModel::onAction, tutorialShowing = tour != null)
    // TUT-01: con el ranking ya pintado (lista o vacío), sin hojas, búsqueda ni avisos, y después de «Novedades».
    val content = state.content
    val ready = tutorialAllowed && (content is RankingContent.Rows || content == RankingContent.Empty) &&
        !state.locatingNear && !state.refreshing && state.sheet == null && !state.searchOpen && state.dialog == null &&
        state.photo == null
    LaunchedEffect(ready) { if (ready) tutorial.start(Tutorial.Ranking) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    TutorialOverlay(
        state = tour,
        visible = lifecycle.isAtLeast(Lifecycle.State.RESUMED) && !tutorialHidden,
        onNext = tutorial::next,
        onSkip = tutorial::skip,
    )

    val query = state.query
    val uploadExercise = query.exercise.takeUnless { it == ExerciseId.Official }
        ?: ExerciseId.forSport(query.sport).first()
    val currentOnUploadExerciseChange by rememberUpdatedState(onUploadExerciseChange)
    LaunchedEffect(uploadExercise) { currentOnUploadExerciseChange(uploadExercise) }
}

/** Ubicación aproximada o precisa ya concedida. */
private fun Context.hasLocationPermission(): Boolean =
    listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION).any {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

/**
 * Ranking (ranking.md RNK-01.1–01.6, RNK-02, RNK-03, RNK-04, RNK-05, RNK-06.1–06.2), pasiva. De arriba abajo: Header
 * Large «Ranking» con la lupa y el carrusel de ejercicios, que se cierran en la barra compacta al hacer scroll
 * ([RankingTopBar]); fila de chips deslizable, divisor y, debajo, el contenido: skeleton (RNK-01.2), «Todavía no hay
 * Hits» (01.3) o «Sin resultados» con filtros (04.12), sin conexión (01.5), error (01.6) o «Tu posición» (si hay `me`,
 * B46; fija con la barra compacta) y la lista en un contenedor con borde (Ranking Cards contiguas; con Hombre o Mujer,
 * franjas de nivel pegajosas y niveles libres: [rankingListEntries]). Pull-to-refresh salvo mientras carga. Con
 * [RankingUiState.sheet], la hoja «Todos los ejercicios» o la de un filtro ([RankingFilterSheet]). Tocar la foto de una
 * fila abre el visor ([RankingUiState.photo], RNK-08.2); el resto de la fila, Ver Hit.
 *
 * Un ranking nuevo (otro ejercicio, filtros) vuelve la lista arriba y abre la cabecera; «Ver» la cierra. El FAB y la
 * barra son del shell.
 *
 * Búsqueda (RNK-05.5): la lupa (de la Large o de la Compact) cierra la cabecera y abre el campo bajo la barra compacta,
 * que se queda cerrada mientras se busca (desde la Large no está dibujado, Q30); atrás la cierra. Avisos de
 * Localización ([RankingUiState.dialog]) con el Dialog del DS.
 *
 * @param listState de la lista; «Ver» la lleva a tu fila con [RankingUiState.scrollRequest].
 * @param headerState colapso de la cabecera.
 * @param filtersScrollState desplazamiento de la fila de chips (RNK-04.1).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RankingScreen(
    state: RankingUiState,
    onAction: (RankingAction) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    headerState: RankingHeaderState = rememberRankingHeaderState(),
    filtersScrollState: ScrollState = rememberScrollState(),
    tutorialShowing: Boolean = false,
) {
    // TUT-01 enseña la cabecera abierta y el principio de la lista y de los chips.
    LaunchedEffect(tutorialShowing) {
        if (!tutorialShowing) return@LaunchedEffect
        headerState.expand()
        listState.scrollToItem(0)
        filtersScrollState.scrollTo(0)
    }
    HbSystemBars(style = if (headerState.isStatusBarOverHero()) HbStatusBarStyle.Light else HbStatusBarStyle.Default)
    // Ranking nuevo desde el puesto 1: lista arriba y cabecera abierta (no al entrar ni al volver a la pantalla).
    var shownQuery by remember { mutableStateOf(state.query) }
    LaunchedEffect(state.query) {
        if (state.query != shownQuery) {
            shownQuery = state.query
            if (!state.searchOpen) headerState.expand()
            listState.scrollToItem(0)
        }
    }
    LaunchedEffect(state.searchOpen) {
        if (state.searchOpen) headerState.collapse()
    }
    BackHandler(enabled = state.searchOpen) { onAction(RankingAction.CloseSearch) }
    // Con la búsqueda abierta la cabecera no se abre al bajar la lista.
    val collapse = if (state.searchOpen) Modifier else Modifier.nestedScroll(headerState.nestedScrollConnection)
    Column(modifier.fillMaxSize().background(HbTheme.colors.bgCanvas)) {
        RankingTopBar(state, headerState, onAction)
        RankingFilterRow(state, filtersScrollState, onAction)
        HbDivider()
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val content = state.content
            // «Actual» leyendo la ubicación (no dibujado, B6): skeleton en lugar de la lista de antes, que no se pierde.
            if (content == RankingContent.Loading || state.locatingNear) {
                RankingListSkeleton()
            } else {
                RankingRefreshable(state.refreshing, onRefresh = { onAction(RankingAction.Refresh) }) {
                    Box(Modifier.fillMaxSize().then(collapse)) {
                        when (content) {
                            is RankingContent.Error -> HbErrorState(
                                error = content.error,
                                onRetry = { onAction(RankingAction.Retry) },
                                message = stringResource(
                                    if (content.error.offline) R.string.ranking_offline_message else R.string.ranking_error_message,
                                ),
                            )
                            RankingContent.Empty -> RankingEmpty(
                                filters = state.filters.takeIf { it.filtering },
                                search = state.query.q?.takeIf { state.searching },
                                modifier = Modifier.hbCoachMarkTarget(TutorialTarget.RankingList, LIST_TARGET_INSET),
                            )
                            is RankingContent.Rows -> RankingRows(state, content.window, listState, headerState, onAction)
                            RankingContent.Loading -> Unit
                        }
                    }
                }
            }
        }
    }
    when (state.sheet) {
        RankingSheet.Exercises -> RankingExercisesSheet(state, onAction)
        null -> Unit
        else -> RankingFilterSheet(state, onAction)
    }
    state.dialog?.let { dialog -> RankingDialogView(dialog, onDismiss = { onAction(RankingAction.DismissDialog) }) }
    state.photo?.let { row -> RankingPhotoViewer(row, state.query, onAction) }
}

/**
 * Visor de la foto de un competidor (RNK-08.2): la foto con el anillo de su puesto (oro, plata, bronce y, el resto,
 * marca: nota de Desarrollo del Flujo 08), el usuario, «ES · Élite · #1 en Sentadilla» ([photoDetail]) y «Ver perfil»
 * (su ficha). Datos de la fila tocada, sin llamada nueva.
 */
@Composable
private fun RankingPhotoViewer(row: RankingRow, query: RankingQuery, onAction: (RankingAction) -> Unit) {
    val photoUrl = row.user.profilePic?.takeIf { it.isNotBlank() } ?: return
    HbProfilePhotoViewer(
        photoUrl = photoUrl,
        origin = HbPhotoViewerOrigin.Ranking,
        onClose = { onAction(RankingAction.ClosePhoto) },
        username = row.user.username,
        detail = row.photoDetail(query),
        ring = HbAvatarRing.forRank(row.position),
        onViewProfile = { onAction(RankingAction.ViewProfile) },
    )
}

/** Avisos de «Actual» (RNK-04.10): permiso denegado (textos de la 3.x) y sin ubicación guardada (contrato v2). */
@Composable
private fun RankingDialogView(dialog: RankingDialog, onDismiss: () -> Unit) {
    val (title, message) = when (dialog) {
        RankingDialog.LocationPermissionDenied -> R.string.loc_perm_title to R.string.loc_perm_msg
        RankingDialog.NearNoLocation -> R.string.err_title_near_no_location to R.string.err_near_no_location
    }
    HbDialog(
        type = HbDialogType.Default,
        title = stringResource(title),
        message = stringResource(message),
        confirmText = stringResource(R.string.common_accept),
        onConfirm = onDismiss,
        onDismissRequest = onDismiss,
        dismissText = null,
    )
}

/**
 * Fila de chips (RNK-01.1 / RNK-04): 12 arriba y abajo, 16 a los lados, 8 entre chips, deslizable. El chip (36) reserva
 * una zona táctil de 48, que ya pone 6 por arriba y por abajo: aquí van los 6 que faltan. Activo (negro), con la opción
 * elegida ([chipText]).
 */
@Composable
private fun RankingFilterRow(state: RankingUiState, scrollState: ScrollState, onAction: (RankingAction) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // TUT-01.5 resalta los chips, no su margen ni la zona táctil de más.
            .hbCoachMarkTarget(TutorialTarget.RankingFilters, CHIPS_TARGET_INSET)
            .horizontalScroll(scrollState)
            .padding(horizontal = HbSpacing.screenHorizontal, vertical = CHIP_ROW_VERTICAL),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
    ) {
        RankingFilterChip.entries.forEach { chip ->
            // Lugar = Nacional: la bandera del país del usuario en lugar del pin (RNK-04.11).
            val flag = state.countryCode?.takeIf {
                chip == RankingFilterChip.Place && state.query.place == Place.National && HbFlags.forCode(it) != null
            }
            HbChip(
                text = state.filters.chipText(chip),
                onClick = { onAction(RankingAction.OpenFilter(chip)) },
                selected = state.isActive(chip),
                leadingIcon = painterResource(chip.iconRes()),
                dropdown = true,
                leadingContent = flag?.let { code -> { HbFlag(code) } },
            )
        }
    }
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

/**
 * `total == 0`, centrado y desplazable: sin filtros, RNK-01.3 «Todavía no hay Hits» sin botón (la acción es el FAB);
 * con [filters] activos, RNK-04.12 «Sin resultados» con sus opciones («Mujer · Élite · Masters»), sin botón (se
 * quitan desde los chips); con [search], «Sin resultados» con lo buscado (otro cuerpo, no dibujado: Q30).
 */
@Composable
private fun RankingEmpty(filters: RankingFilters?, search: String?, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = HbSpacing.screenHorizontal),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (search != null) {
                HbEmptyState(
                    type = HbEmptyStateType.NoResults,
                    title = stringResource(R.string.ranking_no_results_title),
                    message = stringResource(R.string.ranking_search_no_results_message, search),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else if (filters == null) {
                HbEmptyState(
                    type = HbEmptyStateType.Empty,
                    title = stringResource(R.string.ranking_empty_title),
                    message = stringResource(R.string.ranking_empty_message),
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                HbEmptyState(
                    type = HbEmptyStateType.NoResults,
                    title = stringResource(R.string.ranking_no_results_title),
                    message = stringResource(R.string.ranking_no_results_message, filters.activeFiltersText()),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * «Tu posición» (si hay `me`; fija, con su divisor, con la barra compacta) y la lista: 16 de aire arriba (un hueco
 * que se desplaza con la lista, no un padding: así, tras «Ver», no asoma la fila anterior) y las filas dentro de un
 * contenedor de 358 con borde y radio `radius/sm` que se desplaza con ellas; tu fila es Mine (también tras «Ver»,
 * RNK-06.2). Con franjas, cada una es un `stickyHeader` que se pega bajo la zona fija y empuja a la anterior (RNK-05.2).
 * Clave de fila = usuario (la ventana no repite usuarios; al añadir páginas delante la lista no salta). Al final, sitio
 * para el FAB y, cargando la página siguiente, el Spinner del DS.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RankingRows(
    state: RankingUiState,
    window: RankingWindow,
    listState: LazyListState,
    headerState: RankingHeaderState,
    onAction: (RankingAction) -> Unit,
) {
    val locale = hbResourceLocale()
    val order = state.query.order
    val me = window.me
    val entries = remember(window, state.query) { rankingListEntries(window, state.query) }
    val currentEntries by rememberUpdatedState(entries)
    val currentOnAction by rememberUpdatedState(onAction)
    val levelHeaderPx = with(LocalDensity.current) { LEVEL_HEADER_HEIGHT.roundToPx() }

    // Páginas por scroll: la ventana decide si toca pedir (RankingWindow.shouldLoadNext/Previous), con índices de fila.
    LaunchedEffect(listState) {
        snapshotFlow {
            val rows = listState.layoutInfo.visibleItemsInfo
                .filter { it.contentType == ROW_TYPE }
                .mapNotNull { (currentEntries.getOrNull(it.index - LEADING_ITEMS)?.item as? RankingListItem.Row)?.windowIndex }
            Triple(rows.minOrNull(), rows.maxOrNull(), listState.layoutInfo.totalItemsCount)
        }
            .distinctUntilChanged()
            .collect { (first, last, _) ->
                if (first != null && last != null) currentOnAction(RankingAction.ListScrolled(first, last))
            }
    }
    // «Ver»: cuando la fila ya está en la lista (tras cargar su página, al siguiente pase de layout). Con franjas, la
    // del nivel queda pegada arriba: la fila va justo debajo.
    val request = state.scrollRequest
    LaunchedEffect(request, listState) {
        if (request == null) return@LaunchedEffect
        val index = snapshotFlow {
            currentEntries.indexOfFirst { (it.item as? RankingListItem.Row)?.windowIndex == request.index }
                .takeIf { it >= 0 && listState.layoutInfo.totalItemsCount > it + LEADING_ITEMS }
        }.filterNotNull().first() + LEADING_ITEMS
        val offset = if (state.query.gender != null) -levelHeaderPx else 0
        headerState.collapse()
        if (request.animate) listState.animateScrollToItem(index, offset) else listState.scrollToItem(index, offset)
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
                pinned = headerState.isCollapsed,
                onSeeClick = { onAction(RankingAction.SeeMyPosition) },
            )
        }
        val outline = HbTheme.colors.borderDefault
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .hbCoachMarkTarget(TutorialTarget.RankingList, LIST_TARGET_INSET)
                .testTag(RANKING_LIST_TAG),
            contentPadding = PaddingValues(
                start = HbSpacing.screenHorizontal,
                end = HbSpacing.screenHorizontal,
                // Sin tapar la última fila con el FAB (16 + 56 + 16 sobre la barra).
                bottom = HbFabSize.L.side + HbSpacing.md * 2,
            ),
        ) {
            item(key = TOP_GAP_KEY, contentType = GAP_TYPE) { Spacer(Modifier.height(HbSpacing.md)) }
            entries.forEach { entry ->
                val segment = Modifier.listSegment(entry.first, entry.last, outline, entry.dashed)
                when (val item = entry.item) {
                    is RankingListItem.LevelHeader -> stickyHeader(
                        key = "level-${item.range.level}-${item.firstUserId}",
                        contentType = HEADER_TYPE,
                    ) {
                        HbSectionHeader(
                            title = stringResource(item.range.level.nameRes()),
                            type = HbSectionHeaderType.Band,
                            meta = item.range.text(item.unit),
                            // Encima de las filas que pasan por debajo (F1.6a).
                            modifier = Modifier.zIndex(2f).then(segment),
                        )
                    }
                    is RankingListItem.FreeLevel -> item(key = "free-${item.range.level}", contentType = FREE_TYPE) {
                        RankingFreeLevel(item, divider = !entry.last, modifier = segment)
                    }
                    is RankingListItem.Row -> item(key = item.row.user.id, contentType = ROW_TYPE) {
                        val row = item.row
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
                            modifier = segment,
                            onAvatarClick = { onAction(RankingAction.OpenPhoto(row)) },
                            type = if (row.user.id == me?.user?.id) {
                                HbRankingCardType.Mine
                            } else {
                                HbRankingCardType.fromPosition(row.position)
                            },
                        )
                    }
                }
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
 * Nivel sin nadie (RNK-01.4): la franja sin fondo y atenuada al 55 % (opacidad de la Section Header en el .fig) con su
 * separador por dentro, abajo (40 en total, como la franja Band), dentro del bloque discontinuo.
 */
@Composable
private fun RankingFreeLevel(item: RankingListItem.FreeLevel, divider: Boolean, modifier: Modifier) {
    Box(modifier.alpha(FREE_LEVEL_ALPHA)) {
        HbSectionHeader(
            title = stringResource(item.range.level.nameRes()),
            meta = item.range.text(item.unit),
        )
        if (divider) HbDivider(Modifier.align(Alignment.BottomCenter))
    }
}

/**
 * Tramo del contenedor de la lista (borde 1 `border/default`, radio `radius/sm`; discontinuo en el bloque de niveles
 * libres) que le toca a un elemento: arriba las esquinas en el primero, abajo en el último y solo los lados en los
 * demás. Se dibuja el rectángulo redondeado entero desplazado fuera del elemento y se recorta a él, para que el
 * contenedor se desplace con las filas.
 */
private fun Modifier.listSegment(first: Boolean, last: Boolean, color: Color, dashed: Boolean = false): Modifier {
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
            style = Stroke(
                width = stroke,
                pathEffect = if (dashed) {
                    PathEffect.dashPathEffect(floatArrayOf(DASH_ON.toPx(), DASH_OFF.toPx()), phase = -top)
                } else {
                    null
                },
            ),
        )
    }
}

/** Alto del chip (ficha 3.01). */
private val CHIP_HEIGHT = 36.dp

/**
 * Lo que resalta TUT-01: los chips sin el margen de la fila (12 arriba y abajo, 16 a los lados) y las filas sin el hueco
 * de arriba ni los márgenes de la lista.
 */
private val CHIPS_TARGET_INSET = PaddingValues(horizontal = HbSpacing.screenHorizontal, vertical = HbSpacing.sm)
private val LIST_TARGET_INSET = PaddingValues(start = HbSpacing.screenHorizontal, top = HbSpacing.md, end = HbSpacing.screenHorizontal)

/** 12 del Figma menos los 6 de la zona táctil de 48 del chip de 36. */
private val CHIP_ROW_VERTICAL = HbSpacing.sm - (HbSpacing.xl4 - CHIP_HEIGHT) / 2

/** Filas skeleton de RNK-01.2 («≥ 6 filas»). */
private const val SKELETON_ROWS = 6
private const val ROW_TYPE = "row"
private const val HEADER_TYPE = "level"
private const val FREE_TYPE = "free-level"
private const val GAP_TYPE = "gap"
private const val TOP_GAP_KEY = "top-gap"
private const val LOADING_NEXT_KEY = "loading-next"

/** Elementos de la lista antes de las entradas ([rankingListEntries]): el hueco de arriba. */
private const val LEADING_ITEMS = 1

/** Alto de la franja de nivel ([HbSectionHeader], ficha 5.02). */
private val LEVEL_HEADER_HEIGHT = 40.dp

/** Niveles libres (RNK-01.4): opacidad y trazo del borde discontinuo (4 de trazo y 4 de hueco), del .fig. */
private const val FREE_LEVEL_ALPHA = 0.55f
private val DASH_ON = 4.dp
private val DASH_OFF = 4.dp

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
            state = RankingUiState(
                content = RankingContent.Rows(window),
                competitorCounts = mapOf(RankingCarousel.default to 1412),
            ),
            onAction = {},
        )
    }
}

