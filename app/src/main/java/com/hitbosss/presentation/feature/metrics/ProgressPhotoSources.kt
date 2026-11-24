package com.hitbosss.presentation.feature.metrics

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.hitbosss.presentation.feature.auth.launchOrElse

/** Abre la cámara o el selector de fotos del sistema para una foto de progreso (M5); el resultado va al ViewModel. */
internal class PhotoSources(val openCamera: (target: String) -> Unit, val openGallery: () -> Unit)

/**
 * Cámara del sistema (`TakePicture` al `FileProvider`, con el permiso de cámara: la app lo declara para grabar Hits, así
 * que la cámara del sistema también lo exige) y selector de fotos del sistema (`PickVisualMedia`, solo imágenes, sin
 * permiso: B23). Sin app que los atienda, un aviso en vez de un cierre (`launchOrElse`).
 */
@Composable
internal fun rememberPhotoSources(onAction: (ProgressAction) -> Unit): PhotoSources {
    val action by rememberUpdatedState(onAction)
    val context = LocalContext.current
    // A dónde escribe la cámara mientras se pide el permiso (sobrevive a recrear la actividad).
    var cameraTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val noCamera = { action(ProgressAction.PhotoAppMissing(camera = true)) }
    val noGallery = { action(ProgressAction.PhotoAppMissing(camera = false)) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        action(ProgressAction.CameraResult(saved))
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val target = cameraTarget
        when {
            !granted -> action(ProgressAction.CameraDenied)
            target != null -> takePicture.launchOrElse(target.toUri(), noCamera)
        }
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) action(ProgressAction.PhotoPicked(uri.toString()))
    }
    return remember(takePicture, cameraPermission, pickPhoto) {
        PhotoSources(
            openCamera = { target ->
                cameraTarget = target
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
                if (granted) {
                    takePicture.launchOrElse(target.toUri(), noCamera)
                } else {
                    cameraPermission.launchOrElse(Manifest.permission.CAMERA, noCamera)
                }
            },
            openGallery = {
                pickPhoto.launchOrElse(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly), noGallery)
            },
        )
    }
}
