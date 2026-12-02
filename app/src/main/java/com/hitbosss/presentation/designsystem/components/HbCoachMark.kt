package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hitbosss.R
import com.hitbosss.core.dev.devTestTagsAsResourceId
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbMotion
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation
import kotlin.math.hypot

/*
 * Coach-marks de los tutoriales (login.md TUT, «Componente común»; no hay ficha de DS): un velo sobre toda la pantalla
 * con el recorte de lo que se enseña ([HbCoachMarkOverlay]) y la tarjeta de ayuda ([HbCoachMarkTooltip]). Las pantallas
 * marcan lo que se puede resaltar con [hbCoachMarkTarget]; el velo lo busca por su clave en [LocalHbCoachMarkTargets].
 */

/** Forma del recorte: rectángulo redondeado (tarjetas, listas, filas) o círculo (FAB, icono de la cabecera). */
@Immutable
sealed interface HbCoachMarkShape {
    data class Rounded(val radius: Dp = HbRadius.md) : HbCoachMarkShape

    data object Circle : HbCoachMarkShape
}

/**
 * Un resaltado: [bounds] del elemento en coordenadas de la pantalla (las de [HbCoachMarkTargets]). El recorte es el
 * elemento con un margen de 8 (en círculo, el que lo contiene) y un borde `border/brand` de 2 por dentro. Con [filled]
 * el margen se pinta `bg/surface` («el elemento se ve sobre una tarjeta blanca»); sin él, se ve lo que hay alrededor
 * (sobre un vídeo o una cabecera oscura, como dibuja el Figma).
 */
@Immutable
data class HbCoachMarkSpot(
    val bounds: Rect,
    val shape: HbCoachMarkShape = HbCoachMarkShape.Rounded(),
    val filled: Boolean = true,
)

/** Dónde va la tarjeta de ayuda respecto a su ancla (el primer resaltado si no se da otra). */
enum class HbCoachMarkPlacement {
    /** Encima del recorte (debajo si no cabe). */
    Above,

    /** Debajo del recorte (encima si no cabe). */
    Below,

    /** Dentro del ancla, abajo y con su ancho (TUT-03: sobre la tarjeta del Hit). */
    InsideBottom,
}

/**
 * Gesto animado sobre el ancla (login.md TUT «Gestos animados»; componente «Tutorial · Gesto» del Figma): el «dedo»
 * (círculo `bg/brand` con la mano) entre dos flechas. Solo se dibuja el horizontal (TUT-03.1); el vertical es de
 * TUT-03.2, que no está en la 4.0 (B4).
 */
enum class HbCoachMarkGesture {
    /** ← mano →: deslizar a los lados. */
    Horizontal,
}

/**
 * Lo que se puede resaltar ahora mismo, por clave: el rectángulo visible de cada elemento marcado con
 * [hbCoachMarkTarget] en coordenadas de la pantalla (así sirve igual para la ventana de la app y para la de una hoja).
 */
@Stable
class HbCoachMarkTargets {
    private class Entry(val owner: Any, val bounds: Rect)

    private val entries = mutableStateMapOf<Any, Entry>()

    /** El rectángulo de [key] en la pantalla; `null` si no está compuesto o no se ve. */
    operator fun get(key: Any): Rect? = entries[key]?.bounds?.takeUnless { it.isEmpty }

    internal fun update(key: Any, owner: Any, bounds: Rect) {
        val current = entries[key]
        if (current == null || current.owner !== owner || current.bounds != bounds) entries[key] = Entry(owner, bounds)
    }

    internal fun remove(key: Any, owner: Any) {
        if (entries[key]?.owner === owner) entries.remove(key)
    }
}

/** Registro de [HbCoachMarkTargets] de la app (lo pone la raíz); sin él, [hbCoachMarkTarget] no hace nada. */
val LocalHbCoachMarkTargets = staticCompositionLocalOf<HbCoachMarkTargets?> { null }

/**
 * Marca este elemento como resaltable con [key]. Guarda su parte visible (recortada por los contenedores, como una lista
 * desplazable) menos [inset] (p. ej. el padding de una lista, para resaltar solo las filas).
 */
