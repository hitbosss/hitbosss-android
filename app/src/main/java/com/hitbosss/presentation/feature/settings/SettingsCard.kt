package com.hitbosss.presentation.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbListItem
import com.hitbosss.presentation.designsystem.components.HbListItemType
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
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
    val radius = SETTINGS_CARD_RADIUS
    val shape = RoundedCornerShape(radius)
    SettingsCardSurface(modifier) {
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

/**
 * La caja de [SettingsCard] (radio 12, borde `border/default` y sombra suave) para tarjetas de Ajustes con filas
 * propias: los bloques de Reglas (SET-06.2–06.4) y la tabla de umbrales de la guía (SET-07.2). [clip] recorta el
 * contenido a la forma (solo sin filas tocables: recortaría su anillo de foco).
 */
@Composable
internal fun SettingsCardSurface(
    modifier: Modifier = Modifier,
    clip: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(SETTINGS_CARD_RADIUS)
    Column(
        modifier
            .fillMaxWidth()
            .hbElevation(HbElevation.Raised, shape)
            .border(HbBorder.thin, HbTheme.colors.borderDefault, shape)
            .then(if (clip) Modifier.clip(shape) else Modifier),
        content = content,
    )
}

/**
 * Título de un grupo de Ajustes («Cuenta», «PowerHit»…: Label/S/SemiBold `content/tertiary`, sin caja: no es un Section
 * Header, ds-content P10d), 8 por encima de su tarjeta ([SettingsCard]).
 */
@Composable
internal fun ColumnScope.SettingsGroup(title: String, rows: List<SettingsRow>, first: Boolean = false) {
    HbText(
        text = title,
        style = HbTheme.type.labelSSemiBold,
        color = HbTheme.colors.contentTertiary,
        modifier = Modifier
            .padding(top = if (first) HbSpacing.md else HbSpacing.xl, bottom = HbSpacing.xs)
            .semantics { heading() },
    )
    SettingsCard(rows)
}

/**
 * Marco de Ajustes y sus subpáginas: el fondo ([settingsBackground]) y el Header Nav fijo con [title]; debajo,
 * [content] (la lista con scroll de cada pantalla).
 */
@Composable
internal fun SettingsFrame(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    Column(
        modifier
            .fillMaxSize()
            .background(settingsBackground()),
    ) {
        HbHeader(title = title, type = HbHeaderType.Nav, onBack = onBack)
        content()
    }
}

/**
 * Esqueleto de las subpáginas de Ajustes con contenido fijo (Privacidad, Reglas, sus bloques y la Guía para grabar un
 * Hit): [SettingsFrame] y el contenido con scroll, márgenes de 16 y 16 por encima; [bottom] por debajo (24 en las
 * pantallas de una tarjeta, 40 en las largas, como el .fig).
 */
@Composable
internal fun SettingsSubpage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentTag: String? = null,
    bottom: Dp = HbSpacing.xl,
    content: @Composable ColumnScope.() -> Unit,
) {
    SettingsFrame(title = title, onBack = onBack, modifier = modifier) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .then(contentTag?.let { Modifier.testTag(it) } ?: Modifier)
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(top = HbSpacing.md, bottom = bottom)
                .navigationBarsPadding(),
            content = content,
        )
    }
}

/** Fondo de Ajustes: gris de «zonas sutiles» con tarjetas `bg/surface`; en oscuro, el lienzo (la superficie ya destaca). */
@Composable
@ReadOnlyComposable
internal fun settingsBackground(): Color {
    val colors = HbTheme.colors
    return if (colors.isDark) colors.bgCanvas else colors.bgSubtle
}

private val SETTINGS_CARD_RADIUS = HbRadius.sm
