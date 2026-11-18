package com.hitbosss.presentation.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Divisor «o» (login.md, «Reglas comunes»): línea `border/default` a cada lado y «o» en gris, a 12 de cada línea. */
@Composable
internal fun AuthOrDivider(modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HbDivider(Modifier.weight(1f))
        HbText(stringResource(R.string.common_or), HbTheme.type.bodyS, color = HbTheme.colors.contentTertiary)
        HbDivider(Modifier.weight(1f))
    }
}

/**
 * Pie bajo el botón (LOG-02/03/05): la pregunta en gris («¿No tienes cuenta?», «¿Ya tienes cuenta?») y el enlace
 * («Crear cuenta», «Iniciar sesión») en la misma línea, centrados (el enlace baja de línea si no caben, con letra
 * grande). El texto va con el centro a 22 del botón (medido): 2 por encima del centro de la zona táctil de 48 del enlace,
 * que sube eso sin ocupar sitio.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AuthSwitchFooter(question: String, action: String, onAction: () -> Unit) {
    FlowRow(
        Modifier
            .fillMaxWidth()
            .offset(y = -HbSpacing.xs3),
        horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs2, Alignment.CenterHorizontally),
    ) {
        HbText(
            text = question,
            style = HbTheme.type.bodyS,
            modifier = Modifier.align(Alignment.CenterVertically),
            color = HbTheme.colors.contentSecondary,
        )
        HbButton(
            text = action,
            onClick = onAction,
            modifier = Modifier.align(Alignment.CenterVertically),
            type = HbButtonType.Link,
            size = HbButtonSize.M,
        )
    }
}

/** Lo que el Link M (36 de alto) reserva de más arriba y abajo para su zona táctil de 48. */
internal val AUTH_LINK_TOUCH_INSET = (HbSpacing.xl4 - HbButtonSize.M.height) / 2

/**
 * LOG-02.B: el Toast de la app queda a 30 del botón principal (Toast 654–702, botón 732): 20 más que los 10 que deja el
 * host (`hbToastAnchor` encima de este hueco).
 */
internal val AUTH_TOAST_EXTRA_GAP = HbSpacing.lg