fun Modifier.hbCoachMarkTarget(key: Any, inset: PaddingValues = NoInset): Modifier = composed {
    val targets = LocalHbCoachMarkTargets.current ?: return@composed Modifier
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val owner = remember { Any() }
    DisposableEffect(targets, key) { onDispose { targets.remove(key, owner) } }
    onGloballyPositioned { coordinates ->
        val bounds = coordinates.screenBounds()
        val deflated = with(density) {
            Rect(
                left = bounds.left + inset.calculateLeftPadding(direction).toPx(),
                top = bounds.top + inset.calculateTopPadding().toPx(),
                right = bounds.right - inset.calculateRightPadding(direction).toPx(),
                bottom = bounds.bottom - inset.calculateBottomPadding().toPx(),
            )
        }
        targets.update(key, owner, deflated)
    }
}

/** Lo visible del elemento en la ventana, llevado a la pantalla (la ventana de una hoja o un diálogo no empieza en 0). */
private fun LayoutCoordinates.screenBounds(): Rect {
    val window = boundsInWindow()
    val windowOrigin = positionOnScreen() - positionInWindow()
    return window.translate(windowOrigin)
}

/**
 * Velo del tutorial (login.md TUT «Componente común»), en su propia ventana encima de todo (también de las hojas
 * abiertas y de las barras del sistema): `bg/overlay` salvo los recortes de [spots] y la tarjeta [tooltip] colocada
 * según [placement] respecto a [anchor] (o al primer recorte). Encima o debajo, la tarjeta se centra en el ancla y se
 * queda a 16 de los bordes, a 8 del recorte; si no cabe donde se pide, va al otro lado.
 *
 * Toques en el velo o en lo resaltado: nada (propuesta de la spec); solo responden los botones de la tarjeta. Atrás =
 * [onBack] («Saltar», propuesta). Sin animación de entrada (la spec no la define).
 *
 * @param spots en coordenadas de la pantalla; vacía = velo entero (la tarjeta de bienvenida de TUT-01).
 * @param gesture gesto animado ([HbCoachMarkGestureHint]) centrado en el ancla, a [GESTURE_TOP] de su alto (el sitio
 *   del Figma en TUT-03.1) y nunca encima de la tarjeta de ayuda.
 * @param gestureMotion el gesto se mueve; `false` con las animaciones del sistema quitadas (quieto).
 * @param tooltip la tarjeta, que se mide con el ancho que le toca; con [spots] vacía, ocupa toda la ventana y se coloca
 *   ella (con los insets del sistema por su cuenta).
 */
@Composable
fun HbCoachMarkOverlay(
    spots: List<HbCoachMarkSpot>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    placement: HbCoachMarkPlacement = HbCoachMarkPlacement.Below,
    anchor: Rect? = null,
    gesture: HbCoachMarkGesture? = null,
    gestureMotion: Boolean = true,
    tooltip: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        HbEdgeToEdgeDialogWindow()
        HbSystemBars()
        HbCoachMarkLayer(spots, placement, anchor, modifier.devTestTagsAsResourceId(), gesture, gestureMotion, tooltip)
    }
}

