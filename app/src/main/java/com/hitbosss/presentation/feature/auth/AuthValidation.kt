package com.hitbosss.presentation.feature.auth

/**
 * Requisitos de una contraseña nueva (login.md LOG-05.4; también en «Crea una nueva contraseña», LOG-08.8). Solo en la
 * app (hueco 8): al iniciar sesión no se comprueban, las cuentas antiguas tienen contraseñas más débiles.
 */
enum class PasswordRequirement {
    /** «Al menos 8 caracteres» (contados como los ve el usuario: un emoji es uno). */
    Length,

    /** «Una letra mayúscula y minúsculas». */
    Case,

    /** «Al menos un número». */
    Number,

    /** «Al menos un carácter especial»: lo que no es letra, ni número, ni espacio (propuesta de login.md). */
    Special,
    ;

    fun isMetBy(password: String): Boolean = when (this) {
        Length -> password.codePointCount(0, password.length) >= MIN_PASSWORD_LENGTH
        Case -> password.any { it.isUpperCase() } && password.any { it.isLowerCase() }
        Number -> password.any { it.isDigit() }
        Special -> password.any { !it.isLetterOrDigit() && !it.isWhitespace() }
    }
}

/** Los requisitos que [password] aún no cumple. */
fun unmetRequirements(password: String): Set<PasswordRequirement> =
    PasswordRequirement.entries.filterNot { it.isMetBy(password) }.toSet()

fun isValidPassword(password: String): Boolean = PasswordRequirement.entries.all { it.isMetBy(password) }

/** Lo que enseña el campo de una contraseña nueva debajo (LOG-05.2/05.4/05.5). */
sealed interface PasswordFeedback {
    /** La ayuda gris «Mínimo 8 caracteres, con mayúscula, número y carácter especial». */
    data object Hint : PasswordFeedback

    /** Firebase la rechazó aunque cumple las reglas de la app: «La contraseña no cumple los requisitos.», sin lista. */
    data object Rejected : PasswordFeedback

    /** LOG-05.4: el error y, en lugar de la ayuda, «Debe contener:» con cada requisito ([met], los que se cumplen). */
    data class Requirements(val met: Set<PasswordRequirement>) : PasswordFeedback
}

/**
 * Qué enseña el campo de una contraseña nueva. [checked]: el usuario ya salió del campo con algo escrito (o intentó
 * enviar), así que desde entonces la lista se actualiza en vivo con cada tecla y desaparece (vuelve la ayuda) cuando
 * cumple todo; con el campo vacío, la ayuda. [rejected]: Firebase la rechazó por débil.
 */
fun passwordFeedback(password: String, checked: Boolean, rejected: Boolean): PasswordFeedback {
    val unmet = unmetRequirements(password)
    return when {
        unmet.isNotEmpty() && password.isNotEmpty() && (checked || rejected) ->
            PasswordFeedback.Requirements(met = PasswordRequirement.entries.toSet() - unmet)
        rejected -> PasswordFeedback.Rejected
        else -> PasswordFeedback.Hint
    }
}

/**
 * ¿Se dice ya «Las contraseñas no coinciden» bajo la confirmación? Con algo escrito que no coincide, si el usuario ya
 * salió del campo o intentó enviar ([checked]) o si ya ha escrito tanto como la contraseña (sin esperar a salir: es el
 * último campo).
 */
fun showsMismatch(password: String, confirmation: String, checked: Boolean): Boolean =
    confirmation.isNotEmpty() && confirmation != password && (checked || confirmation.length >= password.length)

/**
 * ¿Tiene forma de correo (algo@dominio.ext)? Solo el formato: si existe o no lo dice Firebase al enviar, y su
 * comprobación es más estricta (lo que se cuele lo rechaza con el error de LOG-05.3).
 */
fun String.isPlausibleEmail(): Boolean = EMAIL_SHAPE.matches(trim())

/** ¿Se dice ya «El correo no es válido»? Si el usuario salió del campo (o intentó enviar) con algo que no es un correo. */
fun showsInvalidEmail(email: String, checked: Boolean): Boolean = checked && email.isNotBlank() && !email.isPlausibleEmail()

private const val MIN_PASSWORD_LENGTH = 8
private val EMAIL_SHAPE = Regex("""[^\s@]+@[^\s@.]+(\.[^\s@.]+)+""")
