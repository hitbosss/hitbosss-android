package com.hitbosss.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hitbosss.domain.model.Tutorial
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * «Ya visto» de los tutoriales en el móvil (B16): cada recorrido con su bandera, recordada entre arranques (otra
 * instancia = otro arranque), sin leer lo que guardaba la 3.x y borrando su fichero al arrancar.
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
    fun `al arrancar se borra el fichero de la 3x y se conservan los de la 4_0`() {
        TutorialRepositoryImpl(context).markSeen(Tutorial.Hit)
        context.getSharedPreferences("hitbosss_tutorial", Context.MODE_PRIVATE).edit()
            .putBoolean("powerlifting_onboarding", true)
            .commit()
        val legacyFile = File(context.dataDir, "shared_prefs/hitbosss_tutorial.xml")
        assertTrue(legacyFile.exists())

        TutorialRepositoryImpl.deleteLegacyPrefs(context)

        assertFalse(legacyFile.exists())
        assertTrue(context.getSharedPreferences("hitbosss_tutorial", Context.MODE_PRIVATE).all.isEmpty())
        assertTrue(TutorialRepositoryImpl(context).hasSeen(Tutorial.Hit))
        // Sin fichero viejo (instalación nueva o segundo arranque) no pasa nada.
        TutorialRepositoryImpl.deleteLegacyPrefs(context)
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
