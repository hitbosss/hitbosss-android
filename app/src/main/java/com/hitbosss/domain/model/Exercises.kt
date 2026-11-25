package com.hitbosss.domain.model

/** Deporte (disciplina) con su nombre en el API v2. Los nombres visibles van en los strings de cada área. */
enum class Sport(override val apiName: String) : ApiEnum {
    Powerlifting("powerlifting"),
    Crossfit("crossfit");

    companion object {
        fun fromApi(value: String?): Sport? = apiEnumOf<Sport>(value)
    }
}

/**
 * Ejercicio del API v2 (rutas, query y respuestas): los 7 ejercicios y `official` (el sumatorio del ranking, que
 * existe en los dos deportes: `sport == null`). Los nombres visibles van en los strings de cada área, no aquí.
 */
enum class ExerciseId(override val apiName: String, val sport: Sport?) : ApiEnum {
    Squat("squat", Sport.Powerlifting),
    BenchPress("benchpress", Sport.Powerlifting),
    Deadlift("deadlift", Sport.Powerlifting),
    SumoDeadlift("sumoDeadlift", Sport.Powerlifting),
    Snatch("snatch", Sport.Crossfit),
    Clean("clean", Sport.Crossfit),
    CleanAndJerk("cleanAndJerk", Sport.Crossfit),
    Official("official", null);

    companion object {
        fun fromApi(value: String?): ExerciseId? = apiEnumOf<ExerciseId>(value)

        /** Ejercicios de un deporte, en el orden del API (sin `official`). */
        fun forSport(sport: Sport): List<ExerciseId> = entries.filter { it.sport == sport }
    }
}
