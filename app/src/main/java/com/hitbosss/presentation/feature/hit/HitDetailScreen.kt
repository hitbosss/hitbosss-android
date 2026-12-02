package com.hitbosss.presentation.feature.hit

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.util.lerp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import com.hitbosss.R
import com.hitbosss.core.format.formatCount
import com.hitbosss.domain.model.HitUser
import com.hitbosss.domain.model.Tutorial
import com.hitbosss.domain.model.UserRef
import com.hitbosss.presentation.designsystem.components.HbAvatar
import com.hitbosss.presentation.designsystem.components.HbAvatarSize
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbErrorState
import com.hitbosss.presentation.designsystem.components.HbIconButton
import com.hitbosss.presentation.designsystem.components.HbPageIndicator
import com.hitbosss.presentation.designsystem.components.HbSkeletonBlock
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbCoachMarkTargets
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.hbCoachMarkTarget
import com.hitbosss.presentation.designsystem.components.hbShimmer
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.hit.share.ShareHitHost
import com.hitbosss.presentation.feature.hit.share.ShareHitViewModel
import com.hitbosss.presentation.feature.link.LinkTarget
import com.hitbosss.presentation.feature.link.LinkUnavailableScreen
import com.hitbosss.presentation.feature.report.ReportReasonSheet
import com.hitbosss.presentation.feature.tutorial.TutorialOverlay
import com.hitbosss.presentation.feature.tutorial.TutorialTarget
import com.hitbosss.presentation.feature.tutorial.TutorialViewModel
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.sign

/**
 * Ver Hit conectado a su ViewModel: el Hit de la página visible a [onVisibleHit] (para los enlaces), los Toast de la denuncia (enviada, PRF-09.3; error), atrás tras «no existe» y «Ver
 * perfil» ([onOpenProfile], la ficha del dueño), «Compartir» ([ShareHitViewModel]). En tu Hit publicado, el ⋯ abre el menú de [OwnHitActionsViewModel]
 * (B5): «Editar inicio» va a [onEditStart] y, tras «Eliminar», atrás.
 */
@Composable
fun HitDetailRoute(
    onBack: () -> Unit,
    onVisibleHit: (Int) -> Unit,
    onOpenProfile: (UserRef) -> Unit,
    onEditStart: (Int) -> Unit,
    onGoToRanking: () -> Unit = onBack,
    viewModel: HitDetailViewModel = hiltViewModel(),
    ownActions: OwnHitActionsViewModel = hiltViewModel(),
    share: ShareHitViewModel = hiltViewModel(),
    tutorial: TutorialViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val errors = rememberHbErrorToasts()
    val toasts = LocalHbToastHostState.current
    val sentMessage = stringResource(R.string.report_sent)
    val scope = rememberCoroutineScope()
    val currentOnBack by rememberUpdatedState(onBack)
    val currentOnOpenProfile by rememberUpdatedState(onOpenProfile)
    val currentOnGoToRanking by rememberUpdatedState(onGoToRanking)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                HitDetailEvent.Close -> currentOnBack()
                is HitDetailEvent.ShowError -> scope.launch { errors.show(event.error) }
                HitDetailEvent.ReportSent -> scope.launch { toasts.showHbToast(HbToastType.Success, sentMessage) }
                is HitDetailEvent.OpenProfile -> currentOnOpenProfile(event.user)
            }
        }
    }
    val visibleHit = state.pages.getOrNull(state.currentPage)?.hitId
    val currentOnVisibleHit by rememberUpdatedState(onVisibleHit)
    LaunchedEffect(visibleHit) { visibleHit?.let(currentOnVisibleHit) }
    val tour by tutorial.state.collectAsStateWithLifecycle()
    HitDetailScreen(
        state = state,
        onAction = { action ->
            val hit = (state.content as? HitDetailContent.Loaded)?.hit
            when (action) {
                is HitDetailAction.OpenOwnOptions -> hit?.takeIf { it.canManage }?.let {
                    ownActions.onAction(OwnHitAction.OpenMenu(it.toOwnHitTarget(), action.anchor))
                }
                // El vídeo de Compartir Hit (ANI-SH); el reproductor de la tarjeta sigue a lo suyo.
                HitDetailAction.Share -> hit?.let(share::share)
                HitDetailAction.GoToRanking -> currentOnGoToRanking()
                else -> viewModel.onAction(action)
            }
        },
        onBack = onBack,
        tutorialShowing = tour != null,
    )
    // «No existe» lo dice el Dialog de Ver Hit al recargar: sin Toast.
    OwnHitActionsHost(ownActions, onEditStart = onEditStart, onDeleted = { currentOnBack() }, notFoundToast = false)
    ShareHitHost(share)
    // TUT-03: la primera vez que se ve un Hit publicado (con Peso y Compartir), sin hojas ni menús abiertos. Las páginas
    // del carrusel llegan con el Hit abierto: al estar listo ya se sabe si hay más de uno («Desliza entre Hits»).
    val ownMenu by ownActions.state.collectAsStateWithLifecycle()
    val published = (state.content as? HitDetailContent.Loaded)?.hit?.videoUrl != null
    val ready = published && state.sheet == null && !state.notFound && ownMenu.menu == null
    LaunchedEffect(ready) { if (ready) tutorial.start(Tutorial.Hit, carousel = state.isCarousel) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    TutorialOverlay(
        state = tour,
        visible = lifecycle.isAtLeast(Lifecycle.State.RESUMED),
        onNext = tutorial::next,
        onSkip = tutorial::skip,
    )
}

