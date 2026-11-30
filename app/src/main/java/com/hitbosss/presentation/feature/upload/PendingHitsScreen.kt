package com.hitbosss.presentation.feature.upload

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import com.hitbosss.R
import com.hitbosss.core.format.formatWeight
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbIconButton
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTextStyle
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.designsystem.theme.hbShadow
import com.hitbosss.presentation.feature.hit.HitClip
import com.hitbosss.presentation.feature.hit.HitVideo
import com.hitbosss.presentation.feature.hit.rememberHitPlayer
import com.hitbosss.presentation.feature.ranking.heroTitleRes
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Hits pendientes conectado a su ViewModel: los avisos de error y la navegación (atrás, a donde se vino: Subir Hit o
 * Ajustes; un borrador de la 3.x, a Revisar Hit). Atrás con el vídeo abierto lo cierra. La pone el grafo.
 */
@Composable
fun PendingHitsRoute(
    onBack: () -> Unit,
    onOpenReview: (clientHitId: String) -> Unit,
    viewModel: PendingHitsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val openReview by rememberUpdatedState(onOpenReview)
    val toasts = LocalHbToastHostState.current
    val scope = rememberCoroutineScope()
    val errorMessage = stringResource(R.string.common_unexpected_error_msg)
    LaunchedEffect(viewModel) {
        viewModel.start()
        viewModel.events.collect { event ->
            when (event) {
                is PendingHitsEvent.OpenReview -> openReview(event.clientHitId)
                PendingHitsEvent.UploadFailed -> scope.launch { toasts.showHbToast(HbToastType.Error, errorMessage) }
            }
        }
    }
    BackHandler(enabled = state.playing != null) { viewModel.onAction(PendingHitsAction.ClosePlayer) }
    PendingHitsScreen(state = state, onAction = viewModel::onAction, onBack = onBack)
}

/**
 * Hits pendientes (upload.md UPL-14.2–14.5, settings.md SET-05.1–05.3), pasiva: Header Nav «Hits pendientes», el
 * contador «{n} Hits sin subir» y una tarjeta con una fila por Hit (peso y ejercicio; «Ranking · fecha»; el motivo si
 * falló o se canceló; «Subir» y la papelera). Sin el control Ranking/Grupos/Eventos (B2). Tocar la fila abre su vídeo
 * a pantalla completa ([PendingHitPlayer], UPL-14.3); la papelera, el Dialog Destructive (UPL-14.4). Sin Hits, el
 * Empty State con el fantasma de filas (UPL-14.5).
 *
 * @param video crea el reproductor del fichero local ([rememberPendingHitPlayer]); las capturas ponen un fotograma fijo.
 */
@Composable
fun PendingHitsScreen(
    state: PendingHitsUiState,
    onAction: (PendingHitsAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    video: @Composable (file: File, startSeconds: Double) -> HitVideo =
        { file, start -> rememberPendingHitPlayer(file, start) },
) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    // El Figma pinta la lista sobre gris (`bg/subtle`, «zonas sutiles») con tarjetas `bg/surface`; en oscuro la
    // superficie ya es más clara que `bg/canvas` (foundations: la elevación sube de gris), así que va sobre el lienzo.
    val colors = HbTheme.colors
    Column(
        modifier
            .fillMaxSize()
            .background(if (colors.isDark) colors.bgCanvas else colors.bgSubtle),
    ) {
        HbHeader(title = stringResource(R.string.upload_pending_title), type = HbHeaderType.Nav, onBack = onBack)
        when {
            state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { HbSpinner() }
            state.hits.isEmpty() -> EmptyPending()
            else -> PendingList(state.hits, onAction)
        }
    }
    state.confirmDelete?.let {
        HbDialog(
            type = HbDialogType.Destructive,
            title = stringResource(R.string.upload_pending_delete_title),
            message = stringResource(R.string.upload_pending_delete_message),
            confirmText = stringResource(R.string.upload_pending_delete),
            onConfirm = { onAction(PendingHitsAction.ConfirmDelete) },
            onDismissRequest = { onAction(PendingHitsAction.DismissDelete) },
        )
    }
    state.playing?.let { row ->
        row.video?.let { file ->
            PendingHitPlayer(row = row, video = video(file, row.videoStart), onClose = { onAction(PendingHitsAction.ClosePlayer) })
        }
    }
}

