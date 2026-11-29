package com.hitbosss.presentation.feature.hit.share

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.core.dev.devTestTagsAsResourceId
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbEdgeToEdgeDialogWindow
import com.hitbosss.presentation.designsystem.components.HbProgressBar
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.share.needsGalleryPermission
import com.hitbosss.presentation.feature.share.openAppSettings
import com.hitbosss.presentation.feature.share.performSuccessHaptic
import com.hitbosss.presentation.feature.share.rememberOffscreenCapture
import com.hitbosss.presentation.feature.share.toPngImage
import kotlinx.coroutines.launch

/**
 * Compartir Hit sobre la pantalla que lo pide (Ver Hit, modal «Hit publicado»): la hoja «Compartir Hit» (SHR-15), el
 * diálogo «Preparando tu vídeo» mientras se genera un vídeo (16.2, con la hoja oculta), el archivo a su app o a la hoja
 * del sistema, la galería (en Android 8–9 pide antes el permiso, como el cromo) y los avisos.
 *
 * Los avisos de la hoja salen en un Toast **dentro** de ella, abajo (B31; el Figma los pinta arriba): «Enlace copiado»
 * (solo hasta Android 12, en 13+ avisa el sistema, Q20), «Vídeo guardado en la galería» / «Imagen guardada en la
 * galería» con «Ver» (16.7), «No se pudo preparar el vídeo» con «Reintentar» (16.6) y los de error. El de no poder
 * leer el Hit (con la hoja ya cerrada), en el del shell ([toastHostState]).
 */
@Composable
fun ShareHitHost(viewModel: ShareHitViewModel, toastHostState: SnackbarHostState = LocalHbToastHostState.current) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    val errors = rememberHbErrorToasts(toastHostState)
    val sheetToasts = remember { SnackbarHostState() }
    val sheetErrors = rememberHbErrorToasts(sheetToasts)
    val copiedMessage = stringResource(R.string.hit_share_link_copied)
    val prepareError = stringResource(R.string.hit_share_prepare_error)
    val videoSaved = stringResource(R.string.hit_share_video_saved)
    val imageSaved = stringResource(R.string.hit_share_image_saved)
    val saveError = stringResource(R.string.hit_share_save_error)
    val viewLabel = stringResource(R.string.hit_share_view)
    val settingsLabel = stringResource(R.string.hit_share_settings)
    val chooserTitle = stringResource(R.string.hit_share_chooser)
    val scope = rememberCoroutineScope()
    val capture = rememberOffscreenCapture()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.onAction(
            if (granted) ShareHitAction.ShareTo(ShareHitDestination.Save) else ShareHitAction.SavePermissionDenied,
        )
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ShareHitEvent.Send -> context.send(event.media, event.target, chooserTitle)
                is ShareHitEvent.RenderImage -> scope.launch {
                    val image = capture.capture(event.format.width, event.format.height)?.toPngImage()
                    viewModel.onImageRendered(event.format, image)
                }
                is ShareHitEvent.Failed -> scope.launch {
                    // Con la hoja abierta, dentro de ella; si no (no se pudo leer el Hit), en el del shell.
                    (if (viewModel.state.value.sheet != null) sheetErrors else errors).show(event.error)
                }
                is ShareHitEvent.PrepareFailed -> scope.launch {
                    sheetErrors.show(event.error, onRetry = { viewModel.onAction(ShareHitAction.Retry) }, message = prepareError)
                }
                is ShareHitEvent.Saved -> {
                    view.performSuccessHaptic()
                    scope.launch {
                        val result = sheetToasts.showHbToast(
                            HbToastType.Success,
                            if (event.video) videoSaved else imageSaved,
                            actionLabel = viewLabel.takeIf { event.uri != null },
                        )
                        if (result == SnackbarResult.ActionPerformed) event.uri?.let { context.view(it, event.video) }
                    }
                }
                is ShareHitEvent.SaveFailed -> scope.launch {
                    val result = sheetToasts.showHbToast(
                        HbToastType.Error,
                        saveError,
                        actionLabel = settingsLabel.takeIf { event.permissionDenied },
                    )
                    if (result == SnackbarResult.ActionPerformed) context.openAppSettings()
                }
                is ShareHitEvent.CopyLink -> {
                    clipboard.setText(AnnotatedString(event.url))
                    view.performSuccessHaptic()
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        scope.launch { sheetToasts.showHbToast(HbToastType.Success, copiedMessage) }
                    }
                }
            }
        }
    }
    val preparing = state.preparing
    state.sheet?.let { sheet ->
        // La imagen del formato abierto (o la que se está preparando), dibujada fuera de la pantalla para el PNG.
        val image = sheet.pendingImage ?: sheet.format.image
        val hit = sheet.hit
        if (image != null && hit != null) {
            ShareHitImageOffscreen(image, rememberShareHitImageContent(image, hit, sheet.rankingTotal), capture)
        }
        // Las vistas previas se quedan pintadas mientras la hoja está oculta («Preparando»).
        val previews = rememberShareHitVideoPreviews(sheet.hit, sheet.rankingTotal, SHARE_VIDEO_TILE_WIDTH, SHARE_VIDEO_TILE_HEIGHT)
        if (preparing == null) {
            ShareHitSheet(
                sheet = sheet,
                toasts = sheetToasts,
                onAction = { action ->
                    if (action == ShareHitAction.ShareTo(ShareHitDestination.Save) && sheet.canShare && context.needsGalleryPermission()) {
                        permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        viewModel.onAction(action)
                    }
                },
                videoPreviews = previews,
            )
        }
    }
    preparing?.let { progress -> ShareHitPreparingDialog(progress = { progress }, onCancel = viewModel::cancel) }
}

