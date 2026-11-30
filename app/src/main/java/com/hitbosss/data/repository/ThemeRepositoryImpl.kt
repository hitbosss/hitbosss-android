package com.hitbosss.data.repository

import android.content.Context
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
 */
@Singleton
class ThemeRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
) : ThemeRepository {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _mode = MutableStateFlow(ThemeMode.fromKey(prefs.getString(KEY_MODE, null)))
    override val mode: StateFlow<ThemeMode> = _mode.asStateFlow()

    override fun setMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_MODE, mode.key) }
        _mode.value = mode
    }

    private companion object {
        const val PREFS = "hitbosss_appearance"
        const val KEY_MODE = "theme_mode"
    }
}
