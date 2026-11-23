package com.hitbosss.core.upload

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.hitbosss.data.local.SavedHitStore
import com.hitbosss.testing.LegacySavedHits
import com.hitbosss.testing.UploadTestKit
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException

/**
 * Puente provisional de «HITS guardados» (3.x): si el almacén no puede guardar el Hit, sigue en «HITS guardados» con su
 * vídeo (nada queda huérfano en `pending/`); si el Hit ya está guardado, un fallo al encolar no lo saca de Hits
 * pendientes.
 */
@RunWith(AndroidJUnit4::class)
class LegacyUploadBridgeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var pending: PendingHitStore
    private lateinit var legacy: SavedHitStore
    private lateinit var workManager: WorkManager
    private var enqueueFails = false
    private val enqueued = mutableListOf<String>()

    @Before
    fun setUp() {
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
        LegacySavedHits.write(context)
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        workManager = WorkManager.getInstance(context)
        pending = PendingHitStore(context)
        legacy = SavedHitStore(context)
    }

    @After
    fun tearDown() {
        WorkManagerTestInitHelper.closeWorkDatabase()
        LegacySavedHits.clear(context)
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
    }

    private fun bridge(): LegacyUploadBridge {
        val scheduler = object : UploadScheduler(workManager, UploadTestKit.pipeline(pending, "http://localhost:9/api/"), pending) {
            override fun enqueue(clientHitId: String) {
                if (enqueueFails) throw IllegalStateException("WorkManager no disponible")
                enqueued += clientHitId
            }
        }
        return LegacyUploadBridge(pending, legacy, scheduler)
    }

    /** El `meta` no se puede escribir (como con el disco lleno): su temporal es una carpeta. */
    private fun breakMetaWrites(clientHitId: String) {
        File(pending.dir(clientHitId), "meta.json.tmp").mkdirs()
    }

    @Test
    fun `HIT guardado, si no se puede escribir el meta sigue en HITS guardados con su video`() {
        val hit = legacy.getAll().first { it.id == LegacySavedHits.GLOBAL_ID }
        val id = LegacySavedHitMigration.clientHitIdFor(hit)
        val bytes = legacy.videoFile(hit).readBytes()
        breakMetaWrites(id)

        try {
            bridge().uploadSaved(hit)
            fail("debía lanzar")
        } catch (e: IOException) {
            // esperado
        }

        assertTrue(legacy.getAll().any { it.id == hit.id })
        assertArrayEquals(bytes, legacy.videoFile(hit).readBytes())
        assertFalse(pending.dir(id).exists())
    }

    @Test
    fun `si falla encolar el Hit ya guardado se queda en Hits pendientes y no se devuelve a HITS guardados`() {
        enqueueFails = true
        val old = legacy.getAll().first { it.id == LegacySavedHits.GLOBAL_ID }
        val bytes = legacy.videoFile(old).readBytes()

        val id = bridge().uploadSaved(old)

        assertEquals(PendingHitState.Queued, pending.get(id)!!.state)
        assertArrayEquals(bytes, pending.videoFile(id).readBytes())
        assertNull(legacy.getAll().firstOrNull { it.id == old.id })
    }

    @Test
    fun `camino normal, Queued, sin marca de migrado y encolado`() {
        val old = legacy.getAll().first { it.id == LegacySavedHits.GLOBAL_ID }

        val id = bridge().uploadSaved(old)

        assertEquals(listOf(id), enqueued)
        val saved = pending.get(id)!!
        assertEquals(PendingHitState.Queued, saved.state)
        assertFalse(saved.migrated)
        assertEquals(PendingSegments(0.0, 0.0, 0.0), saved.segments)
        assertFalse(legacy.videoFile(old).exists())
    }
}
