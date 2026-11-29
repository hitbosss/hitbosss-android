package com.hitbosss.core.upload

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.testing.UploadTestKit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * [UploadNotifications.build] antes de Android 16 (Robolectric 4.14 corre en la 35): la notificación de progreso normal,
 * sin petición de Live Update ni texto del chip. El `Notification.Builder` de Android 16 no se puede ejecutar aquí; sí
 * que, si falla al construirse, se cae a la notificación normal (con `sdkInt` forzado a 36).
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES")
class UploadNotificationsTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val hit = UploadTestKit.prepared(PendingHitState.Uploading, hitId = 812)

    @Before
    fun grantNotifications() {
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @Test
    fun `antes de Android 16 Subiendo es la notificacion de progreso normal sin Live Update`() {
        val notification = UploadNotifications(context).build(UploadNotice.Uploading(hit, 0.65f))

        assertNotPromoted(notification)
        assertEquals(65, notification.extras.getInt(Notification.EXTRA_PROGRESS))
        assertEquals(100, notification.extras.getInt(Notification.EXTRA_PROGRESS_MAX))
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT != 0)
    }

    @Test
    fun `antes de Android 16 Sin conexion por show es fija y sin Live Update`() {
        UploadNotifications(context).show(UploadNotice.WaitingNetwork(hit, 0.65f))

        val manager = context.getSystemService(NotificationManager::class.java)
        val notification = shadowOf(manager).getNotification(hit.clientHitId, UploadNotifications.STATUS_ID)
        assertNotNull(notification)
        assertNotPromoted(notification)
        assertEquals(UploadNotifications.PROGRESS_CHANNEL_ID, notification.channelId)
        assertEquals(65, notification.extras.getInt(Notification.EXTRA_PROGRESS))
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT != 0)
    }

    @Test
    fun `Hit publicado va al canal de alertas, suena y no pide Live Update`() {
        val notification = UploadNotifications(context).build(UploadNotice.Published(hit))

        assertNotPromoted(notification)
        assertEquals(UploadNotifications.ALERTS_CHANNEL_ID, notification.channelId)
        assertEquals(0, notification.flags and Notification.FLAG_ONLY_ALERT_ONCE)
        assertEquals(0, notification.flags and Notification.FLAG_ONGOING_EVENT)
    }

    @Test
    fun `si la Live Update falla al construirse queda la notificacion normal`() {
        val notifications = UploadNotifications(context).apply {
            sdkInt = 36
            liveUpdateBuilder = { _, _, _ -> throw IllegalStateException("simulated") }
        }

        val notification = notifications.build(UploadNotice.Uploading(hit, 0.65f))

        assertNotPromoted(notification)
        assertEquals(UploadNotifications.PROGRESS_CHANNEL_ID, notification.channelId)
        assertEquals(65, notification.extras.getInt(Notification.EXTRA_PROGRESS))
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertEquals("Cancelar", notification.actions.single().title.toString())
    }

    @Test
    fun `con sdkInt 36 y la subida en curso se usa el constructor de Live Update`() {
        var calls = 0
        val marker = Notification()
        val notifications = UploadNotifications(context).apply {
            sdkInt = 36
            liveUpdateBuilder = { _, _, _ -> calls++; marker }
        }

        assertTrue(notifications.build(UploadNotice.Uploading(hit, 0.65f)) === marker)
        assertFalse(notifications.build(UploadNotice.Published(hit)) === marker)
        assertEquals(1, calls)
    }

    private fun assertNotPromoted(notification: Notification) {
        assertFalse(notification.extras.getBoolean(UploadNotifications.EXTRA_REQUEST_PROMOTED_ONGOING))
        assertNull(notification.extras.getString("android.shortCriticalText"))
    }
}
