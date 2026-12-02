package com.hitbosss.presentation.feature.forceupdate

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.blocking.BlockingScreen
import com.hitbosss.presentation.navigation.Routes
import com.hitbosss.presentation.navigation.SessionArea
import com.hitbosss.presentation.navigation.sessionArea

/** Actualización obligatoria: el botón abre la ficha de la app en Google Play. */
@Composable
fun ForceUpdateRoute() {
    val context = LocalContext.current
    ForceUpdateScreen(onUpdate = context::openStoreListing)
}

/**
 * Actualización obligatoria (login.md LOG-10.1): «Pantalla / Bloqueo» ([BlockingScreen]) con «Aviso · Actualización»
 * («Actualiza HitBosss», el mensaje y «Actualizar», que abre la tienda). Sin salida: atrás cierra la app (es el único
 * destino de la pila).
 */
@Composable
fun ForceUpdateScreen(onUpdate: () -> Unit, modifier: Modifier = Modifier) {
    BlockingScreen(
        title = stringResource(R.string.launch_update_title),
        message = stringResource(R.string.launch_update_message),
        actionLabel = stringResource(R.string.launch_update_action),
        onAction = onUpdate,
        modifier = modifier,
    )
}

/**
 * Lleva a la actualización obligatoria cuando [required] (la versión mínima, mirada al volver del segundo plano por
 * `MaintenanceViewModel`, F15.49), dejándola sola en la pila. Espera mientras decide el splash (lo mira él) y mientras se
 * graba un Hit (no corta la toma, como el mantenimiento y la sesión caducada); lo grabado ya es un pendiente en disco.
 */
@Composable
fun ForceUpdateEffect(navController: NavController, required: Boolean) {
    val entry by navController.currentBackStackEntryAsState()
    val canOpen = entry?.destination.canOpenForceUpdate()
    LaunchedEffect(navController, required, canOpen) {
        if (required && canOpen) navController.openForceUpdate()
    }
}

/** ¿Se puede llevar ya a la actualización obligatoria desde aquí? No en el splash, ni grabando, ni si ya se está. */
internal fun NavDestination?.canOpenForceUpdate(): Boolean {
    val area = sessionArea()
    return area != SessionArea.Launch && area != SessionArea.Blocking && this?.hasRoute(Routes.RecordHit::class) != true
}

/** La actualización obligatoria, sola en la pila (atrás cierra la app). */
internal fun NavController.openForceUpdate() {
    navigate(Routes.ForceUpdate) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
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
