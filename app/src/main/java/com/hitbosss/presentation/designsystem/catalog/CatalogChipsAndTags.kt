// Herramienta de desarrollo (A25): rótulos y datos de ejemplo, no textos de usuario.
@file:Suppress("HardCodedStringLiteral")

package com.hitbosss.presentation.designsystem.catalog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.hitbosss.presentation.designsystem.components.HbBadge
import com.hitbosss.presentation.designsystem.components.HbBadgeColor
import com.hitbosss.presentation.designsystem.components.HbBadgeValue
import com.hitbosss.presentation.designsystem.components.HbChip
import com.hitbosss.presentation.designsystem.components.HbSegmentedControl
import com.hitbosss.presentation.designsystem.components.HbSegmentedType
import com.hitbosss.presentation.designsystem.components.HbTag
import com.hitbosss.presentation.designsystem.components.HbTagType
import com.hitbosss.presentation.designsystem.icons.HbIcons

/** Chips and tabs: Chip y Segmented Control (ds-actions.md; el Tab Item es pieza interna del segmentado). */
@Composable
internal fun CatalogChipsAndTabs() {
    CatalogComponent("Chip") {
        CatalogVariant("Filtros: toca para seleccionar") {
            var selected by remember { mutableStateOf(setOf("Todos")) }
            CatalogRow {
                listOf("Todos", "Nivel", "Orden").forEach { text ->
                    HbChip(
                        text = text,
                        onClick = { selected = if (text in selected) selected - text else selected + text },
                        selected = text in selected,
                        dropdown = text != "Todos",
                    )
                }
            }
        }
        CatalogVariant("Por defecto · seleccionado · deshabilitado · con icono") {
            CatalogRow {
                HbChip("Nivel", onClick = {})
                HbChip("Nivel", onClick = {}, selected = true)
                HbChip("Nivel", onClick = {}, enabled = false)
                HbChip("Nivel", onClick = {}, selected = true, enabled = false)
                HbChip("Cerca", onClick = {}, leadingIcon = painterResource(HbIcons.LocationOnFill))
                HbChip("Orden", onClick = {}, dropdown = true, leadingIcon = painterResource(HbIcons.SwapVert))
            }
        }
    }

    CatalogComponent("Segmented Control") {
        HbSegmentedType.entries.forEach { type ->
            listOf(
                listOf("KG", "HP"),
                listOf("Resumen", "Hits", "Progreso"),
                listOf("Global", "España", "Amigos", "Logros"),
            ).forEach { items ->
                CatalogVariant("${type.name} · ${items.size} opciones") {
                    var index by remember { mutableIntStateOf(0) }
                    HbSegmentedControl(items, index, onSelect = { index = it }, Modifier.fillMaxWidth(), type = type)
                }
            }
        }
    }
}

/** Tags and badges: Tag y Badge (ds-actions.md). */
@Composable
internal fun CatalogTagsAndBadges() {
    CatalogComponent("Tag") {
        CatalogVariant("Los 8 tipos") {
            CatalogRow { HbTagType.entries.forEach { HbTag(it.name, type = it) } }
        }
        CatalogVariant("Con icono") {
            CatalogRow {
                HbTag("Élite", type = HbTagType.Inverse, icon = painterResource(HbIcons.MilitaryTechFill))
                HbTag("En ranking", type = HbTagType.Success, icon = painterResource(HbIcons.Check))
                HbTag("Revisa el peso", type = HbTagType.Warning, icon = painterResource(HbIcons.WarningFill))
                HbTag("Error", type = HbTagType.Error, icon = painterResource(HbIcons.Error))
                HbTag("Nuevo", type = HbTagType.Brand, icon = painterResource(HbIcons.StarFill))
            }
        }
    }

    CatalogComponent("Badge") {
        HbBadgeColor.entries.forEach { color ->
            CatalogVariant("${color.name} · punto · 1 · 12 · 99+") {
                CatalogRow {
                    HbBadge(HbBadgeValue.Dot, color = color)
                    HbBadge(HbBadgeValue.Count(1), color = color)
                    HbBadge(HbBadgeValue.Count(12), color = color)
                    HbBadge(HbBadgeValue.Count(120), color = color)
                }
            }
        }
    }
}
