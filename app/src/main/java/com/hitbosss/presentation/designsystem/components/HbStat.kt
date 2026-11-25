package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTextStyle
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Tamaño del Stat (ficha 7.04): la cifra es Figure/XL, Figure/L o Figure/M; etiqueta y unidad no cambian. */
enum class HbStatSize { L, M, S }

/**
 * Cifra con su etiqueta y unidad (ds-content.md 7.04): peso levantado, HitPoints, puesto, IMC… Solo texto, sin fondo
 * ni padding (el contenedor lo pone quien lo usa), columna alineada al inicio:
 * `etiqueta (Label/S/SemiBold) · 4 · cifra (Figure) [4] unidad (Label/M, misma línea base)`. Alto: L 60, M 52, S 44
 * (pesos medidos en la hoja: la etiqueta pinta SemiBold y la unidad Medium, P2).
 *
 * - Etiqueta y unidad en `content/tertiary`, cifra en `content/primary`. Etiqueta y unidad en mayúsculas por el estilo.
 * - El delta («Show delta») no se implementa: el Figma solo da sus colores, sin dibujo (P6).
 * - Un solo nodo para TalkBack: «{etiqueta}: {cifra} {unidad}».
 *
 * @param value ya formateado con `core/format` («180», «152,5», «#7»).
 * @param unit «kg», «HP»… (se pinta en mayúsculas); `null` sin unidad.
 * @param unitDescription la unidad escrita para leerla («kilos», «HitPoints»); `null` = [unit] tal cual.
 */
@Composable
fun HbStat(
    value: String,
    modifier: Modifier = Modifier,
    size: HbStatSize = HbStatSize.M,
    label: String? = null,
    unit: String? = null,
    unitDescription: String? = null,
) {
    val colors = HbTheme.colors
    val spoken = listOfNotNull(value, unitDescription ?: unit).joinToString(" ")
    val description = if (label != null) "$label: $spoken" else spoken
    Column(modifier.clearAndSetSemantics { contentDescription = description }) {
        if (label != null) {
            HbText(label, HbTheme.type.labelSSemiBold, color = colors.contentTertiary)
            Spacer(Modifier.height(HbSpacing.xs2))
        }
        Row {
            HbText(value, figureStyle(size), Modifier.alignByBaseline(), color = colors.contentPrimary, maxLines = 1)
            if (unit != null) {
                Spacer(Modifier.width(HbSpacing.xs2))
                HbText(unit, HbTheme.type.labelM, Modifier.alignByBaseline(), color = colors.contentTertiary, maxLines = 1)
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun figureStyle(size: HbStatSize): HbTextStyle = when (size) {
    HbStatSize.L -> HbTheme.type.figureXl
    HbStatSize.M -> HbTheme.type.figureL
    HbStatSize.S -> HbTheme.type.figureM
}

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbStatPreview() {
    HbTheme {
        Row(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.md),
            verticalAlignment = Alignment.Bottom,
        ) {
            val label = stringResource(R.string.settings_calculator_lifted_weight)
            HbStatSize.entries.forEach { size -> HbStat(value = "180", size = size, label = label, unit = "kg") }
            HbStat(value = "#7", size = HbStatSize.S)
        }
    }
}
