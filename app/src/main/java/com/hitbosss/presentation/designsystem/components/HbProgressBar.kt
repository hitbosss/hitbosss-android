package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt

/**
 * Barra de progreso determinado del DS (ds-navigation-feedback.md, Progress Bar): pista de 4 en `bg/muted` y relleno
 * en `bg/brand` (los dos con extremos redondeados), desde el inicio de la línea (la izquierda; la derecha en RTL).
 * Ocupa el ancho que le den (358 en el DS). La ficha dibuja pasos del 25 %; el valor es continuo. Para cargas sin
 * porcentaje, [HbSpinner].
 *
 * El relleno sigue al valor en 200 ms lineales (propuesta de la spec; con «Quitar animaciones», al instante). TalkBack
 * la anuncia como barra de progreso con el porcentaje real («25 %»), no el del relleno a medio camino.
 *
 * @param progress de 0 a 1 (fuera de ese rango se recorta); lambda para que cada cambio solo vuelva a pintar.
 * @param modifier va al nodo con la semántica (el del dibujo).
 */
@Composable
fun HbProgressBar(progress: () -> Float, modifier: Modifier = Modifier) {
    val currentProgress by rememberUpdatedState(progress)
    // NaN (p. ej. bytes/total con total = 0) tumbaría `ProgressBarRangeInfo` y `roundToInt`: cuenta como 0.
    val target = { currentProgress().let { if (it.isNaN()) 0f else it.coerceIn(0f, 1f) } }
    val fill = remember { Animatable(target()) }
    LaunchedEffect(fill) {
        snapshotFlow(target).collectLatest { fill.animateTo(it, tween(FILL_ANIMATION_MS, easing = LinearEasing)) }
    }
    // El texto de TalkBack se forma al leer la semántica (sin recomponer en cada cambio), en el idioma de los
    // recursos.
    val percentFormat = stringResource(R.string.ds_percent)
    val locale = hbResourceLocale()
    val colors = HbTheme.colors
    Canvas(
        modifier
            .semantics {
                val value = target()
                progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
                stateDescription = String.format(locale, percentFormat, (value * PERCENT).roundToInt())
            }
            .fillMaxWidth()
            .height(HEIGHT),
    ) {
        val corner = CornerRadius(size.height / 2)
        drawRoundRect(color = colors.bgMuted, cornerRadius = corner)
        val fillWidth = size.width * fill.value
        if (fillWidth > 0f) {
            val start = if (layoutDirection == LayoutDirection.Rtl) size.width - fillWidth else 0f
            drawRoundRect(
                color = colors.bgBrand,
                topLeft = Offset(start, 0f),
                size = Size(fillWidth, size.height),
                cornerRadius = corner,
            )
        }
    }
}

/** Alto de la pista y el relleno (ficha: 4 px, radio 2). */
private val HEIGHT = 4.dp

private const val FILL_ANIMATION_MS = 200
private const val PERCENT = 100

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbProgressBarPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { value ->
                HbProgressBar(progress = { value }, modifier = Modifier.width(358.dp))
            }
        }
    }
}
