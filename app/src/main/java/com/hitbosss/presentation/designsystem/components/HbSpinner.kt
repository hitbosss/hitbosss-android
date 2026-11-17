package com.hitbosss.presentation.designsystem.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.hitbosss.presentation.designsystem.theme.HbMotion

/**
 * Dibujo del Spinner del DS (ds-navigation-feedback.md «Spinner»): pista del mismo color al 20 % y arco de 270° con
 * extremos rectos, de las 12 en sentido horario, que da una vuelta cada 800 ms (lineal). Decorativo: la semántica
 * («Cargando») la pone quien lo usa. Lo usa el estado de carga de [HbButton]; el `HbSpinner` público (tonos,
 * tamaños, «Quitar animaciones») se construye sobre él en F1.8b.
 */
@Composable
internal fun HbSpinnerIndicator(
    color: Color,
    diameter: Dp,
    stroke: Dp,
    modifier: Modifier = Modifier,
) {
    val rotation = rememberInfiniteTransition(label = "hbSpinner").animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = infiniteRepeatable(tween(HbMotion.durationSpinnerMs, easing = LinearEasing)),
        label = "hbSpinnerRotation",
    )
    Canvas(modifier.size(diameter).graphicsLayer { rotationZ = rotation.value }) {
        val strokePx = stroke.toPx()
        val topLeft = Offset(strokePx / 2, strokePx / 2)
        val arcSize = Size(size.width - strokePx, size.height - strokePx)
        drawArc(
            color = color.copy(alpha = TRACK_ALPHA),
            startAngle = 0f,
            sweepAngle = FULL_TURN,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(strokePx),
        )
        drawArc(
            color = color,
            startAngle = ARC_START,
            sweepAngle = ARC_SWEEP,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(strokePx, cap = StrokeCap.Butt),
        )
    }
}

private const val FULL_TURN = 360f
private const val TRACK_ALPHA = 0.2f

/** Las 12 en punto (0° es las 3 en Canvas). */
private const val ARC_START = -90f
private const val ARC_SWEEP = 270f
