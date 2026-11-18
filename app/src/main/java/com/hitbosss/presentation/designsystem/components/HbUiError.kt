package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.hitbosss.R
import com.hitbosss.core.network.UiError
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme

/*
 * Cómo se pinta un [UiError] con el DS según dónde ocurra (01-architecture §4, A22, B6). No es un componente del Figma:
 * junta Empty State, Toast y Alert con sus textos de sistema.
 * - No se pudo cargar y la pantalla no tiene nada que enseñar → [HbErrorState] (Empty State en toda su zona).
 * - Falla algo con la pantalla ya cargada (un refresco, guardar, enviar) → [HbErrorToasts] (Toast Error con
 *   «Reintentar»): RNK-01.5 «con datos guardados», LOG-02.B, Metricas/Fisico/Flujo 01.
 * - El aviso tiene que quedarse en la pantalla → [HbErrorAlert] (Alert Error en línea).
 * «Sin conexión» o «Algo ha fallado» lo decide el propio error ([UiError.offline]: sin respuesta del API).
 */

/**
 * Estado de error a pantalla completa: Empty State «Sin conexión» o «Algo ha fallado» con «Reintentar», centrado en
 * toda la zona que le den (la de la pantalla, bajo su Header si lo tiene; LOG-01.A lo centra en la pantalla entera), con
 * el margen de 16 a los lados y desplazamiento si no cabe (pantalla baja, letra grande). No pinta fondo ni aplica
 * insets: eso es de la pantalla.
 *
 * @param error el que pasó; con [UiError.offline], «Sin conexión», si no, «Algo ha fallado».
 * @param onRetry «Reintentar» (siempre: la ficha pide acción en los dos casos).
 * @param message el texto de la pantalla, si el Figma le da uno propio (RNK-01.5, RNK-01.6, LOG-01.A). `null`: en Sin
 *   conexión, el del DS («Revisa tu conexión a internet. Te mostraremos los datos en cuanto vuelvas.»); en Algo ha
 *   fallado, el del error ([UiError.message]).
 */
@Composable
fun HbErrorState(
    error: UiError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = HbSpacing.md),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // El Empty State toma el ancho de su contenido: a todo el ancho, para que el texto parta como en el Figma.
            if (error.offline) {
                HbEmptyStateDefaults.Offline(onRetry, Modifier.fillMaxWidth(), message)
            } else {
                HbEmptyStateDefaults.Error(message ?: error.message, onRetry, Modifier.fillMaxWidth())
            }
        }
    }
}

/**
 * Toast de error en la cola global ([LocalHbToastHostState]); se pide desde la `Route` con
 * `val errors = rememberHbErrorToasts()` y `errors.show(error, onRetry = …)` (en un `launch`: espera a que se vaya).
 * Tipo Error con su icono; sin conexión, el texto del Figma «Sin conexión. Revisa tu red e inténtalo de nuevo»
 * (LOG-02.B). Con [show]`(onRetry)`, acción «Reintentar» (8 s); sin ella, 4 s.
 */
@Stable
class HbErrorToasts internal constructor(
    private val hostState: SnackbarHostState,
    private val offlineMessage: String,
    private val retryLabel: String,
) {
    /**
     * Enseña [error] y espera a que se vaya. Si se toca «Reintentar», llama a [onRetry].
     *
     * @param message el texto de la pantalla para los errores que no son de conexión («No se ha podido guardar el peso»,
     *   Metricas/Fisico/Flujo 01); `null` = el del error. Sin conexión siempre lleva el del Figma.
     */
    suspend fun show(error: UiError, onRetry: (() -> Unit)? = null, message: String? = null) {
        val result = hostState.showHbToast(
            type = HbToastType.Error,
            message = if (error.offline) offlineMessage else message ?: error.message,
            actionLabel = retryLabel.takeIf { onRetry != null },
        )
        if (result == SnackbarResult.ActionPerformed) onRetry?.invoke()
    }
}

/** [HbErrorToasts] sobre la cola de Toast del shell (o la que se pase). */
@Composable
fun rememberHbErrorToasts(hostState: SnackbarHostState = LocalHbToastHostState.current): HbErrorToasts {
    val offlineMessage = stringResource(R.string.err_offline_toast)
    val retryLabel = stringResource(R.string.ds_empty_retry)
    return remember(hostState, offlineMessage, retryLabel) { HbErrorToasts(hostState, offlineMessage, retryLabel) }
}

/** Aviso de error en línea: Alert Error con el título y el texto del error. */
@Composable
fun HbErrorAlert(error: UiError, modifier: Modifier = Modifier, onClose: (() -> Unit)? = null) {
    HbAlert(type = HbAlertType.Error, title = error.title, modifier = modifier, message = error.message, onClose = onClose)
}

@Preview(name = "Claro", widthDp = 390, heightDp = 844)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbErrorStatePreview() {
    HbTheme {
        Column(Modifier.background(HbTheme.colors.bgCanvas)) {
            val offline = UiError(
                title = stringResource(R.string.err_title_offline),
                message = stringResource(R.string.err_network),
                offline = true,
            )
            HbErrorAlert(offline, Modifier.padding(HbSpacing.md))
            HbErrorState(offline, onRetry = {})
        }
    }
}
