package com.hitbosss.presentation.feature.upload

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hitbosss.R
import com.hitbosss.core.format.formatWeight
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Weight
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbEmptyAction
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbIconButton
import com.hitbosss.presentation.designsystem.components.HbRecordState
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbTag
import com.hitbosss.presentation.designsystem.components.HbTagType
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import kotlinx.coroutines.launch
import java.io.File

/**
 * La grabación conectada a su ViewModel y a la cámara ([HitCamera]): permisos (cámara y micrófono juntos al entrar,
 * UPL-09.A1), enlazar la cámara con la lente elegida, empezar y parar cuando lo pide el ViewModel, pasarle el tiempo
 * grabado y el vídeo cerrado, y terminar la grabación si la app pasa a segundo plano. La navegación la pone el grafo.
 *
 * @param onRecorded el borrador ya está guardado: a revisarlo.
 */
@Composable
fun RecordHitRoute(
    onClose: () -> Unit,
    onRecorded: (clientHitId: String, video: File, exercise: ExerciseId, total: Weight) -> Unit,
    viewModel: RecordHitViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val close by rememberUpdatedState(onClose)
    val recorded by rememberUpdatedState(onRecorded)
    val toasts = LocalHbToastHostState.current
    val scope = rememberCoroutineScope()
    val limitMessage = stringResource(R.string.upload_record_limit_reached, maxDuration())
    val failedMessage = stringResource(R.string.common_unexpected_error_msg)
    val retryLabel = stringResource(R.string.ds_empty_retry)
    // La cámara y la grabación viven lo que la entrada de navegación (sobreviven a recrear la actividad); la vista
    // previa, lo que la composición.
    val cameraHolder = viewModel<HitCameraHolder>()
    val camera = cameraHolder.camera
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    val activity = remember(context) { context.findActivity() }

    // Vertical mientras dura la grabación: girar el móvil no recrea la pantalla ni corta el vídeo. Al recrear la
    // actividad por otro cambio de configuración no se suelta (la pantalla nueva lo vuelve a pedir). La orientación de
    // antes se lee solo la primera vez y vive en el holder: si no, tras recrear se «restauraría» el propio bloqueo.
    DisposableEffect(activity) {
        if (activity != null && cameraHolder.orientationBeforeLock == null) {
            cameraHolder.orientationBeforeLock = activity.requestedOrientation
        }
        @SuppressLint("SourceLockedOrientationActivity") // solo mientras se graba: girar no debe cortar el vídeo
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose {
            val previous = cameraHolder.orientationBeforeLock
            if (activity != null && previous != null && !activity.isChangingConfigurations) {
                activity.requestedOrientation = previous
            }
        }
    }

    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.onAction(context.permissionsChecked(afterRequest = true))
    }

    // Al entrar y al volver de Ajustes del sistema (UPL-09.A1: «al volver con permiso → UPL-09.3»).
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAction(context.permissionsChecked(afterRequest = false))
                // Solo salir de verdad (inicio, otra app, bloqueo) termina la grabación; un cambio de configuración
                // (multiventana, tema, fuente, idioma) recrea la actividad y la grabación sigue.
                Lifecycle.Event.ON_STOP -> if (activity?.isChangingConfigurations != true) {
                    viewModel.onAction(RecordHitAction.Interrupted)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.permission, state.lens) {
        if (state.permission != RecordPermission.Granted) return@LaunchedEffect
        runCatching { camera.bind(lifecycleOwner, state.lens, previewView) }
            .onFailure { Log.w(TAG, "No se pudo abrir la cámara: ${it.javaClass.simpleName}") }
    }

    // La pantalla no se apaga mientras se graba.
    val view = LocalView.current
    DisposableEffect(state.recording) {
        view.keepScreenOn = state.recording
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                RecordHitEvent.RequestPermissions ->
                    permissions.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                RecordHitEvent.OpenAppSettings -> context.openAppSettings()
                is RecordHitEvent.StartRecording -> runCatching {
                    camera.start(event.file, event.withAudio) { e -> e.toAction(event.file)?.let(viewModel::onAction) }
                }.onFailure {
                    Log.w(TAG, "No se pudo empezar a grabar: ${it.javaClass.simpleName}")
                    viewModel.onAction(RecordHitAction.RecordingFinalized(event.file, 0, failed = true))
                }
                RecordHitEvent.StopRecording -> camera.stop()
                is RecordHitEvent.Recorded -> recorded(event.clientHitId, event.video, event.exercise, event.total)
                is RecordHitEvent.LimitReached -> scope.launch { toasts.showHbToast(HbToastType.Info, limitMessage) }
                is RecordHitEvent.Failed -> scope.launch {
                    val result = toasts.showHbToast(
                        HbToastType.Error,
                        failedMessage,
                        actionLabel = retryLabel.takeIf { event.canRetry },
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.onAction(RecordHitAction.RetrySave)
                }
                RecordHitEvent.Close -> close()
            }
        }
    }

    BackHandler { viewModel.onAction(RecordHitAction.Back) }
    RecordHitScreen(
        state = state,
        onAction = viewModel::onAction,
        camera = { AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize()) },
    )
}