/**
 * Ver Hit (ranking.md RNK-07.1; RNK-06.3 con tu Hit), pasiva: barra con atrás, avatar, nombre, «{n} Hits subidos» y «Ver
 * perfil», y debajo la tarjeta del Hit ([HitCard]) centrada. Con varios Hits que cuentan ([HitDetailUiState.isCarousel],
 * F13.2), un carrusel: las vecinas asoman más bajas y atenuadas y el Page Indicator va debajo; solo la página asentada
 * tiene reproductor (las vecinas, la tarjeta sin vídeo: no se descarga) y al deslizar se pausa y suelta el de la anterior. Con
 * [HitDetailUiState.sheet], Comprobar peso ([CheckWeightSheet]) o la denuncia ([ReportReasonSheet]) del Hit visible;
 * abrir una (o empezar TUT-03, [tutorialShowing]) pausa el vídeo de la tarjeta. Estados sin dibujo (B6): cargando
 * (skeleton de la tarjeta), error (Empty State con «Reintentar») y `HIT_NOT_FOUND` (Dialog y atrás). Abierto por un
 * enlace ([HitDetailUiState.linkProblem], Compartir · Flujo 18): «Hit no disponible» (18.2) o «Sin conexión» (18.4) a
 * pantalla entera ([LinkUnavailableScreen]); su flecha atrás y «Ir al ranking» llevan al ranking.
 *
 * @param video crea el reproductor de un vídeo ([rememberHitPlayer]); las capturas ponen un fotograma fijo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HitDetailScreen(
    state: HitDetailUiState,
    onAction: (HitDetailAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    video: @Composable (url: String, clip: HitClip, loop: Boolean) -> HitVideo =
        { url, clip, loop -> rememberHitPlayer(url, clip, loop) },
    tutorialShowing: Boolean = false,
) {
    state.linkProblem?.let { problem ->
        LinkUnavailableScreen(
            target = LinkTarget.Hit,
            problem = problem,
            onGoToRanking = { onAction(HitDetailAction.GoToRanking) },
            onRetry = { onAction(HitDetailAction.Retry) },
            modifier = modifier,
        )
        return
    }
    HbSystemBars(style = HbStatusBarStyle.Default)
    Column(
        modifier
            .fillMaxSize()
            .background(HbTheme.colors.bgCanvas)
            .statusBarsPadding(),
    ) {
        val loaded = state.content as? HitDetailContent.Loaded
        HitDetailTopBar(
            user = state.owner,
            onBack = onBack,
            onOpenProfile = { onAction(HitDetailAction.OpenProfile) },
            onOpenOptions = if (loaded?.hit?.canManage == true) ({ anchor -> onAction(HitDetailAction.OpenOwnOptions(anchor)) }) else null,
        )
        if (state.isCarousel) {
            HitCarousel(state, onAction, video, tutorialShowing)
        } else {
            when (val content = state.content) {
                HitDetailContent.Loading -> HitDetailBody { width -> HitCardSkeleton(width) }
                is HitDetailContent.Error -> HbErrorState(content.error, onRetry = { onAction(HitDetailAction.Retry) })
                is HitDetailContent.Loaded -> HitDetailBody { width ->
                    VisibleHitCard(content, state.sheet, tutorialShowing, onAction, video, width)
                }
            }
        }
        loaded?.hit?.let { hit ->
            when (state.sheet) {
                HitDetailSheet.CheckWeight -> CheckWeightSheet(
                    hit = hit,
                    // Comprobar peso: del principio al ejercicio, donde se ven los discos (F15.22; sin segundo, entero).
                    video = hit.videoUrl?.let { video(it, hit.segments.weighInClip(), false) },
                    onDismissRequest = { onAction(HitDetailAction.CloseSheet) },
                )
                HitDetailSheet.Report -> ReportReasonSheet(
                    title = stringResource(R.string.report_hit_title),
                    selected = state.report.reason,
                    sending = state.report.sending,
                    comment = state.report.comment,
                    onSelect = { onAction(HitDetailAction.SelectReason(it)) },
                    onCommentChange = { onAction(HitDetailAction.ChangeReportComment(it)) },
                    onSend = { onAction(HitDetailAction.SendReport) },
                    onDismissRequest = { onAction(HitDetailAction.CloseSheet) },
                )
                null -> Unit
            }
        }
    }
    if (state.notFound) {
        HbDialog(
            type = HbDialogType.Default,
            title = stringResource(R.string.err_title_not_found),
            message = stringResource(R.string.err_not_found),
            confirmText = stringResource(R.string.common_accept),
            onConfirm = { onAction(HitDetailAction.DismissNotFound) },
            onDismissRequest = { onAction(HitDetailAction.DismissNotFound) },
            dismissText = null,
        )
    }
}

/**
 * La tarjeta del Hit visible, con su reproductor: del inicio del levantamiento al final, en bucle (B55, F15.22; Hits
 * antiguos sin segundo: desde 0, B50). Una hoja o el velo de TUT-03 lo paran; al dejar de ser la visible (deslizar), se pausa.
 */
