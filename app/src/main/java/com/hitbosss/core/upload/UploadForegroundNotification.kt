package com.hitbosss.core.upload

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import com.hitbosss.R

/**
 * Notificación del servicio en primer plano de la subida: plantilla del sistema con «Subiendo HIT…» y la barra de
 * progreso. Es lo mínimo que exige `ForegroundInfo`; los 5 estados, las acciones (Cancelar / Ver) y los canales
 * definitivos son de F5.2c (`UploadNotifications`), que sustituye a este fichero.
 */
object UploadForegroundNotification {
    /** El mismo canal que la subida de la 3.x: el usuario conserva cómo lo tuviera configurado. */
    const val CHANNEL_ID = "hit_upload_v3"
    const val NOTIFICATION_ID = 2001

    /** [progress] de 0 a 1; `null` = indeterminado (preparando, creando). */
    fun build(context: Context, progress: Float?): Notification {
        ensureChannel(context)
        val percent = progress?.let { (it.coerceIn(0f, 1f) * 100).toInt() }
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentTitle(context.getString(R.string.upload_notif_title))
            .setProgress(100, percent ?: 0, percent == null)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .build()
    }

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        // Igual que el canal de la 3.x: visible en bloqueo y sin sonido ni vibración en cada progreso.
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.upload_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(null, null)
            enableVibration(false)
        }
        nm.createNotificationChannel(channel)
    }
}
