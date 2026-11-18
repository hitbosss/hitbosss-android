package com.hitbosss.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ¿Tiene el móvil internet ahora? (A22) Para los estados «Sin conexión» de las pantallas: lo que se pinta lo decide el
 * fallo (sin respuesta del API = sin conexión, [UiError.offline]); esto dice **cuándo vuelve** la red, para recargar
 * sola una pantalla que está en «Sin conexión» («Te mostraremos los datos en cuanto vuelvas», Empty State del DS).
 *
 * Sigue la red por defecto del sistema y cuenta como conectada solo si Android ha comprobado que llega a internet
 * (`VALIDATED`, como la subida de la 3.x): un portal cautivo o una wifi sin salida cuentan como sin conexión. Vive lo que
 * el proceso (un solo aviso de red registrado).
 *
 * En los tests de un ViewModel: `ConnectivityObserver(MutableStateFlow(false))`.
 */
@Singleton
class ConnectivityObserver(val isOnline: StateFlow<Boolean>) {

    @Inject constructor(@ApplicationContext context: Context) :
        this(context.getSystemService(ConnectivityManager::class.java).onlineState())
}

/**
 * Estado de conexión de la red por defecto: el de ahora y, a partir de ahí, los avisos del sistema (desde Android 8,
 * `onCapabilitiesChanged` llega siempre justo después de `onAvailable`). Si no se puede registrar el aviso, se queda con
 * el valor de ahora.
 */
internal fun ConnectivityManager.onlineState(): StateFlow<Boolean> {
    val online = MutableStateFlow(getNetworkCapabilities(activeNetwork).hasInternet())
    runCatching {
        registerDefaultNetworkCallback(
            object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                    online.value = capabilities.hasInternet()
                }

                override fun onLost(network: Network) {
                    online.value = false
                }
            },
        )
    }
    return online.asStateFlow()
}

private fun NetworkCapabilities?.hasInternet(): Boolean =
    this != null &&
        hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