@Composable
private fun PendingList(hits: List<PendingHitRow>, onAction: (PendingHitsAction) -> Unit) {
    // Pocas filas (las que no se pudieron subir): una tarjeta entera en una columna que se desplaza.
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HbSpacing.screenHorizontal)
            .padding(top = HbSpacing.md, bottom = HbSpacing.xl)
            .navigationBarsPadding(),
    ) {
        HbText(
            pluralStringResource(R.plurals.upload_pending_count, hits.size, hits.size),
            HbTheme.type.bodyS,
            color = HbTheme.colors.contentSecondary,
            modifier = Modifier.padding(bottom = HbSpacing.md),
        )
        // .fig: `bg/surface` con borde `border/default` y sombra Raised.
        val shape = RoundedCornerShape(HbRadius.sm)
        Column(
            Modifier
                .hbShadow(HbElevation.Raised, shape)
                .hbElevation(HbElevation.Flat, shape)
                .clip(shape)
                // Las filas van dentro del borde (.fig): 1 + 16 hasta el texto.
                .padding(HbBorder.thin),
        ) {
            hits.forEachIndexed { index, hit ->
                key(hit.clientHitId) {
                    PendingHitRowItem(hit, onAction)
                    if (index != hits.lastIndex) HbDivider()
                }
            }
        }
    }
}

/**
 * «185 KG  Peso muerto» / «Ranking · 22/10/2026» (`content/tertiary`, 4 debajo) / motivo · «Subir» (Button S) y la
 * papelera (Ghost S: icono de 20 a 28 del borde derecho, zona de 48).
 */
@Composable
private fun PendingHitRowItem(hit: PendingHitRow, onAction: (PendingHitsAction) -> Unit) {
    val colors = HbTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(
                enabled = hit.video != null,
                role = Role.Button,
                onClickLabel = stringResource(R.string.hit_detail_play),
            ) { onAction(PendingHitsAction.Play(hit.clientHitId)) }
            .padding(start = HbSpacing.md, end = HbSpacing.xs2, top = HbSpacing.xs, bottom = HbSpacing.xs)
            .testTag(PENDING_ROW_TAG),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            WeightAndExercise(hit, HbTheme.type.bodyMBold, HbTheme.type.bodyM, separator = null)
            Spacer(Modifier.height(HbSpacing.xs2))
            HbText(contextLine(hit), HbTheme.type.bodyS, color = colors.contentTertiary, maxLines = 1)
            hit.issue?.let { issue ->
                Spacer(Modifier.height(HbSpacing.xs3))
                HbText(
                    stringResource(issue.message),
                    HbTheme.type.bodyS,
                    color = if (issue is PendingHitIssue.Error) colors.contentError else colors.contentSecondary,
                )
            }
        }
        Spacer(Modifier.width(HbSpacing.xs))
        HbButton(
            text = stringResource(R.string.upload_pending_upload),
            onClick = { onAction(PendingHitsAction.Upload(hit.clientHitId)) },
            size = HbButtonSize.S,
            modifier = Modifier.testTag(PENDING_UPLOAD_TAG),
        )
        HbIconButton(
            icon = painterResource(HbIcons.DeleteFill),
            contentDescription = stringResource(R.string.upload_pending_delete),
            onClick = { onAction(PendingHitsAction.AskDelete(hit.clientHitId)) },
            size = HbButtonSize.S,
            modifier = Modifier.testTag(PENDING_DELETE_TAG),
        )
    }
}

/** UPL-14.5: el Empty State Vacío con el fantasma de filas, arriba como en el Figma (no centrado en la pantalla). */
@Composable
private fun EmptyPending() {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(HbSpacing.xl5))
        HbEmptyState(
            type = HbEmptyStateType.Empty,
            title = stringResource(R.string.upload_pending_empty_title),
            message = stringResource(R.string.upload_pending_empty_message),
        )
    }
}

/**
 * UPL-14.3 (SET-05.2): el vídeo local a pantalla completa, siempre oscuro (B9): cerrar arriba a la izquierda, ▷ en el
 * centro mientras está en pausa (tocar el vídeo reproduce o pausa) y abajo «185 KG · Peso muerto» y «Ranking · fecha».
 */
