package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.GoogleButtonTextStyle
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbPalette
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Proveedor del acceso. Solo Google: los botones de Apple no se muestran en Android hasta que se decida (B12, exige
 * configurar el proveedor en Firebase). Si entra, su ficha da los colores (negro/blanco) y falta el logo oficial.
 */
enum class HbSocialProvider { Google }

/** Claro = sobre fondo claro; Oscuro = sobre fondo oscuro (lo decide el fondo, no el componente). */
enum class HbSocialStyle { Light, Dark }

/**
 * Botón de acceso con un proveedor (ds-actions.md 2.05, sistema puro): píldora de 44 con el logo oficial (20) y el
 * texto a 12, centrados. Colores, logo y tipografía son los de la guía de marca del proveedor (no tokens del DS):
 * Google = Roboto Medium 14 sin mayúsculas, fondo blanco con borde #747775 (Claro) o #131314 con borde #8E918F
 * (Oscuro). Ancho completo desde la pantalla con `Modifier.fillMaxWidth()`.
 *
 * Sin estados dibujados: ripple en el color del texto, anillo de foco común y, deshabilitado, todo al 38 %
 * (propuesta).
 */
@Composable
fun HbSocialButton(
    provider: HbSocialProvider,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: HbSocialStyle = if (HbTheme.colors.isDark) HbSocialStyle.Dark else HbSocialStyle.Light,
    text: String = stringResource(
        when (provider) {
            HbSocialProvider.Google -> R.string.ds_social_continue_google
        },
    ),
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val colors = socialColors(provider, style)
    val shape = HbRadius.full
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .hbFocusRing(focused, shape)
            .clip(shape)
            .background(colors.container, shape)
            .border(HbBorder.thin, colors.border, shape)
            .clickable(
                interactionSource = source,
                indication = hbRipple(colors.content),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .height(HEIGHT)
            .padding(horizontal = HbSpacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(
                    when (provider) {
                        HbSocialProvider.Google -> R.drawable.ic_social_google
                    },
                ),
                contentDescription = null,
                modifier = Modifier.size(LOGO_SIZE),
            )
            HbText(text = text, style = GoogleButtonTextStyle, color = colors.content, maxLines = 1)
        }
    }
}

private class SocialColors(val container: Color, val border: Color, val content: Color)

/** Tabla «Medidas y colores» de la spec (colores de la guía de Google). */
private fun socialColors(provider: HbSocialProvider, style: HbSocialStyle): SocialColors = when (provider) {
    HbSocialProvider.Google -> when (style) {
        HbSocialStyle.Light -> SocialColors(HbPalette.White, HbPalette.GoogleLightStroke, HbPalette.GoogleLightText)
        HbSocialStyle.Dark -> SocialColors(HbPalette.GoogleDarkFill, HbPalette.GoogleDarkStroke, HbPalette.GoogleDarkText)
    }
}

private val HEIGHT = 44.dp
private val LOGO_SIZE = 20.dp
private const val DISABLED_ALPHA = 0.38f

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbSocialButtonPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.sm),
        ) {
            HbSocialStyle.entries.forEach { style ->
                HbSocialButton(HbSocialProvider.Google, onClick = {}, Modifier.fillMaxWidth(), style = style)
            }
            HbSocialButton(HbSocialProvider.Google, onClick = {}, Modifier.fillMaxWidth(), enabled = false)
        }
    }
}
