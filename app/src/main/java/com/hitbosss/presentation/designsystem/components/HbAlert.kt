package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Tipo del aviso en línea (ficha 9.01, eje Type). */
enum class HbAlertType { Success, Warning, Error, Info }

/**
 * Aviso en línea del DS (ds-navigation-feedback.md, Alert): mensaje de estado dentro de una pantalla, con icono, color
 * y texto siempre juntos («el color nunca va solo»). Igual en Android e iOS y sin botón de acción. Para avisos
 * temporales, [HbToastHost]; para confirmaciones que bloquean, [HbDialog].
 *
 * Ocupa el ancho que le den (358 en una pantalla de 390, con el margen de 16 de la pantalla) y el alto de su texto:
 * padding 12 arriba y abajo y 16 a los lados, hueco de icono de 20 y el texto a 12 de él (título Body/S/Bold y mensaje
 * Body/S/Regular `content/secondary` 2 por debajo). Radio 12, sin borde ni sombra. Error usa el rojo-naranja, no el de
 * marca. Warning e Info llevan el icono en `content/primary` (Preguntas 26) y a 24, centrado en el hueco de 20 (medido en
 * la ficha y en el «IMC bajo» de Metricas/Fisico/Flujo 01; `check` y `error`, de contorno, sí van a 20).
 *
 * TalkBack lee título y mensaje juntos y, si cambian o el aviso aparece, los anuncia sin mover el foco (`liveRegion`
 * educado). El aspa es un botón aparte, «Cerrar», que se toca en 48.
 *
 * @param title en frase; el tipo tiene que entenderse también por el texto (el icono es decorativo).
 * @param modifier va al contenedor.
 * @param message «Show message» de la ficha; `null` = solo título.
 * @param onClose «Close»: `null` = sin aspa.
 */
@Composable
fun HbAlert(
    type: HbAlertType,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    onClose: (() -> Unit)? = null,
) {
    val colors = HbTheme.colors
    val look = alertLook(type)
    Box(modifier.fillMaxWidth().background(look.background, SHAPE)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                .padding(
                    start = HbSpacing.md,
                    top = HbSpacing.sm,
                    // Con aspa, el texto acaba 12 antes de ella (aspa de 20 a 16 del borde).
                    end = if (onClose != null) HbSpacing.md + ICON_SIZE + HbSpacing.sm else HbSpacing.md,
                    bottom = HbSpacing.sm,
                ),
        ) {
            Box(Modifier.size(ICON_SIZE), contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(look.icon),
                    contentDescription = null,
                    modifier = Modifier.requiredSize(look.iconSize),
                    tint = look.iconTint,
                )
            }
            Spacer(Modifier.width(HbSpacing.sm))
            Column(Modifier.weight(1f)) {
                HbText(text = title, style = HbTheme.type.bodySBold, color = colors.contentPrimary)
                if (message != null) {
                    Spacer(Modifier.height(HbSpacing.xs3))
                    HbText(text = message, style = HbTheme.type.bodyS, color = colors.contentSecondary)
                }
            }
        }
        if (onClose != null) {
            // Capa del tamaño del aviso que no cuenta para su alto; en ella, un punto en el centro del aspa (20 a 16
            // del borde derecho y 12 del superior) con el botón centrado en él: su zona de 48 puede sobresalir de un
            // aviso bajo (solo título, 44) sin agrandarlo.
            Box(Modifier.matchParentSize()) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = HbSpacing.sm + ICON_SIZE / 2, end = HbSpacing.md + ICON_SIZE / 2)
                        .size(0.dp)
                        .wrapContentSize(unbounded = true),
                ) {
                    HbIconButton(
                        icon = painterResource(HbIcons.Close),
                        contentDescription = stringResource(R.string.common_close),
                        onClick = onClose,
                        type = HbButtonType.Ghost,
                        size = HbButtonSize.S,
                        contentColor = colors.contentSecondary,
                    )
                }
            }
        }
    }
}

/** Fondo, icono, color y tamaño del icono de un tipo (tabla «Tipos» de la spec; tamaño medido en la ficha). */
@Immutable
private data class HbAlertLook(
    val background: Color,
    @DrawableRes val icon: Int,
    val iconTint: Color,
    val iconSize: Dp = ICON_SIZE,
)

@Composable
@ReadOnlyComposable
private fun alertLook(type: HbAlertType): HbAlertLook {
    val c = HbTheme.colors
    return when (type) {
        HbAlertType.Success -> HbAlertLook(c.bgSuccessSubtle, HbIcons.Check, c.contentSuccess)
        HbAlertType.Warning -> HbAlertLook(c.bgWarningSubtle, HbIcons.WarningFill, c.contentPrimary, FILLED_ICON_SIZE)
        HbAlertType.Error -> HbAlertLook(c.bgErrorSubtle, HbIcons.Error, c.contentError)
        HbAlertType.Info -> HbAlertLook(c.bgInfoSubtle, HbIcons.InfoFill, c.contentPrimary, FILLED_ICON_SIZE)
    }
}

private val SHAPE = RoundedCornerShape(HbRadius.sm)

/** Hueco del icono de tipo y aspa (ficha: 20 × 20); los iconos rellenos (Warning, Info) se dibujan a 24 en él. */
private val ICON_SIZE = 20.dp
private val FILLED_ICON_SIZE = 24.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbAlertPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            val title = stringResource(R.string.common_unexpected_error)
            val message = stringResource(R.string.common_unexpected_error_msg)
            HbAlertType.entries.forEach { type -> HbAlert(type = type, title = title, message = message, onClose = {}) }
            HbAlert(type = HbAlertType.Info, title = title)
        }
    }
}
