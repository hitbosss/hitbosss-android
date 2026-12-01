package com.hitbosss.presentation.feature.profile

import android.content.Intent
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import com.hitbosss.R
import com.hitbosss.core.format.symbol
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.HeightUnit
import com.hitbosss.domain.model.SocialNetwork
import com.hitbosss.domain.model.Tutorial
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbEmptyAction
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbErrorState
import com.hitbosss.presentation.designsystem.components.HbGhostContent
import com.hitbosss.presentation.designsystem.components.HbPhotoViewerOrigin
import com.hitbosss.presentation.designsystem.components.HbProfilePhotoViewer
import com.hitbosss.presentation.designsystem.components.HbPullToRefreshBox
import com.hitbosss.presentation.designsystem.components.HbSegmentedControl
import com.hitbosss.presentation.designsystem.components.HbSegmentedType
import com.hitbosss.presentation.designsystem.components.HbSkeleton
import com.hitbosss.presentation.designsystem.components.HbSkeletonType
import com.hitbosss.presentation.designsystem.components.HbSocialNetwork
import com.hitbosss.presentation.designsystem.components.HbStatsCard
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.hbCoachMarkTarget
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.hit.OwnHitAction
import com.hitbosss.presentation.feature.hit.OwnHitActionsHost
import com.hitbosss.presentation.feature.hit.OwnHitActionsViewModel
import com.hitbosss.presentation.feature.hit.toOwnHitTarget
import com.hitbosss.presentation.feature.link.LinkTarget
import com.hitbosss.presentation.feature.link.LinkUnavailableScreen
import com.hitbosss.presentation.feature.tutorial.TutorialOverlay
import com.hitbosss.presentation.feature.tutorial.TutorialStep
import com.hitbosss.presentation.feature.tutorial.TutorialTarget
import com.hitbosss.presentation.feature.tutorial.TutorialUiState
import com.hitbosss.presentation.feature.tutorial.TutorialViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/**
 * Conecta [ProfileViewModel] con [ProfileScreen]: la navegación de la cabecera va a los callbacks del grafo, abrir una
 * red va al navegador y los fallos de un refresco o de la denuncia salen en el Toast de error del DS. Al volver a verse,
 * recarga si los datos son viejos. En la mía, mantener pulsada una miniatura abre «Menú · Hit»
 * ([OwnHitActionsViewModel]; «Editar inicio» → [onEditHitStart]) y el icono Compartir abre la hoja del cromo
 * ([ProfileCardHost], PRF-03). Perfil de otro: «Denuncia enviada» (PRF-09.3), compartir el enlace con la hoja del
 * sistema (`ACTION_SEND`) y copiarlo con háptica de éxito y el Toast «Enlace copiado» (PRF-09.4; en Android 13+ ya
 * avisa el sistema al copiar, así que el Toast solo sale hasta Android 12, Q20).
 */
