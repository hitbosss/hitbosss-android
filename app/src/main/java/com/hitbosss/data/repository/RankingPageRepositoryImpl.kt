package com.hitbosss.data.repository

import android.content.Context
import androidx.core.content.edit
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.repository.RankingPageRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * En `SharedPreferences` propias (`hitbosss_ranking`, nuevas de la 4.0) con una clave estable, `sport/exercise` del API
 * (p. ej. `crossfit/official`), no el índice del carrusel. Se lee al crear el ViewModel (un fichero de una clave) para
 * que la primera consulta y la página del pager salgan ya con ella; se escribe con `apply`.
 */
@Singleton
class RankingPageRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
) : RankingPageRepository {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun lastPage(): Pair<Sport, ExerciseId>? {
        val parts = prefs.getString(KEY_PAGE, null)?.split('/')?.takeIf { it.size == 2 } ?: return null
        val sport = Sport.fromApi(parts[0]) ?: return null
        val exercise = ExerciseId.fromApi(parts[1]) ?: return null
        return sport to exercise
    }

    override fun saveLastPage(sport: Sport, exercise: ExerciseId) {
        prefs.edit { putString(KEY_PAGE, "${sport.apiName}/${exercise.apiName}") }
    }

    internal companion object {
        /** Fuera de la copia de seguridad (`res/xml/backup_rules.xml` y `data_extraction_rules.xml`, F15.57). */
        const val PREFS = "hitbosss_ranking"
        private const val KEY_PAGE = "last_page"
    }
}
