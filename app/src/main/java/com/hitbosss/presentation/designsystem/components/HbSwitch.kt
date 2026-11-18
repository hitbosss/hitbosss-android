package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Interruptor del DS (ds-forms.md 2.03, «Sistema puro»): el `Switch` de Material 3 tal cual (pista 52 × 32, pulgar 16
 * apagado y 24 encendido, movimiento nativo, zona táctil de 48) con el acento de HitBosss. Se aplica al instante.
 *
 * Off: pista `bg/muted` con borde 2 `border/strong` y pulgar `content/secondary`. On: pista `bg/brand` sin borde y
 * pulgar `content/on-brand`. Foco con teclado: anillo de 2 por fuera de la pista, siguiendo la cápsula (sin el velo de
 * foco del ripple de M3). Disabled (sin diseño, Preguntas 7): el de M3 con los colores del tema.
 *
 * En una fila que conmuta entera (lista de Ajustes), la fila lleva `Modifier.toggleable(role = Role.Switch)` y aquí
 * `onCheckedChange = null`: el interruptor solo pinta.
 *
 * @param interactionSource para observar o simular el foco (capturas); si es `null`, uno propio.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HbSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val c = HbTheme.colors
    CompositionLocalProvider(LocalRippleConfiguration provides RippleConfiguration(rippleAlpha = HbRippleAlpha)) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            // El nodo del Switch es la zona táctil (52 × 48); el anillo sigue la pista centrada en ella.
            modifier = modifier.hbFocusRing(focused, SwitchTrackShape),
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = c.contentOnBrand,
                checkedTrackColor = c.bgBrand,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = c.contentSecondary,
                uncheckedTrackColor = c.bgMuted,
                uncheckedBorderColor = c.borderStrong,
            ),
            interactionSource = source,
        )
    }
}

/** La pista del Switch de M3 (52 × 32, cápsula) centrada en el nodo, para el anillo de foco. */
private object SwitchTrackShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val width = with(density) { TRACK_WIDTH.toPx() }
        val height = with(density) { TRACK_HEIGHT.toPx() }
        val left = (size.width - width) / 2
        val top = (size.height - height) / 2
        return Outline.Rounded(RoundRect(left, top, left + width, top + height, CornerRadius(height / 2)))
    }
}

/** Pista del Switch de M3 (la de la ficha Android). */
private val TRACK_WIDTH = 52.dp
private val TRACK_HEIGHT = 32.dp

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbSwitchPreview() {
    HbTheme {
        Row(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm),
        ) {
            var checked by remember { mutableStateOf(false) }
            HbSwitch(checked, { checked = it })
            HbSwitch(true, {})
            HbSwitch(false, {}, enabled = false)
            HbSwitch(true, {}, enabled = false)
        }
    }
}
