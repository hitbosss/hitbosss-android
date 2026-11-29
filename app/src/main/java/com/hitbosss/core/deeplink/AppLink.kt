package com.hitbosss.core.deeplink

import android.content.Intent
import android.net.Uri
import com.hitbosss.core.network.Environment

/**
 * Un enlace que abre la app (A17, F15.18), ya leído: adónde lleva. Son los del esquema `hitbosss://`. Se comparten como
 * enlaces del API (`<api>/deeplink/hit|profile/<id>`, [hitUrl] y
 * [profileUrl]), que redirigen (302) a `hitbosss://hit/<id>` y `hitbosss://profile/<id>`; `hitbosss://savedhits` es el
 * de la notificación de la subida. `group` y `event` (Comunidad, fuera de la 4.0) y los desconocidos abren la app sin
 * destino.
 * Lo abre el shell ([com.hitbosss.presentation.navigation.AppLinksEffect]) cuando el usuario está en la app (API·P3).
 */
sealed interface AppLink {

    /** `hitbosss://profile/<userId>`: la ficha de ese usuario (si no existe, «Enlace no disponible», F15.7). */
    data class Profile(val userId: String) : AppLink

    /** `hitbosss://hit/<hitId>` (`<api>/deeplink/hit/<hitId>`, F15.18): Ver Hit de ese Hit. */
    data class Hit(val hitId: Int) : AppLink

    /** `hitbosss://hit/<algo>` cuyo id no es un entero positivo: «Enlace no disponible» del Hit (F15.18). */
    data object UnavailableHit : AppLink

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
        /**
         * Enlace del perfil de [userId] que se comparte (`<api>/deeplink/profile/<userId>`, F15.18): el API lo redirige
         * a `hitbosss://profile/<userId>` ([Profile]). El id (uid de Firebase) va tal cual. [apiBaseUrl], la del
         * buildType.
         */
        fun profileUrl(userId: String, apiBaseUrl: String = Environment.baseUrl): String =
            Environment.deeplinkBaseUrl(apiBaseUrl) + "$PROFILE_HOST/$userId"

        /**
         * Enlace de un Hit que se comparte (`<api>/deeplink/hit/<hitId>`, F15.18): el API lo redirige a
         * `hitbosss://hit/<hitId>` ([Hit]). [apiBaseUrl], la del buildType.
         */
        fun hitUrl(hitId: Int, apiBaseUrl: String = Environment.baseUrl): String =
            Environment.deeplinkBaseUrl(apiBaseUrl) + "$HIT_HOST/$hitId"

        /** Extras del intent de «Ver Hit» ([PublishedHit]). */
        const val EXTRA_PUBLISHED_HIT_ID = "com.hitbosss.extra.PUBLISHED_HIT_ID"
        const val EXTRA_PUBLISHED_CLIENT_HIT_ID = "com.hitbosss.extra.PUBLISHED_CLIENT_HIT_ID"
        private const val SCHEME = "hitbosss"
        private const val HIT_HOST = "hit"
        private const val PROFILE_HOST = "profile"
        private const val SAVED_HITS_HOST = "savedhits"

        /** Como el API (`^[1-9][0-9]*$`), y que quepa en un `Int`. */
        private val HIT_ID = Regex("^[1-9][0-9]{0,9}$")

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

        /**
         * El destino de [uri]; `null` si no es un enlace de la app (p. ej. el intent del icono, sin datos) o no lleva a
         * ninguna pantalla (`group`, `event`, desconocidos): la app se abre sin destino.
         */
        fun from(uri: Uri?): AppLink? {
            uri ?: return null
            if (!uri.scheme.equals(SCHEME, ignoreCase = true)) return null
            return app(uri.host, uri.pathSegments)
        }

        /** `hitbosss://<host>/<segmentos>`; los segmentos, ya descodificados, sin vacíos (barra final) ni query. */
        private fun app(host: String?, path: List<String>): AppLink? = when (host?.lowercase()) {
            SAVED_HITS_HOST -> PendingHits
            PROFILE_HOST -> path.singleOrNull()?.takeIf { it.isNotBlank() }?.let(::Profile)
            HIT_HOST -> path.singleOrNull()?.takeIf(HIT_ID::matches)?.toIntOrNull()?.let(::Hit) ?: UnavailableHit
            else -> null
        }
    }
}