@Composable
fun ProfileRoute(
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    onOpenHit: (Int) -> Unit,
    onEditHitStart: (Int) -> Unit,
    onGoToRanking: () -> Unit = onBack,
    onTabBarHidden: (Boolean) -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel(),
    ownHitActions: OwnHitActionsViewModel = hiltViewModel(),
    profileCard: ProfileCardViewModel = hiltViewModel(),
    tutorial: TutorialViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val errors = rememberHbErrorToasts()
    val toasts = LocalHbToastHostState.current
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    val sentMessage = stringResource(R.string.report_sent)
    val copiedMessage = stringResource(R.string.profile_share_copied)
    val shareText = stringResource(R.string.profile_share_text)
    val chooserTitle = stringResource(R.string.profile_share_chooser_title)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ProfileEvent.ShowError -> scope.launch { errors.show(event.error) }
                ProfileEvent.ReportSent -> scope.launch { toasts.showHbToast(HbToastType.Success, sentMessage) }
                is ProfileEvent.ShareLink -> {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText.format(event.username, event.url))
                        putExtra(Intent.EXTRA_TITLE, chooserTitle.format(event.username))
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, chooserTitle.format(event.username))) }
                }
                is ProfileEvent.CopyLink -> {
                    clipboard.setText(AnnotatedString(event.url))
                    view.performHapticFeedback(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
                        else HapticFeedbackConstants.CONTEXT_CLICK,
                    )
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        scope.launch { toasts.showHbToast(HbToastType.Success, copiedMessage) }
                    }
                }
            }
        }
    }
    LaunchedEffect(viewModel) { viewModel.onAction(ProfileAction.Appear) }
    // «Enlace no disponible» (F15.7) a pantalla entera: el shell quita la barra de pestañas mientras se ve (y, abierta por
    // un enlace, mientras carga).
    val tabBarHidden by viewModel.tabBarHidden.collectAsStateWithLifecycle()
    val currentOnTabBarHidden by rememberUpdatedState(onTabBarHidden)
    LaunchedEffect(tabBarHidden) { currentOnTabBarHidden(tabBarHidden) }
    val edit by rememberUpdatedState(onEditProfile)
    val settings by rememberUpdatedState(onOpenSettings)
    val back by rememberUpdatedState(onBack)
    val goToRanking by rememberUpdatedState(onGoToRanking)
    val openHit by rememberUpdatedState(onOpenHit)
    val tour by tutorial.state.collectAsStateWithLifecycle()
    val ownHitMenu by ownHitActions.state.collectAsStateWithLifecycle()
    val card by profileCard.state.collectAsStateWithLifecycle()
    ProfileTutorialEffects(state, tour, ownHitMenu.menu == null, card.isOpen, tutorial, profileCard)
    ProfileScreen(state = state, tutorialShowing = tour != null, onAction = { action ->
        when (action) {
            // El icono Compartir de tu ficha: la hoja del cromo (PRF-03.1), con la ficha cargada.
            ProfileAction.Share -> {
                val user = (state.content as? ProfileContent.Loaded)?.data?.user
                if (state.isOwn && user != null) {
                    profileCard.onAction(ProfileCardAction.Open(user.ref.username, user.ref.id))
                }
            }
            ProfileAction.EditProfile -> edit()
            ProfileAction.OpenSettings -> settings()
            ProfileAction.Back -> back()
            ProfileAction.GoToRanking -> goToRanking()
            is ProfileAction.OpenHit -> openHit(action.hitId)
            is ProfileAction.OpenHitOptions ->
                if (state.isOwn) ownHitActions.onAction(OwnHitAction.OpenMenu(action.hit.toOwnHitTarget(), action.anchor))
            // Un enlace mal formado o sin navegador no tumba la app.
            is ProfileAction.OpenSocial -> runCatching { uriHandler.openUri(action.url) }
            else -> viewModel.onAction(action)
        }
    })
    // «Menú · Hit» de tus Hits: la ficha se recarga sola tras cada acción (RefreshCoordinator).
    OwnHitActionsHost(ownHitActions, onEditStart = onEditHitStart)
    // Compartir tu perfil con el cromo (PRF-03): con los datos de la ficha que se ve.
    val loaded = (state.content as? ProfileContent.Loaded)?.data?.takeIf { state.isOwn }
    ProfileCardHost(
        profileCard,
        loaded?.let { profileCardContent(it.user, it.totals) },
        // TUT-02.4: el velo es el del tutorial (el de la hoja apagaría el icono Compartir resaltado).
        scrim = (tour?.current as? TutorialStep.CoachMark)?.showsProfileCard != true,
    )
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    TutorialOverlay(
        state = tour,
        visible = lifecycle.isAtLeast(Lifecycle.State.RESUMED),
        onNext = tutorial::next,
        onSkip = tutorial::skip,
    )
}

/**
 * TUT-02 (login.md TUT): sale la primera vez que se ve tu ficha cargada en Resumen, sin hojas abiertas; el paso de
 * «Comparte tu perfil» abre la hoja del cromo (propuesta de la spec) y, al terminar o saltar el recorrido, la cierra.
 */
