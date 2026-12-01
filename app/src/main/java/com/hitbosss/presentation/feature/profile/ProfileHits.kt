package com.hitbosss.presentation.feature.profile

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.hitbosss.R
import com.hitbosss.core.format.formatCount
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.HitRankStatus
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.presentation.designsystem.components.HbAsyncImage
import com.hitbosss.presentation.designsystem.components.HbBadgeValue
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbChip
import com.hitbosss.presentation.designsystem.components.HbEmptyGhost
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateDefaults
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbGhostContent
import com.hitbosss.presentation.designsystem.components.HbIconButton
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbOptionRow
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbTag
import com.hitbosss.presentation.designsystem.components.HbTagType
import com.hitbosss.presentation.designsystem.components.hbShimmer
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbPalette
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import kotlinx.coroutines.launch

/**
 * Pestaña Hits de la ficha (profile.md PRF-01.3–01.9) dentro de la lista de la ficha:
 * - Cargando: chips y rejilla en Skeleton (B6). Error sin datos: Empty State de error con «Reintentar» (B6).
 * - Usuario nuevo (01.8): Empty State · Fantasma (Fotos) «Aún no tienes Hits», sin chips ni filtro, en el hueco bajo las
 *   pestañas ([emptyMinHeight]).
 * - Con Hits: chips Todos · En ranking · Superados y el botón de filtrar (con Badge de las disciplinas marcadas, 01.7);
 *   las secciones del chip con su título («En ranking · 9 Hits»), su descripción y la rejilla de 3 de [HbHitThumbnail];
 *   al final de Superados, mientras quedan páginas, un pie de alto fijo con el Spinner mientras llega la siguiente.
 *   Disciplina del filtro sin Hits (01.9): Empty State Sin resultados «No tienes Hits de CrossHIT».
 * - Perfil de otro (no dibujado, Q21): la misma rejilla con los textos en tercera persona y, sin Hits, el vacío de
 *   PRF-06.3 («Todavía sin Hits»).
 */
internal fun LazyListScope.hitsTab(
    state: ProfileUiState,
    onAction: (ProfileAction) -> Unit,
    emptyMinHeight: Dp,
) {
    when (val hits = state.hits) {
        null, HitsContent.Loading -> item(key = "hitsLoading") { HitsSkeleton() }
        is HitsContent.Error -> item(key = "hitsError") {
            TabMessage(emptyMinHeight) {
                if (hits.error.offline) {
                    HbEmptyStateDefaults.Offline(onRetry = { onAction(ProfileAction.RetryHits) }, modifier = Modifier.fillMaxWidth())
                } else {
                    HbEmptyStateDefaults.Error(hits.error.message, { onAction(ProfileAction.RetryHits) }, Modifier.fillMaxWidth())
                }
            }
        }
        is HitsContent.Loaded -> loadedHits(state, hits.data, onAction, emptyMinHeight)
    }
}

