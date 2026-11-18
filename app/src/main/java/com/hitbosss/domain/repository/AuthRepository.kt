package com.hitbosss.domain.repository

import com.hitbosss.domain.model.AuthUser

interface AuthRepository {
    fun currentUser(): AuthUser?

    suspend fun signInWithEmailPassword(email: String, password: String): Result<AuthUser>

    suspend fun createUserWithEmailPassword(email: String, password: String): Result<AuthUser>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    /**
     * Comprueba el código del enlace de recuperación de Firebase (`oobCode`) sin usarlo y devuelve el correo de la
     * cuenta. Un enlace caducado o ya usado falla con `ERROR_EXPIRED_ACTION_CODE` o `ERROR_INVALID_ACTION_CODE`.
     */
    suspend fun verifyPasswordResetCode(code: String): Result<String>

    /**
     * Cambia la contraseña con el código del enlace de recuperación de Firebase (`oobCode`). No inicia sesión. Un enlace
     * caducado o ya usado falla con `ERROR_EXPIRED_ACTION_CODE` o `ERROR_INVALID_ACTION_CODE`.
     */
    suspend fun confirmPasswordReset(code: String, newPassword: String): Result<Unit>

    /** Autentica en Firebase con el ID token de Google obtenido por Credentials Manager. */
    suspend fun signInWithGoogle(googleIdToken: String): Result<AuthUser>

    fun signOut()
}
