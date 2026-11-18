package com.hitbosss.data.local

import android.content.Context
import android.telephony.TelephonyManager
import java.util.Locale

/**
 * Países del móvil para preseleccionar el de la ficha (login.md LOG-06.6, «Preseleccionado según tu región»), por orden:
 * el de la SIM, el de la red y el de la configuración regional. Sin permisos. Solo los que tienen forma de código ISO
 * (2 letras, en mayúsculas); quien los usa se queda con el primero que conozca.
 */
fun deviceCountryCodes(context: Context): List<String> {
    val telephony = context.getSystemService(TelephonyManager::class.java)
    return listOf(telephony?.simCountryIso, telephony?.networkCountryIso, Locale.getDefault().country)
        .map { it?.trim()?.uppercase(Locale.ROOT).orEmpty() }
        .filter { it.length == 2 && it.all(Char::isLetter) }
}
