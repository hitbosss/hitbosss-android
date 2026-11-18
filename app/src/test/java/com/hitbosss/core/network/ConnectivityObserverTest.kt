package com.hitbosss.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
import android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetwork
import org.robolectric.shadows.ShadowNetworkCapabilities

/**
 * Conectividad (F2.3, A22) sin red real: el `ConnectivityManager` es el de Robolectric (`ShadowConnectivityManager`), al
 * que se le fija la red activa y se le llaman a mano los avisos de la red por defecto.
 */
@RunWith(AndroidJUnit4::class)
class ConnectivityObserverTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val manager = context.getSystemService(ConnectivityManager::class.java)
    private val shadow = shadowOf(manager)
    private val wifi: Network = ShadowNetwork.newInstance(7)

    private fun capabilities(vararg capability: Int): NetworkCapabilities =
        ShadowNetworkCapabilities.newInstance().also { caps ->
            capability.forEach { shadowOf(caps).addCapability(it) }
        }

    /** Arranca el observador y devuelve su estado y el aviso de red por defecto que ha registrado. */
    private fun observe(): Pair<StateFlow<Boolean>, ConnectivityManager.NetworkCallback> {
        val before = shadow.networkCallbacks.toSet()
        val online = manager.onlineState()
        val callback = (shadow.networkCallbacks - before).single()
        return online to callback
    }

    @Test
    fun `empieza con la red activa si tiene internet comprobado`() {
        shadow.setNetworkCapabilities(manager.activeNetwork, capabilities(NET_CAPABILITY_INTERNET, NET_CAPABILITY_VALIDATED))

        assertTrue(observe().first.value)
    }

    @Test
    fun `sin red activa empieza sin conexion`() {
        shadow.setActiveNetworkInfo(null)

        assertFalse(observe().first.value)
    }

    @Test
    fun `una red sin internet comprobado cuenta como sin conexion`() {
        // Portal cautivo o red sin salida: Android no la valida.
        shadow.setNetworkCapabilities(manager.activeNetwork, capabilities(NET_CAPABILITY_INTERNET))

        assertFalse(observe().first.value)
    }

    @Test
    fun `sigue a la red por defecto cuando llega, se valida y se pierde`() {
        shadow.setActiveNetworkInfo(null)
        val (online, callback) = observe()
        val seen = mutableListOf(online.value)

        callback.onAvailable(wifi)
        callback.onCapabilitiesChanged(wifi, capabilities(NET_CAPABILITY_INTERNET))
        seen += online.value
        callback.onCapabilitiesChanged(wifi, capabilities(NET_CAPABILITY_INTERNET, NET_CAPABILITY_VALIDATED))
        seen += online.value
        callback.onLost(wifi)
        seen += online.value

        assertEquals(listOf(false, false, true, false), seen)
    }

    @Test
    fun `el observador de la app usa el ConnectivityManager del sistema`() {
        shadow.setNetworkCapabilities(manager.activeNetwork, capabilities(NET_CAPABILITY_INTERNET, NET_CAPABILITY_VALIDATED))
        val before = shadow.networkCallbacks.toSet()

        val observer = ConnectivityObserver(context)
        val callback = (shadow.networkCallbacks - before).single()
        assertTrue(observer.isOnline.value)

        callback.onLost(wifi)
        assertFalse(observer.isOnline.value)
    }
}
