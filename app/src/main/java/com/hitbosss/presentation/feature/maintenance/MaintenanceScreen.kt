package com.hitbosss.presentation.feature.maintenance

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import com.hitbosss.R
import com.hitbosss.presentation.feature.blocking.BlockingScreen
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.navigation.Routes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * La pantalla de mantenimiento encima de toda la app (del splash, del shell y de la subida), mientras el API esté en
 * mantenimiento ([MaintenanceViewModel]). No es un destino del `NavHost`: tapa lo que haya sin tocar la pila, y al
 * terminar la app sigue donde estaba (la decisión del arranque o la pantalla abierta, que recarga). Atrás cierra la app,
 * como la actualización obligatoria (sin X ni atrás).
 *
 * @param shown la decide [maintenanceShown] (también la usa el shell para quitar lo de debajo de TalkBack).
 */
@Composable
fun MaintenanceHost(viewModel: MaintenanceViewModel, shown: Boolean) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.onStart()
        onStopOrDispose { viewModel.onStop() }
    }
    if (!shown) return
    val context = LocalContext.current
    BackHandler { context.findActivity()?.finish() }
    val returnAt = state.returnAt
    MaintenanceScreen(
        returnTime = returnAt?.let { context.formatReturnTime(it) },
        returnDay = when (state.returnDay) {
            ReturnDay.Tomorrow -> MaintenanceReturnDay.Tomorrow
            ReturnDay.Later -> returnAt?.let { context.formatReturnDay(it) } ?: MaintenanceReturnDay.Today
            ReturnDay.Today, null -> MaintenanceReturnDay.Today
        },
        onRetry = viewModel::onRetry,
    )
}

/**
 * ¿Se pinta la pantalla de mantenimiento? Mientras el API esté en mantenimiento, salvo grabando un Hit: espera a que se
 * deje de grabar (como el diálogo de sesión caducada, F15.5), porque taparía la cámara a media toma.
 */
@Composable
fun maintenanceShown(navController: NavController, viewModel: MaintenanceViewModel): Boolean {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val entry by navController.currentBackStackEntryAsState()
    return state.visible && entry?.destination?.hasRoute(Routes.RecordHit::class) != true
}

/**
 * «Pantalla / Bloqueo» ([BlockingScreen]) con «Aviso · Mantenimiento» (login.md LOG-10.2): «Estamos en mantenimiento»,
 * el mensaje con la hora de vuelta si la hay y «Reintentar».
 *
 * @param returnTime hora prevista de vuelta ya formateada («18:00»); `null` = «Estamos mejorando HitBosss.».
 * @param returnDay el día de esa hora (F15.16b): hoy, como el Figma («Volvemos hacia las 18:00»), mañana o otro día.
 */
@Composable
fun MaintenanceScreen(
    returnTime: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    returnDay: MaintenanceReturnDay = MaintenanceReturnDay.Today,
) {
    BlockingScreen(
        title = stringResource(R.string.launch_maintenance_title),
        message = returnTime?.let { maintenanceMessage(it, returnDay) }
            ?: stringResource(R.string.launch_maintenance_message),
        actionLabel = stringResource(R.string.ds_empty_retry),
        onAction = onRetry,
        modifier = modifier,
    )
}

/** El día de la hora de vuelta, ya formateado para el mensaje. */
sealed interface MaintenanceReturnDay {
    data object Today : MaintenanceReturnDay
    data object Tomorrow : MaintenanceReturnDay

    /** Otro día: [weekday] («martes») y [date] sin año en el formato del locale («2 de diciembre»). */
    data class On(val weekday: String, val date: String) : MaintenanceReturnDay
}

@Composable
private fun maintenanceMessage(time: String, day: MaintenanceReturnDay): String = when (day) {
    MaintenanceReturnDay.Today -> stringResource(R.string.launch_maintenance_message_until, time)
    MaintenanceReturnDay.Tomorrow -> stringResource(R.string.launch_maintenance_message_until_tomorrow, time)
    is MaintenanceReturnDay.On ->
        stringResource(R.string.launch_maintenance_message_until_day, day.weekday, day.date, time)
}

/** La hora de vuelta en el formato del sistema (24 h o 12 h). */
private fun Context.formatReturnTime(untilSeconds: Long): String =
    DateFormat.getTimeFormat(this).format(Date(untilSeconds * MS_PER_SECOND))

/**
 * El día de la vuelta cuando no es hoy ni mañana: el día de la semana y la fecha sin año, en el idioma y el orden del
 * locale de la app («martes» + «2 de diciembre»; «Tuesday» + «December 2»). Zona del sistema, como la hora.
 */
internal fun Context.formatReturnDay(untilSeconds: Long): MaintenanceReturnDay.On {
    val locale: Locale = resources.configuration.locales[0]
    val date = Date(untilSeconds * MS_PER_SECOND)
    val weekday = SimpleDateFormat(WEEKDAY_SKELETON, locale).format(date)
    val dayMonth = SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, DAY_MONTH_SKELETON), locale).format(date)
    return MaintenanceReturnDay.On(weekday, dayMonth)
}

private const val MS_PER_SECOND = 1000L
private const val WEEKDAY_SKELETON = "EEEE"
private const val DAY_MONTH_SKELETON = "dMMMM"

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MaintenanceScreenPreview() {
    HbTheme { MaintenanceScreen(returnTime = "18:00", onRetry = {}) }
}

@Preview(name = "Otro día")
@Composable
private fun MaintenanceScreenLaterPreview() {
    HbTheme {
        MaintenanceScreen(
            returnTime = "18:00",
            onRetry = {},
            returnDay = MaintenanceReturnDay.On("miércoles", "2 de diciembre"),
        )
    }
}