@Composable
private fun ProfileTutorialEffects(
    state: ProfileUiState,
    tour: TutorialUiState?,
    noMenu: Boolean,
    cardOpen: Boolean,
    tutorial: TutorialViewModel,
    profileCard: ProfileCardViewModel,
) {
    val loaded = (state.content as? ProfileContent.Loaded)?.data
    val ready = state.isOwn && loaded != null && state.tab == ProfileTab.Summary && state.sheet == null &&
        !state.photoOpen && noMenu && !cardOpen
    LaunchedEffect(ready) { if (ready) tutorial.start(Tutorial.Profile) }
    val showsCard = (tour?.current as? TutorialStep.CoachMark)?.showsProfileCard == true
    // Sin `rememberSaveable`: la hoja no sobrevive a la muerte del proceso, así que si el paso se restaura se reabre.
    var openedCard by remember { mutableStateOf(false) }
    val username = loaded?.user?.ref?.username
    val userId = loaded?.user?.ref?.id
    LaunchedEffect(showsCard, username, userId, cardOpen) {
        if (showsCard && username != null && userId != null && !cardOpen) {
            openedCard = true
            profileCard.onAction(ProfileCardAction.Open(username, userId))
        } else if (!showsCard && openedCard) {
            openedCard = false
            profileCard.onAction(ProfileCardAction.Close)
        }
    }
}

