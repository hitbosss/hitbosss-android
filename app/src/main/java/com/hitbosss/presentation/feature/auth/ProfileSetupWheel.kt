package com.hitbosss.presentation.feature.auth

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * Medidas de una rueda de la ficha: alto de la fila central ([centerHeight]) y de las de los lados ([rowHeight]), la
 * separación entre la central y sus vecinas ([centerGap]) y la opacidad de las vecinas a 1 y a 2 filas.
 */
@Immutable
internal class WheelMetrics(
    val rowHeight: Dp,
    val centerHeight: Dp,
    val centerGap: Dp,
    val nearAlpha: Float,
    val farAlpha: Float,
) {
    /** Dos filas a cada lado de la central. */
    val height: Dp get() = centerHeight + centerGap * 2 + rowHeight * (VISIBLE_SIDE * 2)
}

/**
 * Rueda de la ficha (login.md LOG-06.6 países, LOG-06.11/06.12 altura y peso; la de la 3.x sin el DS viejo): la fila
 * central sobre [center] (el rectángulo gris o la fila con borde) y dos filas a cada lado, que se apagan con la distancia
 * ([WheelMetrics]). Se arrastra en vertical y, al soltar, sigue con la inercia y engancha en una fila; tocar una vecina la
 * centra. Un tic háptico por fila mientras se mueve (propuesta de login.md). [onSelectedChange] llega cuando se para.
 *
 * Las posiciones siguen el Figma: la central a [WheelMetrics.centerGap] de sus vecinas y, de ahí hacia fuera, una fila
 * cada [WheelMetrics.rowHeight]. Solo se componen las filas visibles (la de países tiene ~250): el desplazamiento se lee
 * al colocar y al pintar, sin recomponer en cada fotograma.
 *
 * TalkBack: un solo control ajustable (como un deslizador) con [contentDescription] y el valor de [stateDescription];
 * deslizar arriba/abajo mueve una fila.
 *
 * @param enabled `false` = no se mueve (ni con el dedo ni con TalkBack) y vuelve a lo elegido si se estaba moviendo.
 * @param item la fila [index]; `centered` = es la central (su estilo grande). La rueda le da el alto y la opacidad.
 */
