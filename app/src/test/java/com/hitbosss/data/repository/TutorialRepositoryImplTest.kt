package com.hitbosss.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.Tutorial
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * «Ya visto» de los tutoriales en el móvil (B16): cada recorrido con su bandera, recordada entre arranques (otra
 * instancia = otro arranque) y sin leer lo que guardaba la 3.x.
 */
@RunWith(AndroidJUnit4::class)
class TutorialRepositoryImplTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `al instalar no se ha visto ninguno`() {
        val repository = TutorialRepositoryImpl(context)
        Tutorial.entries.forEach { assertFalse(repository.hasSeen(it)) }
    }

    @Test
    fun `visto queda guardado para el siguiente arranque y solo el suyo`() {
        TutorialRepositoryImpl(context).markSeen(Tutorial.Profile)

        val nextLaunch = TutorialRepositoryImpl(context)
        assertTrue(nextLaunch.hasSeen(Tutorial.Profile))
        assertFalse(nextLaunch.hasSeen(Tutorial.Ranking))
        assertFalse(nextLaunch.hasSeen(Tutorial.Hit))
    }

    @Test
    fun `quien vio el tutorial de la 3x tambien ve el de la 4_0`() {
        context.getSharedPreferences("hitbosss_tutorial", Context.MODE_PRIVATE).edit()
            .putBoolean("powerlifting_onboarding", true)
            .putBoolean("tutorial_seen_squat", true)
            .commit()

        assertFalse(TutorialRepositoryImpl(context).hasSeen(Tutorial.Ranking))
    }

    @Test
    fun `las claves son las nuevas de la 4_0`() {
        val repository = TutorialRepositoryImpl(context)
        Tutorial.entries.forEach(repository::markSeen)

        val prefs = context.getSharedPreferences("hitbosss_tutorials", Context.MODE_PRIVATE)
        assertTrue(prefs.getBoolean("tutorial_ranking_v4", false))
        assertTrue(prefs.getBoolean("tutorial_profile_v4", false))
        assertTrue(prefs.getBoolean("tutorial_hit_v4", false))
    }
}