/**
 * Mi ficha (profile.md PRF-01.1, PRF-01.2; PRF-04.1 = su engranaje), pasiva. Cabecera oscura ([HbProfileHeader]) a
 * sangre bajo la barra de estado, pestañas Resumen · Hits · Progreso (Segmented Control Underline, C2) y el Resumen:
 * «Estadísticas» con el segmentado «KG | HP» y la Ficha de estadísticas (C3, sin StreetHIT ni Ranking global: B3, B4) y,
 * en la mía, «Mejores marcas» ([HbBestMarksTable], C4). Todo en un scroll con «tirar para recargar»; la cabecera se va
 * con el contenido (Q7, no dibujado) y, cuando deja de cubrir la barra de estado, esta toma el fondo de la pantalla.
 *
 * Estados sin dibujo (B6, Q6): cargando = cabecera y ficha en Skeleton; error sin datos = la fila superior de la cabecera
 * (Ajustes sigue a mano), las pestañas y el Empty State de error con «Reintentar» (como PRF-06.4); sin marcas = la ficha a
 * cero, «—» en el ejercicio estrella y la tabla con guiones (como el cromo «Sin Hits», PRF-03.7).
 *
 * Pestañas Hits (PRF-01.3–01.9, [hitsTab] y la hoja [ProfileFilterSheet]) y Progreso (PRF-02.1, [progressTab]) en la
 * misma lista; al acercarse al final de la lista de Hits se pide la página siguiente de Superados.
 *
 * Perfil de otro (PRF-06.1 sin cara a cara, B4; 06.3, 06.4, 07.1): cabecera con volver, la etiqueta del origen (Q22) y
 * los tres puntos (Opciones, PRF-09.1, y sus hojas: [ProfileOtherSheets]); tocar la foto abre el visor (PRF-08.1, el
 * del DS con Origen = Perfil; también en la mía, Q27). Resumen sin «Mejores marcas» y, sin marcas, «Todavía sin Hits»
 * (06.3). Error sin datos: la cabecera con lo que trajo el origen (usuario, foto, país; «—» en las cifras, H13) y
 * «No se ha podido cargar» con «Reintentar» (06.4). `USER_NOT_FOUND`: solo volver y el Empty State «Este perfil ya no
 * existe» (no dibujado, Q30).
 *
 * Abierta por un enlace ([ProfileUiState.linkProblem], Perfil · Flujo 04): «Perfil no disponible» (04.2) o «Sin
 * conexión» (04.7) a pantalla entera ([LinkUnavailableScreen]); su flecha atrás y «Ir al ranking» llevan al ranking.
 */
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onAction: (ProfileAction) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    tutorialShowing: Boolean = false,
) {
    // TUT-02 enseña la ficha de arriba: la lista vuelve arriba al empezar.
    LaunchedEffect(tutorialShowing) { if (tutorialShowing) listState.scrollToItem(0) }
    val actions = if (state.isOwn) {
        HbProfileHeaderActions.Own(
            onShare = { onAction(ProfileAction.Share) },
            onEdit = { onAction(ProfileAction.EditProfile) },
            onSettings = { onAction(ProfileAction.OpenSettings) },
            onBack = if (state.stacked) ({ onAction(ProfileAction.Back) }) else null,
        )
    } else {
        HbProfileHeaderActions.Other(
            onBack = { onAction(ProfileAction.Back) },
            origin = state.origin?.let { stringResource(it.label()) },
            onMore = if (state.canOpenOptions) ({ onAction(ProfileAction.OpenOptions) }) else null,
        )
    }
    state.linkProblem?.let { problem ->
        LinkUnavailableScreen(
            target = LinkTarget.Profile,
            problem = problem,
            onGoToRanking = { onAction(ProfileAction.GoToRanking) },
            onRetry = { onAction(ProfileAction.Retry) },
            modifier = modifier,
        )
        return
    }
    val openPhoto = if (state.photoUrl != null) ({ onAction(ProfileAction.OpenPhoto) }) else null
    Box(modifier.fillMaxSize().background(HbTheme.colors.bgCanvas)) {
        when (val content = state.content) {
            is ProfileContent.Loaded -> LoadedProfile(state, content.data, actions, onAction, listState, openPhoto)
            ProfileContent.Loading -> {
                HbSystemBars(style = HbStatusBarStyle.Light)
                Column(Modifier.fillMaxSize()) {
                    HbProfileHeader(actions, HbProfileHeaderContent.Loading)
                    ProfileTabs(state.tab, onAction)
                    SummarySkeleton()
                }
            }
            is ProfileContent.Error -> {
                HbSystemBars(style = HbStatusBarStyle.Light)
                Column(Modifier.fillMaxSize()) {
                    val preview = state.preview?.takeIf { !state.isOwn && it.username.isNotBlank() }
                    HbProfileHeader(
                        actions = actions,
                        content = preview?.let { previewHeaderContent(it) } ?: HbProfileHeaderContent.None,
                        onOpenPhoto = openPhoto,
                    )
                    ProfileTabs(state.tab, onAction)
                    if (state.isOwn || content.error.offline) {
                        HbErrorState(
                            error = content.error,
                            onRetry = { onAction(ProfileAction.Retry) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        OtherProfileError(onRetry = { onAction(ProfileAction.Retry) }, modifier = Modifier.weight(1f))
                    }
                }
            }
            ProfileContent.NotFound -> {
                HbSystemBars(style = HbStatusBarStyle.Light)
                Column(Modifier.fillMaxSize()) {
                    HbProfileHeader(actions, HbProfileHeaderContent.None)
                    NotFoundState(Modifier.weight(1f))
                }
            }
        }
    }
    ProfileOtherSheets(state, onAction)
    val photo = state.photoUrl
    if (state.photoOpen && photo != null) {
        HbProfilePhotoViewer(
            photoUrl = photo,
            origin = HbPhotoViewerOrigin.Profile,
            onClose = { onAction(ProfileAction.ClosePhoto) },
            username = state.shownUser?.username,
        )
    }
}

/** Nombre de la pantalla de origen junto a la flecha (Q22). */
private fun ProfileOrigin.label(): Int = when (this) {
    ProfileOrigin.Ranking -> R.string.profile_origin_ranking
    ProfileOrigin.Hit -> R.string.profile_origin_hit
}

/**
 * PRF-06.4: Empty State de error con los textos de la ficha ajena y «Reintentar», centrado en el hueco bajo las pestañas
 * (con desplazamiento si no cabe). Sin conexión va el del DS.
 */
@Composable
private fun OtherProfileError(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    CenteredMessage(modifier) {
        HbEmptyState(
            type = HbEmptyStateType.Error,
            title = stringResource(R.string.profile_other_error_title),
            message = stringResource(R.string.profile_other_error_message),
            modifier = Modifier.fillMaxWidth(),
            primaryAction = HbEmptyAction(stringResource(R.string.ds_empty_retry), onRetry),
        )
    }
}

/** `USER_NOT_FOUND` (no dibujado, Q30): Empty State · Fantasma (Fotos) «Este perfil ya no existe», sin botón. */
@Composable
private fun NotFoundState(modifier: Modifier = Modifier) {
    CenteredMessage(modifier) {
        HbEmptyState(
            type = HbEmptyStateType.Empty,
            title = stringResource(R.string.profile_not_found_title),
            message = stringResource(R.string.profile_not_found_message),
            ghost = HbGhostContent.Photos,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Centra [content] en el hueco que le den, a 16 de los lados y con desplazamiento si no cabe (como [HbErrorState]). */
@Composable
private fun CenteredMessage(modifier: Modifier, content: @Composable () -> Unit) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = HbSpacing.md),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { content() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoadedProfile(
    state: ProfileUiState,
    data: ProfileData,
    actions: HbProfileHeaderActions,
    onAction: (ProfileAction) -> Unit,
    listState: LazyListState,
    onOpenPhoto: (() -> Unit)?,
) {
    val statusBarHeight = WindowInsets.statusBars.getTop(LocalDensity.current)
    var headerHeight by remember { mutableIntStateOf(0) }
    val headerUnderStatusBar by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < headerHeight - statusBarHeight
        }
    }
    HbSystemBars(style = if (headerUnderStatusBar) HbStatusBarStyle.Light else HbStatusBarStyle.Default)
    val header = headerContent(data.user)
    var tabsHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    // Hueco bajo las pestañas con la cabecera arriba del todo: ahí se centran los vacíos y errores de Hits y Progreso.
    // derivedStateOf: el alto del viewport no cambia al desplazar, así que el scroll no recompone la ficha.
    val viewportHeight by remember { derivedStateOf { listState.layoutInfo.viewportSize.height } }
    val emptyMinHeight = with(density) { (viewportHeight - headerHeight - tabsHeight).coerceAtLeast(0).toDp() }
    val currentOnAction by rememberUpdatedState(onAction)
    // Solo se pagina Superados cuando se ve (no con el chip «En ranking», A21). Al llegar al final se pide la página
    // siguiente: si el usuario estaba desplazando la lista, como reintento ([ProfileAction.RetryMoreHits]); si no (la
    // lista cambió sola), como petición automática, que el ViewModel no repite si esa página ya falló. Con el `offset`
    // en la clave, al llegar una página y seguir al final se pide la siguiente.
    val hitsData = (state.hits as? HitsContent.Loaded)?.data
    val pagingHits = state.tab == ProfileTab.Hits && state.hitsChip != HitsChip.Ranked && hitsData?.canLoadMore == true
    val loadingMore by rememberUpdatedState(hitsData?.loadingMore == true)
    LaunchedEffect(listState, pagingHits, hitsData?.beatenNextOffset) {
        if (!pagingHits) return@LaunchedEffect
        // Un fotograma antes de mirar: al llegar los datos, `layoutInfo` aún es el de antes (p. ej. el Skeleton, con su
        // final a la vista) y se pediría una página sin estar al final.
        withFrameNanos { }
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            last >= info.totalItemsCount - LOAD_MORE_THRESHOLD
        }
            .distinctUntilChanged()
            .filter { it && !loadingMore }
            .collect {
                currentOnAction(if (listState.isScrollInProgress) ProfileAction.RetryMoreHits else ProfileAction.LoadMoreHits)
            }
    }
    HbPullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = { onAction(ProfileAction.Refresh) },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(Modifier.fillMaxSize(), state = listState) {
            item(key = "header") {
                HbProfileHeader(
                    actions = actions,
                    content = header,
                    modifier = Modifier.onSizeChanged { headerHeight = it.height },
                    onOpenSocial = { onAction(ProfileAction.OpenSocial(it)) },
                    onOpenPhoto = onOpenPhoto,
                )
            }
            item(key = "tabs") {
                ProfileTabs(state.tab, onAction, Modifier.onSizeChanged { tabsHeight = it.height })
            }
            when (state.tab) {
                ProfileTab.Summary -> if (!state.isOwn && data.user.bests.isEmpty()) {
                    // PRF-06.3: en lugar del Resumen, «Todavía sin Hits».
                    item(key = "summaryEmpty") {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = emptyMinHeight)
                                .padding(horizontal = HbSpacing.screenHorizontal),
                            contentAlignment = Alignment.Center,
                        ) { NoHitsState(state, HbGhostContent.Photos) }
                    }
                } else {
                    summary(data, state.statsMode, state.isOwn, onAction)
                }
                ProfileTab.Hits -> hitsTab(state, onAction, emptyMinHeight)
                ProfileTab.Progress -> progressTab(state, onAction, emptyMinHeight)
            }
        }
    }
    ProfileFilterSheet(state, onAction)
    if (!headerUnderStatusBar) {
        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(HbTheme.colors.bgCanvas),
        )
    }
}

