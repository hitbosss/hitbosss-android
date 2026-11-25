package com.hitbosss.presentation.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Pantalla del sistema donde se elige el idioma de la app (SET-03.1, B24): en Android 13+ la de idioma **de la app**
 * (`ACTION_APP_LOCALE_SETTINGS`, con `locales_config.xml`); en Android 8–12, que no la tienen, la de idioma **del
 * sistema** (`ACTION_LOCALE_SETTINGS`). El idioma no se elige dentro de la app.
 */
internal fun languageSettingsIntent(context: Context, sdk: Int = Build.VERSION.SDK_INT): Intent =
    if (sdk >= Build.VERSION_CODES.TIRAMISU) {
        Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null))
    } else {
        Intent(Settings.ACTION_LOCALE_SETTINGS)
    }

/** Abre [languageSettingsIntent]; si el móvil no la tiene, los ajustes generales del sistema. */
fun openLanguageSettings(context: Context) {
    runCatching { context.startActivity(languageSettingsIntent(context)) }
        .recoverCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
}
