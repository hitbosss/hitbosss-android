package com.hitbosss.presentation.feature.forceupdate

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbEmptyAction
import com.hitbosss.presentation.designsystem.components.HbEmptyState
import com.hitbosss.presentation.designsystem.components.HbEmptyStateType
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Actualización obligatoria: el botón abre la ficha de la app en Google Play. */
@Composable
fun ForceUpdateRoute() {
    val context = LocalContext.current
    ForceUpdateScreen(onUpdate = context::openStoreListing)
}

/**
 * Pantalla bloqueante de actualización obligatoria (login.md «Actualización obligatoria / versión mínima»): el Figma
 * no la exporta, así que va con el DS (B6): Empty State de sistema con emblema neutro (`info`), los textos de la 3.x y
 * un solo botón, centrado en la pantalla y con desplazamiento si no cabe (letra grande, horizontal). Sin salida: atrás
 * cierra la app.
 */
@Composable
fun ForceUpdateScreen(onUpdate: () -> Unit, modifier: Modifier = Modifier) {
    HbSystemBars()
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(HbTheme.colors.bgCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HbEmptyState(
                type = HbEmptyStateType.Permission,
                title = stringResource(R.string.launch_update_title),
                message = stringResource(R.string.launch_update_message),
                modifier = Modifier.fillMaxWidth(),
                systemIcon = painterResource(HbIcons.InfoFill),
                primaryAction = HbEmptyAction(stringResource(R.string.launch_update_action), onUpdate),
            )
        }
    }
}

/** Ficha de la app en Google Play (`market://`); sin la tienda instalada, la web de Play; sin nada, no hace nada. */
internal fun Context.openStoreListing() {
    val market = Intent(Intent.ACTION_VIEW, "market://details?id=$packageName".toUri())
    try {
        startActivity(market)
    } catch (_: ActivityNotFoundException) {
        val web = Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$packageName".toUri())
        runCatching { startActivity(web) }
    }
}

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ForceUpdateScreenPreview() {
    HbTheme { ForceUpdateScreen(onUpdate = {}) }
}
