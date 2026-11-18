package com.hitbosss.domain.model

import com.hitbosss.domain.usecase.needsForcedUpdate

/**
 * Novedad de una versión (LOG-09, B16): un aviso sobre el Ranking que ve **una vez** quien actualiza desde una versión
 * anterior a [version]; no quien la instala de cero. El título y el mensaje los pone la presentación. Una entrada por
 * versión que traiga una función nueva.
 */
enum class WhatsNew(val version: String) {
    /** 4.0.0: la pestaña Progreso (LOG-09.1, «Descubre «Progreso»»). */
    Progress("4.0.0"),
    ;

    companion object {
        /**
         * Lo guardado para quien viene de una versión sin novedades vistas: la 3.x no guardaba nada de esto, así que
         * le tocan todas las que haya hasta su versión.
         */
        const val NONE_SEEN = "0"

        /**
         * La novedad que le toca a quien tiene instalada [installedVersion] y ya vio (o no le tocaban) las de hasta
         * [seenVersion] incluida: la más nueva de las que llegaron después de [seenVersion] y ya están en
         * [installedVersion]; `null` si no hay ninguna. Quien salta varias versiones ve solo la última.
         */
        fun pending(installedVersion: String, seenVersion: String): WhatsNew? {
            val version = pendingVersion(installedVersion, seenVersion, entries.map { it.version }) ?: return null
            return entries.first { it.version == version }
        }

        /** [pending] sobre una lista de versiones con novedad (en cualquier orden). */
        internal fun pendingVersion(installedVersion: String, seenVersion: String, versions: List<String>): String? =
            versions
                .filter { !installedVersion.isOlderThan(it) && seenVersion.isOlderThan(it) }
                .maxWithOrNull { a, b ->
                    when {
                        a.isOlderThan(b) -> -1
                        b.isOlderThan(a) -> 1
                        else -> 0
                    }
                }

        /** Compara por segmentos (`4.0.0` < `4.0.1` < `4.1`), como la versión mínima del API. */
        private fun String.isOlderThan(other: String): Boolean = needsForcedUpdate(this, other)
    }
}