/**
 * Pestañas Resumen · Hits · Progreso (C2): Segmented Control Underline (la ficha manda: 45 de alto) sobre `bg/surface`,
 * con las opciones a 8 de los bordes y el divisor a todo el ancho (marco PRF-01.1, «Pestañas»).
 */
@Composable
private fun ProfileTabs(selected: ProfileTab, onAction: (ProfileAction) -> Unit, modifier: Modifier = Modifier) {
    HbSegmentedControl(
        modifier = modifier.background(HbTheme.colors.bgSurface),
        itemsPadding = HbSpacing.xs,
        items = listOf(
            stringResource(R.string.profile_tab_summary),
            stringResource(R.string.profile_tab_hits),
            stringResource(R.string.profile_tab_progress),
        ),
        selectedIndex = selected.ordinal,
        onSelect = { onAction(ProfileAction.SelectTab(ProfileTab.entries[it])) },
        type = HbSegmentedType.Underline,
    )
}

/**
 * Resumen: 24 bajo las pestañas, «Estadísticas» con el segmentado de 112 × 40, 16, la ficha; en la mía, 20, «Mejores
 * marcas» y la tabla; 32 al final (medidas del marco PRF-01.1).
 */
private fun androidx.compose.foundation.lazy.LazyListScope.summary(
    data: ProfileData,
    mode: ProfileStatsMode,
    isOwn: Boolean,
    onAction: (ProfileAction) -> Unit,
) {
    item(key = "stats") {
        val locale = hbResourceLocale()
        val hp = stringResource(R.string.profile_unit_hp)
        val stats = data.totals.toStatsUi(mode, locale, hp)
        Column(Modifier.padding(horizontal = HbSpacing.screenHorizontal)) {
            Spacer(Modifier.height(HbSpacing.xl))
            ProfileSectionTitle(stringResource(R.string.profile_stats_title)) {
                HbSegmentedControl(
                    items = listOf(data.totals.weight.unit.symbol, hp),
                    selectedIndex = mode.ordinal,
                    onSelect = { onAction(ProfileAction.SelectStatsMode(ProfileStatsMode.entries[it])) },
                    modifier = Modifier.width(STATS_SEGMENT_WIDTH),
                )
            }
            Spacer(Modifier.height(HbSpacing.md))
            val noValue = stringResource(R.string.profile_no_value)
            HbStatsCard(
                unit = stats.unit,
                total = stats.total,
                exercisesCount = stats.exercisesCount,
                shares = stats.shares,
                starExerciseName = stats.starExercise?.let { stringResource(it.exerciseName()) } ?: noValue,
                starExerciseValue = stats.starValue ?: noValue,
                totalModifier = if (isOwn) Modifier.hbCoachMarkTarget(TutorialTarget.ProfileTotal) else Modifier,
                starModifier = if (isOwn) Modifier.hbCoachMarkTarget(TutorialTarget.ProfileStar) else Modifier,
            )
        }
    }
    if (isOwn) {
        item(key = "bestMarks") {
            val locale = hbResourceLocale()
            Column(Modifier.padding(horizontal = HbSpacing.screenHorizontal)) {
                Spacer(Modifier.height(HbSpacing.lg))
                ProfileSectionTitle(stringResource(R.string.profile_best_marks_title))
                HbBestMarksTable(
                    weightHeader = data.totals.weight.unit.symbol,
                    hitPointsHeader = stringResource(R.string.profile_unit_hp),
                    exerciseHeader = stringResource(R.string.profile_best_marks_exercise),
                    rankHeader = stringResource(R.string.profile_best_marks_rank),
                    rows = bestMarkRows(data, locale).map { it.resolve(data) },
                )
            }
        }
    }
    item(key = "bottom") { Spacer(Modifier.height(HbSpacing.xl2)) }
}

