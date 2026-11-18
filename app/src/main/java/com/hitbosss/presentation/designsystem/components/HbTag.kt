package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Tipo del tag (ficha 8.01). Success, Warning, Error e Info van siempre en su versión sutil y con texto. */
enum class HbTagType { Neutral, Inverse, Brand, BrandSubtle, Success, Warning, Error, Info }

/**
 * Etiqueta de estado o categoría (ds-actions.md 8.01): nivel, ejercicio, rol. No es interactiva y se lee como texto
 * (el estado se entiende por el texto, no por el color). Alto 20, radio 4, padding horizontal 8, Label/S/SemiBold en
 * mayúsculas por el estilo; ancho del contenido.
 *
 * @param text en frase («Élite»); se pinta en mayúsculas.
 * @param icon opcional, del color del texto, a 12 dp y a 2 dp del texto (P14: el Figma no dibuja ningún tag con icono).
 */
@Composable
fun HbTag(
    text: String,
    modifier: Modifier = Modifier,
    type: HbTagType = HbTagType.Neutral,
    icon: Painter? = null,
) {
    val colors = hbTagColors(type)
    Row(
        modifier = modifier
            .height(TAG_HEIGHT)
            .background(colors.container, RoundedCornerShape(HbRadius.xs2))
            .padding(horizontal = HbSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Icon(painter = it, contentDescription = null, modifier = Modifier.size(TAG_ICON), tint = colors.content) }
        HbText(text = text, style = HbTheme.type.labelSSemiBold, color = colors.content, maxLines = 1)
    }
}

/** Fondo y texto de un tipo (los tokens `tag` del Figma, que apuntan a los semánticos). */
@Immutable
private data class HbTagColors(val container: Color, val content: Color)

/**
 * Tabla «Color por tipo» de la spec. Warning en oscuro sale #FDDDB6 porque `content/warning` oscuro ya es la muestra
 * (B7, P15); Error e Info en oscuro no están dibujados y salen de los tokens.
 */
@Composable
@ReadOnlyComposable
private fun hbTagColors(type: HbTagType): HbTagColors {
    val c = HbTheme.colors
    return when (type) {
        HbTagType.Neutral -> HbTagColors(c.bgSubtle, c.contentSecondary)
        HbTagType.Inverse -> HbTagColors(c.bgInverse, c.contentInverse)
        HbTagType.Brand -> HbTagColors(c.bgBrand, c.contentOnBrand)
        HbTagType.BrandSubtle -> HbTagColors(c.bgBrandSubtle, c.contentBrand)
        HbTagType.Success -> HbTagColors(c.bgSuccessSubtle, c.contentSuccess)
        HbTagType.Warning -> HbTagColors(c.bgWarningSubtle, c.contentWarning)
        HbTagType.Error -> HbTagColors(c.bgErrorSubtle, c.contentError)
        HbTagType.Info -> HbTagColors(c.bgInfoSubtle, c.contentInfo)
    }
}

/** Alto del tag (ficha) e icono propuesto (P14). */
private val TAG_HEIGHT = 20.dp
private val TAG_ICON = 12.dp

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbTagPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        ) {
            val label = stringResource(R.string.common_continue)
            HbTagType.entries.forEach { type ->
                Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs)) {
                    HbTag(label, type = type)
                    HbTag(label, type = type, icon = painterResource(HbIcons.Check))
                }
            }
        }
    }
}
