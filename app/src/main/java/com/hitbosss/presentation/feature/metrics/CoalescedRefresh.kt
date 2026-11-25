package com.hitbosss.presentation.feature.metrics

import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.merge

/**
 * Ventana en la que las señales seguidas de `RefreshCoordinator` se juntan en una sola recarga: un cambio de sistema
 * de medida lanza tres (ranking, perfil y métricas) y subir, cambiar o borrar un HIT, dos.
 */
internal const val REFRESH_COALESCE_MS = 200L

/** Las [signals] que escucha una pantalla, juntas: una ráfaga dentro de [REFRESH_COALESCE_MS] da un solo aviso. */
@OptIn(FlowPreview::class)
internal fun coalescedRefresh(vararg signals: Flow<Unit>): Flow<Unit> = merge(*signals).debounce(REFRESH_COALESCE_MS)
