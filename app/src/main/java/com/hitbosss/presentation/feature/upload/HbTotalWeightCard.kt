package com.hitbosss.presentation.feature.upload

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbTag
import com.hitbosss.presentation.designsystem.components.HbTagType
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Tarjeta «Peso total» de Subir Hit (upload.md «Componentes propios del área», UPL-09.1, UPL-10.C1–C6): oscura en los
 * dos temas, 220 de alto, radio 24 y borde `border/default` de 1 por dentro (.fig), con la foto de la barra con disco a
 * la derecha. Arriba «Peso total» y, a la derecha, el nivel del peso (píldora negra); en medio la cifra (Display/2XL)
 * con la unidad pegada (8 de separación, alineadas por la base); abajo el tag de comparación con tu récord (rojo de
 * marca: es información, no un error). Sin nivel ni tag en el error de discos vacíos (UPL-10.A1) o mientras no hay
 * perfil; sin tag la tarjeta mide 192 y, sin nivel, la cabecera es la línea de «Peso total» (16, como UPL-10.A1).
 *
 * @param total cifra ya formateada («172,5»).
 * @param unit «kg»/«lbs» (se pinta en mayúsculas).
 * @param level nombre del nivel («Élite») o `null`.
 * @param comparison texto del tag («Superas tu récord · +7,5 kg») o `null`.
 */
@Composable
internal fun HbTotalWeightCard(
    total: String,
    unit: String,
    level: String?,
    comparison: String?,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(HbRadius.xl)
    val label = stringResource(R.string.upload_total_weight)
    // Siempre oscura (la foto lo es): textos del tema oscuro; las píldoras, las del claro (negra y roja con texto blanco).
    HbTheme(darkTheme = true) {
        Box(
            modifier
                .fillMaxWidth()
                .height(if (comparison != null) CARD_HEIGHT else CARD_HEIGHT_NO_TAG)
                .clip(shape)
                .background(HbTheme.colors.bgCanvas, shape)
                .border(HbBorder.thin, HbTheme.colors.borderDefault, shape)
                .semantics(mergeDescendants = true) {},
        ) {
            // En tarjetas más anchas que la del Figma (pantallas de más de 390) la foto crece con el ancho: si no, quedaría
            // una franja negra a la derecha.
            BoxWithConstraints(Modifier.matchParentSize()) {
                val scale = (maxWidth / PHOTO_REFERENCE_WIDTH).coerceAtLeast(1f)
                Image(
                    painter = painterResource(R.drawable.im_upload_total_weight),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .requiredSize(PHOTO_WIDTH * scale, PHOTO_HEIGHT * scale)
                        .offset(PHOTO_X * scale, PHOTO_Y * scale),
                )
            }
            // El .fig cuenta el borde dentro del padding: el contenido empieza a 1 + 20 y 1 + 24.
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(HbBorder.thin)
                    .padding(horizontal = HbSpacing.lg, vertical = HbSpacing.xl),
            ) {
                Row(
                    Modifier.fillMaxWidth().then(if (level != null) Modifier.height(TAG_ROW_HEIGHT) else Modifier),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HbText(label, HbTheme.type.labelSSemiBold, color = HbTheme.colors.contentSecondary)
                    Spacer(Modifier.weight(1f))
                    if (level != null) HbTheme(darkTheme = false) { HbTag(level, type = HbTagType.Inverse) }
                }
                Row(
                    Modifier
                        .padding(top = HbSpacing.sm)
                        .clearAndSetSemantics { contentDescription = "$total $unit" },
                    verticalAlignment = Alignment.Bottom,
                ) {
                    HbText(
                        total,
                        HbTheme.type.display2xl,
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline(),
                    )
                    Spacer(Modifier.width(HbSpacing.xs))
                    HbText(
                        unit,
                        HbTheme.type.titleL,
                        color = HbTheme.colors.contentSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (comparison != null) HbTheme(darkTheme = false) { HbTag(comparison, type = HbTagType.Brand) }
            }
        }
    }
}

/** Medidas de la tarjeta (marco UPL-09.1 del .fig): alto y fila de la cabecera con el nivel (la del Tag). */
private val CARD_HEIGHT = 220.dp

/** Sin tag de comparación la tarjeta pierde su fila (UPL-10.A1 del .fig: 192). */
private val CARD_HEIGHT_NO_TAG = 192.dp
private val TAG_ROW_HEIGHT = 20.dp

/**
 * La foto (1376 × 768) se pinta mayor que la tarjeta y desplazada para que el disco quede a la derecha, como el Figma
 * (medidas para la tarjeta de 358 del marco de 390; en tarjetas más anchas todo escala con el ancho).
 */
private val PHOTO_REFERENCE_WIDTH = 358.dp
private val PHOTO_WIDTH = 461.dp
private val PHOTO_HEIGHT = 257.dp
private val PHOTO_X = (-89).dp
private val PHOTO_Y = (-4).dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbTotalWeightCardPreview() {
    HbTheme {
        Column(Modifier.padding(HbSpacing.md)) {
            HbTotalWeightCard(total = "180", unit = "kg", level = "Élite", comparison = "Superas tu récord · +7,5 kg")
            Spacer(Modifier.height(HbSpacing.md))
            HbTotalWeightCard(total = "20", unit = "kg", level = null, comparison = null)
        }
    }
}