/**
 * «Preparando tu vídeo» (Sharering 16.2): tarjeta centrada de 300 (`bg/surface`, radio 24, padding 24, 16 entre
 * piezas) sobre el velo `bg/overlay`, en su ventana como [com.hitbosss.presentation.designsystem.components.HbDialog]:
 * título (Title/S), texto (Body/S `content/secondary`), la barra de progreso real del DS (la ficha manda en su
 * aspecto: 4 de alto, A20) y «Cancelar» (Tertiary M a todo el ancho). Atrás también cancela; tocar el velo, nada (no
 * se pierde el vídeo por un toque).
 */
@Composable
fun ShareHitPreparingDialog(progress: () -> Float, onCancel: () -> Unit) {
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        HbEdgeToEdgeDialogWindow()
        HbSystemBars()
        val title = stringResource(R.string.hit_share_preparing_title)
        Box(
            Modifier
                .fillMaxSize()
                .devTestTagsAsResourceId()
                .background(HbTheme.colors.bgOverlay)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .widthIn(max = PREPARING_WIDTH)
                    .fillMaxWidth()
                    .padding(horizontal = HbSpacing.md)
                    .background(HbTheme.colors.bgSurface, PreparingShape)
                    // Un toque en la tarjeta no llega al velo.
                    .pointerInput(Unit) { detectTapGestures { } }
                    .semantics { paneTitle = title }
                    .padding(HbSpacing.xl)
                    .testTag("hit_share_preparing"),
                verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
            ) {
                // El Figma recorta el título a su altura de mayúsculas (11): la línea de 20 sobresale sin ocupar sitio.
                Box(Modifier.fillMaxWidth().height(PREPARING_TITLE_HEIGHT), contentAlignment = Alignment.CenterStart) {
                    HbText(title, HbTheme.type.titleS, modifier = Modifier.wrapContentHeight(unbounded = true))
                }
                HbText(
                    stringResource(R.string.hit_share_preparing_message),
                    HbTheme.type.bodyS,
                    color = HbTheme.colors.contentSecondary,
                )
                HbProgressBar(progress = progress, modifier = Modifier.testTag("hit_share_progress"))
                // El botón M mide 36 y reserva 48 de zona táctil: el hueco es el de lo visible (como HbDialog).
                Box(Modifier.fillMaxWidth().height(HbButtonSize.M.height), contentAlignment = Alignment.Center) {
                    HbButton(
                        text = stringResource(R.string.common_cancel),
                        onClick = onCancel,
                        type = HbButtonType.Tertiary,
                        size = HbButtonSize.M,
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(unbounded = true)
                            .testTag("hit_share_cancel"),
                    )
                }
            }
        }
    }
}

