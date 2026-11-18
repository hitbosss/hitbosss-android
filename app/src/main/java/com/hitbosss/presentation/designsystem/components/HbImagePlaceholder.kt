package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Hueco de una imagen de contenido sin foto (ds-content.md «Placeholders de imagen»; dibujado en la foto del Event
 * Card): `bg/muted` con el icono `image` (relleno) en `content/tertiary`, centrado, glifo de 18. Ocupa lo que le dé
 * [modifier] (tamaño y forma los pone quien lo usa: `Modifier.size(…).clip(…)`). Decorativo: no se anuncia.
 *
 * No es para personas (eso es el Avatar con iniciales, B8) ni para la carga de bloques (Skeleton).
 */
@Composable
fun HbImagePlaceholder(modifier: Modifier = Modifier) {
    val colors = HbTheme.colors
    Box(modifier.background(colors.bgMuted), contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(HbIcons.ImageFill),
            contentDescription = null,
            modifier = Modifier.size(ICON_SIZE),
            tint = colors.contentTertiary,
        )
    }
}

/** `image` (FILL 1, tamaño óptico 24) a 24 dp: el glifo mide 18 × 18, como en el Event Card. */
private val ICON_SIZE = 24.dp

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbImagePlaceholderPreview() {
    HbTheme {
        Box(Modifier.background(HbTheme.colors.bgSurface).padding(HbSpacing.md)) {
            HbImagePlaceholder(
                Modifier
                    .size(PREVIEW_WIDTH, PREVIEW_HEIGHT)
                    .clip(RoundedCornerShape(HbRadius.sm)),
            )
        }
    }
}

private val PREVIEW_WIDTH = 324.dp
private val PREVIEW_HEIGHT = 120.dp
