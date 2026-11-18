package com.hitbosss.domain.repository

import com.hitbosss.domain.model.WhatsNew

/**
 * Las novedades vistas en este móvil (LOG-09, B16), recordadas en local con claves nuevas de la 4.0. Lo que cuenta es la
 * versión hasta la que no queda ninguna por ver; la primera vez que arranca la app con este código se fija según la
 * instalación: si es nueva, la versión instalada (a quien instala de cero no le tocan las novedades que ya trae); si
 * la app se actualizó desde una versión que no guardaba nada (la 3.x), [WhatsNew.NONE_SEEN].
 */
interface WhatsNewRepository {
    /** Fija la instalación la primera vez (se llama en cada arranque; después no cambia nada). */
    fun recordInstall()

    /** La novedad que falta por ver con la versión instalada; `null` si no hay. */
    fun pending(): WhatsNew?

    /**
     * Las de la versión instalada y anteriores, vistas: al cerrar el aviso, o con una ficha de competición recién
     * creada (alguien nuevo en la app, como una instalación nueva).
     */
    fun markSeen()
}