/** Textos de una fila de la tabla: nombre, cifras con «—» y «#n», y lo que lee TalkBack. */
@Composable
private fun BestMarkRowUi.resolve(data: ProfileData): HbBestMarksRow {
    val noValue = stringResource(R.string.profile_no_value)
    val name = stringResource(exercise?.exerciseName() ?: sport.disciplineName())
    val unit = data.totals.weight.unit.symbol
    val hp = stringResource(R.string.profile_unit_hp)
    val noMark = stringResource(R.string.profile_best_marks_no_mark_spoken)
    val spokenWeight = weight?.let { "$it $unit" } ?: noMark
    val spokenHitPoints = hitPoints?.let { "$it $hp" } ?: noMark
    val spokenPosition = position?.let { stringResource(R.string.profile_best_marks_position_spoken, it) } ?: noMark
    return HbBestMarksRow(
        name = name,
        weight = weight ?: noValue,
        hitPoints = hitPoints ?: noValue,
        position = position?.let { stringResource(R.string.profile_position, it) } ?: noValue,
        isDiscipline = exercise == null,
        description = stringResource(R.string.profile_best_marks_row_description, name, spokenWeight, spokenHitPoints, spokenPosition),
    )
}

/**
 * Título de sección del Perfil: texto (Label/M/Bold) a la izquierda, línea `border/default` hasta lo que vaya a la
 * derecha (12 a cada lado) y [trailing] opcional; alto mínimo 40 (el del segmentado). No es un Section Header del DS:
 * el Figma lo dibuja sin caja.
 */
