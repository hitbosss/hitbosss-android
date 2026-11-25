package com.hitbosss.domain.repository

/**
 * La aceptación de la Política de privacidad y los Términos y condiciones de uso (casillas de Crear cuenta y hoja de
 * LOG-07.3), recordada en este móvil por cuenta de Firebase. No hay endpoint (login.md, hueco 10): sirve para que la
 * ficha no deje seguir sin aceptarlos (un arranque en frío con la hoja a medias).
 */
interface TermsRepository {
    fun isAccepted(uid: String): Boolean

    fun accept(uid: String)

    /** Borra lo recordado de [uid] (cuenta eliminada, SET-13.1). */
    fun forget(uid: String)
}
