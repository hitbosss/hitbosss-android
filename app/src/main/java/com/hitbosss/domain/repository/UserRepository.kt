package com.hitbosss.domain.repository

import com.hitbosss.domain.model.CreateUserData
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.model.UserProfile
import com.hitbosss.domain.model.UserSummary
import java.io.File

interface UserRepository {
    suspend fun getUserProfile(userId: String): Result<UserProfile>
    suspend fun getPersonalInfo(userId: String): Result<PersonalInfo>

    /**
     * Género de un usuario (`GET /v2/users/{id}`), para los umbrales de nivel de sus HITs (Ver Hit): `null` si no lo
     * tiene o no es uno que la app conozca (el servidor clasifica entonces con los umbrales de hombre).
     */
    suspend fun getUserGender(userId: String): Result<Gender?>

    /**
     * Resumen del perfil (`GET /v2/users/{id}`): género, último peso corporal y récords (`bests`). [unit] `null` = el
     * sistema de medida del usuario de la sesión (el servidor).
     */
    suspend fun getUser(userId: String, unit: MeasureSystem? = null): Result<UserSummary>
    suspend fun createUser(userId: String, data: CreateUserData): Result<Unit>
    suspend fun deleteAccount(userId: String): Result<Unit>

    /** Denuncia el perfil de otro usuario (comment opcional). */
    suspend fun reportUser(userId: String, comment: String?): Result<Unit>

    /** Actualiza el perfil (campos editados + fotos opcionales). */
    suspend fun updateProfile(
        userId: String,
        fields: Map<String, String>,
        profilePic: File?,
        coverPic: File?,
    ): Result<Unit>
}
