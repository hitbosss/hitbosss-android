package com.hitbosss.presentation.feature.upload

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.unit.sp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbTag
import com.hitbosss.presentation.designsystem.components.HbTagType
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Tarjeta «Peso total» de Subir Hit (upload.md «Componentes propios del área», UPL-09.1, UPL-10.C1–C6): oscura en los
 * dos temas, 220 de alto y radio 20, con la foto de la barra con disco a la derecha. Arriba «Peso total» y, a la
 * derecha, el nivel del peso (píldora negra); en medio la cifra (96, condensada) con la unidad pegada (8 de separación,
 * alineadas por la base); abajo el tag de comparación con tu récord (rojo de marca: es información, no un error). Sin
 * nivel ni tag en el error de discos vacíos (UPL-10.A1) o mientras no hay perfil; sin tag la tarjeta mide 190 (como
 * UPL-10.A1).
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
    val shape = RoundedCornerShape(CARD_RADIUS)
    val label = stringResource(R.string.upload_total_weight)
    // Siempre oscura (la foto lo es): textos del tema oscuro; las píldoras, las del claro (negra y roja con texto blanco).
    HbTheme(darkTheme = true) {
        Box(
            modifier
                .fillMaxWidth()
                .height(if (comparison != null) CARD_HEIGHT else CARD_HEIGHT_NO_TAG)
                .clip(shape)
                .background(HbTheme.colors.bgCanvas, shape)
                .semantics(mergeDescendants = true) {},
        ) {
            Image(
                painter = painterResource(R.drawable.im_upload_total_weight),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .requiredSize(PHOTO_WIDTH, PHOTO_HEIGHT)
                    .offset(PHOTO_X, PHOTO_Y),
            )
            Column(Modifier.fillMaxSize().padding(horizontal = HbSpacing.lg, vertical = CARD_VERTICAL_PADDING)) {
                Row(Modifier.fillMaxWidth().height(TAG_ROW_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
                    HbText(label, HbTheme.type.labelSSemiBold, color = HbTheme.colors.contentSecondary)
                    Spacer(Modifier.weight(1f))
                    if (level != null) HbTheme(darkTheme = false) { HbTag(level, type = HbTagType.Inverse) }
                }
                Row(
                    Modifier
                        .padding(top = FIGURE_TOP)
                        .clearAndSetSemantics { contentDescription = "$total $unit" },
                    verticalAlignment = Alignment.Bottom,
                ) {
                    HbText(
                        total,
                        HbTheme.type.figureXl.let { it.copy(style = it.style.copy(fontSize = FIGURE_SIZE.sp, lineHeight = FIGURE_LINE.sp)) },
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

/** Medidas de la tarjeta (upload.md y el marco UPL-09.1 a escala): alto, radio, márgenes y la cifra. */
private val CARD_HEIGHT = 220.dp

/** Sin tag de comparación la tarjeta pierde su fila (UPL-10.A1 dibuja 190). */
private val CARD_HEIGHT_NO_TAG = 190.dp
private val CARD_RADIUS = 20.dp
private val CARD_VERTICAL_PADDING = 24.dp
private val TAG_ROW_HEIGHT = 20.dp
private val FIGURE_TOP = 13.dp
private const val FIGURE_SIZE = 96
private const val FIGURE_LINE = 96

/** La foto (1376 × 768) se pinta mayor que la tarjeta y desplazada para que el disco quede a la derecha, como el Figma. */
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
