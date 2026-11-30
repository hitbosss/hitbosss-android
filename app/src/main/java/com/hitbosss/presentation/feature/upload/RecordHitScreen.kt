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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbEmptyAction
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbIconButton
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
    onRecorded: (clientHitId: String) -> Unit,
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
                is RecordHitEvent.Recorded -> recorded(event.clientHitId)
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
 * - Con permiso, siempre en oscuro sobre la cámara ([camera]): la guía «Graba tu Hit» antes de empezar (se acepta
 *   con su botón), la cámara en espera con el Botón grabar (F15.21) y el [HbRecordingHud] de cada paso mientras graba.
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
                    // En espera (F15.21): sin paso, tiempo ni píldora; aún no se graba.
                    val ready = state.step == RecordStep.Ready
                    HbRecordingHud(
                        step = when {
                            ready -> null
                            state.step == RecordStep.Plates -> HbRecordingStep.Plates
                            else -> HbRecordingStep.Lift
                        },
                        elapsed = if (ready) {
                            null
                        } else {
                            stringResource(
                                R.string.upload_record_elapsed,
                                state.elapsedSeconds / 60,
                                state.elapsedSeconds % 60,
                            )
                        },
                        stepLabel = when {
                            ready -> null
                            state.step == RecordStep.Plates ->
                                stringResource(R.string.upload_record_hud_plates, formatWeight(state.total, locale))
                            else -> stringResource(R.string.upload_record_hud_lift)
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
 * paso unidas por una línea; abajo, el botón de aceptar, que la cierra y deja la cámara en espera sin grabar (F15.21:
 * el Figma pone aquí el Botón grabar y la guía arrancaba la grabación; ahora la empieza el Botón grabar de la cámara).
 */
@Composable
private fun RecordGuide(onAction: (RecordHitAction) -> Unit) {
    val colors = HbTheme.colors
    Column(Modifier.fillMaxSize().background(colors.bgOverlay)) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(top = HbSpacing.xs, bottom = HbSpacing.xl),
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
                        modifier = Modifier.size(NOTE_ICON),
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
                        .width(HbBorder.thick)
                        .height(HbSpacing.lg)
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
        HbButton(
            text = stringResource(R.string.upload_record_guide_ok),
            onClick = { onAction(RecordHitAction.AcceptGuide) },
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = HbSpacing.screenHorizontal, end = HbSpacing.screenHorizontal, bottom = HbSpacing.md),
        )
    }
}

/**
 * Tarjeta de un paso de la guía (.fig): radio 24, borde `border/default` de 1 por dentro, 12 de margen (más el borde),
 * miniatura de 72 × 128 con radio 12, tag «Paso n», título y descripción.
 */
@Composable
private fun StepCard(number: Int, @DrawableRes image: Int, title: String, text: String) {
    val colors = HbTheme.colors
    val shape = RoundedCornerShape(HbRadius.xl)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.bgSurface)
            .border(HbBorder.thin, colors.borderDefault, shape)
            .padding(HbBorder.thin)
            .padding(start = HbSpacing.sm, top = HbSpacing.sm, bottom = HbSpacing.sm, end = HbSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.md),
    ) {
        Image(
            painter = painterResource(image),
            contentDescription = null,
            modifier = Modifier.size(STEP_IMAGE_WIDTH, STEP_IMAGE_HEIGHT).clip(RoundedCornerShape(HbRadius.sm)),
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

/** Miniatura de cada paso (72 × 128; la tarjeta mide 1 + 12 + 128 + 12 + 1 = 154) y la cámara de la nota (22). */
private val STEP_IMAGE_WIDTH = 72.dp
private val STEP_IMAGE_HEIGHT = 128.dp
private val NOTE_ICON = 22.dp
