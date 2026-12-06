package com.hitbosss.data.mapper

import com.hitbosss.data.remote.dto.v2.HitDetailDto
import com.hitbosss.data.remote.dto.v2.HitSummaryDto
import com.hitbosss.data.remote.dto.v2.HitUserDto
import com.hitbosss.data.remote.dto.v2.OwnerBestDto
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitRankStatus
import com.hitbosss.domain.model.HitStatus
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.HitUser
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.OwnerBest
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserRef
import kotlinx.serialization.SerializationException

// HIT v2 → dominio. Nada se recalcula (puesto, total, HitPoints y niveles son los del servidor).

/**
 * Un HIT que la app no sabe pintar (estado, deporte o ejercicio desconocidos, total en otra unidad) falla con
 * [SerializationException]: el repositorio lo devuelve como error genérico. Un nivel desconocido queda en `null`, una
 * entrada del desglose con unidad desconocida se quita y, si faltaran los segmentos (el servidor dice que nunca),
 * `{0, 0, 0}` (vídeo desde el principio y sin etiqueta del pesaje, B50). En `ownerBests` se quita lo que no se sabe pintar.
 */
fun HitDetailDto.toDomain(): HitDetail = HitDetail(
    hitId = hitId,
    status = HitStatus.fromApi(status) ?: unknown("status", status),
    user = user.toDomain(),
    sport = Sport.fromApi(sport) ?: unknown("sport", sport),
    exercise = ExerciseId.fromApi(exercise)?.takeIf { it != ExerciseId.Official } ?: unknown("exercise", exercise),
    position = position?.takeIf { it >= 1 },
    previousPosition = previousPosition?.takeIf { it >= 1 },
    improvement = improvement?.toDomain(),
    total = total.toDomain() ?: unknown("total.unit", total.unit),
    load = load.mapNotNull { it.toDomain() },
    hitPoints = hitPoints,
    levelWeight = Level.fromApi(levelWeight),
    levelHitPoints = Level.fromApi(levelHitPoints),
    videoUrl = videoUrl?.takeIf { it.isNotBlank() },
    segments = segments?.toDomain() ?: Segments(0.0, 0.0, 0.0),
    performedAt = performedAt ?: 0L,
    publishedAt = publishedAt,
    isOwn = isOwn,
    isHidden = isHidden,
    ownerBests = ownerBests.mapNotNull { it.toDomain() },
    improvementHitPoints = improvementHitPoints,
)

/** Un HIT de `ownerBests`, o `null` (se quita) si la app no sabe pintar su deporte o su ejercicio. */
private fun OwnerBestDto.toDomain(): OwnerBest? {
    val sport = Sport.fromApi(sport) ?: return null
    val exercise = ExerciseId.fromApi(exercise)?.takeIf { it != ExerciseId.Official } ?: return null
    return OwnerBest(sport, exercise, hitId)
}

/**
 * Un Hit de una lista, o `null` (fila descartada con `PageDto.toDomain`) si la app no lo sabe pintar: deporte,
 * ejercicio o estado desconocidos, o total sin unidad conocida. Un `position` solo vale en `ranked`.
 */
fun HitSummaryDto.toDomain(): HitSummary? {
    val status = HitRankStatus.fromApi(status) ?: return null
    return HitSummary(
        hitId = hitId,
        sport = Sport.fromApi(sport) ?: return null,
        exercise = ExerciseId.fromApi(exercise)?.takeIf { it != ExerciseId.Official } ?: return null,
        total = total?.toDomain() ?: return null,
        hitPoints = hitPoints,
        videoUrl = videoUrl?.takeIf { it.isNotBlank() },
        performedAt = performedAt ?: 0L,
        publishedAt = publishedAt ?: 0L,
        status = status,
        position = position?.takeIf { status == HitRankStatus.Ranked && it >= 1 },
        isHidden = isHidden,
    )
}

// Un género que la app no conoce, como si no llegara: Ver Hit lo pide al perfil.
private fun HitUserDto.toDomain() =
    HitUser(UserRef(id, username, profilePic, countryCode), hitsCount ?: 0, Gender.fromApi(gender))

private fun unknown(field: String, value: String?): Nothing =
    throw SerializationException("HitDetail: unknown $field '$value'")