private fun LazyListScope.loadedHits(
    state: ProfileUiState,
    data: HitsData,
    onAction: (ProfileAction) -> Unit,
    emptyMinHeight: Dp,
) {
    when (val view = state.hitsView) {
        null -> Unit
        HitsView.NewUser -> item(key = "hitsEmpty") {
            TabMessage(emptyMinHeight) { NoHitsState(state, HbGhostContent.Photos) }
        }
        is HitsView.NoResults -> {
            item(key = "hitsChips") { HitsChips(state, onAction) }
            item(key = "hitsNoResults") {
                TabMessage(emptyMinHeight - CHIPS_ROW_HEIGHT - HbSpacing.md - HbSpacing.sm) {
                    val discipline = stringResource(view.sport.disciplineName())
                    HbEmptyState(
                        type = HbEmptyStateType.NoResults,
                        title = stringResource(
                            if (state.isOwn) R.string.profile_hits_no_results_title else R.string.profile_hits_no_results_title_other,
                            discipline,
                        ),
                        message = stringResource(R.string.profile_hits_no_results_message),
                        ghost = HbGhostContent.Photos,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        is HitsView.Sections -> {
            item(key = "hitsChips") { HitsChips(state, onAction) }
            if (view.showRanked) {
                item(key = "rankedTitle") {
                    HitsSectionTitle(
                        title = pluralStringResource(
                            R.plurals.profile_hits_section_ranked,
                            data.rankedCount,
                            formatCount(data.rankedCount, hbResourceLocale()),
                        ),
                        description = stringResource(
                            if (state.isOwn) {
                                R.string.profile_hits_section_ranked_description
                            } else {
                                R.string.profile_hits_section_ranked_description_other
                            },
                        ),
                    )
                }
                hitRows("ranked", data.ranked, state.isOwn, onAction)
            }
            if (view.showBeaten) {
                item(key = "beatenTitle") {
                    HitsSectionTitle(
                        title = pluralStringResource(
                            R.plurals.profile_hits_section_beaten,
                            data.beatenCount,
                            formatCount(data.beatenCount, hbResourceLocale()),
                        ),
                        description = stringResource(
                            if (state.isOwn) {
                                R.string.profile_hits_section_beaten_description
                            } else {
                                R.string.profile_hits_section_beaten_description_other
                            },
                        ),
                    )
                }
                hitRows("beaten", data.beaten, state.isOwn, onAction)
                // Pie siempre presente mientras quedan páginas (con el Spinner solo mientras llega una): el número de
                // elementos no cambia con `loadingMore` y la condición «al final» de la pantalla no salta sola.
                if (data.canLoadMore) {
                    item(key = "beatenMore") {
                        Box(Modifier.fillMaxWidth().height(LOAD_MORE_FOOTER_HEIGHT), contentAlignment = Alignment.Center) {
                            if (data.loadingMore) HbSpinner()
                        }
                    }
                }
            }
            // 32 al final (PRF-01.3): los 12 de debajo de la última fila y 20 más.
            item(key = "hitsBottom") { Spacer(Modifier.height(HbSpacing.lg)) }
        }
    }
}

/**
 * Sin Hits (Empty State · Fantasma): en la mía, «Aún no tienes Hits» (PRF-01.8); en la de otro, «Todavía sin Hits» con
 * su usuario (PRF-06.3). Lo usan Resumen (otro), Hits y Progreso.
 */
@Composable
internal fun NoHitsState(state: ProfileUiState, ghost: HbGhostContent, modifier: Modifier = Modifier) {
    val username = state.shownUser?.username
    if (state.isOwn || username.isNullOrBlank()) {
        HbEmptyState(
            type = HbEmptyStateType.Empty,
            title = stringResource(R.string.profile_hits_empty_title),
            message = stringResource(R.string.profile_hits_empty_message),
            ghost = ghost,
            modifier = modifier.fillMaxWidth(),
        )
    } else {
        HbEmptyState(
            type = HbEmptyStateType.Empty,
            title = stringResource(R.string.profile_other_empty_title),
            message = stringResource(R.string.profile_other_empty_message, username),
            ghost = ghost,
            modifier = modifier.fillMaxWidth(),
        )
    }
}

/**
 * Filas de 3 miniaturas (rejilla del Figma: 114 de ancho, 8 entre columnas y 12 entre filas). En la ficha propia
 * ([own]), mantener pulsada una abre «Menú · Hit» sobre ella (Perfil · Flujos 11–13).
 */
private fun LazyListScope.hitRows(section: String, hits: List<HitSummary>, own: Boolean, onAction: (ProfileAction) -> Unit) {
    items(hits.chunked(GRID_COLUMNS), key = { row -> "$section-${row.first().hitId}" }, contentType = { "hitRow" }) { row ->
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(bottom = HbSpacing.sm)
                .testTag(PROFILE_HIT_ROW_TAG),
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        ) {
            row.forEach { hit ->
                HitCell(
                    hit = hit,
                    modifier = Modifier.weight(1f),
                    onLongClick = if (own) ({ anchor -> onAction(ProfileAction.OpenHitOptions(hit, anchor)) }) else null,
                ) { onAction(ProfileAction.OpenHit(hit.hitId)) }
            }
            repeat(GRID_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/**
 * Una miniatura con sus textos ya resueltos; la pulsación larga da sus límites en la ventana (donde va el menú). También
 * la usan los Hits archivados de Ajustes (Flujo 09).
 */
@Composable
internal fun HitCell(hit: HitSummary, modifier: Modifier, onLongClick: ((IntRect?) -> Unit)?, onClick: () -> Unit) {
    val locale = hbResourceLocale()
    var bounds by remember { mutableStateOf<IntRect?>(null) }
    val ranked = hit.status == HitRankStatus.Ranked
    HbHitThumbnail(
        videoUrl = hit.videoUrl,
        tag = stringResource(if (ranked) R.string.profile_hits_tag_ranked else R.string.profile_hits_tag_beaten),
        ranked = ranked,
        weight = hitWeightLabel(hit.total, locale),
        exercise = stringResource(hit.exercise.shortExerciseName()),
        date = hitDate(hit.performedAt, locale),
        description = stringResource(
            R.string.profile_hits_thumbnail_description,
            stringResource(hit.exercise.exerciseName()),
            hitWeightLabel(hit.total, locale),
            hitDate(hit.performedAt, locale),
            stringResource(if (ranked) R.string.profile_hits_tag_ranked else R.string.profile_hits_tag_beaten),
        ),
        onClick = onClick,
        modifier = modifier.onGloballyPositioned { bounds = it.boundsInWindow().roundToIntRect() },
        onLongClick = onLongClick?.let { open -> { open(bounds) } },
    )
}

/**
 * Miniatura de Hit (profile.md C5): tarjeta 9:16 de radio 8 con el fotograma del vídeo al 50 % (B36; Coil con
 * `VideoFrameDecoder`, caché de disco del cargador de la app), Tag arriba a la izquierda (inset 8: «En ranking» rojo de
 * marca, «Superado» claro), y abajo a la izquierda, sobre un degradado oscuro, el peso en Figure/S/ExtraBold blanco.
 * Debajo, el nombre corto del ejercicio (Label/S/Bold) y la fecha (Label/S, `content/tertiary`). Sobre el vídeo los colores son
 * los del tema claro en los dos temas (el vídeo siempre es oscuro); sin vídeo o mientras carga, fondo `bg/inverse`.
 * Se toca entera (abre Ver Hit) y TalkBack la lee de una vez con [description].
 *
 * @param onLongClick mantener pulsada (con su háptica; TalkBack: acción «Opciones del Hit»): «Menú · Hit» de un Hit
 *   propio. `null` = sin pulsación larga.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HbHitThumbnail(
    videoUrl: String?,
    tag: String,
    ranked: Boolean,
    weight: String,
    exercise: String,
    date: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    Column(
        modifier
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = if (onLongClick != null) stringResource(R.string.hit_own_menu_title) else null,
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
    ) {
        Column(Modifier.clearAndSetSemantics { }) {
            val media = HbTheme.colors.bgMedia
            HbTheme(darkTheme = false) {
                val shape = RoundedCornerShape(HbRadius.xs)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(THUMBNAIL_RATIO)
                        .clip(shape)
                        .background(media),
                ) {
                    if (videoUrl != null) HbHitVideoFrame(videoUrl, Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(ThumbnailScrim))
                    HbTag(
                        text = tag,
                        type = if (ranked) HbTagType.Brand else HbTagType.Neutral,
                        modifier = Modifier.align(Alignment.TopStart).padding(HbSpacing.xs),
                    )
                    HbText(
                        text = weight,
                        style = HbTheme.type.figureSExtraBold,
                        color = HbTheme.colors.contentOnMedia,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.BottomStart).padding(HbSpacing.xs),
                    )
                }
            }
            Spacer(Modifier.height(HbSpacing.xs2))
            HbText(exercise, HbTheme.type.labelSBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(HbSpacing.xs2))
            HbText(date, HbTheme.type.labelS, color = HbTheme.colors.contentTertiary, maxLines = 1)
        }
    }
}

/**
 * Chips Todos · En ranking · Superados y el botón de filtrar (S, negro, con Badge de las disciplinas marcadas): fila de
 * 36 a 16 de las pestañas y 12 por debajo (con los 12 del título de sección, 24 hasta su texto, PRF-01.3). Las zonas
 * táctiles de 48 sobresalen de la fila sin ocupar sitio.
 */
@Composable
private fun HitsChips(state: ProfileUiState, onAction: (ProfileAction) -> Unit) {
    val active = state.sportFilter.size
    val activeText = pluralStringResource(R.plurals.profile_hits_filter_active, active, active)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = HbSpacing.md, bottom = HbSpacing.sm)
            .height(CHIPS_ROW_HEIGHT)
            .padding(horizontal = HbSpacing.screenHorizontal),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
            HitsChip.entries.forEach { chip ->
                HbChip(
                    text = stringResource(chip.label()),
                    selected = state.hitsChip == chip,
                    onClick = { onAction(ProfileAction.SelectHitsChip(chip)) },
                )
            }
        }
        HbIconButton(
            icon = painterResource(HbIcons.FilterList),
            contentDescription = stringResource(R.string.profile_hits_filter),
            onClick = { onAction(ProfileAction.OpenFilter) },
            type = HbButtonType.Secondary,
            size = HbButtonSize.S,
            badge = HbBadgeValue.Count(active),
            modifier = Modifier
                .semantics { if (active > 0) stateDescription = activeText }
                .testTag(PROFILE_HITS_FILTER_TAG),
        )
    }
}

private fun HitsChip.label(): Int = when (this) {
    HitsChip.All -> R.string.common_all
    HitsChip.Ranked -> R.string.profile_hits_chip_ranked
    HitsChip.Beaten -> R.string.profile_hits_chip_beaten
}

/** Título de sección («En ranking · 9 Hits», con su línea) y la descripción en Body/S `content/secondary`; 12 hasta la rejilla. */
@Composable
private fun HitsSectionTitle(title: String, description: String) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = HbSpacing.screenHorizontal)
            .padding(bottom = HbSpacing.sm),
    ) {
        ProfileSectionTitle(title)
        HbText(description, HbTheme.type.bodyS, color = HbTheme.colors.contentSecondary)
    }
}

/** Estado de la pestaña (vacío, sin resultados, error) centrado en el hueco que queda bajo las pestañas. */
@Composable
private fun TabMessage(minHeight: Dp, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .padding(horizontal = HbSpacing.screenHorizontal),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Cargando (B6): chips y dos filas de miniaturas en bloques del Skeleton, que TalkBack lee como un «Cargando». */
@Composable
private fun HitsSkeleton() {
    val label = stringResource(R.string.ds_loading)
    val muted = HbTheme.colors.bgMuted
    Column(
        Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = label }
            .hbShimmer()
            .padding(horizontal = HbSpacing.screenHorizontal),
    ) {
        Row(
            Modifier.padding(top = HbSpacing.md, bottom = HbSpacing.sm).height(CHIPS_ROW_HEIGHT),
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SKELETON_CHIP_WIDTHS.forEach { width ->
                Box(Modifier.width(width).height(SKELETON_CHIP_HEIGHT).background(muted, RoundedCornerShape(HbRadius.xs)))
            }
        }
        Spacer(Modifier.height(HbSpacing.xl3))
        repeat(SKELETON_ROWS) {
            Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
                repeat(GRID_COLUMNS) {
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(THUMBNAIL_RATIO)
                            .background(muted, RoundedCornerShape(HbRadius.xs)),
                    )
                }
            }
            Spacer(Modifier.height(HbSpacing.xl3))
        }
    }
}

