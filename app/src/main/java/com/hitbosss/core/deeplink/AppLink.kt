package com.hitbosss.core.deeplink

import android.content.Intent
import android.net.Uri

/**
 * Un enlace que abre la app (A17), ya leído: adónde lleva. Los de la 4.0 son App Links de `https://hitbosss.app`
 * (verificados con `assetlinks.json`, puerta GA-LINKS). Del esquema `hitbosss://` de la 3.x quedan `profile/<id>` (el
 * API aún redirige `<api>/deeplink/profile/{id}` ahí: hay enlaces de la 3.x en circulación) y `savedhits` (el de la
 * notificación de la subida).
 * Lo abre el shell ([com.hitbosss.presentation.navigation.AppLinksEffect]) cuando el usuario está en la app (API·P3).
 */
sealed interface AppLink {

    /**
     * `https://hitbosss.app/<usuario>`: el nombre tal cual, con sus mayúsculas (el API lo busca exacto, B11). Sin
     * comprobar el formato D14: hay nombres antiguos fuera de él y el API los encuentra; uno que no existe es
     * `USER_NOT_FOUND` (F6.3).
     */
    data class Profile(val username: String) : AppLink

    /**
     * `https://hitbosss.app/hit/<hitId>`: el enlace de Hit vigente (D7, José: el formato no se toca). Lo copia «Copiar
     * enlace» de Compartir Hit (F15.13a, [hitUrl]).
     */
    data class Hit(val hitId: Int) : AppLink

    /** Cualquier otro enlace de la app (ruta desconocida): abre Ranking. */
    data object Ranking : AppLink

    /**
     * El enlace del correo de recuperar contraseña de Firebase (`?mode=resetPassword&oobCode=…`, en cualquier ruta de
     * `hitbosss.app`): «Crea una nueva contraseña» (login.md LOG-08.8, B13). Solo llega a la app cuando la plantilla del
     * correo de Firebase apunta a `hitbosss.app` y está publicado `assetlinks.json` (puerta GA-LINKS); si no, el enlace
     * abre la página de Firebase, como en la 3.x. A diferencia del resto, no pide sesión: se abre también en Acceso.
     */
    data class ResetPassword(val oobCode: String) : AppLink {
        /** Sin el código: cambia la contraseña de la cuenta y no debe acabar en ningún log. */
        override fun toString() = "ResetPassword"
    }

    /**
     * 3.x `hitbosss://profile/<userId>` (compartir perfil de la 3.x, vía `<api>/deeplink/profile/{id}`). Se queda
     * mientras el API sirva esa redirección.
     */
    data class LegacyProfile(val userId: String) : AppLink

    /**
     * «Ver Hit» de la notificación «Hit publicado» (UPL-NOT.3): abre el modal «Hit publicado» (UPL-09.9) de ese Hit. No
     * es un enlace: llega en los extras del intent de la notificación ([EXTRA_PUBLISHED_HIT_ID],
     * [EXTRA_PUBLISHED_CLIENT_HIT_ID]).
     *
     * @param clientHitId la copia local, si aún está (tiene el `HitDetail` que guardó la subida); si no, se pide el Hit.
     */
    data class PublishedHit(val hitId: Int, val clientHitId: String?) : AppLink

    /**
     * `hitbosss://savedhits` (el de la 3.x): Hits pendientes (UPL-14.2). Es el «Ver» de la notificación de la subida
     * (UPL-NOT.4/5).
     */
    data object PendingHits : AppLink

