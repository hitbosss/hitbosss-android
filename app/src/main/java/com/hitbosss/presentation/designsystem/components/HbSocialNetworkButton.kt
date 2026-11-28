package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbPalette
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Red del «Botón red social» (propiedad Red de la ficha, en su orden) con su logo de marca de un color
 * (`assets-4.0/figma-iconos`). Las 9 del perfil son las del API; WhatsApp solo sale en «Compartir app» (D3).
 */
enum class HbSocialNetwork(@DrawableRes val logo: Int) {
    Instagram(R.drawable.ic_social_instagram),
    WhatsApp(R.drawable.ic_social_whatsapp),
    Telegram(R.drawable.ic_social_telegram),
    TikTok(R.drawable.ic_social_tiktok),
    X(R.drawable.ic_social_x),
    Facebook(R.drawable.ic_social_facebook),
    YouTube(R.drawable.ic_social_youtube),
    Threads(R.drawable.ic_social_threads),
    Snapchat(R.drawable.ic_social_snapchat),
    Strava(R.drawable.ic_social_strava),
}

/** Tamaño (ficha, «Variantes y estados»): círculo y logo. S en Perfil, M en Compartir app, L en Compartir perfil. */
enum class HbSocialNetworkSize(val container: Dp, val logo: Dp) {
    S(28.dp, 14.dp),
    M(48.dp, 20.dp),
    L(56.dp, 24.dp),
}

/**
 * Color: [White] es fijo (`alpha-white/300` con el logo `content/on-media`, para la cabecera de Perfil, siempre oscura);
 * [Theme] («Según tema») cambia con Light/Dark (`bg/muted` con el logo `content/primary`, para las hojas).
 */
enum class HbSocialNetworkColor { White, Theme }

/**
 * Botón red social (LIBRARY, 02 · Buttons 2.06): círculo (`radius/full`) con el logo de [network] centrado, sin
 * etiqueta. Mismo dibujo en Android e iOS.
 *
 * - En S (28) la caja de layout mide 28 y la zona táctil se amplía a 48 centrada (la ficha pide 44 en iOS; en Android,
 *   el mínimo de Material) sin mover lo de alrededor; M y L ya la cumplen.
 * - Ripple en el color del logo, recortado al círculo; anillo de foco del DS.
 * - [contentDescription]: el nombre de la red y, si se sabe, la cuenta («Instagram de marcos_vidal»).
 *
 * @param onClick `null` = sin clic propio: el botón va dentro de algo mayor que lo hace clicable (un destino de
 *   Compartir app con su etiqueta debajo). Entonces [interactionSource] es la de ese clicable, para pintar aquí el ripple.
 */
@Composable
fun HbSocialNetworkButton(
    network: HbSocialNetwork,
    contentDescription: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    size: HbSocialNetworkSize = HbSocialNetworkSize.M,
    color: HbSocialNetworkColor = HbSocialNetworkColor.Theme,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val (container, content) = socialNetworkColors(color)
    val shape = HbRadius.full
    val circle = Modifier
        .size(size.container)
        .hbFocusRing(focused, shape)
        .clip(shape)
        .background(container, shape)
        .indication(source, hbRipple(content))
    Box(modifier.size(size.container), contentAlignment = Alignment.Center) {
        val touch = if (onClick != null) {
            Modifier
                .wrapContentSize(unbounded = true)
                .minimumInteractiveComponentSize()
                .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
                .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
        } else {
            Modifier.semantics { if (contentDescription != null) this.contentDescription = contentDescription }
        }
        Box(touch, contentAlignment = Alignment.Center) {
            Box(circle, contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(network.logo),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(size.logo),
                )
            }
        }
    }
}

/** Fondo y logo de cada Color (ficha: `alpha-white/300` + `content/on-media`; `bg/muted` + `content/primary`). */
@Composable
private fun socialNetworkColors(color: HbSocialNetworkColor): Pair<Color, Color> = when (color) {
    HbSocialNetworkColor.White -> HbPalette.alphaWhite(WHITE_ALPHA) to HbPalette.White
    HbSocialNetworkColor.Theme -> HbTheme.colors.bgMuted to HbTheme.colors.contentPrimary
}

/** `alpha-white/300`. */
private const val WHITE_ALPHA = 0.16f

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbSocialNetworkButtonPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.sm),
        ) {
            HbSocialNetworkColor.entries.forEach { color ->
                Row(
                    Modifier
                        .background(if (color == HbSocialNetworkColor.White) HbPalette.Black else HbTheme.colors.bgCanvas)
                        .padding(HbSpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HbSocialNetworkSize.entries.forEach { size ->
                        HbSocialNetworkButton(HbSocialNetwork.Instagram, null, onClick = {}, size = size, color = color)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
                HbSocialNetwork.entries.forEach {
                    HbSocialNetworkButton(it, it.name, onClick = {}, size = HbSocialNetworkSize.S)
                }
            }
        }
    }
}
