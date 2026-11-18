// Herramienta de desarrollo (A25): rótulos y datos de ejemplo, no textos de usuario.
@file:Suppress("HardCodedStringLiteral")

package com.hitbosss.presentation.designsystem.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.hitbosss.presentation.designsystem.components.HbAvatar
import com.hitbosss.presentation.designsystem.components.HbAvatarRing
import com.hitbosss.presentation.designsystem.components.HbAvatarSize
import com.hitbosss.presentation.designsystem.components.HbBadge
import com.hitbosss.presentation.designsystem.components.HbBadgeValue
import com.hitbosss.presentation.designsystem.components.HbDivider
import com.hitbosss.presentation.designsystem.components.HbDividerOrientation
import com.hitbosss.presentation.designsystem.components.HbImagePlaceholder
import com.hitbosss.presentation.designsystem.components.HbListItem
import com.hitbosss.presentation.designsystem.components.HbListItemType
import com.hitbosss.presentation.designsystem.components.HbSectionHeader
import com.hitbosss.presentation.designsystem.components.HbSectionHeaderType
import com.hitbosss.presentation.designsystem.components.HbSwitch
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Lists (ds-content.md): Avatar, List Item, Section Header, Divider y el hueco de imagen. */
@Composable
internal fun CatalogLists() {
    val photo = catalogPhotoUrl()
    val gap = HbTheme.colors.bgCanvas

    CatalogComponent("Avatar") {
        CatalogVariant("XL, L, M, S · sin foto (iniciales) · con foto (toca: ripple y foco)") {
            CatalogRow {
                HbAvatarSize.entries.forEach { HbAvatar("marcos_vidal", null, it, ringGapColor = gap) }
            }
            CatalogRow {
                HbAvatarSize.entries.forEach {
                    HbAvatar("laser", photo, it, ringGapColor = gap, onClick = {})
                }
            }
        }
        CatalogVariant("Anillos: None, Gold, Silver, Bronze, Brand, Neutral") {
            CatalogRow {
                HbAvatarRing.entries.forEach { HbAvatar("iker_sola", null, HbAvatarSize.L, ring = it, ringGapColor = gap) }
            }
            CatalogRow {
                HbAvatarRing.entries.forEach { HbAvatar("iker_sola", photo, HbAvatarSize.M, ring = it, ringGapColor = gap) }
            }
        }
        CatalogVariant("Foto que falla (quedan las iniciales) · nombres raros") {
            CatalogRow {
                HbAvatar("energym fit", CATALOG_BROKEN_PHOTO, HbAvatarSize.L, ringGapColor = gap)
                HbAvatar("andrew-jhonson1903", null, HbAvatarSize.L, ringGapColor = gap)
                HbAvatar("_", null, HbAvatarSize.L, ringGapColor = gap)
            }
        }
    }

    CatalogComponent("List Item") {
        CatalogVariant("Ajustes: icono, nota, valor, Switch, Badge, Destructive", padded = false) {
            Column {
                HbListItem("Editar perfil", onClick = {}, icon = painterResource(HbIcons.PersonFill),
                    note = "Foto, usuario, redes y datos personales")
                HbListItem("Sistema de medida", onClick = {}, icon = painterResource(HbIcons.WeightFill),
                    value = "Métrico")
                HbListItem("Idioma", onClick = {}, icon = painterResource(HbIcons.Language), value = "Español")
                var privateProfile by remember { mutableStateOf(false) }
                HbListItem("Perfil privado", onClick = { privateProfile = !privateProfile }, icon = painterResource(HbIcons.LockFill),
                    trailing = { HbSwitch(privateProfile, onCheckedChange = null) }, showChevron = false)
                HbListItem("Hits pendientes", onClick = {}, icon = painterResource(HbIcons.ScheduleFill),
                    trailing = { HbBadge(HbBadgeValue.Count(2)) })
                HbListItem("Cerrar sesión", onClick = {}, icon = painterResource(HbIcons.Logout), showChevron = false)
                HbListItem("Eliminar cuenta", onClick = {}, type = HbListItemType.Destructive,
                    icon = painterResource(HbIcons.DeleteFill), showChevron = false, showDivider = false)
            }
        }
        CatalogVariant("Informativa (sin toque) · sin icono", padded = false) {
            HbListItem("Versión", onClick = null, value = "4.0.0", showChevron = false)
            HbListItem("Privacidad y seguridad", onClick = {}, showDivider = false)
        }
    }

    CatalogComponent("Section Header") {
        HbSectionHeaderType.entries.forEach { type ->
            CatalogVariant("${type.name} · sin y con meta", padded = type != HbSectionHeaderType.Band) {
                HbSectionHeader("Cuenta", type = type)
                HbSectionHeader("Élite", type = type, meta = "140–169 kg")
                HbSectionHeader("Intermedio y principiante de categoría", type = type, meta = "100–139 kg")
            }
        }
    }

    CatalogComponent("Divider") {
        CatalogVariant("Horizontal · vertical") {
            HbDivider()
            Row(
                Modifier.height(HbSpacing.xl2),
                horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HbText("KG", HbTheme.type.labelM)
                HbDivider(Modifier.height(HbSpacing.md), orientation = HbDividerOrientation.Vertical)
                HbText("HP", HbTheme.type.labelM)
            }
        }
    }

    CatalogComponent("Hueco de imagen") {
        CatalogVariant("Placeholder del DS (sin foto de contenido)") {
            CatalogRow {
                HbImagePlaceholder(Modifier.size(PLACEHOLDER_WIDE, PLACEHOLDER_HEIGHT).clip(RoundedCornerShape(HbRadius.sm)))
                HbImagePlaceholder(Modifier.size(PLACEHOLDER_HEIGHT).clip(RoundedCornerShape(HbRadius.xs)))
            }
        }
    }
}

/** Tamaños de muestra del hueco de imagen (el de la foto del Event Card y uno cuadrado). */
private val PLACEHOLDER_WIDE = 240.dp
private val PLACEHOLDER_HEIGHT = 96.dp