/** El velo con sus recortes y la tarjeta, sin ventana (lo pinta [HbCoachMarkOverlay]; vista previa). */
@Composable
internal fun HbCoachMarkLayer(
    spots: List<HbCoachMarkSpot>,
    placement: HbCoachMarkPlacement,
    anchor: Rect?,
    modifier: Modifier = Modifier,
    gesture: HbCoachMarkGesture? = null,
    gestureMotion: Boolean = true,
    tooltip: @Composable () -> Unit,
) {
    var origin by remember { mutableStateOf<Offset?>(null) }
    val colors = HbTheme.colors
    val safe = WindowInsets.safeDrawing
    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionOnScreen() }
            // El velo se traga los toques (no pasan a la pantalla de debajo).
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        val at = origin ?: return@Box
        val local = spots.map { it.copy(bounds = it.bounds.translate(-at)) }
        Canvas(Modifier.fillMaxSize()) {
            val cutouts = local.map { cutout(it, size.width) }
            drawIntoCanvas { canvas ->
                canvas.saveLayer(Rect(Offset.Zero, size), Paint())
                drawRect(colors.bgOverlay)
                cutouts.forEach { drawPath(it, Color.Transparent, blendMode = BlendMode.Clear) }
                canvas.restore()
            }
            local.zip(cutouts).forEach { (spot, path) ->
                if (spot.filled) {
                    val hole = Path().apply { addRect(spot.bounds) }
                    drawPath(Path.combine(PathOperation.Difference, path, hole), colors.bgSurface)
                }
                drawBorder(spot, size.width, colors.borderBrand)
            }
        }
        if (local.isEmpty()) {
            tooltip()
            return@Box
        }
        Layout(
            contents = listOf(tooltip, { if (gesture != null) HbCoachMarkGestureHint(gesture, motion = gestureMotion) }),
            modifier = Modifier.fillMaxSize(),
        ) { (tooltipMeasurables, gestureMeasurables), constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val cutoutsRects = local.map { cutoutRect(it, width.toFloat()) }
            val anchorRect = anchor?.translate(-at) ?: cutoutsRects.first()
            val edge = TOOLTIP_EDGE.roundToPx()
            val gap = TOOLTIP_GAP.roundToPx()
            val top = safe.getTop(this)
            val bottom = height - safe.getBottom(this)
            val tooltipWidth = when (placement) {
                HbCoachMarkPlacement.InsideBottom -> (anchorRect.width - 2 * INSIDE_MARGIN.toPx()).toInt()
                else -> minOf(TOOLTIP_WIDTH.roundToPx(), width - 2 * edge)
            }.coerceAtLeast(0)
            val placeable = tooltipMeasurables.firstOrNull()?.measure(
                Constraints(minWidth = tooltipWidth, maxWidth = tooltipWidth, maxHeight = height),
            )
            val gesturePlaceable = gestureMeasurables.firstOrNull()?.measure(Constraints(maxWidth = width, maxHeight = height))
            layout(width, height) {
                placeable ?: return@layout
                val x: Int
                val y: Int
                if (placement == HbCoachMarkPlacement.InsideBottom) {
                    x = (anchorRect.left + INSIDE_MARGIN.toPx()).toInt()
                    y = (anchorRect.bottom - INSIDE_BOTTOM.toPx()).toInt() - placeable.height
                } else {
                    x = (anchorRect.center.x - placeable.width / 2f).toInt()
                        .coerceIn(edge, (width - edge - placeable.width).coerceAtLeast(edge))
                    // El recorte del ancla (el primero que la contiene) marca dónde empieza el hueco.
                    val cut = cutoutsRects.firstOrNull { it.overlaps(anchorRect) } ?: anchorRect
                    val below = cut.bottom.toInt() + gap
                    val above = cut.top.toInt() - gap - placeable.height
                    val fitsBelow = below + placeable.height <= bottom
                    val fitsAbove = above >= top
                    y = when (placement) {
                        HbCoachMarkPlacement.Above -> if (fitsAbove || !fitsBelow) above else below
                        else -> if (fitsBelow || !fitsAbove) below else above
                    }.coerceIn(top, (bottom - placeable.height).coerceAtLeast(top))
                }
                placeable.place(x, y)
                gesturePlaceable?.let { g ->
                    val gestureY = (anchorRect.top + anchorRect.height * GESTURE_TOP).toInt()
                        .coerceAtMost(y - gap - g.height)
                    g.place((anchorRect.center.x - g.width / 2f).toInt(), gestureY)
                }
            }
        }
    }
}

/** El rectángulo del recorte: el elemento con su margen, sin salirse de la pantalla menos [EDGE_INSET] por los lados. */
private fun Density.cutoutRect(spot: HbCoachMarkSpot, screenWidth: Float): Rect {
    val bounds = spot.bounds
    return when (spot.shape) {
        HbCoachMarkShape.Circle -> {
            val radius = hypot(bounds.width, bounds.height) / 2f + CIRCLE_MARGIN.toPx()
            Rect(bounds.center, radius)
        }
        is HbCoachMarkShape.Rounded -> {
            val padding = SPOT_PADDING.toPx()
            val edge = EDGE_INSET.toPx()
            Rect(
                left = maxOf(bounds.left - padding, edge),
                top = bounds.top - padding,
                right = minOf(bounds.right + padding, screenWidth - edge),
                bottom = bounds.bottom + padding,
            )
        }
    }
}

