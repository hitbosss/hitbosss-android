package com.hitbosss.presentation.feature.upload

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlin.math.roundToInt

/**
 * Línea de tiempo de Revisar Hit (upload.md `HbTrimTimeline`, UPL-09.6): tira de miniaturas sobre fondo `bg/subtle`
 * oscuro (siempre oscura, como el vídeo), ventana del recorte con marco blanco y asas en los extremos (lo de fuera,
 * atenuado con `bg/overlay`) y el marcador rojo del «Inicio» con su punto arriba. Medidas del Figma: 64 de alto, 4 de
 * margen, marco de 3, asas de 14 con su barra de 2 × 18, marcador de 3 y punto de 12 con anillo blanco de 2.
 *
 * Arrastrar las asas o el marcador avisa con el segundo nuevo (de la grabación); los límites (B42) los pone quien
 * llama. Cada asa y el marcador tienen una zona táctil de [TOUCH_WIDTH] centrada en su dibujo; el marcador va encima.
 *
 * @param frames miniaturas equiespaciadas; vacías, la tira sale en `bg/muted` hasta que llegan.
 */
@Composable
fun HbTrimTimeline(
    frames: List<ImageBitmap>,
    duration: Double,
    trimStart: Double,
    trimEnd: Double,
    liftStart: Double,
    onTrimStartChange: (Double) -> Unit,
    onTrimEndChange: (Double) -> Unit,
    onLiftStartChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Fondo de la tira y agarre de las asas: `bg/media` del tema de la app (F15.40); el resto, siempre oscuro.
    val media = HbTheme.colors.bgMedia
    HbTheme(darkTheme = true) {
        val colors = HbTheme.colors
        val start by rememberUpdatedState(trimStart)
        val end by rememberUpdatedState(trimEnd)
        val lift by rememberUpdatedState(liftStart)
        val dur = duration.coerceAtLeast(MIN_DURATION)
        BoxWithConstraints(
            modifier
                .fillMaxWidth()
                .height(HEIGHT)
                .background(media, RoundedCornerShape(HbRadius.sm))
                .padding(INSET)
                .testTag("trim_timeline"),
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val handlePx = with(density) { HANDLE_WIDTH.toPx() }
            fun x(seconds: Double): Float = (seconds / dur * widthPx).toFloat().coerceIn(0f, widthPx)
            fun seconds(deltaPx: Float): Double = deltaPx / widthPx * dur
            val startX = x(trimStart)
            val endX = x(trimEnd).coerceAtLeast(startX + 2 * handlePx)
            // El marcador se dibuja siempre entre las dos asas.
            val liftX = x(liftStart).coerceIn(startX + handlePx, (endX - handlePx).coerceAtLeast(startX + handlePx))
            val innerShape = RoundedCornerShape(HbRadius.xs)

            // Miniaturas.
            Box(Modifier.fillMaxSize().clip(innerShape).background(if (frames.isEmpty()) colors.bgMuted else media)) {
                if (frames.isNotEmpty()) {
                    // Fotogramas separados por 2 (.fig): entre ellos se ve el fondo de la tira.
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs3)) {
                        frames.forEach { frame ->
                            Image(frame, null, Modifier.weight(1f).fillMaxHeight(), contentScale = ContentScale.Crop)
                        }
                    }
                }
            }

            // Fuera del recorte, atenuado; dentro, el marco blanco de arriba y abajo.
            Canvas(Modifier.fillMaxSize().clip(innerShape)) {
                val h = size.height
                val frame = FRAME.toPx()
                drawRect(colors.bgOverlay, size = Size(startX, h))
                drawRect(colors.bgOverlay, topLeft = Offset(endX, 0f), size = Size((size.width - endX).coerceAtLeast(0f), h))
                drawRect(colors.contentPrimary, topLeft = Offset(startX, 0f), size = Size(endX - startX, frame))
                drawRect(colors.contentPrimary, topLeft = Offset(startX, h - frame), size = Size(endX - startX, frame))
            }

            val startLabel = stringResource(R.string.upload_review_trim_start)
            val endLabel = stringResource(R.string.upload_review_trim_end)
            val liftLabel = stringResource(R.string.upload_review_start)
            Handle(
                x = startX,
                leading = true,
                grip = media,
                label = startLabel,
                tag = "trim_start",
                onDrag = { onTrimStartChange(start + seconds(it)) },
                onStep = { onTrimStartChange(start + it * ReviewTimeline.STEP_SECONDS) },
            )
            Handle(
                x = endX - handlePx,
                leading = false,
                grip = media,
                label = endLabel,
                tag = "trim_end",
                onDrag = { onTrimEndChange(end + seconds(it)) },
                onStep = { onTrimEndChange(end + it * ReviewTimeline.STEP_SECONDS) },
            )
            Marker(x = liftX, label = liftLabel, onDrag = { onLiftStartChange(lift + seconds(it)) })
        }
    }
}

