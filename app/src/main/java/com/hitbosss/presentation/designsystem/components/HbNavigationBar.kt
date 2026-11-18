package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Las pestañas de la 4.0 (B1: Comunidad sale, API·P2), en orden. Iconos provisionales hasta que el Figma dibuje la barra
 * de 3 (GA-DESIGN): `leaderboard` relleno (el contorno no lo dibuja el Figma), `monitoring` y `account_circle` relleno.
 * «Progreso» es la antigua «Métricas».
 */
enum class HbMainTab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    Ranking(R.string.ds_tab_ranking, HbIcons.LeaderboardFill),
    Progress(R.string.ds_tab_progress, HbIcons.Monitoring),
    Profile(R.string.ds_tab_profile, HbIcons.AccountCircleFill),
}

/**
 * Barra inferior del DS (ds-navigation-feedback.md, Tab Bar): 80 de alto + el inset real de la barra del sistema, fondo
 * `bg/subtle`, una [HbNavigationBarItem] por pestaña, todas del mismo ancho (390 / 3 = 130), sin sombra. «Subir Hit» no
 * es una pestaña: es el [HbFab] del `Scaffold`, solo en Ranking (B1).
 *
 * Las pestañas van en un `Row` propio y no en el `NavigationBar` de M3: este deja 8 dp entre pestañas y los centros se
 * mueven ~3 dp respecto a la ficha (A20: la ficha manda en el aspecto). TalkBack: grupo de selección con la posición de
 * cada pestaña («1 de 3»).
 *
 * @param onSelect también al tocar la pestaña ya seleccionada (la pantalla decide, p. ej. volver arriba).
 * @param modifier va al contenedor (no es tocable).
 * @param windowInsets el de M3 por defecto (barra de gestos o de botones, y los laterales).
 */
@Composable
fun HbNavigationBar(
    selected: HbMainTab,
    onSelect: (HbMainTab) -> Unit,
    modifier: Modifier = Modifier,
    tabs: List<HbMainTab> = HbMainTab.entries,
    windowInsets: WindowInsets = NavigationBarDefaults.windowInsets,
) {
    HbNavigationBarRow(itemCount = tabs.size, modifier = modifier, windowInsets = windowInsets) {
        tabs.forEachIndexed { index, tab ->
            HbNavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = painterResource(tab.icon),
                label = stringResource(tab.label),
                modifier = Modifier.semantics {
                    collectionItemInfo = CollectionItemInfo(rowIndex = 0, rowSpan = 1, columnIndex = index, columnSpan = 1)
                },
            )
        }
    }
}

/** Contenedor de la barra: fondo, inset, alto mínimo de 80 y semántica de grupo con [itemCount] pestañas. */
@Composable
internal fun HbNavigationBarRow(
    itemCount: Int,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = NavigationBarDefaults.windowInsets,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(HbTheme.colors.bgSubtle)
            .windowInsetsPadding(windowInsets)
            .defaultMinSize(minHeight = BAR_HEIGHT)
            .selectableGroup()
            .semantics { collectionInfo = CollectionInfo(rowCount = 1, columnCount = itemCount) },
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** Alto de la barra sin el inset (Tab Bar.pdf: 80 + 16 de zona de gestos). */
private val BAR_HEIGHT = 80.dp

@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbNavigationBarPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgCanvas),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.md),
        ) {
            HbMainTab.entries.forEach { tab ->
                HbNavigationBar(selected = tab, onSelect = {}, windowInsets = WindowInsets(bottom = HbSpacing.md))
            }
        }
    }
}
