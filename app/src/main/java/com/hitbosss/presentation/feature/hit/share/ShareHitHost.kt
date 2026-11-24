package com.hitbosss.presentation.feature.hit.share

import android.content.Context
import android.content.Intent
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbProgressBar
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.rememberHbErrorToasts
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlinx.coroutines.launch
import java.io.File

/**
 * Compartir Hit sobre la pantalla que lo pide (Ver Hit, modal «Hit publicado»): la hoja mientras se genera el vídeo, la
 * hoja de compartir del sistema con el MP4 y el Toast de error.
 */
@Composable
fun ShareHitHost(viewModel: ShareHitViewModel, toastHostState: SnackbarHostState = LocalHbToastHostState.current) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val errors = rememberHbErrorToasts(toastHostState)
    val scope = rememberCoroutineScope()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is ShareHitEvent.Share -> context.shareVideo(event.file)
                is ShareHitEvent.Failed -> scope.launch { errors.show(event.error) }
            }
        }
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