/**
 * `ACTION_SEND` de [media] (con `ClipData` y título para la vista previa de la hoja del sistema) a [target]: directo a
 * su app o al editor de Stories; si no la abre (o es [ShareHitTarget.System]), la hoja del sistema.
 */
private fun Context.send(media: ShareHitMedia, target: ShareHitTarget, chooserTitle: String) {
    val uri = when (media) {
        is ShareHitMedia.Video -> FileProvider.getUriForFile(this, "$packageName.fileprovider", media.file)
        is ShareHitMedia.Image -> media.uri
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = media.mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TITLE, chooserTitle)
        clipData = ClipData.newRawUri(chooserTitle, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val direct = when (target) {
        ShareHitTarget.System -> null
        is ShareHitTarget.App -> Intent(send).setPackage(target.packageName)
        is ShareHitTarget.InstagramStory -> instagramStory(uri, media, target)
    }
    if (direct != null) {
        try {
            startActivity(direct)
            return
        } catch (_: ActivityNotFoundException) {
            // Desinstalada entre medias o no lo acepta: la hoja del sistema.
        }
    }
    runCatching { startActivity(Intent.createChooser(send, chooserTitle)) }
}

/**
 * El editor de Stories de Instagram (`com.instagram.share.ADD_TO_STORY`, con el App ID): Minimal como sticker que se
 * mueve y cambia de tamaño (16.5); el vídeo y las tarjetas, de fondo (16.3).
 */
private fun Context.instagramStory(uri: Uri, media: ShareHitMedia, target: ShareHitTarget.InstagramStory): Intent {
    val sticker = media is ShareHitMedia.Image && media.format == ShareHitImageFormat.Minimal
    grantUriPermission(target.packageName, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return Intent(INSTAGRAM_ADD_TO_STORY).apply {
        // Los dos nombres del App ID: el de siempre y el de la documentación actual de Meta.
        putExtra(INSTAGRAM_SOURCE_APPLICATION, target.appId)
        putExtra(INSTAGRAM_APPLICATION_ID, target.appId)
        if (sticker) {
            type = media.mimeType
            putExtra(INSTAGRAM_STICKER, uri)
        } else {
            setDataAndType(uri, media.mimeType)
        }
        setPackage(target.packageName)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

/** «Ver» del aviso de guardado: el vídeo o la imagen en la galería (o la app que lo abra). */
private fun Context.view(uri: Uri, video: Boolean) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, if (video) "video/mp4" else "image/png")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { startActivity(intent) }
}

/** Medidas del marco 16.2 («Generando»): 300 de ancho, radio 24 y el título a su altura de mayúsculas. */
private val PREPARING_WIDTH = 300.dp + HbSpacing.md * 2
private val PREPARING_TITLE_HEIGHT = 11.dp
private val PreparingShape = RoundedCornerShape(HbRadius.xl)

private const val INSTAGRAM_ADD_TO_STORY = "com.instagram.share.ADD_TO_STORY"
private const val INSTAGRAM_SOURCE_APPLICATION = "source_application"
private const val INSTAGRAM_APPLICATION_ID = "com.instagram.platform.extra.APPLICATION_ID"
private const val INSTAGRAM_STICKER = "interactive_asset_uri"
