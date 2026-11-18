package com.hitbosss.data.repository

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.edit
import com.hitbosss.BuildConfig
import com.hitbosss.domain.model.WhatsNew
import com.hitbosss.domain.repository.WhatsNewRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * En `SharedPreferences` propias (`hitbosss_whats_new`, nuevas de la 4.0): la versión hasta la que no queda ninguna
 * novedad por ver. Instalación nueva o actualización lo dice el sistema (`PackageInfo`): `firstInstallTime` solo se pone
 * al instalar y `lastUpdateTime` cambia en cada actualización, así que son iguales solo en una instalación que aún no se
 * ha actualizado. Eso se mira **una vez**, en el primer arranque con este código (y se guarda): después, cualquier
 * actualización los separa para siempre, también a quien instaló de cero.
 */
class WhatsNewRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : WhatsNewRepository {

    private val prefs get() = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun recordInstall() {
        seenVersion()
    }

    override fun pending(): WhatsNew? = WhatsNew.pending(installedVersion(packageInfo()), seenVersion())

    override fun markSeen() {
        prefs.edit { putString(KEY_SEEN, installedVersion(packageInfo())) }
    }

    /** Lo guardado; si no hay nada (primer arranque con este código), lo fija según la instalación. */
    private fun seenVersion(): String = prefs.getString(KEY_SEEN, null) ?: run {
        val info = packageInfo()
        val freshInstall = info.firstInstallTime == info.lastUpdateTime
        val seen = if (freshInstall) installedVersion(info) else WhatsNew.NONE_SEEN
        prefs.edit { putString(KEY_SEEN, seen) }
        seen
    }

    private fun installedVersion(info: PackageInfo): String = info.versionName ?: BuildConfig.VERSION_NAME

    private fun packageInfo(): PackageInfo {
        val packageManager = context.packageManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(context.packageName, 0)
        }
    }

    private companion object {
        const val PREFS = "hitbosss_whats_new"
        const val KEY_SEEN = "seen_version"
    }
}