@Composable
private fun VisibleHitCard(
    content: HitDetailContent.Loaded,
    sheet: HitDetailSheet?,
    tutorialShowing: Boolean,
    onAction: (HitDetailAction) -> Unit,
    video: @Composable (url: String, clip: HitClip, loop: Boolean) -> HitVideo,
    width: Dp,
) {
    val hit = content.hit
    val player = hit.videoUrl?.let { video(it, hit.segments.liftClip(), true) }
    LaunchedEffect(player, sheet, tutorialShowing) {
        if (sheet != null || tutorialShowing) player?.pause()
    }
    DisposableEffect(player) { onDispose { player?.pause() } }
    HitCard(
        hit = hit,
        levelRange = content.levelRange,
        video = player,
        onCheckWeight = { onAction(HitDetailAction.OpenCheckWeight) },
        onShare = { onAction(HitDetailAction.Share) },
        onReport = { onAction(HitDetailAction.OpenReport) },
        modifier = Modifier.hbCoachMarkTarget(TutorialTarget.HitCard),
        width = width,
    )
}

/**
 * Reparto del alto de Ver Hit (F15.24): la tarjeta ([card], con el ancho de [hitCardWidth]: el vídeo 9:16 crece
 * con el alto que sobra), 8 por encima, el hueco del Page Indicator debajo ([indicator]; sin carrusel, el hueco
 * igual, para que la tarjeta no cambie) y 32 al final, sobre la zona de gestos. Lo que aún sobre (la tarjeta ya
 * llega a su ancho máximo) se reparte arriba y abajo, centrada; si no cabe (pantallas bajas, letra grande), scroll.
 */
