package com.hitbosss.core.upload

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Permiso de notificaciones de la subida (B54): se pide **la primera vez** que se pulsa «Publicar Hit» (Android 13+);
 * si se deniega, la subida sigue igual (el progreso se ve en la app).
 */
interface UploadNotificationPermission {
    /** Hay que pedirlo ahora: Android 13+, sin conceder y sin haberlo pedido antes al publicar. */
    fun shouldAsk(): Boolean

    /** Ya se ha pedido una vez: no se vuelve a pedir al publicar. */
    fun markAsked()
}

class AndroidUploadNotificationPermission @Inject constructor(
    @ApplicationContext private val context: Context,
) : UploadNotificationPermission {

    private val prefs get() = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun shouldAsk(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !prefs.getBoolean(KEY_ASKED, false)

    override fun markAsked() {
        prefs.edit().putBoolean(KEY_ASKED, true).apply()
    }

    private companion object {
        const val PREFS = "hit_upload"
        const val KEY_ASKED = "notifications_asked_on_publish"
    }
}