@Composable
internal fun ProfileSetupWheel(
    count: Int,
    selectedIndex: Int,
    onSelectedChange: (Int) -> Unit,
    metrics: WheelMetrics,
    contentDescription: String,
    stateDescription: (Int) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    center: @Composable BoxScope.() -> Unit,
    item: @Composable (index: Int, centered: Boolean) -> Unit,
) {
    if (count <= 0) return
    val last = count - 1
    val density = LocalDensity.current
    val rowPx = with(density) { metrics.rowHeight.toPx() }
    // De la central a una vecina: media central + separación + media fila.
    val firstPitch = with(density) { (metrics.centerHeight / 2 + metrics.centerGap + metrics.rowHeight / 2).toPx() }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val wheel = remember { WheelPosition(selectedIndex.toFloat()) }
    val currentOnSelected by rememberUpdatedState(onSelectedChange)
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentEnabled by rememberUpdatedState(enabled)

    /** Lleva la rueda a [requested] (con la velocidad del gesto) y, al llegar, avisa si cambió. Deshabilitada, a lo elegido. */
    fun settleTo(requested: Int, velocity: Float = 0f) {
        val target = if (currentEnabled) requested else currentSelected.coerceIn(0, last)
        wheel.settle?.cancel()
        wheel.settle = scope.launch {
            animate(
                initialValue = wheel.position,
                targetValue = target.toFloat(),
                initialVelocity = velocity,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            ) { value, _ -> wheel.position = value }
            if (currentEnabled && target != currentSelected) currentOnSelected(target)
        }
    }

    // Al deshabilitarse a medio movimiento, vuelve a lo elegido (lo que acabara moviéndose ya no cuenta).
    LaunchedEffect(enabled) {
        if (enabled) return@LaunchedEffect
        wheel.dragging = false
        if (wheel.position != selectedIndex.coerceIn(0, last).toFloat()) settleTo(selectedIndex)
    }

    // Lo elegido cambia desde fuera (el buscador, recrear la pantalla): se va ahí sin avisar (ya lo sabe quien lo cambió).
    LaunchedEffect(selectedIndex, last) {
        val target = selectedIndex.coerceIn(0, last)
        if (wheel.dragging || wheel.settle?.isActive == true || wheel.position == target.toFloat()) return@LaunchedEffect
        if (abs(wheel.position - target) > JUMP_ROWS) wheel.position = target.toFloat() else settleTo(target)
    }
    // Tic háptico al pasar de fila mientras se mueve con el dedo o por su inercia.
    LaunchedEffect(wheel) {
        snapshotFlow { wheel.position.roundToInt() }.drop(1).collect {
            if (wheel.dragging || wheel.settle?.isActive == true) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val dragState = rememberDraggableState { delta ->
        wheel.position = (wheel.position - delta / firstPitch).coerceIn(0f, last.toFloat())
    }
    val centerIndex by remember { derivedStateOf { wheel.position.roundToInt() } }
    val label = stateDescription(selectedIndex.coerceIn(0, last))

    Box(
        modifier
            .fillMaxWidth()
            .height(metrics.height)
            .clipToBounds()
            .clearAndSetSemantics {
                this.contentDescription = contentDescription
                this.stateDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = selectedIndex.toFloat(),
                    range = 0f..last.toFloat(),
                    steps = (last - 1).coerceAtLeast(0),
                )
                if (enabled) {
                    setProgress { value ->
                        val target = value.roundToInt().coerceIn(0, last)
                        if (target != selectedIndex) settleTo(target)
                        true
                    }
                } else {
                    disabled()
                }
            }
            .draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                enabled = enabled,
                onDragStarted = {
                    wheel.settle?.cancel()
                    wheel.dragging = true
                },
                onDragStopped = { velocity ->
                    wheel.dragging = false
                    val rowsPerSecond = -velocity / firstPitch
                    val target = exponentialDecay<Float>().calculateTargetValue(wheel.position, rowsPerSecond)
                    settleTo(target.roundToInt().coerceIn(0, last), rowsPerSecond)
                },
            )
            .pointerInput(last, firstPitch, rowPx, enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val rows = rowsFromCenter(offset.y - size.height / 2f, firstPitch, rowPx)
                    val target = (wheel.position + rows).roundToInt().coerceIn(0, last)
                    if (target != wheel.position.roundToInt()) settleTo(target)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(metrics.centerHeight),
            content = center,
        )
        val from = (centerIndex - WINDOW).coerceAtLeast(0)
        val to = (centerIndex + WINDOW).coerceAtMost(last)
        for (index in from..to) {
            key(index) {
                val centered = index == centerIndex
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(if (centered) metrics.centerHeight else metrics.rowHeight)
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            layout(placeable.width, placeable.height) {
                                val distance = index - wheel.position
                                placeable.placeWithLayer(0, offsetFromCenter(distance, firstPitch, rowPx).roundToInt()) {
                                    alpha = metrics.alphaAt(abs(distance))
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    item(index, centered)
                }
            }
        }
    }
}

/** Dónde está la rueda: la fila (con decimales) que pasa por el centro, y si la mueve el dedo o su inercia. */
private class WheelPosition(initial: Float) {
    var position by mutableFloatStateOf(initial)
    var dragging = false
    var settle: Job? = null
}

/** Centro de la fila a [distance] filas de la central (con signo): la primera a [firstPitch], las demás a [rowPx]. */
private fun offsetFromCenter(distance: Float, firstPitch: Float, rowPx: Float): Float {
    val d = abs(distance)
    val offset = if (d <= 1f) d * firstPitch else firstPitch + (d - 1f) * rowPx
    return offset * sign(distance)
}

/** Lo contrario de [offsetFromCenter]: cuántas filas hay de la central a [dy] píxeles. */
private fun rowsFromCenter(dy: Float, firstPitch: Float, rowPx: Float): Float {
    val d = abs(dy)
    val rows = if (d <= firstPitch) d / firstPitch else 1f + (d - firstPitch) / rowPx
    return rows * sign(dy)
}

/** La central entera; las vecinas a [WheelMetrics.nearAlpha], las de dos filas a [WheelMetrics.farAlpha]; fuera, nada. */
private fun WheelMetrics.alphaAt(distance: Float): Float = when {
    distance < 0.5f -> 1f
    distance <= 1f -> nearAlpha
    distance <= 2f -> nearAlpha + (farAlpha - nearAlpha) * (distance - 1f)
    distance <= 3f -> farAlpha * (3f - distance)
    else -> 0f
}

/** Filas a cada lado de la central que se ven (LOG-06.6, 06.11). */
private const val VISIBLE_SIDE = 2

/** Filas compuestas a cada lado (las que se ven y una que entra o sale). */
private const val WINDOW = VISIBLE_SIDE + 1

/** Un cambio desde fuera de más filas que esto salta sin animar (el buscador puede llevar de Albania a Zimbabue). */
private const val JUMP_ROWS = 3
