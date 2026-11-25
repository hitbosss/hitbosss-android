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
 * (`hitbosss_tutorial`) no se leen: quien actualiza también ve los de la 4.0.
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

    private companion object {
        const val PREFS = "hitbosss_tutorials"
    }
}
