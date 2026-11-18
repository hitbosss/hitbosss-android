package com.hitbosss.presentation.designsystem.components

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material.ripple.createRippleModifierNode
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.LocalHbColors

/**
 * Anillo de foco del DS («Focus = On»: teclado, D-pad, acceso con interruptores): 2 dp (`border/thick`) en
 * `border/focus`, **por fuera** del componente y pegado a él, siguiendo su forma (radio + 2). No cambia el tamaño de
 * layout. Va en el nodo que tiene el tamaño visual del componente (después de `minimumInteractiveComponentSize`).
 * Una sola implementación para todo el DS (ds-actions.md «Reglas comunes», ds-forms.md «Patrones comunes»).
 *
 * @param focused normalmente `interactionSource.collectIsFocusedAsState()` del clicable del componente (en modo
 *   táctil los clicables no reciben foco; TalkBack pinta su propio recuadro).
 * @param shape forma del contenedor. Rectángulo → anillo de esquinas rectas (el del Checkbox).
 */
fun Modifier.hbFocusRing(focused: Boolean, shape: Shape): Modifier = this then HbFocusRingElement(focused, shape)

// Clase normal con equals/hashCode a mano, como los elementos de Compose: el `copy()` de una data class devuelve un
// Modifier sin receptor y tumba el detector de lint de modificadores (NPE en `ModifierDeclarationDetector`).
private class HbFocusRingElement(val focused: Boolean, val shape: Shape) : ModifierNodeElement<HbFocusRingNode>() {
    override fun create() = HbFocusRingNode(focused, shape)

    override fun update(node: HbFocusRingNode) {
        node.focused = focused
        node.shape = shape
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "hbFocusRing"
        properties["focused"] = focused
        properties["shape"] = shape
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is HbFocusRingElement && focused == other.focused && shape == other.shape)

    override fun hashCode(): Int = 31 * focused.hashCode() + shape.hashCode()
}

private class HbFocusRingNode(var focused: Boolean, var shape: Shape) :
    Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {

    override fun ContentDrawScope.draw() {
        drawContent()
        if (!focused) return
        // El color se lee al pintar: el anillo solo se ve con foco y el tema no cambia sin recrear la Activity.
        val color = currentValueOf(LocalHbColors).borderFocus
        val width = HbBorder.thick.toPx()
        when (val outline = shape.createOutline(size, layoutDirection, this)) {
            is Outline.Rectangle -> drawPath(
                Path().apply {
                    addRect(outline.rect.inflate(width))
                    addRect(outline.rect)
                    fillType = PathFillType.EvenOdd
                },
                color,
            )
            is Outline.Rounded -> drawPath(
                Path().apply {
                    addRoundRect(outline.roundRect.grow(width))
                    addRoundRect(outline.roundRect)
                    fillType = PathFillType.EvenOdd
                },
                color,
            )
            // Forma libre: trazo del doble de ancho centrado en el borde, sin la mitad de dentro.
            is Outline.Generic -> clipPath(outline.path, ClipOp.Difference) {
                drawPath(outline.path, color, style = Stroke(width * 2))
            }
        }
    }
}

/** El mismo rectángulo redondeado crecido [by] por cada lado, con cada radio + [by] (un borde exterior paralelo). */
private fun RoundRect.grow(by: Float) = RoundRect(
    left = left - by,
    top = top - by,
    right = right + by,
    bottom = bottom + by,
    topLeftCornerRadius = topLeftCornerRadius.grow(by),
    topRightCornerRadius = topRightCornerRadius.grow(by),
    bottomRightCornerRadius = bottomRightCornerRadius.grow(by),
    bottomLeftCornerRadius = bottomLeftCornerRadius.grow(by),
)

private fun CornerRadius.grow(by: Float) = if (x == 0f && y == 0f) this else CornerRadius(x + by, y + by)

/**
 * Ripple de Material 3 acotado a la forma, en el color de contenido del componente («Ripple al pulsar»). Sin capa de
 * foco: el foco del DS es el anillo de [hbFocusRing], no un velo. Pulsado, arrastre y hover con las opacidades de M3.
 */
internal fun hbRipple(color: Color): IndicationNodeFactory = HbRippleFactory(color)

private data class HbRippleFactory(val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = createRippleModifierNode(
        interactionSource = interactionSource,
        bounded = true,
        radius = Dp.Unspecified,
        color = ColorProducer { color },
        rippleAlpha = { HbRippleAlpha },
    )
}

/** Opacidades del ripple del DS (las de M3 sin velo de foco); también para los M3 que se usan tal cual (Switch). */
internal val HbRippleAlpha = RippleAlpha(
    draggedAlpha = 0.16f,
    focusedAlpha = 0f,
    hoveredAlpha = 0.08f,
    pressedAlpha = 0.10f,
)
