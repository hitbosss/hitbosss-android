package com.hitbosss.presentation.feature.upload

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.core.format.formatWeight
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.weighIn
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbPalette
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import com.hitbosss.presentation.feature.hit.CheckWeightSheet
import com.hitbosss.presentation.feature.hit.HitVideo
import com.hitbosss.presentation.feature.ranking.disciplineRes
import com.hitbosss.presentation.feature.ranking.heroTitleRes
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.floor

/**
 * Revisar Hit conectado a su ViewModel: el permiso de notificaciones al publicar (B54), los avisos de error y la
 * navegación (al Ranking tras publicar; atrás, a Subir Hit). La pone el grafo.
 */
@Composable
fun ReviewHitRoute(
    onPublished: () -> Unit,
    onClose: () -> Unit,
    viewModel: ReviewHitViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val published by rememberUpdatedState(onPublished)
    val close by rememberUpdatedState(onClose)
    val toasts = LocalHbToastHostState.current
    val scope = rememberCoroutineScope()
    val errorMessage = stringResource(R.string.common_unexpected_error_msg)
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.onAction(ReviewHitAction.NotificationsAnswered)
    }
    LaunchedEffect(viewModel) {
        viewModel.start()
        viewModel.events.collect { event ->
            when (event) {
                ReviewHitEvent.AskNotifications -> runCatching { notifications.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    .onFailure { viewModel.onAction(ReviewHitAction.NotificationsAnswered) }
                ReviewHitEvent.Published -> published()
                ReviewHitEvent.Close -> close()
                ReviewHitEvent.PublishFailed -> scope.launch { toasts.showHbToast(HbToastType.Error, errorMessage) }
                ReviewHitEvent.Unreadable -> {
                    scope.launch { toasts.showHbToast(HbToastType.Error, errorMessage) }
                    close()
                }
            }
        }
    }
    BackHandler { viewModel.onAction(ReviewHitAction.Back) }
    ReviewHitScreen(state = state, onAction = viewModel::onAction)
}

/**
 * Para qué se abre la revisión: publicar un borrador (UPL-09.6) o cambiar el «Inicio» de un Hit ya publicado
 * (`EditHitStartViewModel`, Perfil · Flujo 12: la misma pantalla con «Guardar cambios»).
 */
enum class ReviewHitMode { Publish, EditStart }

