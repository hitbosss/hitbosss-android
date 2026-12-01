package com.hitbosss.domain.repository

import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Sport

/**
 * Última página vista del carrusel del Ranking (F15.43), en local (no va a la cuenta ni se borra al cerrar sesión): al
 * abrir la app, el Ranking vuelve a ella.
 */
interface RankingPageRepository {
    /** Deporte y ejercicio (o [ExerciseId.Official]) guardados; `null` si no hay nada o no se entiende. */
    fun lastPage(): Pair<Sport, ExerciseId>?

    fun saveLastPage(sport: Sport, exercise: ExerciseId)
}
