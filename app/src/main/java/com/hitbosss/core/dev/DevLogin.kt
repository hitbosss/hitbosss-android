package com.hitbosss.core.dev

import android.content.Intent
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Dev login (A25): abre la app con la sesión de un usuario de pruebas que **ya existe** en Firebase, a partir de un
 * custom token que llega en el extra [EXTRA_CUSTOM_TOKEN] (lo firma `.claude/tools/dev-login.sh`). Nunca crea usuarios
 * y nunca escribe el token en el log.
 *
 * Solo se llama dentro de `if (BuildConfig.DEV_HOOKS)`: en `release` nadie la referencia y R8 la elimina entera.
 */
object DevLogin {
    const val EXTRA_CUSTOM_TOKEN = "dev_custom_token"
    internal const val TAG = "HitbosssDevLogin"

    /**
     * Si [intent] trae el token: lo quita del intent (una actividad recreada no vuelve a usarlo), inicia sesión y
     * reinicia la app en una tarea limpia, para que el arranque normal (`GET /login`) decida con la sesión nueva.
     */
    fun handle(
        activity: ComponentActivity,
        intent: Intent?,
        signIn: suspend (String) -> Result<Unit> = ::signInWithCustomToken,
    ) {
        val token = intent?.getStringExtra(EXTRA_CUSTOM_TOKEN) ?: return
        intent.removeExtra(EXTRA_CUSTOM_TOKEN)
        if (token.isBlank()) return
        activity.lifecycleScope.launch {
            signIn(token)
                .onSuccess {
                    Log.i(TAG, "Signed in with dev custom token; restarting")
                    activity.startActivity(
                        Intent(activity, activity.javaClass)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                    )
                }
                // Solo la clase y el código de error: el mensaje podría llevar el token.
                .onFailure { e ->
                    val cause = e.cause ?: e
                    val code = (cause as? FirebaseAuthException)?.errorCode
                    Log.w(TAG, "Dev login failed: ${cause.javaClass.simpleName}${code?.let { " ($it)" }.orEmpty()}")
                }
        }
    }

    private suspend fun signInWithCustomToken(token: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            Tasks.await(FirebaseAuth.getInstance().signInWithCustomToken(token))
            Unit
        }
    }
}
