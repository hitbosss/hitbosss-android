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

/** Qué ve el usuario cuando falla crear la cuenta en Firebase (login.md LOG-05, «Datos»). */
enum class SignUpFailure {
    /**
     * LOG-05.3 (hueco 7): «No hemos podido usar este correo. Prueba con otro.» bajo el correo, el mismo si ya tiene
     * cuenta o Firebase no acepta su formato: no dice si el correo existe.
     */
    EmailRejected,

    /** Firebase la rechaza por débil (si se activa su política): «La contraseña no cumple los requisitos.». */
    WeakPassword,

    /** Toast «Sin conexión…» con «Reintentar» (como LOG-02.B). */
    Offline,

    /** Toast con `err_too_many_requests`. */
    TooManyRequests,

    /** Toast genérico. */
    Other,
}

/** Lo que toca a [this] al crear una cuenta con correo y contraseña. */
fun Throwable.toSignUpFailure(): SignUpFailure = when ((this as? FirebaseAuthException)?.errorCode) {
    "ERROR_EMAIL_ALREADY_IN_USE", "ERROR_INVALID_EMAIL" -> SignUpFailure.EmailRejected
    "ERROR_WEAK_PASSWORD", "ERROR_PASSWORD_DOES_NOT_MEET_REQUIREMENTS" -> SignUpFailure.WeakPassword
    else -> when (toSignInFailure()) {
        SignInFailure.Offline -> SignUpFailure.Offline
        SignInFailure.TooManyRequests -> SignUpFailure.TooManyRequests
        SignInFailure.Credentials, SignInFailure.Other -> SignUpFailure.Other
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
