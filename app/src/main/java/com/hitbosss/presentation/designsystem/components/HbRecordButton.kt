package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbBrand
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Los tres pasos de la grabación (ficha 1.04): Antes de empezar · Discos y barra · Levantamiento. */
enum class HbRecordState { Start, Lift, Stop }

/**
 * Botón de grabar el Hit (ds-actions.md 1.04, marca pura): anillo de 76 (trazo 2 `border/inverse`) con el contenido
 * del paso en `bg/brand` y la etiqueta del paso 8 dp debajo (Label/M/Bold, `content/primary`). Un toque avanza de
 * paso; la lógica es de la pantalla (upload.md).
 *
 * - [HbRecordState.Start]: círculo relleno de 60, «Empezar grabación».
 * - [HbRecordState.Lift]: la ilustración «Levantamiento» de Brand (`HbBrand.Lift`, la misma del PDF), «Pasar al
 *   levantamiento».
 * - [HbRecordState.Stop]: cuadrado de 28 con radio 8, «Terminar grabación».
 *
 * Todo el bloque es el botón (la etiqueta es su nombre accesible); el ripple y el anillo de foco van en el anillo.
 * Sin Pressed ni Disabled dibujados (P11).
 *
 * @param onCamera `true` sobre la cámara: anillo y etiqueta blancos (valores de oscuro) sea cual sea el tema.
 */
@Composable
fun HbRecordButton(
    state: HbRecordState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onCamera: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    if (onCamera) {
        HbTheme(darkTheme = true) { RecordButton(state, onClick, modifier, interactionSource) }
    } else {
        RecordButton(state, onClick, modifier, interactionSource)
    }
}

@Composable
private fun RecordButton(
    state: HbRecordState,
    onClick: () -> Unit,
    modifier: Modifier,
    interactionSource: MutableInteractionSource?,
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val colors = HbTheme.colors
    val label = stringResource(
        when (state) {
            HbRecordState.Start -> R.string.ds_record_start
            HbRecordState.Lift -> R.string.ds_record_to_lift
            HbRecordState.Stop -> R.string.ds_record_stop
        },
    )
    Column(
        modifier = modifier.clickable(
            interactionSource = source,
            indication = null,
            role = Role.Button,
            onClick = onClick,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(RING_SIZE)
                .hbFocusRing(focused, CircleShape)
                .clip(CircleShape)
                .indication(source, hbRipple(colors.contentPrimary))
                .border(HbBorder.thick, colors.borderInverse, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                HbRecordState.Start -> Box(Modifier.size(DOT_SIZE).background(colors.bgBrand, CircleShape))
                HbRecordState.Lift -> Icon(
                    painter = painterResource(HbBrand.Lift),
                    contentDescription = null,
                    modifier = Modifier.size(LIFT_SIZE),
                    tint = colors.bgBrand,
                )
                HbRecordState.Stop -> Box(
                    Modifier.size(STOP_SIZE).background(colors.bgBrand, RoundedCornerShape(HbRadius.xs)),
                )
            }
        }
        Spacer(Modifier.height(HbSpacing.xs))
        HbText(text = label, style = HbTheme.type.labelMBold, color = colors.contentPrimary, maxLines = 1)
    }
}

/** Anillo exterior de 76; con el trazo de 2 y 6 de hueco, el círculo rojo mide 60. */
private val RING_SIZE = 76.dp
private val DOT_SIZE = 60.dp
private val LIFT_SIZE = 40.dp
private val STOP_SIZE = 28.dp

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbRecordButtonPreview() {
    HbTheme {
        Column(Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.xl)) {
            listOf(false, true).forEach { onCamera ->
                Row(
                    Modifier.background(if (onCamera) HbTheme.colors.bgOverlay else HbTheme.colors.bgCanvas),
                    horizontalArrangement = Arrangement.spacedBy(HbSpacing.xl),
                ) {
                    HbRecordState.entries.forEach { HbRecordButton(it, onClick = {}, onCamera = onCamera) }
                }
            }
        }
    }
}
