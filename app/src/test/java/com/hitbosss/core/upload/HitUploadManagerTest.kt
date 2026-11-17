package com.hitbosss.core.upload

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.data.local.SavedHitStore
import com.hitbosss.domain.usecase.UploadHitUseCase
import com.hitbosss.testing.LegacySavedHits
import com.hitbosss.testing.RecordingHitRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Un HIT guardado por la 3.x en un grupo se reintenta desde «HITS guardados» como global (F0.5). */
@RunWith(AndroidJUnit4::class)
class HitUploadManagerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() = LegacySavedHits.write(context)

    @After
    fun tearDown() = LegacySavedHits.clear(context)

    @Test
    fun `un HIT de grupo de la 3x se sube como global con su clave de idempotencia`() = runBlocking {
        val store = SavedHitStore(context)
        val repository = RecordingHitRepository()
        val manager = HitUploadManager(context, UploadHitUseCase(repository), store, RefreshCoordinator())
        val legacyGroupHit = store.getAll().first { it.id == LegacySavedHits.GROUP_ID }

        assertTrue(manager.start(legacyGroupHit))
        withTimeout(10_000) { manager.state.first { !it.inProgress } }

        val fields = repository.uploads.single()
        assertEquals("global", fields["contextType"])
        assertFalse(fields.containsKey("groupId"))
        assertFalse(fields.containsKey("eventId"))
        assertEquals("req-group", fields["clientRequestId"])
        assertEquals("squat", fields["exercise"])
        // Subido: sale del almacén; los otros dos siguen ahí.
        assertEquals(
            listOf(LegacySavedHits.EVENT_ID, LegacySavedHits.GLOBAL_ID),
            store.getAll().map { it.id },
        )
    }
}