@Composable
internal fun ProfileSectionTitle(title: String, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = SECTION_TITLE_HEIGHT),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbText(title, HbTheme.type.labelMBold, Modifier.semantics { heading() }, maxLines = 1)
        Spacer(Modifier.width(HbSpacing.sm))
        HbDivider(Modifier.weight(1f))
        if (trailing != null) {
            Spacer(Modifier.width(HbSpacing.sm))
            trailing()
        }
    }
}

/** Cargando (B6): el título de «Estadísticas» y la ficha en Skeleton (la tarjeta del DS). */
@Composable
private fun SummarySkeleton() {
    Column(Modifier.padding(horizontal = HbSpacing.screenHorizontal)) {
        Spacer(Modifier.height(HbSpacing.xl))
        HbSkeleton(HbSkeletonType.Text)
        Spacer(Modifier.height(HbSpacing.md))
        HbSkeleton(HbSkeletonType.Card)
    }
}

/** Cabecera con lo que trajo el origen (H13): usuario, foto y país; «—» en peso, altura y edad. */
@Composable
private fun previewHeaderContent(user: UserRef): HbProfileHeaderContent.Data {
    val noValue = HbProfileFigure(stringResource(R.string.profile_no_value), null)
    return HbProfileHeaderContent.Data(
        username = user.username,
        photoUrl = user.profilePic,
        countryCode = user.countryCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() },
        gender = null,
        socials = emptyList(),
        weight = noValue,
        height = noValue,
        age = noValue,
    )
}