private fun DrawScope.cutout(spot: HbCoachMarkSpot, screenWidth: Float): Path {
    val rect = cutoutRect(spot, screenWidth)
    return Path().apply {
        when (val shape = spot.shape) {
            HbCoachMarkShape.Circle -> addOval(rect)
            is HbCoachMarkShape.Rounded -> addRoundRect(RoundRect(rect, CornerRadius(shape.radius.toPx())))
        }
    }
}

private fun DrawScope.drawBorder(spot: HbCoachMarkSpot, screenWidth: Float, color: Color) {
    val stroke = BORDER.toPx()
    val cutout = cutoutRect(spot, screenWidth)
    // Un elemento a todo el ancho (el Hero) lleva el borde por dentro, a 8 de sus bordes, con el margen relleno fuera
    // (TUT-01.2); el resto, por el borde del recorte.
    val fullWidth = spot.shape is HbCoachMarkShape.Rounded &&
        spot.bounds.left - SPOT_PADDING.toPx() < cutout.left && spot.bounds.right + SPOT_PADDING.toPx() > cutout.right
    val inset = EDGE_INSET.toPx()
    val outline = if (fullWidth) Rect(cutout.left, spot.bounds.top + inset, cutout.right, spot.bounds.bottom - inset) else cutout
    val rect = outline.deflate(stroke / 2)
    when (val shape = spot.shape) {
        HbCoachMarkShape.Circle -> drawOval(color, rect.topLeft, rect.size, style = Stroke(stroke))
        is HbCoachMarkShape.Rounded -> drawRoundRect(
            color = color,
            topLeft = rect.topLeft,
            size = rect.size,
            cornerRadius = CornerRadius(shape.radius.toPx() - stroke / 2),
            style = Stroke(stroke),
        )
    }
}

/**
 * Tarjeta de ayuda de un paso (login.md TUT): `bg/surface` con radio `radius/md` (16) y sombra suave, padding 16; título en
 * mayúsculas (Title/M en ExtraBold, el peso que pinta el Figma), 8, texto (Body/M, `content/secondary`) y, 12 debajo,
 * la fila «Saltar» (texto, izquierda) · los puntos del paso (centro; el activo `border/brand`, los otros
 * `border/default` y, en oscuro, `content/tertiary`, que se ve sobre la tarjeta) · Button S Primary «Siguiente» o, en
 * el último, «Entendido» (derecha). TalkBack anuncia el título al aparecer (`paneTitle`) y los puntos se leen «Paso X
 * de N».
 *
 * @param step índice desde 0 entre los [stepCount] pasos con tarjeta.
 */
@Composable
fun HbCoachMarkTooltip(
    title: String,
    text: String,
    step: Int,
    stepCount: Int,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = HbTheme.colors
    val last = step >= stepCount - 1
    Column(
        modifier
            .fillMaxWidth()
            .hbElevation(HbElevation.Raised, TOOLTIP_SHAPE)
            .semantics { paneTitle = title }
            .padding(HbSpacing.md),
    ) {
        HbText(title, titleStyle(), color = colors.contentPrimary)
        Spacer(Modifier.height(HbSpacing.xs))
        HbText(text, HbTheme.type.bodyM, color = colors.contentSecondary)
        Spacer(Modifier.height(HbSpacing.sm))
        ActionRow(
            skip = {
                HbText(
                    text = stringResource(R.string.ds_coachmark_skip),
                    style = HbTheme.type.bodyMSemiBold,
                    color = colors.contentSecondary,
                    modifier = Modifier
                        .hbTouchHeight()
                        .clickable(role = Role.Button, onClick = onSkip)
                        .wrapContentHeight(),
                )
            },
            dots = { StepDots(step, stepCount) },
            button = {
                HbButton(
                    text = stringResource(if (last) R.string.ds_coachmark_done else R.string.ds_coachmark_next),
                    onClick = onNext,
                    size = HbButtonSize.S,
                )
            },
        )
    }
}

