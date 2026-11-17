package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Variantes de Marca/Logo (ficha 11.01). */
enum class HbLogoVariant {
    /** Cabeceras y tarjetas compartibles (233 × 50). */
    Horizontal,

    /** Splash y formatos cuadrados o verticales (255 × 151). */
    Vertical,

    /** Espacios de menos de 120 dp de ancho (92 × 98, el isotipo del logo, P17). */
    Isotipo,
}

/**
 * Logo de HitBosss (foundations.md §5.1, §5.5): isotipo en rojo de marca y palabra en `content/primary`. El vector
 * tiene dos colores, así que no se tiñe: se elige el dibujo con la palabra negra o blanca según el tema de
 * [HbTheme] (respeta las piezas con oscuro forzado). Tamaño natural el del Figma; se escala sin deformar con un
 * `Modifier.height`/`width`.
 *
 * @param contentDescription «HitBosss» cuando el logo es el único identificador de la pantalla; si no, `null`.
 */
@Composable
fun HbLogo(
    variant: HbLogoVariant,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val dark = HbTheme.colors.isDark
    val res = when (variant) {
        HbLogoVariant.Horizontal ->
            if (dark) R.drawable.ic_brand_logo_horizontal_dark else R.drawable.ic_brand_logo_horizontal
        HbLogoVariant.Vertical ->
            if (dark) R.drawable.ic_brand_logo_vertical_dark else R.drawable.ic_brand_logo_vertical
        HbLogoVariant.Isotipo -> R.drawable.ic_brand_logo_isotipo
    }
    Image(
        painter = painterResource(res),
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Fit,
    )
}

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbLogoPreview() {
    HbTheme {
        Row(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.xl),
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.xl),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HbLogoVariant.entries.forEach { HbLogo(it) }
        }
    }
}
