package com.hitbosss.domain.repository

import com.hitbosss.domain.model.Tutorial

/**
 * Los recorridos de bienvenida ya vistos en este móvil (B16), recordados en local con claves nuevas de la 4.0: quien
 * viene de la 3.x también los ve. No hay API (P18).
 */
interface TutorialRepository {
    fun hasSeen(tutorial: Tutorial): Boolean

    /** Terminado («Entendido») o saltado («Saltar», atrás): no vuelve a salir. */
    fun markSeen(tutorial: Tutorial)
}
