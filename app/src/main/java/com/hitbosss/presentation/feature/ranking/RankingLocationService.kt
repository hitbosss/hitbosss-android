package com.hitbosss.presentation.feature.ranking

import android.annotation.SuppressLint
import android.content.Context
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

/** Coordenadas del usuario de la sesión (solo las suyas: la app no guarda ni pinta las de otros, §3.5). */
data class GeoPoint(val latitude: Double, val longitude: Double)

/**
 * Lectura puntual de la ubicación del usuario para «Actual» del Ranking (RNK-04.10): precisión equilibrada (basta la
 * aproximada; el servidor la redondea). Vale una ubicación del sistema de hace [MAX_AGE_MS] como mucho (sale al
 * momento) y se pide una nueva durante [DURATION_MS] como mucho; si no llega, la última conocida si la hay. El permiso
 * lo pide la pantalla antes; sin permiso o sin ubicación, `null`. El ViewModel pone además su tope
 * ([LOCATION_TIMEOUT_MS]). Abierta para sustituirla en los tests.
 */
open class RankingLocationService @Inject constructor(@ApplicationContext private val context: Context) {

    open suspend fun currentLocation(): GeoPoint? {
        val client = LocationServices.getFusedLocationProviderClient(context)
        return fresh(client) ?: last(client)
    }

    @SuppressLint("MissingPermission")
    private suspend fun fresh(client: FusedLocationProviderClient): GeoPoint? = suspendCancellableCoroutine { cont ->
        val cancel = CancellationTokenSource()
        cont.invokeOnCancellation { cancel.cancel() }
        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
            .setMaxUpdateAgeMillis(MAX_AGE_MS)
            .setDurationMillis(DURATION_MS)
            .build()
        runCatching {
            client.getCurrentLocation(request, cancel.token)
                .addOnSuccessListener { location -> cont.resume(location?.let { GeoPoint(it.latitude, it.longitude) }) }
                .addOnFailureListener { cont.resume(null) }
                .addOnCanceledListener { if (cont.isActive) cont.resume(null) }
        }.onFailure { cont.resume(null) } // SecurityException si el permiso se retiró entre medias.
    }

    @SuppressLint("MissingPermission")
    private suspend fun last(client: FusedLocationProviderClient): GeoPoint? = suspendCancellableCoroutine { cont ->
        runCatching {
            client.lastLocation
                .addOnSuccessListener { location -> cont.resume(location?.let { GeoPoint(it.latitude, it.longitude) }) }
                .addOnFailureListener { cont.resume(null) }
        }.onFailure { cont.resume(null) }
    }

    private companion object {
        /** Ubicación del sistema que aún vale (el radio de «Cerca» es de 50 km, API·P9). */
        const val MAX_AGE_MS = 5 * 60_000L

        /** Tiempo para una lectura nueva, por debajo del tope del ViewModel para dejar sitio a la última conocida. */
        const val DURATION_MS = 8_000L
    }
}
