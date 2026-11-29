// Herramienta de desarrollo (A25): rótulos y datos de ejemplo, no textos de usuario.
@file:Suppress("HardCodedStringLiteral")

package com.hitbosss.presentation.designsystem.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import com.hitbosss.presentation.designsystem.components.HbAlert
import com.hitbosss.presentation.designsystem.components.HbAlertType
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbEmptyAction
import com.hitbosss.presentation.designsystem.components.HbEmptyGhost
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateDefaults
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbFloatingMenu
import com.hitbosss.presentation.designsystem.components.HbFloatingMenuCard
import com.hitbosss.presentation.designsystem.components.HbFloatingMenuItem
import com.hitbosss.presentation.designsystem.components.HbGhostContent
import com.hitbosss.presentation.designsystem.components.HbListItemType
import com.hitbosss.presentation.designsystem.components.HbProgressBar
import com.hitbosss.presentation.designsystem.components.HbSkeleton
import com.hitbosss.presentation.designsystem.components.HbSkeletonBlock
import com.hitbosss.presentation.designsystem.components.HbSkeletonType
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbSpinnerSize
import com.hitbosss.presentation.designsystem.components.HbSpinnerTone
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.hbShimmer
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlinx.coroutines.launch

/**
 * Feedback (ds-navigation-feedback.md): Alert, Toast, Dialog, Empty State, Fantasma, Skeleton, Spinner, Progress Bar y
 * Menú · Hit (C10).
 */
