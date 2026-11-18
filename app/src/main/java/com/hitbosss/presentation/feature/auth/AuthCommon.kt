package com.hitbosss.presentation.feature.auth

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.hitbosss.R
import com.hitbosss.core.network.UiError
import com.hitbosss.core.network.isOffline
import kotlin.coroutines.cancellation.CancellationException

/** Destino de navegación tras autenticar (equivale a Screen .mainTab / .completeProfile de iOS). */
sealed interface AuthNavEvent {
    data object ToMain : AuthNavEvent
    data object ToCompleteProfile : AuthNavEvent
}

/** Qué ve el usuario cuando falla iniciar sesión en Firebase (login.md, «Tabla de errores al iniciar sesión»). */
enum class SignInFailure {
    /** LOG-03.A: «El correo o la contraseña no son correctos.» bajo la contraseña (el mismo si el correo no existe). */
    Credentials,

    /** LOG-02.B: Toast «Sin conexión…» con «Reintentar». */
    Offline,

    /** Toast con `err_too_many_requests`. */
    TooManyRequests,

    /** Toast genérico (`common_unexpected_error_msg`): cuenta desactivada y el resto. */
    Other,
}

/**
 * La fila de la tabla de errores de LOG-03.A que toca a [this]. El formato del correo (`ERROR_INVALID_EMAIL`) da el
 * mismo mensaje genérico que unas credenciales malas (propuesta de la spec: no se valida el formato al iniciar sesión).
 */
fun Throwable.toSignInFailure(): SignInFailure = when ((this as? FirebaseAuthException)?.errorCode) {
    "ERROR_INVALID_CREDENTIAL", "ERROR_USER_NOT_FOUND", "ERROR_WRONG_PASSWORD", "ERROR_INVALID_EMAIL" ->
        SignInFailure.Credentials
    "ERROR_TOO_MANY_REQUESTS" -> SignInFailure.TooManyRequests
    else -> when {
        // No son FirebaseAuthException: llegan como excepciones genéricas de Firebase.
        this is FirebaseNetworkException || isOffline() -> SignInFailure.Offline
        this is FirebaseTooManyRequestsException -> SignInFailure.TooManyRequests
        else -> SignInFailure.Other
    }
}

/**
 * ¿El usuario cerró el selector de cuentas de Google (o la pantalla se fue mientras estaba abierto)? Entonces no hay
 * error que enseñar (login.md, tabla de LOG-03.A).
 */
fun Throwable.isSignInCancelled(): Boolean = this is GetCredentialCancellationException || this is CancellationException

/**
 * Traduce las excepciones de Firebase Auth a mensajes para el usuario en Crear cuenta de la 3.x (iniciar sesión usa
 * [toSignInFailure]). 1:1 con iOS AuthRepositoryLive (signIn/signUp); textos localizados (es/en) vía recursos.
 */
fun Throwable.toAuthMessage(context: Context): String = when ((this as? FirebaseAuthException)?.errorCode) {
    "ERROR_USER_NOT_FOUND" -> context.getString(R.string.err_user_not_found)
    "ERROR_WRONG_PASSWORD" -> context.getString(R.string.err_wrong_password)
    "ERROR_INVALID_CREDENTIAL" -> context.getString(R.string.err_invalid_credential)
    "ERROR_INVALID_EMAIL" -> context.getString(R.string.err_invalid_email)
    "ERROR_EMAIL_ALREADY_IN_USE" -> context.getString(R.string.err_email_in_use)
    "ERROR_WEAK_PASSWORD" -> context.getString(R.string.err_weak_password)
    // Si algún día se activa la password policy de Firebase (mayúsculas/números/símbolos).
    "ERROR_PASSWORD_DOES_NOT_MEET_REQUIREMENTS" -> context.getString(R.string.err_weak_password)
    "ERROR_TOO_MANY_REQUESTS" -> context.getString(R.string.err_too_many_requests)
    else -> when (this) {
        // No son FirebaseAuthException: llegan como excepciones genéricas de Firebase.
        is FirebaseNetworkException -> context.getString(R.string.err_network)
        is FirebaseTooManyRequestsException -> context.getString(R.string.err_too_many_requests)
        // Cualquier otro error (incl. errores de Firebase no mapeados): mensaje amigable, sin el texto crudo.
        else -> context.getString(R.string.common_unexpected_error_msg)
    }
}

/**
 * El Toast de un fallo de Firebase que no tiene sitio en el formulario (tabla de LOG-03.A; también en recuperar
 * contraseña): sin conexión (LOG-02.B; «Reintentar» lo pone la pantalla), demasiados intentos (`err_too_many_requests`) o
 * el genérico (`common_unexpected_error_msg`).
 */
fun Throwable.toAuthToastError(context: Context): UiError = when (toSignInFailure()) {
    SignInFailure.Offline ->
        UiError(context.getString(R.string.err_title_offline), context.getString(R.string.err_network), offline = true)
    SignInFailure.TooManyRequests ->
        UiError(context.getString(R.string.err_title_rate_limited), context.getString(R.string.err_too_many_requests))
    SignInFailure.Credentials, SignInFailure.Other -> authGenericError(context)
}

/** El error genérico de las pantallas de acceso («Ha ocurrido un problema…»). */
fun authGenericError(context: Context) = UiError(
    context.getString(R.string.common_unexpected_error),
    context.getString(R.string.common_unexpected_error_msg),
)
