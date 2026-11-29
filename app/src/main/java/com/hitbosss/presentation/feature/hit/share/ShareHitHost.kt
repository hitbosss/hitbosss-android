package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbProgressBar
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.share.rememberOffscreenCapture
import com.hitbosss.presentation.feature.share.toPngImage
import kotlinx.coroutines.launch
import java.io.File

/**
 * Compartir Hit sobre la pantalla que lo pide (Ver Hit, modal «Hit publicado»): la hoja «Compartir Hit» (SHR-15) con
 * «Copiar enlace» (portapapeles y háptica de éxito; el Toast «Enlace copiado», dentro de la hoja, solo hasta Android 12:
 * en 13+ avisa el sistema, Q20), las vistas previas de los vídeos, la hoja mientras se genera el vídeo, la hoja de
 * compartir del sistema con el MP4 o con el PNG de una imagen (dibujada fuera de la pantalla, [ShareHitImageOffscreen])
 * y el Toast de error.
 */
@Composable
fun ShareHitHost(viewModel: ShareHitViewModel, toastHostState: SnackbarHostState = LocalHbToastHostState.current) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    val errors = rememberHbErrorToasts(toastHostState)
    val sheetToasts = remember { SnackbarHostState() }
    val copiedMessage = stringResource(R.string.hit_share_link_copied)
    val scope = rememberCoroutineScope()
    val capture = rememberOffscreenCapture()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ShareHitEvent.Share -> context.shareVideo(event.file)
                is ShareHitEvent.RenderImage -> scope.launch {
                    val image = capture.capture(event.format.width, event.format.height)?.toPngImage()
                    viewModel.onImageRendered(event.format, image)
                }
                is ShareHitEvent.ShareImage -> context.shareImage(event.uri)
                is ShareHitEvent.Failed -> scope.launch { errors.show(event.error) }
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
    state.sheet?.let { sheet ->
        // La imagen del formato abierto (o la que se está preparando), dibujada fuera de la pantalla para el PNG.
        val image = sheet.pendingImage ?: sheet.format.image
        val hit = sheet.hit
        if (image != null && hit != null) {
            ShareHitImageOffscreen(image, rememberShareHitImageContent(image, hit, sheet.rankingTotal), capture)
        }
        val previews = rememberShareHitVideoPreviews(sheet.hit, sheet.rankingTotal, SHARE_VIDEO_TILE_WIDTH, SHARE_VIDEO_TILE_HEIGHT)
        ShareHitSheet(sheet = sheet, toasts = sheetToasts, onAction = viewModel::onAction, videoPreviews = previews)
    }
    state.preparing?.let { progress -> ShareHitPreparingSheet(progress = { progress }, onCancel = viewModel::cancel) }
}

/**
 * Hoja mientras se genera el vídeo (no dibujada: B6, Q38 «hoja con progreso»): título, texto, la barra de progreso del
 * DS y «Cancelar». Cerrarla (atrás o tocando fuera) también cancela.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareHitPreparingSheet(progress: () -> Float, onCancel: () -> Unit) {
    HbModalSheet(
        onDismissRequest = onCancel,
        title = stringResource(R.string.hit_share_preparing_title),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        // Sin «Cerrar»: ya está «Cancelar».
        showClose = false,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = HbSpacing.md)
                .padding(bottom = HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            HbText(
                stringResource(R.string.hit_share_preparing_message),
                HbTheme.type.bodyM,
                color = HbTheme.colors.contentSecondary,
            )
            HbProgressBar(progress = progress, modifier = Modifier.testTag("hit_share_progress"))
            HbButton(
                text = stringResource(R.string.common_cancel),
                onClick = onCancel,
                type = HbButtonType.Secondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hit_share_cancel"),
            )
        }
    }
}

/** `ACTION_SEND` `image/png` con el `content://` del FileProvider (provisional hasta F15.13d: la hoja del sistema). */
private fun Context.shareImage(uri: Uri) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { startActivity(Intent.createChooser(intent, getString(R.string.hit_share_chooser))) }
}

/** `ACTION_SEND` `video/mp4` con el `content://` del FileProvider (la carpeta `shared/` de la caché). */
private fun Context.shareVideo(file: File) {
    val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "video/mp4"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { startActivity(Intent.createChooser(intent, getString(R.string.hit_share_chooser))) }
}
