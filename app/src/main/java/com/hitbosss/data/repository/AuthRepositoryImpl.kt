package com.hitbosss.data.repository

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.domain.model.AuthUser
import com.hitbosss.domain.repository.AuthRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ExecutionException
import javax.inject.Inject

/**
 * Firebase Auth. Los fallos llegan con la excepción de Firebase tal cual (`FirebaseAuthException` con su `errorCode`,
 * `FirebaseNetworkException`…), que es lo que traducen las pantallas.
 */
class AuthRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val refreshCoordinator: RefreshCoordinator,
) : AuthRepository {

    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    override fun currentUser(): AuthUser? = runCatching { auth.currentUser?.toAuthUser() }.getOrNull()

    override suspend fun signInWithEmailPassword(email: String, password: String): Result<AuthUser> =
        withContext(Dispatchers.IO) {
            runCatching {
                val result = auth.signInWithEmailAndPassword(email.trim(), password).awaitOrThrowCause()
                result.user?.toAuthUser() ?: error("Firebase no devolvió usuario")
            }
        }

    override suspend fun createUserWithEmailPassword(email: String, password: String): Result<AuthUser> =
        withContext(Dispatchers.IO) {
            runCatching {
                val result = auth.createUserWithEmailAndPassword(email.trim(), password).awaitOrThrowCause()
                result.user?.toAuthUser() ?: error("Firebase no devolvió usuario")
            }
        }

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                auth.sendPasswordResetEmail(email.trim()).awaitOrThrowCause()
                Unit
            }
        }

    override suspend fun verifyPasswordResetCode(code: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching { auth.verifyPasswordResetCode(code).awaitOrThrowCause() }
        }

    override suspend fun confirmPasswordReset(code: String, newPassword: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                auth.confirmPasswordReset(code, newPassword).awaitOrThrowCause()
                Unit
            }
        }

    override suspend fun signInWithGoogle(googleIdToken: String): Result<AuthUser> =
        withContext(Dispatchers.IO) {
            runCatching {
                val credential = GoogleAuthProvider.getCredential(googleIdToken, null)
                val result = auth.signInWithCredential(credential).awaitOrThrowCause()
                result.user?.toAuthUser() ?: error("Firebase no devolvió usuario")
            }
        }

    /** Además vacía lo cacheado en memoria (F12.2): quien entre después no ve nada de esta cuenta. */
    override fun signOut() {
        runCatching { auth.signOut() }
        refreshCoordinator.onSessionChanged()
    }

    override suspend fun clearSavedCredentials() {
        // Sin Play Services o sin respuesta, se sigue: no debe parar el cierre de sesión.
        runCatching {
            withTimeoutOrNull(CLEAR_CREDENTIALS_TIMEOUT_MS) {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }

    private companion object {
        const val CLEAR_CREDENTIALS_TIMEOUT_MS = 2_000L
    }
}

/**
 * Espera a [this] (bloqueante: fuera del hilo principal) y, si falla, lanza la excepción de Firebase y no la
 * `ExecutionException` con la que la envuelve `Tasks.await`: sin esto, ningún `errorCode` llegaba a las pantallas y todo
 * fallo de Firebase se pintaba con el texto genérico (fallo de la 3.x).
 */
internal fun <T> Task<T>.awaitOrThrowCause(): T = try {
    Tasks.await(this)
} catch (e: ExecutionException) {
    throw e.cause ?: e
}

private fun FirebaseUser.toAuthUser() = AuthUser(
    uid = uid,
    email = email,
    displayName = displayName,
    photoUrl = photoUrl?.toString(),
    google = providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID } &&
        providerData.none { it.providerId == EmailAuthProvider.PROVIDER_ID },
)
