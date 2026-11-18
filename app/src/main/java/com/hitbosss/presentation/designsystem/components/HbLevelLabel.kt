package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Nivel de un levantamiento (ficha 6.03), en el orden de la ficha. Es el `Level` del API (`domain.model.Level`), pero el
 * DS no depende del dominio: la pantalla lo traduce (`Level.Elite → HbLevel.Elite`…).
 */
enum class HbLevel(@StringRes internal val fullName: Int, @StringRes internal val shortName: Int) {
    Elite(R.string.ds_level_elite, R.string.ds_level_elite_short),
    Advanced(R.string.ds_level_advanced, R.string.ds_level_advanced_short),
    Intermediate(R.string.ds_level_intermediate, R.string.ds_level_intermediate_short),
    Noob(R.string.ds_level_noob, R.string.ds_level_noob_short),
    Beginner(R.string.ds_level_beginner, R.string.ds_level_beginner_short),
}

/**
 * Nivel de la Ranking Card (ranking.md 6.03): el nombre del nivel («PRINCIPIANTE») o, con [full] a `false`, su
 * abreviatura de tres letras («PRI»; el Figma: ELT, AVZ, INT, NOV, PRI). Label/M en mayúsculas, sin color por nivel (ya
 * no hay badges de colores). Una línea; si no cabe, «…».
 *
 * TalkBack lee siempre el nombre completo («Usar el nombre completo en la etiqueta del lector de pantalla»).
 *
 * @param color `content/secondary` (en la fila «Mi», `content/inverse-secondary`).
 */
@Composable
fun HbLevelLabel(
    level: HbLevel,
    modifier: Modifier = Modifier,
    full: Boolean = true,
    color: Color = HbTheme.colors.contentSecondary,
) {
    val fullName = stringResource(level.fullName)
    HbText(
        text = if (full) fullName else stringResource(level.shortName),
        style = HbTheme.type.labelM,
        modifier = modifier.clearAndSetSemantics { contentDescription = fullName },
        color = color,
        overflow = TextOverflow.Ellipsis,
        softWrap = false,
        maxLines = 1,
    )
}

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbLevelLabelPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgSurface).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        ) {
            listOf(true, false).forEach { full ->
                Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
                    HbLevel.entries.forEach { HbLevelLabel(it, full = full) }
                }
            }
        }
    }
}
