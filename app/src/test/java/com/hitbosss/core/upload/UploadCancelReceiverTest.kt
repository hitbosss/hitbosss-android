package com.hitbosss.core.upload

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.hitbosss.R
import com.hitbosss.testing.UploadTestKit
import com.hitbosss.testing.UploadTestKit.ID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.io.File

/**
 * «Cancelar» de la notificación: pasa por [UploadScheduler.cancel] (el Hit queda en `Cancelled` con su copia local) y
 * deja la notificación «Subida cancelada». El intent del `PendingIntent` lleva el `clientHitId` y solo lo atiende este
 * receptor. Sin `hitId` no hay llamada al API (nada que cancelar en el servidor).
 */
@RunWith(AndroidJUnit4::class)
class UploadCancelReceiverTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var store: PendingHitStore

    @Before
    fun setUp() {
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        store = PendingHitStore(context)
    }

    @After
    fun tearDown() {
        WorkManagerTestInitHelper.closeWorkDatabase()
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
    }

    @Test
    fun `cancelar marca Cancelled por el scheduler y avisa Subida cancelada`() = runBlocking<Unit> {
        store.create(UploadTestKit.prepared(PendingHitState.Queued), UploadTestKit.finalVideo(context.cacheDir))

        receiver().handle(ID)

        assertEquals(PendingHitState.Cancelled, store.get(ID)!!.state)
        assertEquals(true, store.videoFile(ID).exists())
        val notification = statusNotification()!!
        assertEquals(UploadNotifications.PROGRESS_CHANNEL_ID, notification.channelId)
        assertEquals(
            context.getString(R.string.upload_notif_cancelled_title),
            notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString(),
        )
    }

    @Test
    fun `un Hit que ya no existe no deja notificacion`() = runBlocking<Unit> {
        receiver().handle("no-existe")

        assertNull(statusNotification("no-existe"))
    }

    @Test
    fun `el intent es explicito, con la accion y el clientHitId`() {
        val intent = UploadCancelReceiver.intent(context, ID)

        assertEquals(UploadCancelReceiver::class.java.name, intent.component?.className)
        assertEquals(UploadCancelReceiver.ACTION_CANCEL, intent.action)
        assertEquals(ID, intent.getStringExtra(UploadCancelReceiver.EXTRA_CLIENT_HIT_ID))
    }

    private fun receiver() = UploadCancelReceiver().apply {
        scheduler = UploadScheduler(WorkManager.getInstance(context), UploadTestKit.pipeline(store, "http://localhost:9/api/"), store, UploadNotifications(ApplicationProvider.getApplicationContext()))
        notifications = UploadNotifications(context)
    }

    private fun statusNotification(tag: String = ID): Notification? =
        shadowOf(context.getSystemService(NotificationManager::class.java)).getNotification(tag, UploadNotifications.STATUS_ID)
}
