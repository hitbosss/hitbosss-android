package com.hitbosss.data.repository

import com.hitbosss.core.MeasureSystemStore
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.core.cache.MemoryCache
import com.hitbosss.core.cache.MonotonicClock
import com.hitbosss.data.remote.HitbosssApiV2
import com.hitbosss.data.remote.dto.v2.UserProfileDto
import com.hitbosss.domain.model.MeasureSystem
import javax.inject.Inject
import javax.inject.Singleton

/**
 * `GET /v2/users/{id}` cacheado unos segundos (F12.2), compartido por [ProfileRepositoryImpl] y [UserRepositoryImpl]:
 * Ver Hit (el género del atleta) → Ver perfil no repite la petición. Clave = id + unidad (sin unidad, la de la sesión,
 * que es la que aplica el servidor). Se vacía con `RefreshCoordinator.profile` y al cambiar de sesión.
 */
@Singleton
class UserCache @Inject constructor(
    private val api: HitbosssApiV2,
    private val measureSystems: MeasureSystemStore,
    refreshCoordinator: RefreshCoordinator,
    clock: MonotonicClock,
) {
    private data class Key(val userId: String, val unit: String?)

    private val cache = MemoryCache<Key, UserProfileDto>(TTL_MS, clock)

    init {
        refreshCoordinator.clearWithProfile(cache::clear)
    }

    suspend fun get(userId: String, unit: MeasureSystem?): UserProfileDto =
        cache.get(Key(userId, (unit ?: measureSystems.current)?.apiName)) { api.getUser(userId, unit?.apiName) }

    fun clear() = cache.clear()

    companion object {
        const val TTL_MS = 60_000L
    }
}
