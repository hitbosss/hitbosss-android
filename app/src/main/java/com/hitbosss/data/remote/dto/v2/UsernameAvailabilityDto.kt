package com.hitbosss.data.remote.dto.v2

import kotlinx.serialization.Serializable

/** `AvailabilityResponse` de `GET usernames/{username}/availability`. */
@Serializable
data class UsernameAvailabilityDto(val available: Boolean)
