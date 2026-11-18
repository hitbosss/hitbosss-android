package com.hitbosss.presentation.feature.whatsnew

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import com.hitbosss.R
import com.hitbosss.domain.model.WhatsNew
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Novedades sobre el Ranking ([entry], la entrada de la raíz de la pestaña): sale cuando el Ranking está en primer plano
 * (`RESUMED`: ya sin el splash ni su fundido, sin otra pantalla encima y sin un diálogo del sistema delante, como el
 * permiso de notificaciones del primer arranque). Si el usuario sale del Ranking sin cerrarla (un enlace, la sesión
 * caducada), no cuenta como vista: vuelve a salir la próxima vez que esté en el Ranking.
 */
@Composable
fun WhatsNewRoute(entry: LifecycleOwner, viewModel: WhatsNewViewModel = hiltViewModel()) {
    val whatsNew by viewModel.state.collectAsStateWithLifecycle()
    val lifecycle by entry.lifecycle.currentStateAsState()
    val shown = whatsNew ?: return
    if (lifecycle.isAtLeast(Lifecycle.State.RESUMED)) WhatsNewDialog(shown, onDismiss = viewModel::onDismiss)
}

/**
 * LOG-09.1 (Login/Flujo 09, x520 y264): DS `Dialog` Default con el título y el mensaje de la novedad y un solo botón,
 * «Aceptar», a todo el ancho. «Aceptar», atrás y tocar fuera la cierran ([onDismiss]).
 */
@Composable
fun WhatsNewDialog(whatsNew: WhatsNew, onDismiss: () -> Unit) {
    HbDialog(
        type = HbDialogType.Default,
        title = stringResource(whatsNew.title),
        message = stringResource(whatsNew.message),
        confirmText = stringResource(R.string.common_accept),
        onConfirm = onDismiss,
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(WhatsNewTags.DIALOG),
        dismissText = null,
    )
}

/** El texto de cada novedad (va en la app, por versión). */
private val WhatsNew.title: Int
    @StringRes get() = when (this) {
        WhatsNew.Progress -> R.string.whatsnew_progress_title
    }

private val WhatsNew.message: Int
    @StringRes get() = when (this) {
        WhatsNew.Progress -> R.string.whatsnew_progress_message
    }

internal object WhatsNewTags {
    const val DIALOG = "whatsnew_dialog"
}

@Preview(name = "Claro", widthDp = 390, heightDp = 844)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun WhatsNewDialogPreview() {
    HbTheme { WhatsNewDialog(WhatsNew.Progress, onDismiss = {}) }
}
