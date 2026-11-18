package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbMotion
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Tono del Spinner (ficha 10.07, eje Tone): Brand en pantallas, Neutral dentro de botones y campos, Inverse sobre
 * fondos de color.
 */
enum class HbSpinnerTone { Brand, Neutral, Inverse }

/** Tamaño del Spinner (eje Size): diámetro y grosor medidos en la ficha. */
enum class HbSpinnerSize(val diameter: Dp, val stroke: Dp) {
    S(16.dp, 2.dp),
    M(24.dp, 2.5.dp),
    L(40.dp, 3.dp),
}

/**
 * Indicador de carga indeterminado del DS (ds-navigation-feedback.md, Spinner): arco de 270° sobre una pista del mismo
 * color al 20 % que da una vuelta cada 800 ms, lineal. Para cargas con porcentaje, [HbProgressBar]; para listas y
 * tarjetas, [HbSkeleton].
 *
 * TalkBack lo anuncia como «Cargando» y barra de progreso indeterminada. Con «Quitar animaciones» se queda quieto en
 * la postura de reposo (de las 12 a las 9), como pide la ficha.
 *
 * @param modifier va al nodo con la semántica (el del dibujo).
 */
@Composable
fun HbSpinner(
    modifier: Modifier = Modifier,
    tone: HbSpinnerTone = HbSpinnerTone.Brand,
    size: HbSpinnerSize = HbSpinnerSize.M,
) {
    val label = stringResource(R.string.ds_loading)
    HbSpinnerIndicator(
        color = spinnerColor(tone),
        diameter = size.diameter,
        stroke = size.stroke,
        modifier = modifier.semantics {
            contentDescription = label
            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        },
    )
}

/** Tabla «Tone» de la spec. */
@Composable
@ReadOnlyComposable
private fun spinnerColor(tone: HbSpinnerTone): Color {
    val c = HbTheme.colors
    return when (tone) {
        HbSpinnerTone.Brand -> c.contentBrand
        HbSpinnerTone.Neutral -> c.contentSecondary
        HbSpinnerTone.Inverse -> c.contentInverse
    }
}

/**
 * Dibujo del Spinner: pista del mismo color al 20 % y arco de 270° con extremos rectos, de las 12 en sentido horario,
 * que da una vuelta cada 800 ms (lineal). Decorativo: la semántica la pone quien lo usa ([HbSpinner], o el estado de
 * carga de [HbButton], que anuncia «Cargando» en el botón).
 *
 * «Quitar animaciones»: con la escala de animaciones a 0, la transición infinita de Compose salta al final del giro
 * (360°, que es la postura de reposo) y espera sin pedir frames a que la escala vuelva; antes del primer frame está en
 * 0°, también el reposo. El arco no gira en ningún momento (tests en `HbStatesTest`).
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
        // Círculo con el lado menor, centrado: si el padre lo aprieta, encoge sin volverse un óvalo.
        val strokePx = stroke.toPx()
        val side = size.minDimension - strokePx
        val topLeft = Offset((size.width - side) / 2, (size.height - side) / 2)
        val arcSize = Size(side, side)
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

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbSpinnerPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            HbSpinnerTone.entries.forEach { tone ->
                Row(
                    modifier = Modifier.background(
                        if (tone == HbSpinnerTone.Inverse) HbTheme.colors.bgBrand else HbTheme.colors.bgCanvas,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(HbSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HbSpinnerSize.entries.forEach { size -> HbSpinner(tone = tone, size = size) }
                }
            }
        }
    }
}
