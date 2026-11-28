// Herramienta de desarrollo (A25): rótulos y datos de ejemplo, no textos de usuario.
@file:Suppress("HardCodedStringLiteral")

package com.hitbosss.presentation.designsystem.catalog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.hitbosss.presentation.designsystem.components.HbBadgeValue
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonSize
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbFab
import com.hitbosss.presentation.designsystem.components.HbFabSize
import com.hitbosss.presentation.designsystem.components.HbFabType
import com.hitbosss.presentation.designsystem.components.HbIconButton
import com.hitbosss.presentation.designsystem.components.HbRecordButton
import com.hitbosss.presentation.designsystem.components.HbRecordState
import com.hitbosss.presentation.designsystem.components.HbSocialButton
import com.hitbosss.presentation.designsystem.components.HbSocialNetwork
import com.hitbosss.presentation.designsystem.components.HbSocialNetworkButton
import com.hitbosss.presentation.designsystem.components.HbSocialNetworkColor
import com.hitbosss.presentation.designsystem.components.HbSocialNetworkSize
import com.hitbosss.presentation.designsystem.components.HbSocialProvider
import com.hitbosss.presentation.designsystem.components.HbSocialStyle
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.DarkHbColors
import com.hitbosss.presentation.designsystem.theme.LightHbColors

/** Buttons: Button, Icon Button, FAB, Botón grabar, Botón social y Botón red social (ds-actions.md, LIBRARY 2.06). */
@Composable
internal fun CatalogButtons() {
    CatalogComponent("Button") {
        HbButtonType.entries.forEach { type ->
            CatalogVariant("${type.name} · L, M, S · deshabilitado · cargando") {
                CatalogRow {
                    HbButtonSize.entries.forEach { size -> HbButton("Button", onClick = {}, type = type, size = size) }
                    HbButton("Button", onClick = {}, type = type, size = HbButtonSize.M, enabled = false)
                    HbButton("Button", onClick = {}, type = type, size = HbButtonSize.M, loading = true)
                }
            }
        }
        CatalogVariant("Con icono inicial y final") {
            CatalogRow {
                HbButton("Filtrar", onClick = {}, type = HbButtonType.Tertiary, size = HbButtonSize.M,
                    leadingIcon = painterResource(HbIcons.SwapVert))
                HbButton("Ver todos", onClick = {}, type = HbButtonType.Link, size = HbButtonSize.M,
                    trailingIcon = painterResource(HbIcons.ChevronForward))
            }
            HbButton("Grabar Hit", onClick = {}, modifier = Modifier.fillMaxWidth(),
                trailingIcon = painterResource(HbIcons.ArrowForward))
        }
        CatalogVariant("Cargando: toca para alternar (el foco se mantiene)") {
            var loading by remember { mutableStateOf(false) }
            HbButton("Publicar", onClick = { loading = !loading }, modifier = Modifier.fillMaxWidth(), loading = loading)
        }
    }

    CatalogComponent("Icon Button") {
        HbButtonType.entries.filter { it != HbButtonType.Link }.forEach { type ->
            CatalogVariant("${type.name} · L, M, S · deshabilitado") {
                CatalogRow {
                    HbButtonSize.entries.forEach { size ->
                        HbIconButton(painterResource(HbIcons.Add), "Añadir", onClick = {}, type = type, size = size)
                    }
                    HbIconButton(painterResource(HbIcons.Add), "Añadir", onClick = {}, type = type, enabled = false)
                }
            }
        }
        CatalogVariant("Badge: punto, cifra, «99+», inverso") {
            CatalogRow {
                HbIconButton(painterResource(HbIcons.NotificationsFill), "Notificaciones", onClick = {},
                    badge = HbBadgeValue.Dot)
                HbIconButton(painterResource(HbIcons.NotificationsFill), "Notificaciones, 3 sin leer", onClick = {},
                    badge = HbBadgeValue.Count(3))
                HbIconButton(painterResource(HbIcons.NotificationsFill), "Notificaciones, 120 sin leer", onClick = {},
                    badge = HbBadgeValue.Count(120))
                HbIconButton(painterResource(HbIcons.List), "Filtros, 2 activos", onClick = {}, size = HbButtonSize.S,
                    type = HbButtonType.Tertiary, badge = HbBadgeValue.Count(2))
            }
        }
    }

    CatalogComponent("FAB") {
        HbFabType.entries.forEach { type ->
            CatalogVariant("${type.name} · L, M, S") {
                CatalogRow { HbFabSize.entries.forEach { size -> HbFab(onClick = {}, type = type, size = size) } }
            }
        }
    }

    CatalogComponent("Botón grabar") {
        CatalogVariant("Empezar · Levantamiento · Terminar") {
            CatalogRow { HbRecordState.entries.forEach { HbRecordButton(it, onClick = {}, onCamera = false) } }
        }
        CatalogVariant("Sobre la cámara (toca para avanzar de paso)") {
            CatalogSurface(DarkHbColors.bgCanvas, Modifier.fillMaxWidth()) {
                var state by remember { mutableStateOf(HbRecordState.Start) }
                HbRecordButton(state, onClick = {
                    state = HbRecordState.entries[(state.ordinal + 1) % HbRecordState.entries.size]
                })
            }
        }
    }

    CatalogComponent("Botón social") {
        CatalogVariant("Google · el del tema") {
            HbSocialButton(HbSocialProvider.Google, onClick = {}, modifier = Modifier.fillMaxWidth())
            HbSocialButton(HbSocialProvider.Google, onClick = {}, modifier = Modifier.fillMaxWidth(), enabled = false)
        }
        CatalogVariant("Claro sobre fondo claro · Oscuro sobre fondo oscuro") {
            CatalogSurface(LightHbColors.bgCanvas, Modifier.fillMaxWidth()) {
                HbSocialButton(HbSocialProvider.Google, onClick = {}, modifier = Modifier.fillMaxWidth(),
                    style = HbSocialStyle.Light)
            }
            CatalogSurface(DarkHbColors.bgCanvas, Modifier.fillMaxWidth()) {
                HbSocialButton(HbSocialProvider.Google, onClick = {}, modifier = Modifier.fillMaxWidth(),
                    style = HbSocialStyle.Dark)
            }
        }
    }

    CatalogComponent("Botón red social") {
        CatalogVariant("Blanco (cabecera de Perfil) · S, M, L") {
            CatalogSurface(DarkHbColors.bgCanvas, Modifier.fillMaxWidth()) {
                CatalogRow {
                    HbSocialNetworkSize.entries.forEach { size ->
                        HbSocialNetworkButton(HbSocialNetwork.Instagram, "Instagram", onClick = {}, size = size,
                            color = HbSocialNetworkColor.White)
                    }
                }
            }
        }
        CatalogVariant("Según tema (hojas) · S, M, L") {
            CatalogRow {
                HbSocialNetworkSize.entries.forEach { size ->
                    HbSocialNetworkButton(HbSocialNetwork.Instagram, "Instagram", onClick = {}, size = size)
                }
            }
        }
        CatalogVariant("Red · 10 opciones (M, Según tema)") {
            CatalogRow {
                HbSocialNetwork.entries.forEach { network ->
                    HbSocialNetworkButton(network, network.name, onClick = {})
                }
            }
        }
    }
}