@Composable
private fun HitDetailBody(
    indicator: @Composable (() -> Unit)? = null,
    card: @Composable (width: Dp) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().navigationBarsPadding()) {
        val width = hitCardWidth(maxWidth, maxHeight)
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(top = HIT_LAYOUT_TOP, bottom = HIT_LAYOUT_BOTTOM),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            card(width)
            Box(
                Modifier
                    .padding(vertical = HIT_LAYOUT_INDICATOR)
                    .heightIn(min = HbSpacing.xs2),
                contentAlignment = Alignment.Center,
            ) {
                indicator?.invoke()
            }
        }
    }
}

/**
 * Carrusel de los Hits que cuentan del dueño (F13.2; Flujo 07: «Deslizando el vídeo se ven los Hits del mismo
 * competidor en otros ejercicios»): páginas del ancho de [hitCardWidth] (306 en el Figma) centradas, separadas 8;
 * las vecinas asoman al 90 % y al 60 % de opacidad, sin acciones ni lectura (solo se desliza a ellas), y el Page
 * Indicator 12 bajo la tarjeta ([HitDetailBody]). La página en la que se asienta (`settledPage`, no a mitad del
 * arrastre) se avisa con [HitDetailAction.PageChanged]; si el ViewModel cambia la visible (se quita una página que ya
 * no existe), el carrusel salta a ella.
 */
@Composable
private fun HitCarousel(
    state: HitDetailUiState,
    onAction: (HitDetailAction) -> Unit,
    video: @Composable (url: String, clip: HitClip, loop: Boolean) -> HitVideo,
    tutorialShowing: Boolean,
) {
    val pagerState = rememberPagerState(initialPage = state.currentPage) { state.pages.size }
    val currentOnAction by rememberUpdatedState(onAction)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { currentOnAction(HitDetailAction.PageChanged(it)) }
    }
    LaunchedEffect(state.currentPage, state.pages.size) {
        if (pagerState.settledPage != state.currentPage) pagerState.scrollToPage(state.currentPage)
    }
    val indicator: (@Composable () -> Unit)? = if (state.pages.size <= MAX_INDICATOR_PAGES) {
        {
            val position = stringResource(R.string.ds_page_position, state.currentPage + 1, state.pages.size)
            HbPageIndicator(
                pageCount = state.pages.size,
                currentPage = pagerState.currentPage,
                modifier = Modifier
                    .semantics { contentDescription = position }
                    .testTag("hit_page_indicator"),
            )
        }
    } else {
        null
    }
    HitDetailBody(indicator) { width ->
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val side = ((maxWidth - width) / 2).coerceAtLeast(0.dp)
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = side),
                pageSize = PageSize.Fixed(width),
                pageSpacing = HbSpacing.xs,
                verticalAlignment = Alignment.Top,
                // Sin `key`: al quitar una página el carrusel no salta solo a otra; va a la que diga el ViewModel.
                modifier = Modifier.testTag("hit_pager"),
            ) { index ->
                val page = state.pages[index]
                val visible = index == state.currentPage
                Box(
                    Modifier.graphicsLayer {
                        // 0 en su sitio, 1 de vecina: se encoge hacia el centro sin moverse del borde de dentro.
                        val offset = (pagerState.currentPage - index) + pagerState.currentPageOffsetFraction
                        val distance = offset.absoluteValue.coerceIn(0f, 1f)
                        val scale = lerp(1f, NEIGHBOR_SCALE, distance)
                        scaleX = scale
                        scaleY = scale
                        alpha = lerp(1f, NEIGHBOR_ALPHA, distance)
                        translationX = offset.sign * (1f - scale) * size.width / 2
                    },
                ) {
                    if (visible) {
                        HitPage(page.content, width, onAction) { content ->
                            VisibleHitCard(content, state.sheet, tutorialShowing, onAction, video, width)
                        }
                    } else {
                        NeighborPage(page.content, width)
                    }
                }
            }
        }
    }
}

