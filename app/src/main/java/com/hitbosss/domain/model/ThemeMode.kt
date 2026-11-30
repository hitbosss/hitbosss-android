package com.hitbosss.domain.model

/**
 * Tema de la app elegido en Ajustes (A5, F15.25): [System] (por defecto) sigue el modo claro u oscuro del teléfono;
 * [Light] y [Dark] lo fijan. Las piezas de modo fijo (B9: grabación, vídeo, Splash, Hero…) no cambian.
 */
enum class ThemeMode(val key: String) {
    System("system"),
    Light("light"),
    Dark("dark"),
    ;

    /** Oscuro o no, con [systemDark] = el teléfono está en modo oscuro. */
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        System -> systemDark
        Light -> false
        Dark -> true
    }

    companion object {
        /** Lo guardado; lo desconocido o vacío, [System]. */
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: System
    }
}
