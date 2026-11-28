package com.hitbosss.domain.model

/**
 * Usuario autenticado en Firebase (independiente del registro en la DB).
 *
 * @param google entra solo con Google (sin contraseña): el aviso de sesión caducada le pide volver con Google.
 */
data class AuthUser(
    val uid: String,
    val email: String?,
    val displayName: String?,
    val photoUrl: String?,
    val google: Boolean = false,
)

/** Resultado de GET /login: si el usuario existe en la DB y su sistema de medición. */
data class LoginResult(
    val isUserInApi: Boolean,
    val measurementSystem: String?,
)
