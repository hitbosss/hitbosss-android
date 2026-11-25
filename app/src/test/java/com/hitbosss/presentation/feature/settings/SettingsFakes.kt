package com.hitbosss.presentation.feature.settings

import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.CreateUserData
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Measurement
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.model.UserProfile
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.TermsRepository
import com.hitbosss.domain.repository.UserRepository
import java.io.File
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList

/** Sesión de [uid]; cuenta las veces que se cierra y que se olvida la cuenta de Google. */
internal class SettingsFakeAuth(var uid: String?) : AuthRepository {
    var signOuts = 0
    var credentialClears = 0
    override fun currentUser() = uid?.let { AuthUser(it, null, null, null) }
    override suspend fun signInWithEmailPassword(email: String, password: String) = error("no")
    override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no")
    override suspend fun sendPasswordReset(email: String) = error("no")
    override suspend fun verifyPasswordResetCode(code: String) = error("no")
    override suspend fun confirmPasswordReset(code: String, newPassword: String) = error("no")
    override suspend fun signInWithGoogle(googleIdToken: String) = error("no")
    override fun signOut() {
        signOuts++
        uid = null
    }

    override suspend fun clearSavedCredentials() {
        credentialClears++
    }
}

/** El sistema de medida de la ficha, los `PATCH personal-info` recibidos y el borrado de cuenta (con fallos a pedir). */
internal class SettingsFakeUsers(var system: String = "metric") : UserRepository {
    val patches = CopyOnWriteArrayList<Map<String, String>>()
    val deletes = CopyOnWriteArrayList<String>()
    var personalInfoFails = false
    var patchFails = false
    var deleteFails = false

    override suspend fun getPersonalInfo(userId: String): Result<PersonalInfo> =
        if (personalInfoFails) Result.failure(IOException("sin red"))
        else Result.success(PersonalInfo(gender = "male", weight = Measurement(82.0, "kg"), measurementSystem = system))

    override suspend fun updateProfile(
        userId: String,
        fields: Map<String, String>,
        profilePic: File?,
        coverPic: File?,
    ): Result<Unit> {
        patches += fields
        return if (patchFails) Result.failure(IOException("sin red")) else Result.success(Unit)
    }

    override suspend fun deleteAccount(userId: String): Result<Unit> {
        deletes += userId
        return if (deleteFails) Result.failure(IOException("sin red")) else Result.success(Unit)
    }

    override suspend fun getUserProfile(userId: String): Result<UserProfile> = error("no")
    override suspend fun getUserGender(userId: String): Result<Gender?> = error("no")
    override suspend fun getUser(userId: String, unit: MeasureSystem?): Result<UserSummary> = error("no")
    override suspend fun createUser(userId: String, data: CreateUserData): Result<Unit> = error("no")
    override suspend fun reportUser(userId: String, comment: String?): Result<Unit> = error("no")
}

internal class SettingsFakeTerms(vararg accepted: String) : TermsRepository {
    val accepted = accepted.toMutableSet()
    override fun isAccepted(uid: String) = uid in accepted
    override fun accept(uid: String) {
        accepted += uid
    }
    override fun forget(uid: String) {
        accepted -= uid
    }
}
