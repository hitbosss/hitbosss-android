package com.hitbosss.presentation.feature.blocking

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import com.hitbosss.presentation.designsystem.components.HbEmptyAction
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.icons.HbBrand
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * «Pantalla / Bloqueo» del Figma (login.md LOG-10.1 actualización obligatoria, LOG-10.2 mantenimiento): sin X ni atrás,
 * «Contenido» bajo la barra de estado con 16 a los lados y 48 abajo, isotipo de 64 y, a 24, el bloque del Empty State
 * `Type=Invitado` sin emblema ni botón secundario (título, mensaje y Button Primary), centrados. Fondo opaco que se queda
 * con los toques: no llegan a lo de debajo. Con desplazamiento si no cabe (letra grande, horizontal). No es pieza del DS
 * de Android (ds-navigation-feedback.md «Figma del 2026-11-28»): se monta con las suyas.
 */
@Composable
internal fun BlockingScreen(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HbSystemBars(keepOnTop = true)
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(HbTheme.colors.bgCanvas)
            .consumeAllPointers()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(start = HbSpacing.md, end = HbSpacing.md, bottom = HbSpacing.xl4),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(HbBrand.Isotipo),
                contentDescription = null,
                modifier = Modifier.size(ISOTYPE_SIZE),
            )
            Spacer(Modifier.height(HbSpacing.xl))
            HbEmptyState(
                type = HbEmptyStateType.Guest,
                title = title,
                message = message,
                modifier = Modifier.fillMaxWidth(),
                primaryAction = HbEmptyAction(actionLabel, onAction),
                showEmblem = false,
            )
        }
    }
}

/** Isotipo de «Pantalla / Bloqueo» (Marca / Isotipo a 64). */
private val ISOTYPE_SIZE = HbSpacing.xl5

/** Todos los toques se quedan aquí (antes que los hijos los vean, sin consumirlos: el botón sigue funcionando). */
private fun Modifier.consumeAllPointers(): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        do {
            val event = awaitPointerEvent(PointerEventPass.Final)
            event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
    }
}
