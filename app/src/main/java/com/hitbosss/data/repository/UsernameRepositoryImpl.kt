package com.hitbosss.data.repository

import com.hitbosss.data.remote.HitbosssApiV2
import com.hitbosss.domain.repository.UsernameRepository
import javax.inject.Inject

class UsernameRepositoryImpl @Inject constructor(
    private val api: HitbosssApiV2,
) : UsernameRepository {
    override suspend fun isAvailable(username: String): Result<Boolean> =
        runCatching { api.checkUsernameAvailability(username).available }
}
