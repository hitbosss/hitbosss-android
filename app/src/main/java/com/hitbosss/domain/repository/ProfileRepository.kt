package com.hitbosss.domain.repository

import com.hitbosss.domain.model.ExerciseProgress
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.HitStatusFilter
import com.hitbosss.domain.model.HitSummary
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.Page
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.domain.model.Segments
import com.hitbosss.domain.model.Sport
import com.hitbosss.domain.model.UserSummary

/**
 * Datos del Perfil en el API v2 (profile.md): ficha propia y ajena, sus Hits y su progreso, denunciar un perfil y
 * gestionar los Hits propios (ocultar, editar segmentos, borrar, ocultos). [unit] `null` = el sistema de medida del
 * usuario de la sesión (lo resuelve el servidor, A19). Los fallos llevan su `errorCode` (`toApiError()`):
 * `USER_NOT_FOUND`/`HIT_NOT_FOUND` (404) se tratan como «no encontrado» (H17), `RATE_LIMITED`…
 */
interface ProfileRepository {

    /** Perfil por id (`GET /v2/users/{id}`). Puede salir de la caché corta de la implementación (F12.2). */
    suspend fun getUser(userId: String, unit: MeasureSystem? = null): Result<UserSummary>

    /** Olvida las fichas cacheadas: lo que se pida después va al servidor (tirar para recargar). */
    fun forgetCachedUsers() = Unit

    /** Perfil por nombre exacto, sensible a mayúsculas (`GET /v2/users/by-username/{username}`, H16). */
    suspend fun getUserByUsername(username: String, unit: MeasureSystem? = null): Result<UserSummary>

    /**
     * Una página de Hits del usuario (`GET /v2/users/{id}/hits`), los publicados más recientes primero. [sport] `null` =
     * todas las disciplinas (H7). Al dueño le llegan también sus ocultos: se quitan con `ProfileStats` (B35).
     */
    suspend fun listUserHits(
        userId: String,
        sport: Sport? = null,
        status: HitStatusFilter = HitStatusFilter.All,
        offset: Int = 0,
        limit: Int = PAGE_LIMIT,
        unit: MeasureSystem? = null,
    ): Result<Page<HitSummary>>

    /**
     * Número de Hits del usuario con ese filtro: el `total` de `listUserHits` con `limit=1` (H6). Al dueño le cuenta
     * los ocultos: se descuentan con `ProfileStats.visibleCount` (B35).
     */
    suspend fun countUserHits(
        userId: String,
        sport: Sport? = null,
        status: HitStatusFilter = HitStatusFilter.All,
    ): Result<Int>

    /** Progreso por ejercicio (`GET /v2/users/{id}/progress`). */
    suspend fun getUserProgress(userId: String, unit: MeasureSystem? = null): Result<List<ExerciseProgress>>

    /**
     * Denuncia un perfil ajeno (`POST /v2/users/{id}/report`) con su motivo y, si hay, un comentario (≤ 1000; en
     * blanco no se manda). Fallos: `USER_SELF_REPORT`, `USER_REPORT_REASON_INVALID`, `RANK_COMMENT_INVALID`…
     */
    suspend fun reportUser(userId: String, reason: ReportReason, comment: String? = null): Result<Unit>

    /** Oculta o muestra un Hit propio (`PATCH /v2/hits/{id}/visibility`) → la visibilidad que queda (`true` = oculto). */
    suspend fun setHitVisibility(hitId: Int, hidden: Boolean): Result<Boolean>

    /** Cambia los segmentos de un Hit propio (`PATCH /v2/hits/{id}`; el peso no se edita, D12) → el Hit editado. */
    suspend fun editHit(hitId: Int, segments: Segments, unit: MeasureSystem? = null): Result<HitDetail>

    /** Borra un Hit propio en cualquier estado (`DELETE /v2/hits/{id}` **sin** `onlyPending`, D24). */
    suspend fun deleteHit(hitId: Int): Result<Unit>

    /** Una página de los Hits ocultos del usuario de la sesión (`GET /v2/hits/hidden`). */
    suspend fun listHiddenHits(
        offset: Int = 0,
        limit: Int = PAGE_LIMIT,
        unit: MeasureSystem? = null,
    ): Result<Page<HitSummary>>

    /**
     * RK propio de la disciplina (B34, H3): `me.position` del ranking `official` de [sport] sin filtros (por kilos,
     * Ambos, todos los niveles y edades, Global). `null` si no compite (le falta algún levantamiento del total).
     */
    suspend fun getOwnOfficialPosition(sport: Sport): Result<Int?>

    companion object {
        /** Filas por página (A21). */
        const val PAGE_LIMIT = 50
    }
}
