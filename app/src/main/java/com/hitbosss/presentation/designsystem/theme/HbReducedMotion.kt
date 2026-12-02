package com.hitbosss.presentation.designsystem.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * «Quitar animaciones» (Ajustes › Accesibilidad) = escala de animaciones 0 (ANI-HP §9, login.md «Reducir movimiento»).
 * Lo usan el modal de Hit publicado y el gesto de los tutoriales.
 */
@Composable
fun rememberAnimationsRemoved(): Boolean {
    val context = LocalContext.current
    return remember(context) { context.animationsRemoved() }
}

private fun Context.animationsRemoved(): Boolean =
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
