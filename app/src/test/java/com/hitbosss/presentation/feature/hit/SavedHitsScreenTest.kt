package com.hitbosss.presentation.feature.hit

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.hitbosss.core.upload.LegacyUploadBridge
import com.hitbosss.core.upload.PendingHitState
import com.hitbosss.core.upload.PendingHitStore
import com.hitbosss.core.upload.UploadScheduler
import com.hitbosss.data.local.SavedHitStore
import com.hitbosss.testing.LegacySavedHits
import com.hitbosss.testing.UploadTestKit
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/**
 * «HITS guardados» (3.x) sin filtro de contexto: los HITs de grupo y evento de la 3.x salen en la lista (F0.5). Desde
 * F5.2b, «Subir» los pasa a Hits pendientes y encola su trabajo.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class SavedHitsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var workManager: WorkManager

    @Before
    fun setUp() {
        LegacySavedHits.write(context)
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        workManager = WorkManager.getInstance(context)
    }

    @After
    fun tearDown() {
        WorkManagerTestInitHelper.closeWorkDatabase()
        LegacySavedHits.clear(context)
        File(context.filesDir, PendingHitStore.DIR).deleteRecursively()
    }

    private fun viewModel(store: SavedHitStore, pending: PendingHitStore): SavedHitsViewModel {
        // El API no se llega a usar (el trabajo no corre: el WorkManager de pruebas espera a las restricciones).
        val scheduler = UploadScheduler(workManager, UploadTestKit.pipeline(pending, "http://localhost:9/api/"), pending)
        return SavedHitsViewModel(store, LegacyUploadBridge(pending, store, scheduler))
    }

    @Test
    fun `los HITs guardados con contexto de grupo o evento aparecen en la lista`() {
        val viewModel = viewModel(SavedHitStore(context), PendingHitStore(context))

        compose.setContent { SavedHitsScreen(onBack = {}, viewModel = viewModel) }

        assertEquals(3, viewModel.state.value.hits.size)
        compose.onNodeWithText("Sentadilla").assertIsDisplayed() // el de grupo
        compose.onNodeWithText("Press banca").assertIsDisplayed() // el de evento
        compose.onNodeWithText("Peso muerto").assertIsDisplayed() // el global
    }

    @Test
    fun `subir un HIT guardado lo pasa a Hits pendientes en Queued y encola un trabajo`() {
        val store = SavedHitStore(context)
        val pending = PendingHitStore(context)
        val viewModel = viewModel(store, pending)
        val video = store.videoFile(store.getAll().first { it.id == LegacySavedHits.GLOBAL_ID }).readBytes()

        compose.setContent { SavedHitsScreen(onBack = {}, viewModel = viewModel) }

        viewModel.select(LegacySavedHits.GLOBAL_ID)
        viewModel.uploadSelected()
        compose.waitUntil(5_000) {
            shadowOf(Looper.getMainLooper()).idle() // la vuelta de Dispatchers.IO al hilo principal
            viewModel.state.value.hits.size == 2 || viewModel.state.value.error
        }
        assertFalse(viewModel.state.value.error)
        compose.onNodeWithText("Peso muerto").assertDoesNotExist()

        val hit = pending.list("uid-1").single()
        assertEquals(PendingHitState.Queued, hit.state)
        assertFalse(hit.migrated)
        assertEquals("deadlift", hit.exercise)
        assertArrayEquals(video, pending.videoFile(hit.clientHitId).readBytes())
        assertFalse(store.getAll().any { it.id == LegacySavedHits.GLOBAL_ID })
        val work = workManager.getWorkInfosForUniqueWork(UploadScheduler.workName(hit.clientHitId)).get().single()
        assertEquals(WorkInfo.State.ENQUEUED, work.state)
    }
}
