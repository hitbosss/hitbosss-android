package com.hitbosss.presentation.feature.whatsnew

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hitbosss.core.deeplink.DeepLinkBus
import com.hitbosss.domain.model.WhatsNew
import com.hitbosss.domain.repository.WhatsNewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Novedades de la actualización (LOG-09, B16) sobre el Ranking: la que falta por ver en este móvil
 * ([WhatsNewRepository.pending]) hasta que el usuario la cierra; entonces queda vista y no vuelve a salir.
 *
 * Un enlace entrante va antes ([DeepLinkBus]): mientras haya uno por abrir, el aviso espera (si no, se vería un
 * instante encima del Ranking antes de que el enlace abra su pantalla) y sale cuando el usuario vuelva al Ranking.
 */
@HiltViewModel
class WhatsNewViewModel @Inject constructor(
    private val repository: WhatsNewRepository,
    deepLinks: DeepLinkBus,
) : ViewModel() {

    private val pending = MutableStateFlow(repository.pending())

    /** La novedad que se enseña ya; `null` si no hay ninguna por ver o si hay un enlace por abrir. */
    val state: StateFlow<WhatsNew?> = combine(pending, deepLinks.pending) { whatsNew, link ->
        whatsNew.takeIf { link == null }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, pending.value.takeIf { deepLinks.pending.value == null })

    /** «Aceptar», atrás o tocar fuera: cerrada y vista (login.md LOG-09: atrás también cuenta como visto). */
    fun onDismiss() {
        if (pending.value == null) return
        repository.markSeen()
        pending.value = null
    }
}
