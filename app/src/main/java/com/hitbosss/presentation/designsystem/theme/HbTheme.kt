package com.hitbosss.presentation.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

val LocalHbColors = staticCompositionLocalOf { LightHbColors }
val LocalHbTypography = staticCompositionLocalOf { DefaultHbTypography }

/** Acceso a los tokens de la 4.0: `HbTheme.colors.bgCanvas`, `HbTheme.type.titleL`, `HbTheme.spacing.md`… */
object HbTheme {
    val colors: HbColors
        @Composable @ReadOnlyComposable
        get() = LocalHbColors.current

    val type: HbTypography
        @Composable @ReadOnlyComposable
        get() = LocalHbTypography.current

    val spacing = HbSpacing
    val radius = HbRadius
    val border = HbBorder
}

/**
 * Tema de la 4.0: claro u oscuro según el sistema (A5) o el elegido en Ajustes (F15.25: la raíz, `MainActivity`, pasa
 * [darkTheme]; también la ventana, con [applyHbWindowTheme]). Da los tokens por `CompositionLocal` y un `MaterialTheme`
 * derivado de ellos. Las piezas de modo fijo (Hero, Header compacto, visor de foto, notificación de subida) se
 * envuelven en `HbTheme(darkTheme = true)` (B9).
 */
@Composable
fun HbTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkHbColors else LightHbColors
    val colorScheme = remember(colors) { colors.toColorScheme() }
    val typography = remember { DefaultHbTypography.toMaterial() }
    CompositionLocalProvider(
        LocalHbColors provides colors,
        LocalHbTypography provides DefaultHbTypography,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = HbShapes,
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.contentPrimary, content = content)
        }
    }
}
