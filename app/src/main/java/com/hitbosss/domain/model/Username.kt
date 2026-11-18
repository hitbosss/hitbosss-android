package com.hitbosss.domain.model

/** Largo máximo del nombre de usuario (formato D14 del API, B11). */
const val USERNAME_MAX_LENGTH = 16

private val USERNAME_ALLOWED = Regex("[a-zA-Z0-9._]")

/**
 * Formato D14 del API (B11): de 3 a 16 letras o números; admite `.` y `_` en medio, sin repetirlos seguidos y sin empezar
 * ni acabar con ellos. Equivale a `^[a-zA-Z0-9](?!.*[_.]{2})[a-zA-Z0-9._]{1,14}[a-zA-Z0-9]$`.
 */
fun isValidUsername(u: String): Boolean {
    if (u.length !in 3..USERNAME_MAX_LENGTH) return false
    if (!Regex("^[a-zA-Z0-9._]+$").matches(u)) return false
    if (u.first() == '.' || u.first() == '_' || u.last() == '.' || u.last() == '_') return false
    if (Regex("[._]{2}").containsMatchIn(u)) return false
    return true
}

/**
 * Lo que admite el campo del nombre al escribir o pegar (login.md LOG-06.2, «Comprobación de disponibilidad» 1): solo
 * letras, números, `.` y `_` (sin espacios ni tildes; lo demás se descarta) y como mucho [USERNAME_MAX_LENGTH]. No cambia
 * las mayúsculas: el nombre se guarda tal cual se escribe (B11).
 */
fun usernameInput(raw: String): String =
    raw.filter { USERNAME_ALLOWED.matches(it.toString()) }.take(USERNAME_MAX_LENGTH)