/**
 * Hoja «Filtrar por disciplina» (PRF-01.6): una [HbOptionRow] por disciplina (B3) con sus Hits («8 Hits», sin ocultos)
 * que se marca y desmarca (varias a la vez), «Aplicar filtro» y «Limpiar». Las dos cierran la hoja animando y después
 * aplican; «Cerrar», el velo, deslizar o atrás la cierran sin aplicar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileFilterSheet(state: ProfileUiState, onAction: (ProfileAction) -> Unit) {
    val draft = state.filterDraft ?: return
    val counts = (state.hits as? HitsContent.Loaded)?.data?.sportCounts.orEmpty()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: (ProfileAction) -> Unit = { action ->
        scope.launch { sheetState.hide() }.invokeOnCompletion { onAction(action) }
    }
    val locale = hbResourceLocale()
    HbModalSheet(
        onDismissRequest = { onAction(ProfileAction.DismissFilter) },
        title = stringResource(R.string.profile_hits_filter_title),
        sheetState = sheetState,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(bottom = HbSpacing.xl2)
                .testTag(PROFILE_FILTER_SHEET_TAG),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.sm),
        ) {
            Sport.entries.forEach { sport ->
                val count = counts[sport] ?: 0
                HbOptionRow(
                    label = stringResource(sport.disciplineName()),
                    note = pluralStringResource(R.plurals.profile_hits_filter_count, count, formatCount(count, locale)),
                    selected = sport in draft,
                    multiple = true,
                    onClick = { onAction(ProfileAction.ToggleFilterSport(sport)) },
                )
            }
            HbButton(
                text = stringResource(R.string.profile_hits_filter_apply),
                onClick = { close(ProfileAction.ApplyFilter) },
                modifier = Modifier.fillMaxWidth(),
            )
            HbButton(
                text = stringResource(R.string.profile_hits_filter_clear),
                onClick = { close(ProfileAction.ClearFilter) },
                type = HbButtonType.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * El fotograma de un Hit publicado al 50 % de su vídeo (C5, B36: generado en el dispositivo con Coil y
 * `VideoFrameDecoder`, con la caché de disco del cargador de la app), recortado para llenar [modifier]. Lo usan la
 * miniatura del perfil y la de los Hits archivados (Ajustes · Flujo 09).
 */
