package com.hitbosss.presentation.feature.share

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbEmptyAction
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType

/** La app tiene el permiso de cámara. */
fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

/** El sistema aún puede preguntar por la cámara (si no, «Dar permiso» lleva a los ajustes de la app: [openAppSettings]). */
fun Context.canAskCamera(): Boolean =
    findActivity()?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * «Necesitamos tu cámara» (Ajustes 01.7; también las fotos de progreso, MTF-13.6 con la cámara): Empty State Permiso
 * con «Dar permiso» ([onGrant]: vuelve a pedir el permiso o abre los ajustes de la app) y «Ahora no» ([onDismiss]).
 */
@Composable
fun CameraPermissionState(onGrant: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    HbEmptyState(
        type = HbEmptyStateType.Permission,
        title = stringResource(R.string.upload_camera_permission_title),
        message = stringResource(R.string.settings_edit_camera_message),
        modifier = modifier,
        primaryAction = HbEmptyAction(stringResource(R.string.upload_camera_permission_grant), onGrant),
        secondaryAction = HbEmptyAction(stringResource(R.string.upload_camera_permission_not_now), onDismiss),
    )
}
