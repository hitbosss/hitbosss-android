package com.hitbosss.data.mapper

import com.hitbosss.data.remote.dto.ParticipationDto
import com.hitbosss.data.remote.dto.PersonalInfoDto
import com.hitbosss.data.remote.dto.SocialNetworkDto
import com.hitbosss.data.remote.dto.UserProfileDto
import com.hitbosss.domain.model.Measurement
import com.hitbosss.domain.model.Participation
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.model.SocialNetwork
import com.hitbosss.domain.model.UserProfile

fun UserProfileDto.toDomain() = UserProfile(
    id = id.orEmpty(),
    fullName = fullName.orEmpty(),
    username = username.orEmpty(),
    description = description,
    profilePicUrl = profilePic,
    coverPicUrl = coverPic,
    countryCode = countryCode,
    measurementSystem = measurementSystem,
    socialNetworks = socialNetworks.mapNotNull { it.toDomain() },
    // Orden cronológico (más reciente primero) como iOS; el backend los devuelve por performed_at
    // (el segundo del vídeo), que no es una fecha.
    participations = participations.map { it.toDomain() }.sortedByDescending { it.createdAt },
)

fun PersonalInfoDto.toDomain() = PersonalInfo(
    gender = gender.orEmpty(),
    weight = weight?.takeIf { it.value != null && it.unit != null }
        ?.let { Measurement(it.value!!, it.unit!!) }
        ?: Measurement(0.0, "kg"),
    measurementSystem = measurementSystem.orEmpty(),
    fullName = fullName.orEmpty(),
    username = username.orEmpty(),
    description = description.orEmpty(),
    profilePicUrl = profilePic,
    coverPicUrl = coverPic,
    birthDate = birthDate ?: 0L,
    countryCode = countryCode.orEmpty(),
    height = height?.takeIf { it.value != null && it.unit != null }
        ?.let { Measurement(it.value!!, it.unit!!) }
        ?: Measurement(0.0, "cm"),
    socialNetworks = socialNetworks.mapNotNull { it.toDomain() },
)

private fun SocialNetworkDto.toDomain(): SocialNetwork? {
    if (name == null || url == null) return null
    return SocialNetwork(name = name, url = url, username = username.orEmpty())
}

fun ParticipationDto.toDomain() = Participation(
    exercise = exercise.orEmpty(),
    sport = sport.orEmpty(),
    context = context.orEmpty(),
    hitId = hitId,
    maxLift = maxLift?.let { m ->
        if (m.value != null && m.unit != null) Measurement(m.value, m.unit) else null
    },
    performedAt = performedAt ?: 0.0,
    createdAt = createdAt ?: 0L,
    videoUrl = videoUrl,
    wilksScore = wilksScore,
    levelWeight = levelWeight,
    levelWilks = levelWilks,
    position = position,
)
