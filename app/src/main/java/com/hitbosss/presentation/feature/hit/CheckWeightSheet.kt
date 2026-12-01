package com.hitbosss.presentation.feature.hit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.core.format.formatWeightValue
import com.hitbosss.core.format.symbol
import com.hitbosss.domain.model.HitDetail
import com.hitbosss.domain.model.LoadPart
import com.hitbosss.domain.model.LoadType
import com.hitbosss.domain.model.Weight
import com.hitbosss.domain.model.WeightUnit
import com.hitbosss.domain.model.weighIn
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Hoja «Comprobar peso» (ranking.md RNK-07.2): el vídeo publicado hasta el ejercicio (216 × 384, `radius/sm`; play
 * de contorno en el centro mientras está parado y, abajo a la izquierda, el tramo del pesaje «0:02 – 0:08»; sin tramo
 * marcado, sin etiqueta, B50), el desglose del peso (discos, barra y otras entradas tal cual las nombra el servidor; total en rojo)
 * y la nota. Su reproductor vive mientras la hoja esté abierta.
 *
 * @param video el del vídeo de 0:00 hasta el ejercicio (F15.22; sin segundo del ejercicio, entero); `null` sin vídeo
 *   (pendiente).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CheckWeightSheet(
    hit: HitDetail,
    video: HitVideo?,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) = CheckWeightSheet(hit.load, hit.total, hit.segments.weighIn, video, onDismissRequest, sheetState)

/**
 * «Comprobar peso» con los datos sueltos: la de Ver Hit y la de Revisar Hit (upload.md H11: el vídeo local, aún sin
 * publicar, con su desglose). [weighIn] es el tramo del pesaje en segundos del vídeo; `null`, sin etiqueta.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CheckWeightSheet(
    load: List<LoadPart>,
    total: Weight,
    weighIn: ClosedFloatingPointRange<Double>?,
    video: HitVideo?,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    HbModalSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.hit_check_weight_title),
        sheetState = sheetState,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.md)
                // .fig: 8 del contenido + 32 de la hoja (más el inset de la barra del sistema, que pone la hoja).
                .padding(bottom = HbSpacing.xs + HbSpacing.xl2),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (video != null) WeighInVideo(weighIn, video)
            Spacer(Modifier.height(HbSpacing.xs))
            load.filter { it.type is LoadType.Other }.let { others ->
                LoadRow(stringResource(R.string.hit_check_weight_plates), load.loadOf(LoadType.Plates, total.unit))
                LoadRow(stringResource(R.string.hit_check_weight_bar), load.loadOf(LoadType.Bar, total.unit))
                others.forEach { LoadRow(it.type.apiName, it.weight) }
            }
            LoadRow(stringResource(R.string.hit_check_weight_total), total, total = true)
            Spacer(Modifier.height(HbSpacing.xs))
            HbText(
                stringResource(R.string.hit_check_weight_note),
                HbTheme.type.bodyS,
                Modifier.fillMaxWidth(),
                color = HbTheme.colors.contentSecondary,
            )
        }
    }
}

@Composable
private fun WeighInVideo(weighIn: ClosedFloatingPointRange<Double>?, video: HitVideo) {
    val media = HbTheme.colors.bgMedia
    HbTheme(darkTheme = true) {
        val colors = HbTheme.colors
        val label = stringResource(if (video.isPlaying) R.string.hit_detail_pause else R.string.hit_detail_play)
        val shape = RoundedCornerShape(HbRadius.sm)
        Box(
            Modifier
                .size(VIDEO_WIDTH, VIDEO_HEIGHT)
                .clip(shape)
                .background(media)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !video.isLoading && !video.failed,
                    role = Role.Button,
                    onClickLabel = label,
                    onClick = video::toggle,
                )
                .testTag("check_weight_video"),
        ) {
            video.Frame(Modifier.matchParentSize())
            when {
                video.failed -> Box(
                    Modifier
                        .matchParentSize()
                        .clickable(role = Role.Button, onClick = video::retry),
                ) {
                    Icon(
                        painterResource(HbIcons.Error),
                        contentDescription = null,
                        modifier = Modifier.align(Alignment.Center).size(PLAY_ICON),
                        tint = colors.contentPrimary,
                    )
                }
                video.isLoading -> HbSpinner(Modifier.align(Alignment.Center))
                !video.isPlaying -> Icon(
                    painterResource(HbIcons.PlayArrow),
                    contentDescription = label,
                    modifier = Modifier.align(Alignment.Center).size(PLAY_ICON),
                    tint = colors.contentPrimary,
                )
            }
            weighIn?.let { range ->
                HbText(
                    stringResource(R.string.hit_check_weight_range, range.start.clock(floor = true), range.endInclusive.clock(floor = false)),
                    HbTheme.type.labelSSemiBold,
                    Modifier.align(Alignment.BottomStart).padding(start = HbSpacing.sm, bottom = HbSpacing.xs),
                    color = colors.contentPrimary,
                )
            }
        }
    }
}

/** Fila del desglose (39 con su divisor): etiqueta (Label/M; la spec dice Label/L, el .fig
 * Label/M/Medium) y cifra (Figure/M/ExtraBold) con su unidad (Label/M/Medium), en la misma línea base. */
@Composable
private fun LoadRow(label: String, weight: Weight, total: Boolean = false) {
    val colors = HbTheme.colors
    val locale = hbResourceLocale()
    val value = formatWeightValue(weight.value, locale)
    val unit = weight.unit.symbol.uppercase(locale)
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = ROW_HEIGHT)
                .clearAndSetSemantics { contentDescription = "$label: $value $unit" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HbText(label, HbTheme.type.labelM, Modifier.weight(1f).alignByBaseline(), color = colors.contentSecondary)
            HbText(value, HbTheme.type.figureMExtraBold, Modifier.alignByBaseline(), color = if (total) colors.contentBrand else colors.contentPrimary)
            Spacer(Modifier.width(HbSpacing.xs2))
            HbText(unit, HbTheme.type.labelM, Modifier.alignByBaseline(), color = colors.contentSecondary)
        }
        HbDivider()
    }
}

/** La entrada de [type] del desglose (sin ella, 0 en la unidad del total), como `HitDetail.loadOf`. */
private fun List<LoadPart>.loadOf(type: LoadType, unit: WeightUnit): Weight =
    firstOrNull { it.type == type }?.weight ?: Weight(0.0, unit)

/** Segundos del vídeo como «m:ss» (el inicio hacia abajo y el final hacia arriba: el tramo entero queda dentro). */
private fun Double.clock(floor: Boolean): String {
    val seconds = (if (floor) floor(this) else ceil(this)).toInt().coerceAtLeast(0)
    return String.format(Locale.ROOT, "%d:%02d", seconds / SECONDS_PER_MINUTE, seconds % SECONDS_PER_MINUTE)
}

private const val SECONDS_PER_MINUTE = 60
private val VIDEO_WIDTH = 216.dp
private val VIDEO_HEIGHT = 384.dp
private val PLAY_ICON = 40.dp
private val ROW_HEIGHT = 38.dp
