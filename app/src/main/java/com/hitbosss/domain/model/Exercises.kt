package com.hitbosss.domain.model

/**
 * Deportes y ejercicios (rawValue camelCase, igual que ExerciseType de iOS).
 * title = nombre del deporte (ej. aviso "no participas"); brandTitle = marca mostrada (Powerlifting/CrossHIT),
 * 1:1 con Sports.title de iOS (pestañas, banners, tarjetas).
 */
enum class Sport(val apiValue: String, val title: String, val brandTitle: String) : ApiEnum {
    Powerlifting("powerlifting", "Powerlifting", "Powerlifting"),
    Crossfit("crossfit", "CrossHIT", "CrossHIT");

    /** Nombre en el API v2 (= [apiValue], que se va con el código 3.x). */
    override val apiName: String get() = apiValue

    companion object {
        fun fromApi(value: String?): Sport? = apiEnumOf<Sport>(value)
    }
}

enum class Exercise(val apiValue: String, val title: String, val sport: Sport) {
    Squat("squat", "Sentadilla", Sport.Powerlifting),
    BenchPress("benchpress", "Press banca", Sport.Powerlifting),
    Deadlift("deadlift", "Peso muerto", Sport.Powerlifting),
    SumoDeadlift("sumoDeadlift", "Peso muerto sumo", Sport.Powerlifting),
    Snatch("snatch", "Snatch", Sport.Crossfit),
    Clean("clean", "Clean", Sport.Crossfit),
    CleanAndJerk("cleanAndJerk", "Clean & Jerk", Sport.Crossfit);

    companion object {
        fun forSport(sport: Sport): List<Exercise> = entries.filter { it.sport == sport }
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
