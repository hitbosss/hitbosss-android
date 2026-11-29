package com.hitbosss.presentation.feature.hit.share

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Un destino de las hojas de compartir («Compartir / Destino» del Figma: hoja del cromo PRF-03.1 y «Compartir Hit»
 * SHR-15): círculo `bg/muted` de 56 con el icono de 24 y la etiqueta Label/S/SemiBold 8 debajo. [loading] = Spinner y
 * sin toques (PRF-03.2); [done] = verde de éxito y sin toques (PRF-03.3); sin [enabled], los colores de desactivado del
 * DS y sin toques.
 */
@Composable
internal fun ShareDestination(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    done: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = HbTheme.colors
    val active = enabled && !loading && !done
    val source = remember { MutableInteractionSource() }
    val circle = when {
        done -> colors.bgSuccessSubtle
        !enabled -> colors.bgDisabled
        else -> colors.bgMuted
    }
    val content = when {
        done -> colors.contentSuccess
        !enabled -> colors.contentDisabled
        else -> colors.contentPrimary
    }
    Column(
        modifier
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = active,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (!active) disabled()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(DESTINATION_DIAMETER)
                .clip(CircleShape)
                .background(circle)
                .indication(source, ripple()),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                HbSpinner()
            } else {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(DESTINATION_ICON),
                )
            }
        }
        Spacer(Modifier.height(HbSpacing.xs))
        HbText(
            label,
            HbTheme.type.labelSSemiBold,
            color = when {
                done -> colors.contentSuccess
                !enabled -> colors.contentDisabled
                else -> colors.contentSecondary
            },
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Háptica de éxito (copiar el enlace, guardar en la galería). */
internal fun View.performSuccessHaptic() {
    performHapticFeedback(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK,
    )
}

/** Medidas de «Compartir / Destino»: círculo de 56, icono de 24 (ancho del destino, 64). */
private val DESTINATION_DIAMETER = 56.dp
private val DESTINATION_ICON = 24.dp
internal val SHARE_DESTINATION_WIDTH = 64.dp