/**
 * Asa del recorte (blanca, 14 de ancho, con la barra de agarre) y su zona táctil más ancha (32: a 48 se pisarían con el
 * marcador). Para TalkBack, acciones «1 s antes» / «1 s después» ([onStep] con −1 / +1), como los «−1s»/«+1s» del
 * marcador.
 */
@Composable
private fun Handle(
    x: Float,
    leading: Boolean,
    grip: Color,
    label: String,
    tag: String,
    onDrag: (Float) -> Unit,
    onStep: (Int) -> Unit,
) {
    val colors = HbTheme.colors
    val drag by rememberUpdatedState(onDrag)
    val step by rememberUpdatedState(onStep)
    val earlier = stringResource(R.string.upload_review_trim_earlier)
    val later = stringResource(R.string.upload_review_trim_later)
    val density = LocalDensity.current
    val touchOffset = with(density) { ((TOUCH_WIDTH - HANDLE_WIDTH) / 2).toPx() }
    val corner = HbRadius.xs
    val shape = if (leading) {
        RoundedCornerShape(topStart = corner, bottomStart = corner)
    } else {
        RoundedCornerShape(topEnd = corner, bottomEnd = corner)
    }
    Box(
        Modifier
            .offset { IntOffset((x - touchOffset).roundToInt(), 0) }
            .width(TOUCH_WIDTH)
            .fillMaxHeight()
            // Las asas quedan junto a los bordes: con navegación por gestos, arrastrarlas no debe ser «atrás».
            .systemGestureExclusion()
            .pointerInput(Unit) { detectHorizontalDragGestures { _, dx -> drag(dx) } }
            .semantics {
                contentDescription = label
                customActions = listOf(
                    CustomAccessibilityAction(earlier) { step(-1); true },
                    CustomAccessibilityAction(later) { step(1); true },
                )
            }
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .width(HANDLE_WIDTH)
                .fillMaxHeight()
                .background(colors.contentPrimary, shape),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(GRIP_WIDTH, GRIP_HEIGHT).background(grip, CircleShape))
        }
    }
}

/** Marcador del «Inicio»: línea roja de 3 de arriba abajo y punto rojo con anillo blanco arriba. */
@Composable
private fun Marker(x: Float, label: String, onDrag: (Float) -> Unit) {
    val colors = HbTheme.colors
    val drag by rememberUpdatedState(onDrag)
    val density = LocalDensity.current
    val half = with(density) { (TOUCH_WIDTH / 2).toPx() }
    Box(
        Modifier
            .offset { IntOffset((x - half).roundToInt(), 0) }
            .width(TOUCH_WIDTH)
            .fillMaxHeight()
            .pointerInput(Unit) { detectHorizontalDragGestures { _, dx -> drag(dx) } }
            .semantics { contentDescription = label }
            .testTag("trim_marker"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(Modifier.width(MARKER_WIDTH).fillMaxHeight().background(colors.bgBrand))
        Box(
            Modifier
                .offset(y = DOT_OFFSET_Y)
                .size(DOT_SIZE + DOT_RING * 2)
                .border(DOT_RING, colors.contentPrimary, CircleShape)
                .padding(DOT_RING)
                .background(colors.bgBrand, CircleShape),
        )
    }
}

private val HEIGHT = 64.dp
private val INSET = HbSpacing.xs2
private val FRAME = 3.dp
private val HANDLE_WIDTH = 14.dp
private val GRIP_WIDTH = 2.dp
private val GRIP_HEIGHT = 18.dp
private val MARKER_WIDTH = 3.dp
private val DOT_SIZE = 12.dp
private val DOT_RING = 2.dp

/** El punto (16 con el anillo) empieza 8 por encima del borde interior de la tira, como en el .fig. */
private val DOT_OFFSET_Y: Dp = -HbSpacing.xs
private val TOUCH_WIDTH = 32.dp
private const val MIN_DURATION = 0.001

@Preview(name = "Claro", widthDp = 390, heightDp = 100)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 100, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbTrimTimelinePreview() {
    HbTheme {
        Box(Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md)) {
            HbTrimTimeline(
                frames = emptyList(),
                duration = 43.0,
                trimStart = 4.0,
                trimEnd = 38.0,
                liftStart = 14.0,
                onTrimStartChange = {},
                onTrimEndChange = {},
                onLiftStartChange = {},
            )
        }
    }
}
