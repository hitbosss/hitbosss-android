package com.hitbosss.presentation.navigation

import androidx.lifecycle.ViewModel
import com.hitbosss.core.deeplink.AppLink
import com.hitbosss.core.deeplink.DeepLinkBus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/**
 * Cuándo se abre el enlace pendiente de [DeepLinkBus] (F2.4, A17). Todo pide sesión (API·P3): solo se abre con el
 * usuario en la app (`inApp`: ni el splash, que sigue en pantalla durante su fundido, ni Acceso, ni la ficha de
 * competición, ni la actualización obligatoria); mientras tanto espera, también sin sesión, y se abre al entrar. Si se
 * sale de la sesión antes de abrirlo (cerrar sesión, sesión caducada, cancelar la ficha: de la app a Acceso), se
 * descarta: no pasa a la sesión siguiente.
 *
 * Es el ViewModel del shell (vive con la actividad); el shell le dice dónde está el usuario ([onLocationChanged]).
 */
@HiltViewModel
class AppLinksViewModel @Inject constructor(private val deepLinks: DeepLinkBus) : ViewModel() {

    private val inApp = MutableStateFlow(false)
    private var area = SessionArea.Launch

    /** El enlace que hay que abrir ya; `null` si no hay o si el usuario aún no está donde se abre. */
    val toOpen: Flow<AppLink?> = combine(deepLinks.pending, inApp) { link, inApp -> link.takeIf { inApp } }
        .distinctUntilChanged()

    /** @param inApp en la app, donde se abren los enlaces. */
    fun onLocationChanged(area: SessionArea, inApp: Boolean) {
        if (this.area == SessionArea.Session && area == SessionArea.Access) deepLinks.clear()
        this.area = area
        this.inApp.value = inApp
    }

    /** Lo quita de la cola para abrirlo; `false` si ya no está (lo abrió otra ventana de la app o llegó otro). */
    fun take(link: AppLink): Boolean = deepLinks.take(link)
}
