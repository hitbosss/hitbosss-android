package com.hitbosss.domain.usecase

import com.hitbosss.core.network.isOffline
import com.hitbosss.domain.repository.ConfigRepository
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

/** Qué dice la versión mínima del API (`GET /config`) de la versión instalada. */
enum class VersionCheck {
    /** Vale (o el API contestó con un error: la versión mínima no bloquea). */
    OK,

    /** La versión instalada es menor que la mínima: actualización obligatoria. */
    FORCE_UPDATE,

    /** Sin respuesta del API (sin red, sin llegar al servidor o pasado [CheckMinimumVersionUseCase.TIMEOUT]). */
    OFFLINE,
}

/**
 * Primer paso de la decisión del arranque (login.md ANI-SPL «Datos»), que repite el «Reintentar» de LOG-01.A: la
 * versión mínima con un tope de [TIMEOUT]. Sin respuesta del API es [VersionCheck.OFFLINE] (el mismo criterio que
 * `UiError.offline`); un error con respuesta no bloquea ([VersionCheck.OK], como en la 3.x).
 */
class CheckMinimumVersionUseCase @Inject constructor(
    private val configRepository: ConfigRepository,
) {
    /** @param installedVersion `versionName` de la app. */
    suspend operator fun invoke(installedVersion: String): VersionCheck {
        val result = withTimeoutOrNull(TIMEOUT) { configRepository.getConfig() } ?: return VersionCheck.OFFLINE
        val config = result.getOrElse { error ->
            return if (error.isOffline()) VersionCheck.OFFLINE else VersionCheck.OK
        }
        return if (needsForcedUpdate(installedVersion, config.minimumVersion)) VersionCheck.FORCE_UPDATE else VersionCheck.OK
    }

    companion object {
        /**
         * `/config` solo sirve para la versión mínima y no bloquea: si tarda, se sigue (en el arranque siguiente se vuelve
         * a mirar). El splash no tiene aviso ni spinner: no puede quedarse quieto los 15 s de conexión + 60 s de lectura
         * de OkHttp.
         */
        val TIMEOUT = 4.seconds
    }
}

/** ¿La versión instalada es menor que la mínima que exige la API? Compara por segmentos (1.2.0). */
internal fun needsForcedUpdate(currentVersion: String, minimumVersion: String): Boolean {
    fun parts(v: String) = v.split(".").map { it.toIntOrNull() ?: 0 }
    val (cur, min) = parts(currentVersion) to parts(minimumVersion)
    for (i in 0 until maxOf(cur.size, min.size)) {
        val x = cur.getOrElse(i) { 0 }
        val y = min.getOrElse(i) { 0 }
        if (x != y) return x < y
    }
    return false
}
