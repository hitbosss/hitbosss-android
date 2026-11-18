package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Orientación del divisor (ficha 6.06). */
enum class HbDividerOrientation { Horizontal, Vertical }

/**
 * Línea de separación del DS (ds-content.md 6.06): 1 dp (el «1 px» del Figma es 1 pt; no una línea de un píxel físico)
 * en `border/default`. Horizontal ocupa el ancho disponible y Vertical el alto. Decorativo: no se anuncia. Solo donde
 * no haya un divisor integrado (List Item ya trae el suyo).
 */
@Composable
fun HbDivider(modifier: Modifier = Modifier, orientation: HbDividerOrientation = HbDividerOrientation.Horizontal) {
    val color = HbTheme.colors.borderDefault
    when (orientation) {
        HbDividerOrientation.Horizontal -> HorizontalDivider(modifier, thickness = HbBorder.thin, color = color)
        HbDividerOrientation.Vertical -> VerticalDivider(modifier, thickness = HbBorder.thin, color = color)
    }
}

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbDividerPreview() {
    HbTheme {
        Row(
            Modifier.background(HbTheme.colors.bgCanvas).padding(HbSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HbDivider(Modifier.width(PREVIEW_LENGTH))
            HbDivider(Modifier.height(PREVIEW_LENGTH), HbDividerOrientation.Vertical)
        }
    }
}

private val PREVIEW_LENGTH = 40.dp
