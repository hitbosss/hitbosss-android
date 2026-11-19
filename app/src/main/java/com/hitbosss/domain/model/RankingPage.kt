package com.hitbosss.domain.model

/**
 * Una fila del ranking v2 tal como la da el servidor (puesto, total, HitPoints y niveles ya calculados: la app no
 * ordena ni renumera). En un ejercicio, [hitId] es el HIT que cuenta y [hits] va vacío; en `official`, [hitId] es
 * `null` y [hits] lleva un HIT por levantamiento del total.
 */
data class RankingRow(
    val position: Int,
    val user: UserRef,
    val total: Weight,
    val hitPoints: Double,
    /** Nivel por kilos; `null` si el servidor manda uno que la app no conoce. */
    val levelWeight: Level?,
    /** Nivel por HitPoints; `null` si el servidor manda uno que la app no conoce. */
    val levelHitPoints: Level?,
    val hitId: Int?,
    val hits: List<OfficialHit>,
)

/** Un levantamiento del total de `official`: su ejercicio y su HIT. */
data class OfficialHit(val exercise: ExerciseId, val hitId: Int)

/**
 * Una página del ranking ([rows]: `total` = filas tras filtros y `q`) y la fila del usuario de la sesión con esos
 * filtros ([me], sin contar `q`), o `null` si no compite con ellos: entonces no hay «Tu posición» (B46).
 */
data class RankingPage(val rows: Page<RankingRow>, val me: RankingRow?)

/** Competidores de un ejercicio (o de `official`) con los filtros (`GET /v2/ranking/{sport}/summary`). */
data class RankingSummaryItem(val exercise: ExerciseId, val total: Int)
