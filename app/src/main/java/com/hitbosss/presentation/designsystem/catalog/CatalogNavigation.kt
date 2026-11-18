// Herramienta de desarrollo (A25): rótulos y datos de ejemplo, no textos de usuario.
@file:Suppress("HardCodedStringLiteral")

package com.hitbosss.presentation.designsystem.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.hitbosss.presentation.designsystem.components.HbBadgeValue
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderAction
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbListItem
import com.hitbosss.presentation.designsystem.components.HbMainTab
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbNavigationBar
import com.hitbosss.presentation.designsystem.components.HbOptionRow
import com.hitbosss.presentation.designsystem.components.HbPageIndicator
import com.hitbosss.presentation.designsystem.components.HbSearchField
import com.hitbosss.presentation.designsystem.components.HbSheetHandle
import com.hitbosss.presentation.designsystem.components.HbSheetHeader
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSwitch
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.DarkHbColors
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Sin inset: las cabeceras y la barra de muestra van en mitad de la lista, no pegadas a las barras del sistema. */
private val NoInsets = WindowInsets(0.dp)

/** Navigation (ds-navigation-feedback.md): Header, Sheet Header + Modal Sheet, Tab Bar, Page Indicator, Status Bar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CatalogNavigation() {
    CatalogComponent("Header") {
        CatalogVariant("Large con acciones y badge", padded = false) {
            HbHeader(
                title = "Progreso",
                type = HbHeaderType.Large,
                actions = listOf(
                    HbHeaderAction(painterResource(HbIcons.Search), "Buscar", onClick = {}),
                    HbHeaderAction(painterResource(HbIcons.NotificationsFill), "Notificaciones, 3 sin leer",
                        onClick = {}, badge = HbBadgeValue.Count(3)),
                ),
                windowInsets = NoInsets,
            )
        }
        CatalogVariant("Nav con atrás y una acción · título largo", padded = false) {
            HbHeader("Ranking", HbHeaderType.Nav, onBack = {}, windowInsets = NoInsets,
                actions = listOf(HbHeaderAction(painterResource(HbIcons.ShareFill), "Compartir", onClick = {})))
            HbHeader("Política de privacidad y condiciones de uso", HbHeaderType.Nav, onBack = {},
                windowInsets = NoInsets)
        }
        CatalogVariant("Compact (siempre oscura) · título pulsable · con buscador", padded = false) {
            HbHeader("Sentadilla", HbHeaderType.Compact, overline = "Ranking · 1.412 competidores", onTitleClick = {},
                windowInsets = NoInsets,
                actions = listOf(HbHeaderAction(painterResource(HbIcons.Search), "Buscar competidor", onClick = {})))
            var query by remember { mutableStateOf("") }
            HbHeader("Sentadilla", HbHeaderType.Compact, overline = "Ranking", windowInsets = NoInsets) {
                HbSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Buscar competidor",
                    modifier = Modifier.padding(horizontal = HbSpacing.md, vertical = HbSpacing.xs),
                )
            }
        }
    }

    CatalogComponent("Sheet Header") {
        CatalogVariant("Asa · con título y Cerrar · sin Cerrar · título de dos líneas", padded = false) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                HbSheetHandle()
                HbSheetHeader("Ordenar por", onClose = {})
                HbSheetHeader("Elige el ejercicio", showClose = false)
                HbSheetHeader("Categoría de edad del competidor en el momento del levantamiento", onClose = {})
            }
        }
    }

    CatalogComponent("Modal Sheet") {
        var sheet by remember { mutableIntStateOf(0) }
        CatalogVariant("Otra ventana: Cerrar, atrás, tocar el velo o deslizar hacia abajo") {
            HbButton("Abrir hoja · Ordenar por", onClick = { sheet = 1 },
                modifier = Modifier.fillMaxWidth().testTag(CatalogTags.OPEN_SHEET), type = HbButtonType.Secondary)
            HbButton("Abrir hoja sin título ni Cerrar", onClick = { sheet = 2 },
                modifier = Modifier.fillMaxWidth().testTag(CatalogTags.OPEN_SHEET_PLAIN), type = HbButtonType.Secondary)
        }
        if (sheet != 0) {
            var order by remember { mutableIntStateOf(0) }
            HbModalSheet(
                onDismissRequest = { sheet = 0 },
                title = if (sheet == 1) "Ordenar por" else null,
                modifier = Modifier.testTag(CatalogTags.SHEET),
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                showClose = sheet == 1,
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HbSpacing.md)
                        .padding(bottom = HbSpacing.md)
                        .testTag(CatalogTags.SHEET_CONTENT),
                    verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
                ) {
                    HbOptionRow("Peso levantado", selected = order == 0, onClick = { order = 0 },
                        note = "Kilos en la barra")
                    HbOptionRow("HitPoints", selected = order == 1, onClick = { order = 1 },
                        note = "Peso levantado y tu peso corporal")
                }
            }
        }
    }

    CatalogComponent("Tab Bar") {
        CatalogVariant("Ranking · Progreso · Perfil (B1): toca para cambiar", padded = false) {
            var tab by remember { mutableStateOf(HbMainTab.Ranking) }
            HbNavigationBar(selected = tab, onSelect = { tab = it }, windowInsets = NoInsets)
        }
    }

    CatalogComponent("Page Indicator") {
        CatalogVariant("3, 5, 9 y 13 pasos: toca «Siguiente» para animar") {
            var page by remember { mutableIntStateOf(0) }
            listOf(3, 5, 9, 13).forEach { count -> HbPageIndicator(pageCount = count, currentPage = page % count) }
            HbButton("Siguiente", onClick = { page++ }, type = HbButtonType.Tertiary)
        }
        CatalogVariant("Sobre foto o vídeo (On media)") {
            CatalogSurface(DarkHbColors.bgCanvas) { HbPageIndicator(pageCount = 9, currentPage = 2, onMedia = true) }
        }
    }

    CatalogComponent("Status Bar") {
        CatalogVariant("Iconos de las barras del sistema: los del tema o claros (Header Compact, On media)", padded = false) {
            var light by remember { mutableStateOf(false) }
            if (light) HbSystemBars(style = HbStatusBarStyle.Light, navigationBarStyle = HbStatusBarStyle.Light)
            HbListItem(
                label = "Iconos claros",
                onClick = { light = !light },
                note = if (HbTheme.colors.isDark) "En oscuro ya son claros" else "Sobre el claro casi no se ven",
                trailing = { HbSwitch(light, onCheckedChange = null) },
                showChevron = false,
                showDivider = false,
            )
        }
    }
}
