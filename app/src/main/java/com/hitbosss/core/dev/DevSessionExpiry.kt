package com.hitbosss.core.dev

import android.content.Intent
import com.hitbosss.core.SessionEvents

/**
 * Sesión caducada a la fuerza para el e2e (A25, Login/Flujo 10.3), sin tocar Firebase: con el extra [EXTRA_EXPIRE]
 * avisa en [SessionEvents.expired] como lo haría el `TokenAuthenticator`. Con la app ya abierta (llega por
 * `onNewIntent`; en un arranque nuevo el shell aún no escucha y el aviso se perdería):
 * `adb shell am start -n com.hitbosss/.MainActivity --ez dev_expire_session true`.
 * Solo se llama dentro de `if (BuildConfig.DEV_HOOKS)`: en `release` R8 la elimina.
 */
object DevSessionExpiry {
    const val EXTRA_EXPIRE = "dev_expire_session"

    fun handle(intent: Intent?, sessionEvents: SessionEvents) {
        if (intent?.getBooleanExtra(EXTRA_EXPIRE, false) != true) return
        intent.removeExtra(EXTRA_EXPIRE)
        sessionEvents.sessionExpired()
    }
}