@Composable
internal fun HbHitVideoFrame(videoUrl: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    HbAsyncImage(
        model = ImageRequest.Builder(context)
            .data(videoUrl)
            .videoFramePercent(THUMBNAIL_FRAME)
            .decoderFactory(VideoFrameDecoder.Factory())
            .build(),
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

/** Degradado oscuro bajo el peso (C5), de la mitad de la tarjeta hacia abajo; el vídeo siempre va con texto blanco. */
private val ThumbnailScrim = Brush.verticalGradient(
    0f to HbPalette.alphaBlack(0f),
    THUMBNAIL_SCRIM_START to HbPalette.alphaBlack(0f),
    1f to HbPalette.alphaBlack(THUMBNAIL_SCRIM_ALPHA),
)
private const val THUMBNAIL_SCRIM_START = 0.55f
private const val THUMBNAIL_SCRIM_ALPHA = 0.56f

/** Medidas del marco PRF-01.3: miniatura 9:16, fotograma al 50 % (B36), rejilla de 3, fila de chips de 36 (16 por encima y 12 por debajo). */
private const val THUMBNAIL_RATIO = 9f / 16f
private const val THUMBNAIL_FRAME = 0.5
private const val GRID_COLUMNS = 3
private val CHIPS_ROW_HEIGHT = 36.dp

/** Pie de Superados: el Spinner M (24) con 16 arriba y abajo. */
private val LOAD_MORE_FOOTER_HEIGHT = 56.dp
private val SKELETON_CHIP_HEIGHT = 36.dp
private val SKELETON_CHIP_WIDTHS = listOf(66.dp, 102.dp, 102.dp)
private const val SKELETON_ROWS = 2

/** Etiquetas de prueba (tests de interacción y `emu.py`). */
internal const val PROFILE_HITS_FILTER_TAG = "profile_hits_filter"
internal const val PROFILE_FILTER_SHEET_TAG = "profile_filter_sheet"
internal const val PROFILE_HIT_ROW_TAG = "profile_hit_row"

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbHitThumbnailPreview() {
    HbTheme {
        Row(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        ) {
            val locale = hbResourceLocale()
            HbHitThumbnail(
                videoUrl = null,
                tag = stringResource(R.string.profile_hits_tag_ranked),
                ranked = true,
                weight = hitWeightLabel(Weight(215.0, WeightUnit.Kg), locale),
                exercise = stringResource(ExerciseId.Squat.shortExerciseName()),
                date = hitDate(1_785_225_600, locale),
                description = "",
                onClick = {},
                modifier = Modifier.weight(1f),
            )
            HbHitThumbnail(
                videoUrl = null,
                tag = stringResource(R.string.profile_hits_tag_beaten),
                ranked = false,
                weight = hitWeightLabel(Weight(250.0, WeightUnit.Kg), locale),
                exercise = stringResource(ExerciseId.SumoDeadlift.shortExerciseName()),
                date = hitDate(1_785_398_400, locale),
                description = "",
                onClick = {},
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.weight(1f))
        }
    }
}