/** Cabecera con los datos del perfil: «—» donde falta un dato (Q8); «ES · Hombre» solo con lo que haya. */
@Composable
internal fun headerContent(user: UserSummary): HbProfileHeaderContent.Data {
    val locale = hbResourceLocale()
    val noValue = stringResource(R.string.profile_no_value)
    val gender = when (user.gender) {
        Gender.Male -> stringResource(R.string.profile_gender_male)
        Gender.Female -> stringResource(R.string.profile_gender_female)
        null -> null
    }
    val country = user.ref.countryCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
    val height = profileHeightValue(user.height, locale)
    return HbProfileHeaderContent.Data(
        username = user.ref.username,
        photoUrl = user.ref.profilePic,
        countryCode = country,
        gender = gender,
        socials = user.socialNetworks.mapNotNull { it.toHeaderSocial() },
        weight = profileWeightValue(user.weight, locale)
            ?.let { HbProfileFigure(it, user.weight?.unit?.symbol) } ?: HbProfileFigure(noValue, null),
        height = height?.let {
            HbProfileFigure(it, if (user.height?.unit == HeightUnit.Cm) stringResource(R.string.profile_height_meters) else null)
        } ?: HbProfileFigure(noValue, null),
        age = user.age?.let { HbProfileFigure(it.toString(), pluralStringResource(R.plurals.profile_age_years, it)) }
            ?: HbProfileFigure(noValue, null),
    )
}

/** Un botón por red con enlace y nombre conocido, con su logo (Botón red social); las que no son de las 9, fuera. */
@Composable
private fun SocialNetwork.toHeaderSocial(): HbProfileSocial? {
    if (url.isBlank()) return null
    val network = profileSocialNetwork(name) ?: return null
    val label = when (network) {
        HbSocialNetwork.Instagram -> R.string.profile_social_instagram
        HbSocialNetwork.TikTok -> R.string.profile_social_tiktok
        HbSocialNetwork.Facebook -> R.string.profile_social_facebook
        HbSocialNetwork.X -> R.string.profile_social_x
        HbSocialNetwork.YouTube -> R.string.profile_social_youtube
        HbSocialNetwork.Strava -> R.string.profile_social_strava
        HbSocialNetwork.Threads -> R.string.profile_social_threads
        HbSocialNetwork.Snapchat -> R.string.profile_social_snapchat
        HbSocialNetwork.Telegram -> R.string.profile_social_telegram
        HbSocialNetwork.WhatsApp -> return null
    }
    return HbProfileSocial(network, stringResource(label), username.trim().removePrefix("@"), url)
}

/**
 * La red del perfil por su `name` del API (sin distinguir mayúsculas; `twitter` es X). Solo las 9 del API: WhatsApp no
 * es red del perfil (D3) y un nombre desconocido no se pinta (no hay logo).
 */
internal fun profileSocialNetwork(name: String): HbSocialNetwork? = when (name.trim().lowercase()) {
    "instagram" -> HbSocialNetwork.Instagram
    "tiktok" -> HbSocialNetwork.TikTok
    "facebook" -> HbSocialNetwork.Facebook
    "x", "twitter" -> HbSocialNetwork.X
    "youtube" -> HbSocialNetwork.YouTube
    "strava" -> HbSocialNetwork.Strava
    "threads" -> HbSocialNetwork.Threads
    "snapchat" -> HbSocialNetwork.Snapchat
    "telegram" -> HbSocialNetwork.Telegram
    else -> null
}

/** Medidas del marco PRF-01.1. */
private val STATS_SEGMENT_WIDTH = 112.dp
private val SECTION_TITLE_HEIGHT = 40.dp

/** Filas de la lista antes del final a las que se pide la página siguiente de Superados. */
private const val LOAD_MORE_THRESHOLD = 3
