package com.hitbosss.presentation.feature.ranking

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import com.hitbosss.R
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderAction
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbHero
import com.hitbosss.presentation.designsystem.components.HbSearchField
import com.hitbosss.presentation.designsystem.components.HbSkeleton
import com.hitbosss.presentation.designsystem.components.HbSkeletonType
import com.hitbosss.presentation.designsystem.components.hbCoachMarkTarget
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.feature.tutorial.TutorialTarget
import kotlin.math.roundToInt

/**
 * Colapso de la cabecera del Ranking (RNK-05.1): cuánto ha subido el bloque Header Large + hero, de 0 (abierta) a
 * [maxOffset] (el alto del hero: la Large y la Compact miden lo mismo). Sigue al dedo como `exitUntilCollapsed`: al
 * subir la lista, primero se cierra la cabecera y luego se desplaza la lista; al bajar, primero vuelve la lista arriba
 * del todo y luego se abre ([nestedScrollConnection], dentro del pull-to-refresh para que este llegue después).
 *
 * @param collapsed empieza cerrada (capturas y tras girar la pantalla).
 */
@Stable
class RankingHeaderState(collapsed: Boolean = false) {
    private var pendingCollapse = collapsed

    internal var maxOffset by mutableFloatStateOf(0f)
        private set

    internal var offset by mutableFloatStateOf(0f)
        private set

    /** Cerrada del todo: se ve la barra compacta. */
    val isCollapsed: Boolean by derivedStateOf { maxOffset > 0f && offset >= maxOffset }

    internal fun updateMaxOffset(px: Float) {
        maxOffset = px
        offset = if (pendingCollapse) px else offset.coerceAtMost(px)
        pendingCollapse = false
    }

    /** Cierra la cabecera de golpe (lista llevada a tu fila con «Ver», RNK-06.2). */
    fun collapse() {
        if (maxOffset > 0f) offset = maxOffset else pendingCollapse = true
    }

    /** La abre de golpe (ranking nuevo, lista arriba). */
    fun expand() {
        offset = 0f
        pendingCollapse = false
    }

    internal val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
            if (available.y < 0f) Offset(0f, move(available.y)) else Offset.Zero

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
            if (available.y > 0f) Offset(0f, move(available.y)) else Offset.Zero
    }

    /** Mueve la cabecera con el desplazamiento [dy] de la lista (negativo = sube) y devuelve lo que ha consumido. */
    private fun move(dy: Float): Float {
        val old = offset
        offset = (old - dy).coerceIn(0f, maxOffset)
        return old - offset
    }

    companion object {
        val Saver: Saver<RankingHeaderState, Boolean> = Saver(
            save = { it.isCollapsed },
            restore = { RankingHeaderState(collapsed = it) },
        )
    }
}

@Composable
fun rememberRankingHeaderState(collapsed: Boolean = false): RankingHeaderState =
    rememberSaveable(saver = RankingHeaderState.Saver) { RankingHeaderState(collapsed) }

/**
 * Parte de arriba del Ranking: Header Large «Ranking» con la lupa y el carrusel de ejercicios (RNK-01.1, RNK-02), que
 * suben juntos al hacer scroll ([headerState]); cerrada del todo, la barra compacta (Header Compact, RNK-05.1) aparece
 * con un fundido de 150 ms (propuesta de ranking.md) encima de lo que queda y tapa sus toques y su lectura.
 *
 * Con la búsqueda abierta (RNK-05.5) la Compact lleva debajo el Search Field del DS con el foco (en oscuro, como toda
 * la Compact: la ficha manda en el aspecto, A20; el dibujo de la pantalla es otra cápsula) y la lupa la cierra.
 */
@Composable
internal fun RankingTopBar(state: RankingUiState, headerState: RankingHeaderState, onAction: (RankingAction) -> Unit) {
    val search = HbHeaderAction(
        icon = painterResource(HbIcons.Search),
        contentDescription = stringResource(
            if (state.searchOpen) R.string.ranking_search_close else R.string.ranking_search_action,
        ),
        onClick = { onAction(RankingAction.OpenSearch) },
    )
    val collapsed = headerState.isCollapsed
    Box(Modifier.fillMaxWidth().clipToBounds()) {
        Column(
            Modifier
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(maxHeight = Constraints.Infinity))
                    val offset = headerState.offset.roundToInt()
                    layout(placeable.width, (placeable.height - offset).coerceAtLeast(0)) {
                        placeable.placeRelative(0, -offset)
                    }
                }
                .then(if (collapsed) Modifier.clearAndSetSemantics {} else Modifier),
        ) {
            HbHeader(title = stringResource(R.string.ranking_title), type = HbHeaderType.Large, actions = listOf(search))
            Box(Modifier.onSizeChanged { headerState.updateMaxOffset(it.height.toFloat()) }) {
                // Skeleton solo en la primera carga (RNK-01.2): luego el carrusel se queda aunque cambie el ranking.
                if (state.competitorCounts.isEmpty() && state.content == RankingContent.Loading) {
                    HbSkeleton(HbSkeletonType.Hero)
                } else {
                    RankingHeroCarousel(state, onAction)
                }
            }
        }
        AnimatedVisibility(visible = collapsed, enter = fadeIn(tween(FADE_MS)), exit = fadeOut(tween(FADE_MS))) {
            val title = stringResource(heroTitleRes(state.query.sport, state.query.exercise))
            val ranking = stringResource(R.string.ranking_title)
            HbHeader(
                title = title,
                type = HbHeaderType.Compact,
                // Encima del hero que queda debajo: sus toques no pasan (un nodo de entrada basta para pararlos).
                modifier = Modifier.pointerInput(Unit) {}.testTag(RANKING_COMPACT_TAG),
                overline = competitorsText(state.competitors)
                    ?.let { stringResource(R.string.ranking_dot_join, ranking, it) }
                    ?: ranking,
                onTitleClick = { onAction(RankingAction.SeeAllExercises) },
                actions = listOf(search),
                bottomContent = if (state.searchOpen) {
                    { RankingSearchField(state.searchText, onAction) }
                } else {
                    null
                },
            )
        }
    }
}