/**
 * Revisar Hit (upload.md UPL-09.6), pasiva: cabecera «Revisar Hit» con atrás; la previsualización del vídeo local
 * dentro del recorte (278 × 496, `radius/md`) con la capa del visor de Hits (disciplina, ejercicio y peso; ▷ en el
 * centro; «Peso» y, atenuados, compartir y denunciar; tiempo «0:00 / 0:34» y la barra de avance); la fila «−1s» ·
 * «Inicio» · «+1s»; la línea de tiempo ([HbTrimTimeline]) y «Publicar Hit». «Peso» abre Comprobar peso con el vídeo
 * local entero dentro del recorte (H11). Mover el «Inicio» lleva la previsualización a ese fotograma.
 *
 * Con [mode] [ReviewHitMode.EditStart] (Perfil · Flujo 12): el mismo título y «Guardar cambios»; mientras se baja el
 * vídeo publicado, el Spinner en la previsualización (B6).
 *
 * @param video crea el reproductor del recorte ([rememberReviewPlayer]); las capturas ponen un fotograma fijo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewHitScreen(
    state: ReviewHitUiState,
    onAction: (ReviewHitAction) -> Unit,
    modifier: Modifier = Modifier,
    mode: ReviewHitMode = ReviewHitMode.Publish,
    video: @Composable (file: File, clipStart: Double, clipEnd: Double) -> ReviewVideo =
        { file, start, end -> rememberReviewPlayer(file, start, end) },
) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    val timeline = state.timeline
    val player = if (state.video != null && timeline != null) video(state.video, timeline.trimStart, timeline.trimEnd) else null
    val currentTimeline by rememberUpdatedState(timeline)
    // Mover el «Inicio» enseña su fotograma (no al cargar: se empieza en 0:00).
    LaunchedEffect(player) {
        if (player == null) return@LaunchedEffect
        snapshotFlow { currentTimeline?.liftStart }.drop(1).collect {
            currentTimeline?.let { player.seekTo(it.liftStartInClip) }
        }
    }
    LaunchedEffect(player, state.checkWeight) {
        if (state.checkWeight) player?.pause()
    }
    Column(
        modifier
            .fillMaxSize()
            .background(HbTheme.colors.bgCanvas)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HbHeader(
            title = stringResource(R.string.upload_review_title),
            type = HbHeaderType.Nav,
            onBack = { onAction(ReviewHitAction.Back) },
        )
        // La previsualización (4 bajo la cabecera) ocupa lo que quede hasta 279 × 496; en pantallas más altas el hueco
        // sobrante va encima del botón (como los 50 del Figma).
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(top = HbSpacing.xs2),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ReviewPreview(
                state = state,
                video = player,
                loading = mode == ReviewHitMode.EditStart && timeline == null,
                onCheckWeight = { onAction(ReviewHitAction.OpenCheckWeight) },
                modifier = Modifier
                    .weight(1f, fill = false)
                    .heightIn(max = PREVIEW_HEIGHT)
                    .aspectRatio(PREVIEW_ASPECT, matchHeightConstraintsFirst = true),
            )
            // El Figma deja 17 entre bloques con la fila de 28; aquí la fila mide 48 (zona táctil de los botones S).
            Spacer(Modifier.height(HbSpacing.xs))
            StartRow(
                liftStart = timeline?.liftStart,
                enabled = timeline != null && !state.publishing,
                onStep = { onAction(ReviewHitAction.StepLiftStart(it)) },
            )
            Spacer(Modifier.height(HbSpacing.xs))
            if (timeline != null) {
                HbTrimTimeline(
                    frames = state.frames,
                    duration = timeline.duration,
                    trimStart = timeline.trimStart,
                    trimEnd = timeline.trimEnd,
                    liftStart = timeline.liftStart,
                    onTrimStartChange = { onAction(ReviewHitAction.MoveTrimStart(it)) },
                    onTrimEndChange = { onAction(ReviewHitAction.MoveTrimEnd(it)) },
                    onLiftStartChange = { onAction(ReviewHitAction.MoveLiftStart(it)) },
                    modifier = Modifier.padding(horizontal = HbSpacing.screenHorizontal),
                )
            } else {
                Spacer(Modifier.height(TIMELINE_HEIGHT))
            }
        }
        Spacer(Modifier.height(BUTTON_GAP))
        HbButton(
            text = stringResource(if (mode == ReviewHitMode.EditStart) R.string.common_save_changes else R.string.upload_review_publish),
            onClick = { onAction(ReviewHitAction.Publish) },
            enabled = timeline != null,
            loading = state.publishing,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HbSpacing.screenHorizontal)
                .testTag("review_publish"),
        )
        Spacer(Modifier.height(HbSpacing.md))
    }
    if (state.checkWeight && state.video != null && timeline != null) {
        val segments = timeline.segments
        CheckWeightSheet(
            load = state.load,
            total = state.total,
            weighIn = Segments(segments.weighInStart, segments.weighInEnd, segments.liftStart).weighIn,
            // Comprobar peso: lo que se publicará, del principio hasta el «Inicio» del ejercicio (F15.22).
            video = video(state.video, timeline.trimStart, timeline.checkWeightEnd),
            onDismissRequest = { onAction(ReviewHitAction.CloseSheet) },
        )
    }
}

/** La previsualización con la capa del visor de Hits, siempre oscura (B9); el fondo, `bg/media` del tema de la app. */
@Composable
private fun ReviewPreview(
    state: ReviewHitUiState,
    video: ReviewVideo?,
    loading: Boolean,
    onCheckWeight: () -> Unit,
    modifier: Modifier,
) {
    val media = HbTheme.colors.bgMedia
    HbTheme(darkTheme = true) {
        val colors = HbTheme.colors
        val playLabel = stringResource(if (video?.isPlaying == true) R.string.hit_detail_pause else R.string.hit_detail_play)
        Box(
            modifier
                .clip(RoundedCornerShape(HbRadius.md))
                .background(media)
                .then(
                    if (video != null && !video.isLoading && !video.failed) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClickLabel = playLabel,
                            onClick = video::toggle,
                        )
                    } else {
                        Modifier
                    },
                )
                .testTag("review_preview"),
        ) {
            video?.Frame(Modifier.matchParentSize())
            Box(Modifier.fillMaxWidth().height(TOP_SCRIM_HEIGHT).background(TopScrim))
            // Editar inicio: sin título hasta saber qué Hit es (antes de que llegue, no hay desglose).
            if (!loading || state.load.isNotEmpty()) PreviewTitle(state)
            when {
                video == null -> if (loading) HbSpinner(Modifier.align(Alignment.Center))
                video.failed -> Icon(
                    painterResource(HbIcons.Error),
                    contentDescription = stringResource(R.string.ds_empty_retry),
                    modifier = Modifier.align(Alignment.Center).size(PLAY_ICON).clickable(role = Role.Button, onClick = video::retry),
                    tint = colors.contentPrimary,
                )
                video.isLoading -> HbSpinner(Modifier.align(Alignment.Center))
                !video.isPlaying -> Icon(
                    painterResource(HbIcons.PlayArrow),
                    contentDescription = playLabel,
                    modifier = Modifier.align(Alignment.Center).size(PLAY_ICON),
                    tint = colors.contentPrimary,
                )
            }
            PreviewActions(onCheckWeight, Modifier.align(Alignment.BottomEnd))
            PreviewTime(state.timeline, video, Modifier.align(Alignment.BottomStart))
        }
    }
}

