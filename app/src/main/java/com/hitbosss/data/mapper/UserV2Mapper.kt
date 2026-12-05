package com.hitbosss.data.mapper

import com.hitbosss.data.remote.dto.v2.BestDto
import com.hitbosss.data.remote.dto.v2.HeightDto
import com.hitbosss.data.remote.dto.v2.LastLoadResponseDto
import com.hitbosss.data.remote.dto.v2.ProgressItemDto
import com.hitbosss.data.remote.dto.v2.ProgressPointDto
import com.hitbosss.data.remote.dto.v2.ProgressResponseDto
import com.hitbosss.data.remote.dto.v2.UserProfileDto
import com.hitbosss.domain.model.ExerciseId
import com.hitbosss.domain.model.ExerciseProgress
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.Height
import com.hitbosss.domain.model.HeightUnit
import com.hitbosss.domain.model.Level
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.ProgressPoint
import com.hitbosss.domain.model.SocialNetwork
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserBest
import com.hitbosss.domain.model.UserRef
import com.hitbosss.domain.model.UserSummary
import kotlin.math.roundToInt

// `getUser`, `getUserProgress` y `getLastLoad` (v2). Tolerantes como el resto (CommonV2Mapper): lo que la app no
// entiende se descarta.

fun UserProfileDto.toDomain(): UserSummary = UserSummary(
    ref = UserRef(id, username, profilePic, countryCode),
    gender = Gender.fromApi(gender),
    weight = weight?.toDomain(),
    age = age,
    // Un récord de un ejercicio o deporte que la app no conoce (o con una unidad rara) no se puede pintar: fuera.
    bests = bests.mapNotNull { it.toDomain() },
    isOwn = isOwn,
    height = height?.toDomain(),
    socialNetworks = socialNetworks.map { SocialNetwork(name = it.name, url = it.url, username = it.username) },
    // Un deporte que la app no conoce o un puesto que no vale (< 1) no se pinta: «—».
    officialPositions = officialPositions
        .mapNotNull { dto -> Sport.fromApi(dto.sport)?.takeIf { dto.position >= 1 }?.let { it to dto.position } }
        .toMap(),
    // Con una unidad que la app no entiende, como si no llegara: la ficha suma los `bests`.
    totalLifted = totalLifted?.toDomain(),
)

/** `cm` → centímetros; `in` → pulgadas totales ([HeightUnit.Ft]); otra unidad → `null` (no se pinta). */
fun HeightDto.toDomain(): Height? = when (unit.lowercase()) {
    "cm" -> Height(value.roundToInt(), HeightUnit.Cm)
    "in" -> Height(value.roundToInt(), HeightUnit.Ft)
    else -> null
}

/** En el orden del servidor; sin las filas de un ejercicio o deporte que la app no conoce, o con pesos que no entiende. */
fun ProgressResponseDto.toDomain(): List<ExerciseProgress> = items.mapNotNull { it.toDomain() }

private fun ProgressItemDto.toDomain(): ExerciseProgress? {
    val exercise = ExerciseId.fromApi(exercise)?.takeIf { it != ExerciseId.Official } ?: return null
    val current = current?.toDomain() ?: return null
    return ExerciseProgress(
        exercise = exercise,
        sport = Sport.fromApi(sport) ?: return null,
        first = first?.toDomain() ?: return null,
        current = current,
        // Un objetivo con una unidad que la app no entiende, o distinta de la de las marcas, no se puede comparar: fuera.
        goal = goal?.target?.toDomain()?.takeIf { it.unit == current.total.unit },
    )
}

private fun ProgressPointDto.toDomain(): ProgressPoint? = total.toDomain()?.let { ProgressPoint(it, date) }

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
