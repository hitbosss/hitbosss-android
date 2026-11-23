package com.hitbosss.domain.model

/**
 * Resumen del perfil de un usuario (`GET /v2/users/{id}`): sin fecha de nacimiento (solo la edad) ni portada. Pesos en
 * la unidad pedida. F6.1 añade la altura y las redes al pintar el perfil.
 *
 * @param gender `null` si no tiene o no es uno que la app conozca (el servidor clasifica entonces con los umbrales de
 *   hombre).
 * @param weight último peso corporal; `null` si no tiene (sin él no se puede subir un Hit: `USER_BODYWEIGHT_REQUIRED`).
 * @param bests el HIT que cuenta en cada ejercicio con HITs.
 */
data class UserSummary(
    val ref: UserRef,
    val gender: Gender?,
    val weight: Weight?,
    val age: Int?,
    val bests: List<UserBest>,
    val isOwn: Boolean,
) {
    /** El HIT que cuenta en [exercise], o `null` si no tiene ninguno (su récord en ese ejercicio). */
    fun bestIn(exercise: ExerciseId): UserBest? = bests.firstOrNull { it.exercise == exercise }
}

/** El HIT que cuenta de un usuario en un ejercicio, con su puesto en el ranking sin filtros. */
data class UserBest(
    val sport: Sport,
    val exercise: ExerciseId,
    val hitId: Int,
    val total: Weight,
    val hitPoints: Double?,
    val position: Int?,
    val levelWeight: Level?,
    val levelHitPoints: Level?,
)