/** Disciplina, ejercicio y peso (Label/L/SemiBold), arriba a la izquierda, separados por 2 (.fig). */
@Composable
private fun BoxScope.PreviewTitle(state: ReviewHitUiState) {
    Column(
        Modifier.align(Alignment.TopStart).padding(HbSpacing.md),
        verticalArrangement = Arrangement.spacedBy(HbSpacing.xs3),
    ) {
        HbText(stringResource(state.sport.disciplineRes()), HbTheme.type.labelSSemiBold, maxLines = 1)
        HbText(stringResource(heroTitleRes(state.sport, state.exercise)), HbTheme.type.displayL, maxLines = 2)
        HbText(formatWeight(state.total, hbResourceLocale()), HbTheme.type.labelLSemiBold, maxLines = 1)
    }
}

/**
 * Columna de acciones (.fig): «Peso» (icono, 2, Label/S/SemiBold; zona de 48 sin ocupar sitio) y, atenuados al 40 %
 * (aún no se publica), compartir y denunciar; 20 entre ellas, a 12 del borde derecho y 40 del inferior.
 */
@Composable
private fun PreviewActions(onCheckWeight: () -> Unit, modifier: Modifier) {
    val colors = HbTheme.colors
    Column(
        modifier.padding(end = HbSpacing.sm, bottom = HbSpacing.xl3),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HbSpacing.lg),
    ) {
        val label = stringResource(R.string.hit_detail_action_weight)
        Column(
            Modifier
                .touchTargetOverflow()
                .clip(RoundedCornerShape(HbRadius.xs))
                .clickable(role = Role.Button, onClick = onCheckWeight)
                .testTag("review_action_weight")
                .clearAndSetSemantics { contentDescription = label },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(painterResource(HbIcons.WeightCheck), null, Modifier.size(ACTION_ICON), tint = colors.contentPrimary)
            Spacer(Modifier.height(HbSpacing.xs3))
            HbText(label, HbTheme.type.labelSSemiBold, maxLines = 1)
        }
        // Compartir y denunciar no hacen nada en la revisión: dibujo atenuado, fuera de la accesibilidad.
        listOf(HbIcons.ShareFill, HbIcons.FlagFill).forEach { icon ->
            Icon(
                painterResource(icon),
                null,
                Modifier.size(ACTION_ICON).clearAndSetSemantics { },
                tint = colors.contentPrimary.copy(alpha = DISABLED_ALPHA),
            )
        }
    }
}

