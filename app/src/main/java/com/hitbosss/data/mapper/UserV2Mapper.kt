package com.hitbosss.data.mapper

import com.hitbosss.data.remote.dto.v2.BestDto
import com.hitbosss.data.remote.dto.v2.LastLoadResponseDto
import com.hitbosss.data.remote.dto.v2.UserProfileDto
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserBest
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.UserSummary

// `getUser` y `getLastLoad` (v2). Tolerantes como el resto (CommonV2Mapper): lo que la app no entiende se descarta.

fun UserProfileDto.toDomain(): UserSummary = UserSummary(
    ref = UserRef(id, username, profilePic, countryCode),
    gender = Gender.fromApi(gender),
    weight = weight?.toDomain(),
    age = age,
    // Un récord de un ejercicio o deporte que la app no conoce (o con una unidad rara) no se puede pintar: fuera.
    bests = bests.mapNotNull { it.toDomain() },
    isOwn = isOwn,
)

fun BestDto.toDomain(): UserBest? {
    val sport = Sport.fromApi(sport) ?: return null
    val exercise = ExerciseId.fromApi(exercise)?.takeIf { it != ExerciseId.Official } ?: return null
    val total = total.toDomain() ?: return null
    return UserBest(
        sport = sport,
        exercise = exercise,
        hitId = hitId,
        total = total,
        hitPoints = hitPoints,
        position = position,
        levelWeight = Level.fromApi(levelWeight),
        levelHitPoints = Level.fromApi(levelHitPoints),
    )
}

/** `null` = sin HIT en ese ejercicio. Las entradas con una unidad que no se entiende se descartan. */
fun LastLoadResponseDto.toDomain(): List<LoadPart>? = load?.mapNotNull { it.toDomain() }