/**
 * «Tutorial · Gesto» (Dirección=Horizontal): flecha atrás, el dedo y flecha adelante, a 8 entre ellos; las flechas de
 * 40 y el dedo, un círculo de 72 `bg/brand` con borde blanco de 2 (`content/on-media`), resplandor rojo y la mano
 * (`pan_tool_alt`, 44) en blanco. Con [motion], el dedo va y viene hacia las flechas en bucle suave (propuesta de la
 * spec); sin él, quieto. Decorativo: lo explica el texto de la tarjeta.
 */
@Composable
fun HbCoachMarkGestureHint(gesture: HbCoachMarkGesture, modifier: Modifier = Modifier, motion: Boolean = true) {
    val colors = HbTheme.colors
    val swing = if (!motion) {
        0f
    } else {
        rememberInfiniteTransition(label = "hbCoachMarkGesture").animateFloat(
            initialValue = 0f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                keyframes {
                    durationMillis = HbMotion.durationLoopMs
                    0f at 0 using FastOutSlowInEasing
                    1f at HbMotion.durationLoopMs / 4 using FastOutSlowInEasing
                    0f at HbMotion.durationLoopMs / 2 using FastOutSlowInEasing
                    -1f at HbMotion.durationLoopMs * 3 / 4 using FastOutSlowInEasing
                },
            ),
            label = "swing",
        ).value
    }
    when (gesture) {
        HbCoachMarkGesture.Horizontal -> Row(
            modifier,
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(HbIcons.ArrowBack24), contentDescription = null, tint = colors.contentOnMedia, modifier = Modifier.size(GESTURE_ARROW))
            Box(
                Modifier
                    .graphicsLayer { translationX = swing * GESTURE_SWING.toPx() }
                    .size(GESTURE_FINGER)
                    .shadow(GESTURE_GLOW, CircleShape, clip = false, ambientColor = colors.bgBrand, spotColor = colors.bgBrand)
                    .background(colors.bgBrand, CircleShape)
                    .border(BORDER, colors.contentOnMedia, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(HbIcons.PanToolAlt), contentDescription = null, tint = colors.contentOnMedia, modifier = Modifier.size(GESTURE_HAND))
            }
            Icon(painterResource(HbIcons.ArrowForward24), contentDescription = null, tint = colors.contentOnMedia, modifier = Modifier.size(GESTURE_ARROW))
        }
    }
}

/**
 * La fila de abajo de [HbCoachMarkTooltip]: «Saltar» al principio y el botón al final, con el alto del Button S (crece
 * si «Saltar» o los puntos piden más con letra grande); la zona táctil de 48 de «Saltar» y del botón sobresale sin
 * empujar nada. Los puntos van al centro de la tarjeta (Figma) y, si ahí pisan a sus vecinos, se corren dentro del hueco
 * libre, a 8 de ellos como mínimo; si ni así caben, bajan a su propia línea, centrados, entre el texto y la fila.
 */
@Composable
private fun ActionRow(skip: @Composable () -> Unit, dots: @Composable () -> Unit, button: @Composable () -> Unit) {
    Layout(contents = listOf(skip, dots, button), modifier = Modifier.fillMaxWidth()) { (skipM, dotsM, buttonM), constraints ->
        val width = constraints.maxWidth
        val loose = Constraints(maxWidth = width)
        val skipP = skipM.first().measure(loose)
        val dotsP = dotsM.first().measure(loose)
        val gap = HbSpacing.xs.roundToPx()
        val rowHeight = maxOf(HbButtonSize.S.height.roundToPx(), skipP.height, dotsP.height)
        val buttonP = buttonM.first().measure(
            Constraints(maxWidth = (width - skipP.width - gap).coerceAtLeast(0), maxHeight = rowHeight),
        )
        val freeStart = skipP.width + gap
        val freeEnd = width - buttonP.width - gap
        val inline = freeEnd - freeStart >= dotsP.width
        val dotsLine = if (inline) 0 else dotsP.height + HbSpacing.sm.roundToPx()
        layout(width, rowHeight + dotsLine) {
            val centered = (width - dotsP.width) / 2
            if (inline) {
                dotsP.place(centered.coerceIn(freeStart, freeEnd - dotsP.width), (rowHeight - dotsP.height) / 2)
            } else {
                dotsP.place(centered, 0)
            }
            skipP.place(0, dotsLine + (rowHeight - skipP.height) / 2)
            buttonP.place(width - buttonP.width, dotsLine + (rowHeight - buttonP.height) / 2)
        }
    }
}

