package com.hitbosss.presentation.feature.ranking

import android.annotation.SuppressLint
import android.content.Context
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

/** Coordenadas del usuario de la sesión (solo las suyas: la app no guarda ni pinta las de otros, §3.5). */
data class GeoPoint(val latitude: Double, val longitude: Double)

/**
 * Lectura puntual de la ubicación del usuario para «Actual» del Ranking (RNK-04.10): precisión equilibrada (basta la
 * aproximada; el servidor la redondea). El permiso lo pide la pantalla antes; sin permiso o sin ubicación, `null`.
 * Abierta para sustituirla en los tests.
 */
open class RankingLocationService @Inject constructor(@ApplicationContext private val context: Context) {

    @SuppressLint("MissingPermission")
    open suspend fun currentLocation(): GeoPoint? = suspendCancellableCoroutine { cont ->
        runCatching {
            LocationServices.getFusedLocationProviderClient(context)
                .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener { location -> cont.resume(location?.let { GeoPoint(it.latitude, it.longitude) }) }
                .addOnFailureListener { cont.resume(null) }
        }.onFailure { cont.resume(null) } // SecurityException si el permiso se retiró entre medias.
    }
}