@Composable
private fun PendingHitPlayer(row: PendingHitRow, video: HitVideo, onClose: () -> Unit) {
    HbTheme(darkTheme = true) {
        HbSystemBars(style = HbStatusBarStyle.Light, navigationBarStyle = HbStatusBarStyle.Light)
        val colors = HbTheme.colors
        val playLabel = stringResource(if (video.isPlaying) R.string.hit_detail_pause else R.string.hit_detail_play)
        Box(
            Modifier
                .fillMaxSize()
                .background(colors.bgCanvas)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !video.isLoading && !video.failed,
                    role = Role.Button,
                    onClickLabel = playLabel,
                    onClick = video::toggle,
                )
                .testTag(PENDING_PLAYER_TAG),
        ) {
            video.Frame(Modifier.fillMaxSize())
            HbIconButton(
                icon = painterResource(HbIcons.Close),
                contentDescription = stringResource(R.string.common_close),
                onClick = onClose,
                type = HbButtonType.Secondary,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = HbSpacing.xs, top = HbSpacing.xs),
            )
            when {
                video.failed -> HbIconButton(
                    icon = painterResource(HbIcons.Error),
                    contentDescription = stringResource(R.string.ds_empty_retry),
                    onClick = video::retry,
                    type = HbButtonType.Secondary,
                    size = HbButtonSize.L,
                    modifier = Modifier.align(Alignment.Center),
                )
                video.isLoading -> HbSpinner(Modifier.align(Alignment.Center))
                !video.isPlaying -> HbIconButton(
                    icon = painterResource(HbIcons.PlayArrow),
                    contentDescription = playLabel,
                    onClick = video::toggle,
                    type = HbButtonType.Secondary,
                    size = HbButtonSize.L,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(start = HbSpacing.lg, end = HbSpacing.lg, bottom = HbSpacing.xl6),
            ) {
                WeightAndExercise(row, HbTheme.type.bodyMBold, HbTheme.type.bodyMBold, separator = stringResource(R.string.ds_separator_dot))
                Spacer(Modifier.height(HbSpacing.xs))
                HbText(contextLine(row), HbTheme.type.bodyS, maxLines = 1)
            }
        }
    }
}

/** «185 KG» (mayúsculas por estilo) y el ejercicio: separados por 8 en la fila, o por « · » en el visor. */
@kotlin.OptIn(ExperimentalLayoutApi::class) // `OptIn` a secas es el de androidx.annotation (Media3)
@Composable
private fun WeightAndExercise(
    hit: PendingHitRow,
    weightStyle: HbTextStyle,
    exerciseStyle: HbTextStyle,
    separator: String?,
) {
    // Con letra grande o un nombre largo, el ejercicio baja a la línea siguiente si no cabe (F9.2).
    FlowRow(horizontalArrangement = Arrangement.spacedBy(if (separator == null) HbSpacing.xs else HbSpacing.xs2)) {
        // Centrados en su línea (esta versión de FlowRow no tiene `itemVerticalAlignment`).
        val centered = Modifier.align(Alignment.CenterVertically)
        HbText(formatWeight(hit.total, hbResourceLocale()), weightStyle.copy(allCaps = true), centered, maxLines = 1)
        separator?.let { HbText(it, exerciseStyle, centered, maxLines = 1) }
        HbText(stringResource(heroTitleRes(hit.sport, hit.exercise)), exerciseStyle, centered, maxLines = 1)
    }
}

/** «Ranking · 22/10/2026»: el único contexto que queda (B2) y la fecha de grabación. */
@Composable
private fun contextLine(hit: PendingHitRow): String {
    val date = DATE_FORMAT.format(Instant.ofEpochSecond(hit.performedAt).atZone(ZoneId.systemDefault()))
    return stringResource(R.string.upload_pending_context, date)
}

/**
 * Reproductor del vídeo local de un Hit pendiente ([rememberHitPlayer]) sin la caché de disco de los Hits publicados
 * (el fichero ya está en el móvil). Empieza en pausa en [startSeconds].
 */
@Composable
fun rememberPendingHitPlayer(file: File, startSeconds: Double): HitVideo =
    rememberHitPlayer(Uri.fromFile(file).toString(), HitClip(start = startSeconds), loop = false, factory = ::localExoPlayer)

@OptIn(UnstableApi::class)
private fun localExoPlayer(context: Context): ExoPlayer =
    ExoPlayer.Builder(context, DefaultRenderersFactory(context).setEnableDecoderFallback(true)).build()

private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

internal const val PENDING_ROW_TAG = "pending_row"
internal const val PENDING_UPLOAD_TAG = "pending_upload"
internal const val PENDING_DELETE_TAG = "pending_delete"
internal const val PENDING_PLAYER_TAG = "pending_player"
