package com.hitbosss.data.repository

import com.hitbosss.core.MeasureSystemStore
import com.hitbosss.core.RefreshCoordinator
import com.hitbosss.data.remote.HitbosssApi
import com.hitbosss.domain.model.LoginResult
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.repository.LoginRepository
import javax.inject.Inject

class LoginRepositoryImpl @Inject constructor(
    private val api: HitbosssApi,
    private val refreshCoordinator: RefreshCoordinator,
    private val measureSystems: MeasureSystemStore,
) : LoginRepository {
    /**
     * Flujo crítico (ADR 002): una respuesta sin `isUserInApi` es un fallo de `/login`, no un «no registrado» (si no, un
     * 200 incompleto mandaría a la ficha a un usuario que sí existe).
     *
     * `/login` abre la sesión (arranque o recién entrado, quizá con otra cuenta): primero se vacía lo cacheado de la
     * anterior y, si responde, su sistema de medida queda en [MeasureSystemStore] (F12.2).
     */
    override suspend fun checkUserExists(): Result<LoginResult> {
        refreshCoordinator.onSessionChanged()
        return runCatching {
            val dto = api.checkUserExists()
            LoginResult(
                isUserInApi = checkNotNull(dto.isUserInApi) { "GET /login sin isUserInApi" },
                measurementSystem = dto.measurementSystem,
            )
        }.onSuccess { measureSystems.update(MeasureSystem.fromApi(it.measurementSystem)) }
    }
}