@Composable
internal fun CatalogFeedback() {
    CatalogComponent("Alert") {
        CatalogVariant("Los 4 tipos · con mensaje · con aspa") {
            HbAlert(HbAlertType.Success, "Hit verificado", message = "Tu levantamiento ya cuenta en el ranking global.")
            HbAlert(HbAlertType.Warning, "Revisa el peso", onClose = {})
            HbAlert(
                HbAlertType.Error,
                "No se ha podido cargar el ranking",
                message = "Revisa tu conexión e inténtalo de nuevo. Si el problema sigue, vuelve a abrir la app más tarde.",
                onClose = {},
            )
            HbAlert(HbAlertType.Info, "IMC bajo")
        }
    }

    CatalogComponent("Toast") {
        val toasts = LocalCatalogToasts.current
        val scope = rememberCoroutineScope()
        CatalogVariant("Abajo, de uno en uno: 4 s sin acción y 8 s con acción (B31)") {
            CatalogRow {
                HbButton("Success", type = HbButtonType.Tertiary, onClick = {
                    scope.launch { toasts.showHbToast(HbToastType.Success, "Registro actualizado") }
                })
                HbButton("Error con acción", type = HbButtonType.Tertiary, onClick = {
                    scope.launch {
                        toasts.showHbToast(HbToastType.Error, "No se ha podido subir el vídeo", actionLabel = "Reintentar")
                    }
                })
                HbButton("Info con icono", type = HbButtonType.Tertiary, onClick = {
                    scope.launch {
                        toasts.showHbToast(HbToastType.Info, "Sin conexión. Guardaremos tus cambios", icon = HbIcons.WifiOff)
                    }
                })
                HbButton("Texto largo", type = HbButtonType.Tertiary, onClick = {
                    scope.launch {
                        toasts.showHbToast(
                            HbToastType.Error,
                            "No se ha podido eliminar la cuenta. Inténtalo más tarde o escríbenos desde Soporte y ayuda",
                        )
                    }
                })
            }
        }
    }

    CatalogComponent("Dialog") {
        var dialog by remember { mutableStateOf<CatalogDialog?>(null) }
        CatalogVariant("Otra ventana: atrás cierra; tocar el velo cierra salvo en Destructive") {
            HbButton("Abrir Default", onClick = { dialog = CatalogDialog.Default },
                modifier = Modifier.fillMaxWidth().testTag(CatalogTags.OPEN_DIALOG), type = HbButtonType.Secondary)
            HbButton("Abrir Destructive", onClick = { dialog = CatalogDialog.Destructive },
                modifier = Modifier.fillMaxWidth().testTag(CatalogTags.OPEN_DIALOG_DESTRUCTIVE), type = HbButtonType.Secondary)
            HbButton("Abrir con un botón", onClick = { dialog = CatalogDialog.Single },
                modifier = Modifier.fillMaxWidth().testTag(CatalogTags.OPEN_DIALOG_SINGLE), type = HbButtonType.Secondary)
        }
        val close = { dialog = null }
        when (dialog) {
            CatalogDialog.Default -> HbDialog(
                type = HbDialogType.Default,
                title = "¿Quieres cerrar sesión?",
                message = "Si mantienes tu sesión iniciada, podrás consultar el ranking más rápido.",
                confirmText = "Cerrar sesión",
                onConfirm = close,
                onDismissRequest = close,
            )
            CatalogDialog.Destructive -> HbDialog(
                type = HbDialogType.Destructive,
                title = "¿De verdad quieres eliminar tu cuenta?",
                message = "Se borrarán tu perfil, tus Hits y tu posición en el ranking. Esta acción no se puede deshacer.",
                confirmText = "Eliminar",
                onConfirm = close,
                onDismissRequest = close,
            )
            CatalogDialog.Single -> HbDialog(
                type = HbDialogType.Default,
                title = "Hit enviado",
                message = "Lo revisaremos y te avisaremos cuando esté en el ranking.",
                confirmText = "Entendido",
                onConfirm = close,
                onDismissRequest = close,
                dismissText = null,
            )
            null -> Unit
        }
    }

    CatalogComponent("Empty State") {
        val retry = HbEmptyAction("Reintentar") {}
        CatalogVariant("Vacío", padded = false) {
            HbEmptyState(HbEmptyStateType.Empty, "Todavía no hay Hits", "Cuando subas tu primer Hit aparecerá aquí.",
                modifier = Modifier.fillMaxWidth())
        }
        CatalogVariant("Primero", padded = false) {
            HbEmptyState(
                HbEmptyStateType.First,
                "Sé el primero",
                "Nadie ha subido un Hit en este ejercicio. Graba el tuyo y abre el ranking.",
                primaryAction = HbEmptyAction("Grabar Hit") {},
                modifier = Modifier.fillMaxWidth(),
            )
        }
        CatalogVariant("Sin resultados", padded = false) {
            HbEmptyState(HbEmptyStateType.NoResults, "Sin resultados",
                "Ningún Hit coincide con estos filtros. Prueba a quitar alguno.", modifier = Modifier.fillMaxWidth())
        }
        CatalogVariant("Error (atajo del DS)", padded = false) {
            HbEmptyStateDefaults.Error("No hemos podido cargar el ranking. Inténtalo de nuevo en unos segundos.", onRetry = {},
                modifier = Modifier.fillMaxWidth())
        }
        CatalogVariant("Sin conexión (atajo del DS)", padded = false) {
            HbEmptyStateDefaults.Offline(onRetry = {}, modifier = Modifier.fillMaxWidth())
        }
        CatalogVariant("Permiso", padded = false) {
            HbEmptyState(
                HbEmptyStateType.Permission,
                "Necesitamos tu cámara",
                "Para grabar un Hit, HitBosss necesita acceso a la cámara. Puedes cambiarlo en Ajustes.",
                systemIcon = painterResource(HbIcons.VideocamOffFill),
                primaryAction = HbEmptyAction("Dar permiso") {},
                secondaryAction = HbEmptyAction("Ahora no") {},
                modifier = Modifier.fillMaxWidth(),
            )
        }
        CatalogVariant("Invitado", padded = false) {
            HbEmptyState(
                HbEmptyStateType.Guest,
                "Crea tu cuenta",
                "Con una cuenta subes Hits, entras en el ranking y sigues tu progreso.",
                primaryAction = HbEmptyAction("Crear cuenta") {},
                secondaryAction = HbEmptyAction("Iniciar sesión") {},
                modifier = Modifier.fillMaxWidth(),
            )
        }
        CatalogVariant("Error con el texto de la pantalla", padded = false) {
            HbEmptyState(HbEmptyStateType.Error, "No se ha podido cargar", "Inténtalo de nuevo en unos segundos.",
                primaryAction = retry, modifier = Modifier.fillMaxWidth())
        }
    }

    CatalogComponent("Empty State · Fantasma") {
        HbGhostContent.entries.forEach { content ->
            CatalogVariant(content.name) { HbEmptyGhost(content) }
        }
        CatalogVariant("Filas con la lupa de Sin resultados") { HbEmptyGhost(HbGhostContent.Rows, showSearchBadge = true) }
    }

    CatalogComponent("Skeleton") {
        HbSkeletonType.entries.forEach { type ->
            CatalogVariant(type.name, padded = type != HbSkeletonType.Hero) { HbSkeleton(type) }
        }
        CatalogVariant("Bloques sueltos con un solo brillo") {
            Row(
                Modifier.hbShimmer(),
                horizontalArrangement = Arrangement.spacedBy(HbSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HbSkeletonBlock(HbSpacing.xl4, HbSpacing.xl4)
                HbSkeletonBlock(BLOCK_WIDTH, HbSpacing.sm)
            }
        }
    }

    CatalogComponent("Spinner") {
        CatalogVariant("Brand y Neutral · S, M, L") {
            listOf(HbSpinnerTone.Brand, HbSpinnerTone.Neutral).forEach { tone ->
                CatalogRow { HbSpinnerSize.entries.forEach { HbSpinner(tone = tone, size = it) } }
            }
        }
        CatalogVariant("Inverse sobre color") {
            CatalogSurface(HbTheme.colors.bgBrand) {
                CatalogRow { HbSpinnerSize.entries.forEach { HbSpinner(tone = HbSpinnerTone.Inverse, size = it) } }
            }
        }
    }

    CatalogComponent("Progress Bar") {
        CatalogVariant("0 %, 25 %, 60 % y 100 %") {
            listOf(0f, 0.25f, 0.6f, 1f).forEach { value -> HbProgressBar(progress = { value }) }
        }
        CatalogVariant("Toca para avanzar (anima 200 ms)") {
            var progress by remember { mutableFloatStateOf(0.1f) }
            HbProgressBar(progress = { progress })
            HbButton("Avanzar", onClick = { progress = if (progress >= 1f) 0f else (progress + 0.3f).coerceAtMost(1f) },
                type = HbButtonType.Tertiary)
        }
    }

    CatalogComponent("Menú · Hit") {
        CatalogVariant("Perfil y Ver Hit · Archivados (Eliminar en rojo)") {
            CatalogMenuCard(archived = false)
            CatalogMenuCard(archived = true)
        }
        var anchor by remember { mutableStateOf<IntRect?>(null) }
        var open by remember { mutableStateOf(false) }
        CatalogVariant("Otra ventana anclada al botón (36 por debajo de su borde superior): tocar fuera o atrás cierra") {
            HbButton("Abrir menú", onClick = { open = true }, type = HbButtonType.Secondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { anchor = it.boundsInWindow().roundToIntRect() }
                    .testTag(CatalogTags.OPEN_FLOATING_MENU))
        }
        if (open) {
            HbFloatingMenu(anchor = anchor, onDismissRequest = { open = false }) { CatalogMenuItems(archived = false) { open = false } }
        }
    }
}

@Composable
private fun CatalogMenuCard(archived: Boolean) {
    HbFloatingMenuCard { CatalogMenuItems(archived) {} }
}

@Composable
private fun CatalogMenuItems(archived: Boolean, onClick: () -> Unit) {
    if (archived) {
        HbFloatingMenuItem("Mostrar en el perfil", painterResource(HbIcons.UnarchiveFill), onClick)
    } else {
        HbFloatingMenuItem("Editar inicio", painterResource(HbIcons.EditFill), onClick)
        HbFloatingMenuItem("Archivar", painterResource(HbIcons.ArchiveFill), onClick)
    }
    HbFloatingMenuItem("Eliminar", painterResource(HbIcons.DeleteFill), onClick, type = HbListItemType.Destructive)
}

private enum class CatalogDialog { Default, Destructive, Single }

/** Ancho de la línea de texto de muestra del Skeleton. */
private val BLOCK_WIDTH = 160.dp
