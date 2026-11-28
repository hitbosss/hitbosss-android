package com.hitbosss.core.upload

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.testing.UploadTestKit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** [UploadBatch]: «n de m» de la notificación «Varios Hits» con los Hits que se suben solos y los ya acabados. */
@RunWith(AndroidJUnit4::class)
class UploadBatchTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var store: PendingHitStore
    private lateinit var batch: UploadBatch

    @Before
    fun setUp() {
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
        store = PendingHitStore(context)
        batch = UploadBatch(store)
    }

    @After
    fun tearDown() {
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
    }

    @Test
    fun `un solo Hit es 1 de 1`() {
        val a = add("a", PendingHitState.Uploading)

        assertEquals(UploadBatchPosition(1, 1), batch.positionOf(a))
    }

    @Test
    fun `dos en cola son 1 de 2 y, al acabar el primero, el segundo es 2 de 2`() {
        val a = add("a", PendingHitState.Uploading, createdAt = 1)
        val b = add("b", PendingHitState.Queued, createdAt = 2)

        assertEquals(UploadBatchPosition(1, 2), batch.positionOf(a))

        store.update("a") { it.copy(state = PendingHitState.Published) }
        assertEquals(UploadBatchPosition(2, 2), batch.positionOf(b))
    }

    @Test
    fun `uno que se publica durante la tanda suma al total y un fallido cuenta como acabado`() {
        val a = add("a", PendingHitState.Uploading, createdAt = 1)
        assertEquals(UploadBatchPosition(1, 1), batch.positionOf(a))

        val b = add("b", PendingHitState.Queued, createdAt = 2)
        assertEquals(UploadBatchPosition(1, 2), batch.positionOf(a))

        store.update("a") { it.copy(state = PendingHitState.Failed) }
        assertEquals(UploadBatchPosition(2, 2), batch.positionOf(b))
    }

    @Test
    fun `los que esperan al usuario no cuentan y una tanda acabada empieza de cero`() {
        add("borrador", PendingHitState.Draft)
        add("cancelado", PendingHitState.Cancelled)
        val a = add("a", PendingHitState.Uploading, createdAt = 1)
        assertEquals(UploadBatchPosition(1, 1), batch.positionOf(a))

        store.update("a") { it.copy(state = PendingHitState.Published) }
        val c = add("c", PendingHitState.Queued, createdAt = 3)
        assertEquals(UploadBatchPosition(1, 1), batch.positionOf(c))
    }

    @Test
    fun `los de otra cuenta no cuentan`() {
        add("ajeno", PendingHitState.Queued, uid = "otra-cuenta")
        val a = add("a", PendingHitState.Uploading)

        assertEquals(UploadBatchPosition(1, 1), batch.positionOf(a))
    }

    private fun add(id: String, state: PendingHitState, createdAt: Long = 1, uid: String = UploadTestKit.UID): PendingHit {
        val hit = UploadTestKit.prepared(state).copy(clientHitId = id, createdAt = createdAt, uid = uid)
        store.create(hit, UploadTestKit.finalVideo(context.cacheDir))
        return hit
    }
}