/**
 * La grabación, pasiva (upload.md UPL-09.3, 09.4, 09.5 y 09.A1):
 * - Sin permiso de cámara: «Necesitamos tu cámara» (Empty State Permiso del DS) con el tema de la app.
 * - Con permiso, siempre en oscuro sobre la cámara ([camera]): la guía «Graba tu Hit» antes de empezar y el
 *   [HbRecordingHud] de cada paso mientras graba.
 * Mientras se pide el permiso, fondo negro.
 */
@Composable
fun RecordHitScreen(
    state: RecordHitUiState,
    onAction: (RecordHitAction) -> Unit,
    modifier: Modifier = Modifier,
    camera: @Composable () -> Unit = {},
) {
    when (state.permission) {
        RecordPermission.Denied -> CameraPermission(onAction, modifier)
        RecordPermission.Unknown -> HbTheme(darkTheme = true) {
            HbSystemBars(style = HbStatusBarStyle.Light, navigationBarStyle = HbStatusBarStyle.Light)
            Box(modifier.fillMaxSize().background(HbTheme.colors.bgCanvas))
        }
        RecordPermission.Granted -> HbTheme(darkTheme = true) {
            HbSystemBars(style = HbStatusBarStyle.Light, navigationBarStyle = HbStatusBarStyle.Light)
            Box(modifier.fillMaxSize().background(HbTheme.colors.bgCanvas)) {
                camera()
                if (state.step == RecordStep.Guide) {
                    RecordGuide(onAction)
                } else {
                    val locale = hbResourceLocale()
                    HbRecordingHud(
                        step = if (state.step == RecordStep.Plates) HbRecordingStep.Plates else HbRecordingStep.Lift,
                        elapsed = stringResource(
                            R.string.upload_record_elapsed,
                            state.elapsedSeconds / 60,
                            state.elapsedSeconds % 60,
                        ),
                        stepLabel = if (state.step == RecordStep.Plates) {
                            stringResource(R.string.upload_record_hud_plates, formatWeight(state.total, locale))
                        } else {
                            stringResource(R.string.upload_record_hud_lift)
                        },
                        buttonState = state.buttonState,
                        onBack = { onAction(RecordHitAction.Back) },
                        onSwitchCamera = { onAction(RecordHitAction.SwitchCamera) },
                        onRecordButton = { onAction(RecordHitAction.RecordButton) },
                    )
                }
            }
        }
    }
}

/**
 * «Graba tu Hit» (UPL-09.3): velo oscuro sobre la cámara, ←, título, la nota con la cámara roja y las dos tarjetas de
 * paso unidas por una línea; abajo, «Empezar grabación» en el mismo sitio que el botón del HUD.
 */