/**
 * Campo de búsqueda bajo la barra compacta (RNK-05.5): 8 por encima y 32 por debajo (la barra crece hasta ≈196 con la
 * barra de estado, como el Figma), con el foco al abrirse. Solo competidores (H4, B49).
 */
@Composable
private fun RankingSearchField(text: String, onAction: (RankingAction) -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    HbSearchField(
        query = text,
        onQueryChange = { onAction(RankingAction.SearchChanged(it)) },
        placeholder = stringResource(R.string.ranking_search_placeholder),
        modifier = Modifier
            .padding(horizontal = HbSpacing.screenHorizontal)
            .padding(top = HbSpacing.xs, bottom = HbSpacing.xl2)
            .focusRequester(focus)
            .testTag(RANKING_SEARCH_TAG),
    )
}

/** La barra de estado queda sobre el hero (oscuro) cuando la cabecera ha subido más que la Header Large. */
@Composable
internal fun RankingHeaderState.isStatusBarOverHero(): Boolean {
    val threshold = with(LocalDensity.current) { HbHeaderType.Large.height.toPx() }
    val overHero by remember(this, threshold) { derivedStateOf { offset >= threshold } }
    return overHero
}

/**
 * Carrusel de ejercicios (RNK-02): un [HbHero] por página con su indicador (9 páginas, sin StreetHIT: B3). Al
 * asentarse una página nueva se pide su ranking; si el ranking cambia desde fuera («Todos los ejercicios», RNK-03.3),
 * la cabecera salta a su página.
 */
@Composable
private fun RankingHeroCarousel(state: RankingUiState, onAction: (RankingAction) -> Unit) {
    val pages = RankingCarousel.pages
    val target = RankingCarousel.indexOf(state.exercise)
    val pagerState = rememberPagerState(initialPage = target) { pages.size }
    val currentOnAction by rememberUpdatedState(onAction)
    val currentExercise by rememberUpdatedState(state.exercise)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            if (pages[page] != currentExercise) currentOnAction(RankingAction.SelectExercise(pages[page], swiped = true))
        }
    }
    LaunchedEffect(target) {
        if (pagerState.currentPage != target) pagerState.scrollToPage(target)
    }
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.hbCoachMarkTarget(TutorialTarget.RankingHero).testTag(RANKING_CAROUSEL_TAG),
        beyondViewportPageCount = 1,
        key = { "${pages[it].sport.apiName}/${pages[it].exercise.apiName}" },
    ) { page ->
        val exercise = pages[page]
        // Solo la página asentada admite el foco: las vecinas están compuestas fuera de la pantalla y, con teclado, el
        // foco caía en su «Ver todos» (al cerrar la búsqueda), el pager la traía a la vista y se pedía ese ejercicio.
        val focusable = page == pagerState.settledPage
        val count = competitorsText(state.competitorCounts[exercise])
        val subtitle = if (exercise.exercise == ExerciseId.Official && count != null) {
            stringResource(
                R.string.ranking_dot_join,
                count,
                pluralStringResource(R.plurals.ranking_official_lifts, OFFICIAL_LIFTS, OFFICIAL_LIFTS),
            )
        } else {
            count.orEmpty()
        }
        HbHero(
            overline = stringResource(heroOverlineRes(exercise.sport, exercise.exercise)),
            title = stringResource(heroTitleRes(exercise.sport, exercise.exercise)),
            subtitle = subtitle,
            onSeeAll = { onAction(RankingAction.SeeAllExercises) },
            modifier = Modifier.focusProperties { canFocus = focusable },
            photo = exercise.heroPhoto()?.let { painterResource(it) },
            pageCount = pages.size,
            currentPage = page,
        )
    }
}

/** Fundido de la barra compacta (ranking.md RNK-05: «propuesta, fundido de 150 ms»). */
private const val FADE_MS = 150

/** Carrusel y barra compacta (tests de interacción). */
internal const val RANKING_CAROUSEL_TAG = "ranking_carousel"
internal const val RANKING_COMPACT_TAG = "ranking_compact"
internal const val RANKING_SEARCH_TAG = "ranking_search"
