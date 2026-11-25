package com.hitbosss.data.mapper

import com.hitbosss.data.remote.dto.PersonalInfoDto
import com.hitbosss.data.remote.dto.SocialNetworkDto
import com.hitbosss.domain.model.Measurement
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.model.SocialNetwork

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