/** Una página del carrusel según su estado: cargando (Skeleton), error (con «Reintentar») o el Hit ([loaded]). */
@Composable
private fun HitPage(
    content: HitDetailContent,
    width: Dp,
    onAction: (HitDetailAction) -> Unit,
    loaded: @Composable (HitDetailContent.Loaded) -> Unit,
) {
    when (content) {
        HitDetailContent.Loading -> HitCardSkeleton(width)
        is HitDetailContent.Error -> Box(Modifier.size(width, width / VIDEO_ASPECT)) {
            HbErrorState(content.error, onRetry = { onAction(HitDetailAction.Retry) })
        }
        is HitDetailContent.Loaded -> loaded(content)
    }
}

/**
 * Una vecina: la tarjeta de su Hit sin vídeo (el fondo y sus datos encima; el vídeo no se descarga hasta que es la
 * visible) y, cargando o con error, la tarjeta vacía, para que se note que hay página. Sin toques, lectura ni marcas del
 * tutorial (el carrusel sigue deslizando por encima).
 */
@Composable
private fun NeighborPage(content: HitDetailContent, width: Dp) {
    CompositionLocalProvider(LocalHbCoachMarkTargets provides null) {
        Box(Modifier.clearAndSetSemantics {}) {
            when (content) {
                is HitDetailContent.Loaded -> HitCard(
                    hit = content.hit,
                    levelRange = content.levelRange,
                    video = null,
                    onCheckWeight = {},
                    onShare = {},
                    onReport = {},
                    width = width,
                )
                else -> HitCardEmpty(width = width)
            }
            // Encima de todo: los toques no llegan a la tarjeta (deslizar sí, lo atiende el carrusel).
            Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { } })
        }
    }
}

/**
 * Barra de Ver Hit (RNK-07.1, 52 de alto): atrás (centro a 28 del borde), avatar de 40 sin anillo a 56, nombre
 * (Title/M) y, 4 más abajo, «{n} Hits subidos» (Label/S, `content/secondary`; la spec dice Label/M, el .fig Label/S/Medium) y «Ver perfil» (Button S Tertiary) a 16 del borde
 * derecho; el nombre en una línea («…» si no cabe). Con letra muy grande (más del 130 %, F15.38) nada se corta: el
 * nombre y «{n} Hits subidos» parten, y si no caben al lado de «Ver perfil» sin partir palabras, «Ver perfil» (y el ⋯)
 * bajan a una segunda fila a la derecha; la barra crece en alto. Sin [user] (cargando, error) solo la flecha. Con [onOpenOptions] (tu Hit publicado) el ⋯ del DS (Icon
 * Button, `more_vert` como el perfil) tras «Ver perfil», con su zona de 48 a 4 del borde: abre «Menú · Hit» bajo él
 * (le da sus límites en la ventana).
 */