@Composable
private fun RecordGuide(onAction: (RecordHitAction) -> Unit) {
    val colors = HbTheme.colors
    Box(Modifier.fillMaxSize().background(colors.bgOverlay)) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(top = HbSpacing.xs, bottom = GUIDE_BOTTOM_SPACE),
        ) {
            HbIconButton(
                icon = painterResource(HbIcons.ArrowBack),
                contentDescription = stringResource(R.string.common_back),
                onClick = { onAction(RecordHitAction.Back) },
                modifier = Modifier.padding(horizontal = HbSpacing.xs2),
                size = HbButtonSize.L,
            )
            Column(Modifier.padding(horizontal = HbSpacing.screenHorizontal)) {
                Spacer(Modifier.height(HbSpacing.sm))
                HbText(
                    text = stringResource(R.string.upload_record_guide_title),
                    style = HbTheme.type.displayXl,
                    modifier = Modifier.semantics { heading() },
                    color = colors.contentPrimary,
                )
                Spacer(Modifier.height(HbSpacing.xs))
                Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
                    Icon(
                        painter = painterResource(HbIcons.VideocamFill),
                        contentDescription = null,
                        modifier = Modifier.padding(top = HbSpacing.xs3).size(NOTE_ICON),
                        tint = colors.contentBrand,
                    )
                    HbText(
                        text = stringResource(R.string.upload_record_guide_note),
                        style = HbTheme.type.bodyLSemiBold,
                        color = colors.contentPrimary,
                    )
                }
                Spacer(Modifier.height(HbSpacing.xl))
                StepCard(
                    number = 1,
                    image = R.drawable.im_record_step_plates,
                    title = stringResource(R.string.upload_record_step_plates_title),
                    text = stringResource(R.string.upload_record_step_plates_text),
                )
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(HbBorder.thin)
                        .height(HbSpacing.xl)
                        .background(colors.borderStrong),
                )
                StepCard(
                    number = 2,
                    image = R.drawable.im_record_step_lift,
                    title = stringResource(R.string.upload_record_step_lift_title),
                    text = stringResource(R.string.upload_record_step_lift_text),
                )
            }
        }
        RecordControls(
            buttonState = HbRecordState.Start,
            onRecordButton = { onAction(RecordHitAction.RecordButton) },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** Tarjeta de un paso de la guía: miniatura de 72 × 128, tag «Paso n», título y descripción. */
@Composable
private fun StepCard(number: Int, @DrawableRes image: Int, title: String, text: String) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(STEP_CARD_RADIUS)
    Row(
        Modifier
            .fillMaxWidth()
            .height(STEP_CARD_HEIGHT)
            .clip(shape)
            .background(colors.bgSurface)
            .padding(HbSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.md),
    ) {
        Image(
            painter = painterResource(image),
            contentDescription = null,
            modifier = Modifier.size(STEP_IMAGE_WIDTH, STEP_IMAGE_HEIGHT).clip(RoundedCornerShape(HbRadius.xs)),
            contentScale = ContentScale.Crop,
        )
        Column {
            HbTag(text = stringResource(R.string.upload_record_step, number), type = HbTagType.Brand)
            Spacer(Modifier.height(HbSpacing.xs2))
            HbText(text = title, style = HbTheme.type.titleL, color = colors.contentPrimary)
            Spacer(Modifier.height(HbSpacing.xs2))
            HbText(text = text, style = HbTheme.type.bodyS, color = colors.contentSecondary)
        }
    }
}

/** «Necesitamos tu cámara» (UPL-09.A1): pantalla del tema de la app con el Empty State Permiso centrado. */
@Composable
private fun CameraPermission(onAction: (RecordHitAction) -> Unit, modifier: Modifier) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    Box(
        modifier
            .fillMaxSize()
            .background(HbTheme.colors.bgCanvas)
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
    ) {
        HbEmptyState(
            type = HbEmptyStateType.Permission,
            title = stringResource(R.string.upload_camera_permission_title),
            message = stringResource(R.string.upload_camera_permission_text),
            primaryAction = HbEmptyAction(stringResource(R.string.upload_camera_permission_grant)) {
                onAction(RecordHitAction.GrantPermission)
            },
            secondaryAction = HbEmptyAction(stringResource(R.string.upload_camera_permission_not_now)) {
                onAction(RecordHitAction.NotNow)
            },
        )
    }
}

/** «2:30». */
private fun maxDuration(): String =
    "${RecordHitViewModel.MAX_SECONDS / 60}:${"%02d".format(RecordHitViewModel.MAX_SECONDS % 60)}"

private fun Context.permissionsChecked(afterRequest: Boolean) = RecordHitAction.PermissionsChecked(
    camera = granted(Manifest.permission.CAMERA),
    microphone = granted(Manifest.permission.RECORD_AUDIO),
    canAskAgain = findActivity()?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true,
    afterRequest = afterRequest,
)

private fun Context.granted(permission: String) =
    checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Context.openAppSettings() {
    runCatching {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/** Lo que cuenta la cámara, como acción del ViewModel. */
private fun VideoRecordEvent.toAction(file: File): RecordHitAction? {
    val nanos = recordingStats.recordedDurationNanos
    return when (this) {
        is VideoRecordEvent.Status -> RecordHitAction.RecordingProgress(nanos)
        is VideoRecordEvent.Finalize -> RecordHitAction.RecordingFinalized(
            file = file,
            durationNanos = nanos,
            failed = error == VideoRecordEvent.Finalize.ERROR_NO_VALID_DATA ||
                error == VideoRecordEvent.Finalize.ERROR_INVALID_OUTPUT_OPTIONS ||
                !file.exists() || file.length() == 0L,
            durationLimitReached = error == VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED,
        )
        else -> null
    }
}

private const val TAG = "HitbosssRecord"

/** Miniatura de cada paso (72 × 128, radio 8) y la tarjeta (150 de alto, radio ≈ 20). */
private val STEP_IMAGE_WIDTH = 72.dp
private val STEP_IMAGE_HEIGHT = 128.dp
private val STEP_CARD_HEIGHT = 150.dp
private val STEP_CARD_RADIUS = 20.dp
private val NOTE_ICON = 20.dp

/** Hueco bajo la guía para que el botón no tape la última tarjeta al desplazar. */
private val GUIDE_BOTTOM_SPACE = 160.dp
