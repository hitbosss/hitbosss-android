package com.hitbosss.presentation.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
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
 *
 * Por defecto para todo lo que no los fija (F15.41): selección de texto en `content/brand` (asas) sobre
 * `bg/brand-subtle`, y el ripple de la app (el `ripple()` de `MaterialTheme`, en el color del contenido, con las
 * opacidades de [HbRippleAlpha]: sin velo de foco) en los `clickable` sin `indication` y en los Material tal cual.
 *
 * [darkTheme] sigue teniendo valor por defecto: lo usan cientos de previews y capturas. En la app siempre se pasa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HbTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkHbColors else LightHbColors
    val colorScheme = remember(colors) { colors.toColorScheme() }
    val typography = remember { DefaultHbTypography.toMaterial() }
    val selection = remember(colors) { TextSelectionColors(colors.contentBrand, colors.bgBrandSubtle) }
    CompositionLocalProvider(
        LocalHbColors provides colors,
        LocalHbTypography provides DefaultHbTypography,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = HbShapes,
        ) {
            // Dentro de MaterialTheme, que pone los suyos (selección en `primary`, ripple con velo de foco).
            CompositionLocalProvider(
                LocalContentColor provides colors.contentPrimary,
                LocalTextSelectionColors provides selection,
                LocalRippleConfiguration provides HbRippleConfiguration,
                content = content,
            )
        }
    }
}

/** Opacidades del ripple del DS (las de M3 sin velo de foco: el foco es el anillo `hbFocusRing`). */
internal val HbRippleAlpha = RippleAlpha(
    draggedAlpha = 0.16f,
    focusedAlpha = 0f,
    hoveredAlpha = 0.08f,
    pressedAlpha = 0.10f,
)

@OptIn(ExperimentalMaterial3Api::class)
private val HbRippleConfiguration = RippleConfiguration(rippleAlpha = HbRippleAlpha)