/**
 * Zona táctil de al menos 48 de alto (centrada) sin ocupar más sitio que el contenido: el elemento mide lo suyo y el
 * nodo que se toca sobresale. Va antes del `clickable`; detrás, `wrapContentHeight()` para que el contenido siga
 * centrado (un texto con alto mínimo se pinta arriba).
 */
internal fun Modifier.hbTouchHeight(): Modifier = layout { measurable, constraints ->
    val visual = measurable.minIntrinsicHeight(constraints.maxWidth)
    val touch = maxOf(visual, TOUCH.roundToPx())
    val placeable = measurable.measure(constraints.copy(minHeight = touch, maxHeight = touch))
    layout(placeable.width, visual) { placeable.place(0, (visual - touch) / 2) }
}

/** Puntos del paso (los del Figma: 6 de diámetro y 8 entre ellos; no es el Page Indicator del carrusel). */
@Composable
private fun StepDots(step: Int, stepCount: Int) {
    val colors = HbTheme.colors
    val description = stringResource(R.string.ds_coachmark_step, step + 1, stepCount)
    Row(
        Modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(DOT_GAP),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(stepCount) { index ->
            val inactive = if (colors.isDark) colors.contentTertiary else colors.borderDefault
            Box(Modifier.size(DOT).background(if (index == step) colors.borderBrand else inactive, CircleShape))
        }
    }
}

@Composable
private fun titleStyle() = HbTheme.type.titleM.let { it.copy(style = it.style.copy(fontWeight = FontWeight.ExtraBold)) }

private val NoInset = PaddingValues(0.dp)

/** Medidas de la spec y el Figma (Tutoriales 01–03). */
private val SPOT_PADDING = 8.dp
private val CIRCLE_MARGIN = 2.dp
private val EDGE_INSET = 8.dp
private val BORDER = 2.dp
private val TOOLTIP_WIDTH = 300.dp
private val TOOLTIP_EDGE = 16.dp
private val TOOLTIP_GAP = 8.dp
private val INSIDE_MARGIN = 3.dp
private val INSIDE_BOTTOM = 16.dp
private val TOOLTIP_SHAPE = RoundedCornerShape(HbRadius.md)
private val TOUCH = 48.dp
private val DOT = 6.dp
private val DOT_GAP = 8.dp

/** «Tutorial · Gesto» y su sitio en TUT-03.1 (arriba a 344 de los 669 de la tarjeta del Hit). */
private val GESTURE_ARROW = 40.dp
private val GESTURE_FINGER = 72.dp
private val GESTURE_HAND = 44.dp
private val GESTURE_GLOW = 8.dp
private val GESTURE_SWING = 8.dp
private const val GESTURE_TOP = 344f / 669f

@Preview(name = "Claro", widthDp = 390, heightDp = 844)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbCoachMarkPreview() {
    HbTheme {
        val density = LocalDensity.current
        val card = with(density) { Rect(16.dp.toPx(), 300.dp.toPx(), 374.dp.toPx(), 380.dp.toPx()) }
        Box(Modifier.fillMaxSize().background(HbTheme.colors.bgCanvas)) {
            HbCoachMarkLayer(
                spots = listOf(HbCoachMarkSpot(card)),
                placement = HbCoachMarkPlacement.Below,
                anchor = null,
            ) {
                HbCoachMarkTooltip(
                    title = "Elige tu ejercicio",
                    text = "9 rankings donde medir tu fuerza en POWERHIT y CROSSHIT. Explóralos.",
                    step = 0,
                    stepCount = 4,
                    onSkip = {},
                    onNext = {},
                )
            }
        }
    }
}
