package com.hitbosss.domain.model

/**
 * Resumen del perfil de un usuario (`GET /v2/users/{id}`): sin fecha de nacimiento (solo la edad) ni
 * portada. Pesos y altura en la unidad pedida.
 *
 * @param gender `null` si no tiene o no es uno que la app conozca (el servidor clasifica entonces con los umbrales de
 *   hombre).
 * @param weight último peso corporal; `null` si no tiene (sin él no se puede subir un Hit: `USER_BODYWEIGHT_REQUIRED`).
 * @param bests el HIT que cuenta en cada ejercicio con HITs.
 * @param height `null` si no la tiene; en `in` llega como pulgadas totales ([HeightUnit.Ft]).
 * @param socialNetworks redes del usuario en el orden del servidor ([SocialNetwork.name] en crudo: `instagram`, `tiktok`…).
 * @param officialPositions RK de disciplina (B34): puesto en el ranking `official` sin filtros de cada deporte en el que
 *   tiene el total completo; un deporte sin él no está (se pinta «—»).
 * @param totalLifted peso total acumulado: suma de todos sus HITs publicados (no solo los [bests]), en la unidad pedida;
 *   `null` si el API no lo trae (anterior a F6.25): entonces la ficha suma los [bests].
 */
data class UserSummary(
    val ref: UserRef,
    val gender: Gender?,
    val weight: Weight?,
    val age: Int?,
    val bests: List<UserBest>,
    val isOwn: Boolean,
    val height: Height? = null,
    val socialNetworks: List<SocialNetwork> = emptyList(),
    val officialPositions: Map<Sport, Int> = emptyMap(),
    val totalLifted: Weight? = null,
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

/** Una marca de la pestaña Progreso: su total (en la unidad pedida) y su fecha (segundos Unix). */
data class ProgressPoint(val total: Weight, val date: Long)

/**
 * Progreso en un ejercicio (`GET /v2/users/{id}/progress`): [first] = primera marca y [current] = la **mejor** hasta hoy
 * (API·D13). En el propio incluye entrenamientos sin vídeo y Hits ocultos; en el ajeno, solo Hits publicados visibles.
 * [goal] = objetivo de fuerza activo en el ejercicio (API F6.21; público, también en el ajeno), en la unidad de las
 * marcas; `null` sin objetivo. Cumplido = `current ≥ goal` (lo calcula la app).
 */
data class ExerciseProgress(
    val exercise: ExerciseId,
    val sport: Sport,
    val first: ProgressPoint,
    val current: ProgressPoint,
    val goal: Weight? = null,
)
