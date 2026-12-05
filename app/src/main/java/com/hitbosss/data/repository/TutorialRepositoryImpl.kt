package com.hitbosss.data.repository

import android.content.Context
import androidx.core.content.edit
import com.hitbosss.domain.model.Tutorial
import com.hitbosss.domain.repository.TutorialRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * En `SharedPreferences` propias (`hitbosss_tutorials`, nuevas de la 4.0) con una bandera por recorrido
 * (`tutorial_ranking_v4`, `tutorial_profile_v4`, `tutorial_hit_v4`; login.md TUT «Cuándo salen»). Las de la 3.x
 * (`hitbosss_tutorial`) no se leen: quien actualiza también ve los de la 4.0; al arrancar se borran
 * ([deleteLegacyPrefs]). No entran en la copia de seguridad (F15.59): al reinstalar o cambiar de móvil vuelven a salir.
 */
class TutorialRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : TutorialRepository {

    private val prefs get() = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun hasSeen(tutorial: Tutorial): Boolean = prefs.getBoolean(tutorial.key, false)

    override fun markSeen(tutorial: Tutorial) {
        prefs.edit { putBoolean(tutorial.key, true) }
    }

    private val Tutorial.key: String
        get() = when (this) {
            Tutorial.Ranking -> "tutorial_ranking_v4"
            Tutorial.Profile -> "tutorial_profile_v4"
            Tutorial.Hit -> "tutorial_hit_v4"
        }

    companion object {
        /** Fuera de la copia de seguridad (`res/xml/backup_rules.xml` y `data_extraction_rules.xml`, F15.59). */
        internal const val PREFS = "hitbosss_tutorials"
        private const val LEGACY_PREFS = "hitbosss_tutorial"

        /**
         * Borra el fichero de preferencias de los tutoriales de la 3.x si sigue en el móvil (quien actualiza). Sin él
         * no hace nada; se llama en cada arranque desde la `Application`.
         */
        fun deleteLegacyPrefs(context: Context) {
            context.deleteSharedPreferences(LEGACY_PREFS)
        }
    }
}
