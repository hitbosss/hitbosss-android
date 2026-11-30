package com.hitbosss.presentation.feature.settings

import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.model.CreateUserData
import com.hitbosss.domain.model.Gender
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Measurement
import com.hitbosss.domain.model.PersonalInfo
import com.hitbosss.domain.model.ThemeMode
import com.hitbosss.domain.model.UserSummary
import com.hitbosss.domain.repository.AuthRepository
import com.hitbosss.domain.repository.TermsRepository
import com.hitbosss.domain.repository.ThemeRepository
import com.hitbosss.domain.repository.UserRepository
import java.io.File
import java.io.IOException
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Sesión de [uid]; cuenta las veces que se cierra y que se olvida la cuenta de Google. */
internal class SettingsFakeAuth(var uid: String?) : AuthRepository {
    var signOuts = 0
    var credentialClears = 0
    override fun currentUser() = uid?.let { AuthUser(it, null, null, null) }
    override suspend fun signInWithEmailPassword(email: String, password: String) = error("no")
    override suspend fun createUserWithEmailPassword(email: String, password: String) = error("no")
    override suspend fun sendPasswordReset(email: String) = error("no")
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

    val personalInfoReads = java.util.concurrent.atomic.AtomicInteger()

    override suspend fun getPersonalInfo(userId: String): Result<PersonalInfo> {
        personalInfoReads.incrementAndGet()
        return if (personalInfoFails) Result.failure(IOException("sin red"))
        else Result.success(PersonalInfo(gender = "male", weight = Measurement(82.0, "kg"), measurementSystem = system))
    }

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

    override suspend fun getUserGender(userId: String): Result<Gender?> = error("no")
    override suspend fun getUser(userId: String, unit: MeasureSystem?): Result<UserSummary> = error("no")
    override suspend fun createUser(userId: String, data: CreateUserData): Result<Unit> = error("no")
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

/** Tema guardado en memoria; [saved] = cada `setMode` recibido. */
internal class SettingsFakeThemes(initial: ThemeMode = ThemeMode.System) : ThemeRepository {
    val saved = CopyOnWriteArrayList<ThemeMode>()
    private val _mode = MutableStateFlow(initial)
    override val mode: StateFlow<ThemeMode> = _mode

    override fun setMode(mode: ThemeMode) {
        saved += mode
        _mode.value = mode
    }
}