    companion object {
        const val WEB_HOST = "hitbosss.app"

        /**
         * Enlace del perfil de [username] (`https://hitbosss.app/<usuario>`, profile.md «Enlaces»): el nombre tal cual,
         * con sus mayúsculas (el API lo busca exacto, H16). Con `https://` también al copiarlo (Q20).
         */
        fun profileUrl(username: String): String = "https://$WEB_HOST/$username"

        /** Enlace de un Hit (`https://hitbosss.app/hit/<hitId>`, el que ya abre [Hit]; D7: el formato no cambia). */
        fun hitUrl(hitId: Int): String = "https://$WEB_HOST/$HIT_PATH/$hitId"

        /** Extras del intent de «Ver Hit» ([PublishedHit]). */
        const val EXTRA_PUBLISHED_HIT_ID = "com.hitbosss.extra.PUBLISHED_HIT_ID"
        const val EXTRA_PUBLISHED_CLIENT_HIT_ID = "com.hitbosss.extra.PUBLISHED_CLIENT_HIT_ID"
        private const val LEGACY_SCHEME = "hitbosss"
        private const val HIT_PATH = "hit"

        /** Parámetros de los enlaces de acción de Firebase Auth (correo de recuperar contraseña). */
        private const val MODE_PARAM = "mode"
        private const val MODE_RESET_PASSWORD = "resetPassword"
        private const val OOB_CODE_PARAM = "oobCode"

        /** Tope de un nombre en el enlace (los de la app tienen 16 como mucho); más largo no es un perfil. */
        private const val MAX_USERNAME_LENGTH = 64
        private val HIT_ID = Regex("^[0-9]{1,10}$")

        /**
         * El enlace con el que se abre la actividad. `null` si se abre desde Recientes después de cerrarla: Android
         * repite el intent con el que se abrió y el enlace ya se abrió entonces.
         */
        fun from(intent: Intent?): AppLink? {
            intent ?: return null
            if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
            publishedHit(intent)?.let { return it }
            return from(intent.data)
        }

        private fun publishedHit(intent: Intent): PublishedHit? {
            val hitId = intent.getIntExtra(EXTRA_PUBLISHED_HIT_ID, 0).takeIf { it > 0 } ?: return null
            return PublishedHit(hitId, intent.getStringExtra(EXTRA_PUBLISHED_CLIENT_HIT_ID)?.takeIf { it.isNotBlank() })
        }

        /** El destino de [uri]; `null` si no es un enlace de la app (p. ej. el intent del icono, sin datos). */
        fun from(uri: Uri?): AppLink? {
            uri ?: return null
            val scheme = uri.scheme ?: return null
            return when {
                scheme.equals("https", ignoreCase = true) && uri.host.equals(WEB_HOST, ignoreCase = true) ->
                    resetPassword(uri) ?: web(uri.pathSegments)
                scheme.equals(LEGACY_SCHEME, ignoreCase = true) -> legacy(uri.host, uri.pathSegments)
                else -> null
            }
        }

        /** El enlace de recuperar contraseña de Firebase, sea cual sea la ruta; `null` si no lo es o no trae el código. */
        private fun resetPassword(uri: Uri): ResetPassword? {
            if (uri.getQueryParameter(MODE_PARAM) != MODE_RESET_PASSWORD) return null
            return uri.getQueryParameter(OOB_CODE_PARAM)?.takeIf { it.isNotBlank() }?.let(::ResetPassword)
        }

        /** Segmentos ya descodificados, sin vacíos (barra final) ni query. */
        private fun web(path: List<String>): AppLink = when {
            path.size == 1 && isUsername(path[0]) -> Profile(path[0])
            path.size == 2 && path[0] == HIT_PATH && HIT_ID.matches(path[1]) ->
                path[1].toIntOrNull()?.takeIf { it > 0 }?.let(::Hit) ?: Ranking
            else -> Ranking
        }

        /**
         * ¿Puede ser un nombre de usuario? Cualquier segmento que el API pueda buscar tal cual: no en blanco, ni `.` ni
         * `..`, sin `/` (de un `%2F`) ni caracteres de control, y como mucho [MAX_USERNAME_LENGTH]. El formato D14 es
         * solo para crear o editar el nombre (F3).
         */
        private fun isUsername(segment: String): Boolean =
            segment.isNotBlank() && segment != "." && segment != ".." && '/' !in segment &&
                segment.none(Char::isISOControl) && segment.length <= MAX_USERNAME_LENGTH

        private fun legacy(host: String?, path: List<String>): AppLink = when (host) {
            "savedhits" -> PendingHits
            "profile" -> path.lastOrNull()?.takeIf { it.isNotBlank() }?.let(::LegacyProfile) ?: Ranking
            else -> Ranking
        }
    }
}
