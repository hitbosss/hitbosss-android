package com.hitbosss.presentation.feature.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.hitbosss.presentation.designsystem.components.HbListItem
import com.hitbosss.presentation.designsystem.components.HbListItemType
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation

/** Una fila de una tarjeta de Ajustes (la tarjeta le da su forma y el divisor). Sin [icon], la fila va sin icono. */
internal class SettingsRow(
    val label: String,
    val icon: Int?,
    val note: String?,
    val value: String?,
    val trailing: (@Composable () -> Unit)?,
    val destructive: Boolean,
    val chevron: Boolean,
    val tag: String?,
    val onClick: () -> Unit,
)

internal fun settingsRow(
    label: String,
    icon: Int?,
    onClick: () -> Unit,
    note: String? = null,
    value: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    destructive: Boolean = false,
    chevron: Boolean = true,
    tag: String? = null,
) = SettingsRow(label, icon, note, value, trailing, destructive, chevron, tag, onClick)

/**
 * Tarjeta de filas de Ajustes, Privacidad y seguridad y lo que cuelga de ellos («Patrones comunes del área»): radio 12,
 * borde `border/default` y sombra suave. La tarjeta no recorta las filas (cortaría el anillo de foco, que va por fuera):
 * la primera y la última llevan sus esquinas.
 */
@Composable
internal fun SettingsCard(rows: List<SettingsRow>, modifier: Modifier = Modifier) {
    val radius = HbRadius.sm
    val shape = RoundedCornerShape(radius)
    Column(
        modifier
            .fillMaxWidth()
            .hbElevation(HbElevation.Raised, shape)
            .border(HbBorder.thin, HbTheme.colors.borderDefault, shape),
    ) {
        val last = rows.lastIndex
        rows.forEachIndexed { index, row ->
            val rowShape: Shape = when {
                last == 0 -> shape
                index == 0 -> RoundedCornerShape(topStart = radius, topEnd = radius)
                index == last -> RoundedCornerShape(bottomStart = radius, bottomEnd = radius)
                else -> RectangleShape
            }
            HbListItem(
                label = row.label,
                onClick = row.onClick,
                type = if (row.destructive) HbListItemType.Destructive else HbListItemType.Default,
                icon = row.icon?.let { painterResource(it) },
                note = row.note,
                value = row.value,
                trailing = row.trailing,
                showChevron = row.chevron,
                showDivider = index != last,
                shape = rowShape,
                // Ajustes pinta en rojo también el icono de «Eliminar cuenta» (ds-content P7).
                iconTint = if (row.destructive) HbTheme.colors.contentError else null,
                modifier = row.tag?.let { Modifier.testTag(it) } ?: Modifier,
            )
        }
    }
}