/** «0:00 / 0:34» y la barra de avance del recorte, abajo. */
@Composable
private fun PreviewTime(timeline: ReviewTimeline?, video: ReviewVideo?, modifier: Modifier) {
    val colors = HbTheme.colors
    val clip = timeline?.clipDuration ?: 0.0
    Column(modifier.fillMaxWidth().padding(start = HbSpacing.md, end = HbSpacing.md, bottom = PROGRESS_BOTTOM)) {
        HbText(
            stringResource(R.string.upload_review_time, clock(video?.positionSeconds() ?: 0.0), clock(clip)),
            HbTheme.type.labelSSemiBold,
            maxLines = 1,
        )
        Spacer(Modifier.height(HbSpacing.xs))
        Canvas(Modifier.fillMaxWidth().height(PROGRESS_HEIGHT)) {
            val corner = CornerRadius(size.height / 2)
            drawRoundRect(colors.contentOnMedia.copy(alpha = TRACK_ALPHA), cornerRadius = corner)
            val width = size.width * (video?.progress() ?: 0f).coerceIn(0f, 1f)
            if (width > 0f) drawRoundRect(colors.bgBrand, size = Size(width, size.height), cornerRadius = corner)
        }
    }
}

/**
 * «−1s» · «Inicio» · «+1s». «Inicio» es el marcador, en segundos de la grabación (lo que se ve en la tira); se publica
 * restándole el inicio del recorte (upload.md UPL-09.6 «Datos»).
 */
@Composable
private fun StartRow(liftStart: Double?, enabled: Boolean, onStep: (Int) -> Unit) {
    val label = stringResource(R.string.upload_review_start)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xl),
    ) {
        HbButton(
            text = stringResource(R.string.upload_review_minus_second),
            onClick = { onStep(-1) },
            type = HbButtonType.Tertiary,
            size = HbButtonSize.S,
            enabled = enabled,
            modifier = Modifier.testTag("review_minus"),
        )
        val value = liftStart?.let { clock(it) }.orEmpty()
        Column(
            Modifier.semantics(mergeDescendants = true) { contentDescription = "$label $value" },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HbText(label, HbTheme.type.labelSSemiBold, color = HbTheme.colors.contentSecondary, maxLines = 1)
            HbText(value, HbTheme.type.figureMExtraBold, maxLines = 1, modifier = Modifier.testTag("review_start_value"))
        }
        HbButton(
            text = stringResource(R.string.upload_review_plus_second),
            onClick = { onStep(1) },
            type = HbButtonType.Tertiary,
            size = HbButtonSize.S,
            enabled = enabled,
            modifier = Modifier.testTag("review_plus"),
        )
    }
}

/** Segundos como «m:ss» (hacia abajo: el segundo en curso). */
internal fun clock(seconds: Double): String {
    val total = floor(seconds.coerceAtLeast(0.0) + CLOCK_EPSILON).toInt()
    return String.format(Locale.ROOT, "%d:%02d", total / SECONDS_PER_MINUTE, total % SECONDS_PER_MINUTE)
}

/** Medidas del .fig (UPL-09.6): previsualización 279 × 496, línea de tiempo 64, 48 hasta el botón. */
private val PREVIEW_HEIGHT = 496.dp
private const val PREVIEW_ASPECT = 279f / 496f
private val TIMELINE_HEIGHT = 64.dp
private val BUTTON_GAP = 48.dp
private val PLAY_ICON = 48.dp
private val ACTION_ICON = 24.dp
private const val DISABLED_ALPHA = 0.4f
private val PROGRESS_HEIGHT = 3.dp
private val PROGRESS_BOTTOM = 20.dp
private const val TRACK_ALPHA = 0.24f

/** «Degradado superior» del .fig: 170 de alto, negro puro del 70 % a nada. */
private val TOP_SCRIM_HEIGHT = 170.dp
private val TopScrim = Brush.verticalGradient(listOf(HbPalette.ScrimBlack.copy(alpha = 0.7f), Color.Transparent))
private const val SECONDS_PER_MINUTE = 60

/** Que 13,9999 s (coma flotante) se lea 0:14. */
private const val CLOCK_EPSILON = 1e-6