@Composable
private fun HitDetailTopBar(
    user: HitUser?,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenOptions: ((IntRect?) -> Unit)?,
) {
    var optionsBounds by remember { mutableStateOf<IntRect?>(null) }
    // Con letra muy grande la línea de la etiqueta pasa del alto fijo del Button S: el botón crece (maxLines > 1) en vez
    // de recortarla (F15.38); si cabe, el S de siempre.
    val measurer = rememberTextMeasurer()
    val viewProfileLabel = stringResource(R.string.hit_detail_view_profile)
    val labelStyle = HbTheme.type.labelMBold.style
    val density = LocalDensity.current
    val viewProfileLines = remember(viewProfileLabel, labelStyle, density) {
        val line = measurer.measure(viewProfileLabel, labelStyle, maxLines = 1).size.height
        if (line > with(density) { HbButtonSize.S.height.roundToPx() }) 2 else 1
    }
    // Letra muy grande (más del 130 %): nada se corta y la barra crece; si no, la barra de 52 del Figma con el nombre en
    // una línea («…» si no cabe), como siempre.
    val largeFont = density.fontScale > LARGE_FONT_SCALE
    Layout(
        content = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.padding(start = HbSpacing.xs2).size(TOUCH_SIZE), contentAlignment = Alignment.Center) {
                    HbIconButton(
                        icon = painterResource(HbIcons.ArrowBack),
                        contentDescription = stringResource(R.string.ds_header_back),
                        onClick = onBack,
                        modifier = Modifier.testTag("hit_back"),
                    )
                }
                if (user == null) return@Row
                HbAvatar(
                    username = user.ref.username,
                    photoUrl = user.ref.profilePic,
                    size = HbAvatarSize.M,
                    modifier = Modifier.padding(start = HbSpacing.xs2),
                )
                Column(
                    Modifier.weight(1f).padding(start = HbSpacing.xs, end = HbSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(HbSpacing.xs2),
                ) {
                    HbText(
                        user.ref.username,
                        HbTheme.type.titleM,
                        modifier = Modifier.semantics { heading() },
                        maxLines = if (largeFont) Int.MAX_VALUE else 1,
                        overflow = if (largeFont) TextOverflow.Clip else TextOverflow.Ellipsis,
                    )
                    HbText(
                        pluralStringResource(
                            R.plurals.hit_detail_hits_uploaded,
                            user.hitsCount,
                            formatCount(user.hitsCount, hbResourceLocale()),
                        ),
                        HbTheme.type.labelS,
                        color = HbTheme.colors.contentSecondary,
                        maxLines = if (largeFont) Int.MAX_VALUE else 1,
                    )
                }
            }
            if (user != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HbButton(
                        text = viewProfileLabel,
                        onClick = onOpenProfile,
                        type = HbButtonType.Tertiary,
                        size = HbButtonSize.S,
                        maxLines = viewProfileLines,
                        modifier = Modifier.testTag("hit_view_profile"),
                    )
                    if (onOpenOptions != null) {
                        Box(
                            Modifier
                                .size(TOUCH_SIZE)
                                .onGloballyPositioned { optionsBounds = it.boundsInWindow().roundToIntRect() },
                            contentAlignment = Alignment.Center,
                        ) {
                            HbIconButton(
                                icon = painterResource(HbIcons.MoreVert),
                                contentDescription = stringResource(R.string.hit_own_menu_title),
                                onClick = { onOpenOptions(optionsBounds) },
                                modifier = Modifier.testTag(OWN_HIT_MENU_TAG),
                            )
                        }
                    }
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .then(if (largeFont) Modifier.heightIn(min = TOP_BAR_HEIGHT) else Modifier.height(TOP_BAR_HEIGHT))
            .padding(end = if (onOpenOptions != null && user != null) HbSpacing.xs2 else HbSpacing.md),
        measurePolicy = remember(largeFont) { TopBarMeasurePolicy(largeFont) },
    )
}

/**
 * La barra de Ver Hit en dos piezas: [lead] (atrás, avatar, nombre y «{n} Hits subidos», que se queda con lo que sobra) y
 * la de la derecha («Ver perfil» y el ⋯), centradas en vertical. Con [largeFont], si el nombre y «{n} Hits subidos» no
 * caben al lado de «Ver perfil» sin partir palabras, la de la derecha baja a una segunda fila, a la derecha (F15.38).
 */
