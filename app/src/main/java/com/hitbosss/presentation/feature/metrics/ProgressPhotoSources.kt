package com.hitbosss.presentation.feature.metrics

import android.Manifest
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
import androidx.core.net.toUri
import com.hitbosss.presentation.feature.auth.launchOrElse
import com.hitbosss.presentation.feature.share.canAskCamera
import com.hitbosss.presentation.feature.share.hasCameraPermission

/**
 * Abre la cámara o el selector de fotos del sistema para una foto de progreso (M5); el resultado va al ViewModel con la
 * foto que se reemplaza (`replacing`, D9; `null` = una nueva). [requestCameraPermission]: «Dar permiso» de «Necesitamos
 * tu cámara» (MTF-13.6) cuando el sistema aún puede preguntar.
 */
internal class PhotoSources(
    val openCamera: (target: String, replacing: Long?) -> Unit,
    val openGallery: (replacing: Long?) -> Unit,
    val requestCameraPermission: () -> Unit,
)

/**
 * Cámara del sistema (`TakePicture` al `FileProvider`, con el permiso de cámara: la app lo declara para grabar Hits, así
 * que la cámara del sistema también lo exige) y selector de fotos del sistema (`PickVisualMedia`, solo imágenes, sin
 * permiso: B23). Sin app que los atienda, un aviso en vez de un cierre (`launchOrElse`). La respuesta del permiso va al
 * ViewModel: concedido, vuelve a abrir la cámara; negado, «Necesitamos tu cámara» (como Editar perfil).
 */
@Composable
internal fun rememberPhotoSources(onAction: (ProgressAction) -> Unit): PhotoSources {
    val action by rememberUpdatedState(onAction)
    val context = LocalContext.current
    // La foto que se reemplaza mientras la cámara, el permiso o el selector están abiertos (sobrevive a recrear la
    // actividad).
    var replacing by rememberSaveable { mutableStateOf<Long?>(null) }
    val noCamera = { action(ProgressAction.PhotoAppMissing(camera = true)) }
    val noGallery = { action(ProgressAction.PhotoAppMissing(camera = false)) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        action(ProgressAction.CameraResult(saved, replacing))
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        action(
            if (granted) {
                ProgressAction.CameraPermissionGranted(replacing)
            } else {
                ProgressAction.CameraDenied(canAskAgain = context.canAskCamera(), replacing = replacing)
            },
        )
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) action(ProgressAction.PhotoPicked(uri.toString(), replacing))
    }
    return remember(takePicture, cameraPermission, pickPhoto) {
        PhotoSources(
            openCamera = { target, photo ->
                replacing = photo
                if (context.hasCameraPermission()) {
                    takePicture.launchOrElse(target.toUri(), noCamera)
                } else {
                    cameraPermission.launchOrElse(Manifest.permission.CAMERA, noCamera)
                }
            },
            openGallery = { photo ->
                replacing = photo
                pickPhoto.launchOrElse(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly), noGallery)
            },
            requestCameraPermission = { cameraPermission.launchOrElse(Manifest.permission.CAMERA, noCamera) },
        )
    }
}
