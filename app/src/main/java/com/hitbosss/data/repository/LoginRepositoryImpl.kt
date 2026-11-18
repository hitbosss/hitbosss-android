package com.hitbosss.data.repository

import com.hitbosss.data.remote.HitbosssApi
import com.hitbosss.domain.model.LoginResult
import com.hitbosss.domain.repository.LoginRepository
import javax.inject.Inject

class LoginRepositoryImpl @Inject constructor(
    private val api: HitbosssApi,
) : LoginRepository {
    /**
     * Flujo crítico (ADR 002): una respuesta sin `isUserInApi` es un fallo de `/login`, no un «no registrado» (si no, un
     * 200 incompleto mandaría a la ficha a un usuario que sí existe).
     */
    override suspend fun checkUserExists(): Result<LoginResult> =
        runCatching {
            val dto = api.checkUserExists()
            LoginResult(
                isUserInApi = checkNotNull(dto.isUserInApi) { "GET /login sin isUserInApi" },
                measurementSystem = dto.measurementSystem,
            )
        }
}
