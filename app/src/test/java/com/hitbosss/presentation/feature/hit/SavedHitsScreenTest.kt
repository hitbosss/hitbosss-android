package com.hitbosss.presentation.feature.hit

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.upload.HitUploadManager
import com.hitbosss.data.local.SavedHitStore
import com.hitbosss.domain.usecase.UploadHitUseCase
import com.hitbosss.testing.LegacySavedHits
import com.hitbosss.testing.RecordingHitRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** «HITS guardados» sin filtro de contexto: los HITs de grupo y evento de la 3.x salen en la lista (F0.5). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")
class SavedHitsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() = LegacySavedHits.write(context)

    @After
    fun tearDown() = LegacySavedHits.clear(context)

    @Test
    fun `los HITs guardados con contexto de grupo o evento aparecen en la lista`() {
        val store = SavedHitStore(context)
        val refresh = RefreshCoordinator()
        val manager = HitUploadManager(context, UploadHitUseCase(RecordingHitRepository()), store, refresh)
        val viewModel = SavedHitsViewModel(store, manager, refresh)

        compose.setContent { SavedHitsScreen(onBack = {}, viewModel = viewModel) }

        assertEquals(3, viewModel.state.value.hits.size)
        compose.onNodeWithText("Sentadilla").assertIsDisplayed() // el de grupo
        compose.onNodeWithText("Press banca").assertIsDisplayed() // el de evento
        compose.onNodeWithText("Peso muerto").assertIsDisplayed() // el global
    }
}