private class TopBarMeasurePolicy(private val largeFont: Boolean) : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val lead = measurables[0]
        val trail = measurables.getOrNull(1)
        val width = if (constraints.hasBoundedWidth) {
            constraints.maxWidth
        } else {
            maxIntrinsicWidth(measurables, constraints.maxHeight).coerceAtLeast(constraints.minWidth)
        }
        if (trail == null || oneRow(lead, trail, width)) {
            val trailPlaceable = trail?.measure(
                Constraints(maxWidth = width, minHeight = constraints.minHeight, maxHeight = constraints.maxHeight),
            )
            val leadPlaceable = lead.measure(
                Constraints(
                    minWidth = (width - (trailPlaceable?.width ?: 0)).coerceAtLeast(0),
                    maxWidth = (width - (trailPlaceable?.width ?: 0)).coerceAtLeast(0),
                    minHeight = constraints.minHeight,
                    maxHeight = constraints.maxHeight,
                ),
            )
            val height = maxOf(leadPlaceable.height, trailPlaceable?.height ?: 0)
                .coerceIn(constraints.minHeight, constraints.maxHeight)
            return layout(width, height) {
                leadPlaceable.placeRelative(0, Alignment.CenterVertically.align(leadPlaceable.height, height))
                trailPlaceable?.let { it.placeRelative(width - it.width, Alignment.CenterVertically.align(it.height, height)) }
            }
        }
        val leadPlaceable = lead.measure(
            Constraints(minWidth = width, maxWidth = width, minHeight = constraints.minHeight, maxHeight = constraints.maxHeight),
        )
        val trailPlaceable = trail.measure(Constraints(maxWidth = width))
        return layout(width, leadPlaceable.height + trailPlaceable.height) {
            leadPlaceable.placeRelative(0, 0)
            trailPlaceable.placeRelative(width - trailPlaceable.width, leadPlaceable.height)
        }
    }

    /** En una fila: siempre con la letra normal; con letra muy grande, si el texto cabe sin partir palabras. */
    private fun oneRow(lead: IntrinsicMeasurable, trail: IntrinsicMeasurable, width: Int): Boolean =
        !largeFont || lead.minIntrinsicWidth(Constraints.Infinity) + trail.maxIntrinsicWidth(Constraints.Infinity) <= width

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val widths = measurables.map { it.minIntrinsicWidth(height) }
        return if (largeFont) widths.max() else widths.sum()
    }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables.sumOf { it.maxIntrinsicWidth(height) }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        intrinsicHeight(measurables, width) { minIntrinsicHeight(it) }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        intrinsicHeight(measurables, width) { maxIntrinsicHeight(it) }

    private fun intrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int, height: IntrinsicMeasurable.(Int) -> Int): Int {
        val lead = measurables[0]
        val trail = measurables.getOrNull(1) ?: return lead.height(width)
        if (width == Constraints.Infinity) return maxOf(lead.height(width), trail.height(width))
        val trailWidth = trail.maxIntrinsicWidth(Constraints.Infinity).coerceAtMost(width)
        return if (oneRow(lead, trail, width)) {
            maxOf(lead.height((width - trailWidth).coerceAtLeast(0)), trail.height(trailWidth))
        } else {
            lead.height(width) + trail.height(trailWidth)
        }
    }
}

/** Escala de letra del sistema a partir de la cual la barra deja de ser la de 52 y crece para no cortar (F15.38). */
private const val LARGE_FONT_SCALE = 1.3f

/** Cargando (sin dibujo, B6): el contorno de la tarjeta del Hit en Skeleton, con su brillo. */
@Composable
private fun HitCardSkeleton(width: Dp) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.hbShimmer(), verticalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
            HbSkeletonBlock(width, width / VIDEO_ASPECT, shape = RoundedCornerShape(HbRadius.md))
            Spacer(Modifier.height(HbSpacing.xs))
            HbSkeletonBlock(width / 2, SKELETON_LINE)
            HbSkeletonBlock(width, SKELETON_FIGURE)
        }
    }
}

/** Vecinas del carrusel (Flujo 07, medido: 33 más bajas por arriba y por abajo, 602 de 668, y el texto al 60 %). */
private const val NEIGHBOR_SCALE = 0.9f
private const val NEIGHBOR_ALPHA = 0.6f

/** Máximo de pasos del Page Indicator del DS; con más (no ocurre: 7 ejercicios), sin indicador. */
private const val MAX_INDICATOR_PAGES = 13

/** Barra superior (Flujo 07 Android: 52, de y 40 a 92) y zona táctil del botón de atrás. */
private val TOP_BAR_HEIGHT = 52.dp
private val TOUCH_SIZE = 48.dp
private val SKELETON_LINE = 16.dp
private val SKELETON_FIGURE = 40.dp
