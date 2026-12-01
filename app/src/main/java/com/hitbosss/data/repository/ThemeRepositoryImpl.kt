package com.hitbosss.data.repository

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.core.content.edit
import com.hitbosss.domain.model.ThemeMode
import com.hitbosss.domain.repository.ThemeRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * En `SharedPreferences` propias (`hitbosss_appearance`, nuevas de la 4.0). Se leen al crearse (un fichero de una clave)
 * para que la actividad pinte el primer frame con el tema elegido; se escriben con `apply` (en segundo plano).
 *
 * Lo nativo (barra de copiar/pegar, autocompletar, el splash del sistema) no mira `HbTheme`, sino el modo noche de la
 * configuración: en API 31+ se fija el de la app (`UiModeManager.setApplicationNightMode`, que el sistema guarda) al
 * crearse y al elegir (F15.41). Con el mismo valor no hace nada; si cambia, el sistema recrea la actividad una vez
 * con el tema de `values-night` (no hay bucle). Con Sistema, `MODE_NIGHT_AUTO`: la app vuelve a seguir al teléfono. En
 * API 26–30 no hay equivalente sin AppCompat: lo nativo sigue al sistema.
 */
@Singleton
class ThemeRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
) : ThemeRepository {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val uiModes = context.getSystemService(UiModeManager::class.java)

    private val _mode = MutableStateFlow(ThemeMode.fromKey(prefs.getString(KEY_MODE, null)))
    override val mode: StateFlow<ThemeMode> = _mode.asStateFlow()

    init {
        applyToPlatform(_mode.value)
    }

    override fun setMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_MODE, mode.key) }
        _mode.value = mode
        applyToPlatform(mode)
    }

    private fun applyToPlatform(mode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val night = when (mode) {
            ThemeMode.System -> UiModeManager.MODE_NIGHT_AUTO
            ThemeMode.Light -> UiModeManager.MODE_NIGHT_NO
            ThemeMode.Dark -> UiModeManager.MODE_NIGHT_YES
        }
        // ponytail: se llama en cada arranque sin guarda propia (una guarda en prefs se desincroniza con Auto Backup).
        uiModes?.setApplicationNightMode(night)
    }

    private companion object {
        const val PREFS = "hitbosss_appearance"
        const val KEY_MODE = "theme_mode"
    }
}
