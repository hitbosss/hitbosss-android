package com.hitbosss.data.repository

import com.hitbosss.core.MeasureSystemStore
import com.hitbosss.data.mapper.toDomain
import com.hitbosss.data.remote.HitbosssApi
import com.hitbosss.data.remote.dto.CreateUserRequestDto
import com.hitbosss.domain.model.CreateUserData
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.repository.UserRepository
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

class UserRepositoryImpl @Inject constructor(
    private val api: HitbosssApi,
    private val users: UserCache,
    private val measureSystems: MeasureSystemStore,
) : UserRepository {
    /** Solo se pide la del usuario de la sesión: su sistema de medida queda en [MeasureSystemStore] (F12.2). */
    override suspend fun getPersonalInfo(userId: String): Result<PersonalInfo> =
        runCatching { api.getPersonalInfo(userId).toDomain() }
            .onSuccess { measureSystems.update(MeasureSystem.fromApi(it.measurementSystem)) }

    override suspend fun getUserGender(userId: String): Result<Gender?> =
        runCatching { Gender.fromApi(users.get(userId, unit = null).gender) }

    override suspend fun getUser(userId: String, unit: MeasureSystem?): Result<UserSummary> =
        runCatching { users.get(userId, unit).toDomain() }

    override suspend fun createUser(userId: String, data: CreateUserData): Result<Unit> =
        runCatching {
            api.createUser(
                userId,
                CreateUserRequestDto(
                    username = data.username,
                    gender = data.gender,
                    countryCode = data.countryCode,
                    height = data.height,
                    weight = data.weight,
                    birthDate = data.birthDate,
                    unit = data.unit,
                ),
            )
            Unit
        }

    override suspend fun deleteAccount(userId: String): Result<Unit> =
        runCatching { api.deleteAccount(userId); Unit }

    override suspend fun updateProfile(
        userId: String,
        fields: Map<String, String>,
        profilePic: java.io.File?,
        coverPic: java.io.File?,
    ): Result<Unit> =
        runCatching {
            val textType = "text/plain".toMediaTypeOrNull()
            val parts = fields.mapValues { (_, v) -> v.toRequestBody(textType) }
            val imageType = "image/jpeg".toMediaTypeOrNull()
            val profilePart = profilePic?.let {
                MultipartBody.Part.createFormData("profilePic", "$userId-profile.jpg", it.asRequestBody(imageType))
            }
            val coverPart = coverPic?.let {
                MultipartBody.Part.createFormData("coverPic", "$userId-cover.jpg", it.asRequestBody(imageType))
            }
            api.updateProfile(userId, parts, profilePart, coverPart)
            users.clear()
        }
}
