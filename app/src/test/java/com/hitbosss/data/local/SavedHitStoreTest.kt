package com.hitbosss.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.SavedHit
import com.hitbosss.testing.LegacySavedHits
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Sin Comunidad (F0.5): los HITs guardados por la 3.x con contexto de grupo o evento se leen como globales. */
@RunWith(AndroidJUnit4::class)
class SavedHitStoreTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() = LegacySavedHits.write(context)

    @After
    fun tearDown() = LegacySavedHits.clear(context)

    @Test
    fun `los HITs de grupo y evento de la 3x se leen todos`() {
        val hits = SavedHitStore(context).getAll()

        assertEquals(
            listOf(LegacySavedHits.GROUP_ID, LegacySavedHits.EVENT_ID, LegacySavedHits.GLOBAL_ID),
            hits.map { it.id },
        )
        val group = hits.first { it.id == LegacySavedHits.GROUP_ID }
        assertEquals("squat", group.exercise)
        assertEquals(140.0, group.lift, 0.0)
        assertEquals("req-group", group.clientRequestId)
        assertEquals(SavedHit.STATUS_UPLOADING, hits.first { it.id == LegacySavedHits.EVENT_ID }.status)
    }

    @Test
    fun `al reescribir el indice no queda contexto de grupo ni evento y no se pierde ninguno`() {
        val store = SavedHitStore(context)
        store.reconcile()

        val json = File(LegacySavedHits.dir(context), "index.json").readText()
        assertFalse(json, json.contains("groupId"))
        assertFalse(json, json.contains("eventId"))
        assertFalse(json, json.contains("\"group\""))
        assertFalse(json, json.contains("\"event\""))
        val hits = store.getAll()
        assertEquals(3, hits.size)
        assertTrue(hits.all { it.status == SavedHit.STATUS_PENDING })
        assertTrue(hits.all { store.videoFile(it).exists() })
    }
}
