package com.hitbosss.presentation.feature.settings

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.presentation.designsystem.components.HbBadge
import com.hitbosss.presentation.designsystem.components.HbBadgeValue
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbListItem
import com.hitbosss.presentation.designsystem.components.HbListItemType
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbOptionRow
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbSpinnerSize
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbBorder
import com.hitbosss.presentation.designsystem.theme.HbElevation
import com.hitbosss.presentation.designsystem.theme.HbRadius
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbElevation
import kotlinx.coroutines.launch

/**
 * Conecta Ajustes con su ViewModel: navega con los callbacks, abre los ajustes de idioma del sistema (B24), el correo
 * de Feedback y Soporte y la hoja de compartir del sistema (los de la 3.x hasta sus hojas del Figma, F8.4), y pone los
 * Toast de error con «Reintentar» en la cola global.
 *
 * @param onHiddenHits «HITs ocultos» de la 3.x (provisional: su sitio es Privacidad y seguridad, F8.4).
 * @param onLeaveToAccess sesión cerrada o cuenta eliminada: a Acceso vaciando la pila.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onPrivacy: () -> Unit,
    onPendingHits: () -> Unit,
    onHiddenHits: () -> Unit,
    onRules: () -> Unit,
    onRecordGuide: () -> Unit,
    onCalculator: () -> Unit,
    onLeaveToAccess: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toasts = LocalHbToastHostState.current
    val scope = rememberCoroutineScope()
    val leave by rememberUpdatedState(onLeaveToAccess)
    val systemError = stringResource(R.string.err_measurement_system)
    val deleteError = stringResource(R.string.err_delete_account)
    val retry = stringResource(R.string.ds_empty_retry)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                SettingsEvent.OpenLanguageSettings -> openLanguageSettings(context)
                SettingsEvent.LeaveToAccess -> leave()
                is SettingsEvent.SystemFailed -> scope.launch {
                    if (toasts.showHbToast(HbToastType.Error, systemError, retry) == SnackbarResult.ActionPerformed) {
                        viewModel.onAction(SettingsAction.RetrySystem(event.system))
                    }
                }
                SettingsEvent.DeleteFailed -> scope.launch {
                    if (toasts.showHbToast(HbToastType.Error, deleteError, retry) == SnackbarResult.ActionPerformed) {
                        viewModel.onAction(SettingsAction.RetryDeleteAccount)
                    }
                }
            }
        }
    }
    // Mientras se borra la cuenta no se sale (la respuesta decide a dónde ir).
    BackHandler(enabled = state.deleting) {}
    val feedbackLabel = stringResource(R.string.settings_feedback)
    val supportLabel = stringResource(R.string.settings_support)
    val inviteLabel = stringResource(R.string.settings_invite)
    val shareText = stringResource(R.string.settings_share_text)
    SettingsScreen(
        state = state,
        onAction = { action ->
            when (action) {
                SettingsAction.Back -> onBack()
                SettingsAction.EditProfile -> onEditProfile()
                SettingsAction.Privacy -> onPrivacy()
                SettingsAction.PendingHits -> onPendingHits()
                SettingsAction.HiddenHits -> onHiddenHits()
                SettingsAction.Rules -> onRules()
                SettingsAction.RecordGuide -> onRecordGuide()
                SettingsAction.Calculator -> onCalculator()
                SettingsAction.Feedback -> sendMail(context, FEEDBACK_EMAIL, feedbackLabel)
                SettingsAction.Support -> sendMail(context, SUPPORT_EMAIL, supportLabel)
                SettingsAction.Invite -> shareApp(context, inviteLabel, shareText)
                else -> viewModel.onAction(action)
            }
        },
    )
}

/**
 * Ajustes (settings.md SET-00.1), pasiva: Header Nav «Ajustes» y, sobre gris, los grupos Cuenta, Competir, Comunidad y
 * ayuda y Sesión (título Label/S `content/tertiary` y tarjeta redondeada de [HbListItem]) y la versión al pie. Encima,
 * según [SettingsUiState]: la hoja «Elige sistema de medida» (SET-04.1), los diálogos de idioma (SET-03.1), cambio de
 * sistema (SET-04.2), cerrar sesión (SET-12.1) y eliminar cuenta (SET-13.1), y el bloqueo mientras se borra la cuenta.
 *
 * Provisional: «HITs ocultos» (3.x) bajo «Hits pendientes» hasta que F8.4 lo lleve a Privacidad y seguridad (B5).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    val colors = HbTheme.colors
    Box(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                // Gris de «zonas sutiles» con tarjetas `bg/surface`; en oscuro la superficie ya destaca sobre el lienzo.
                .background(if (colors.isDark) colors.bgCanvas else colors.bgSubtle),
        ) {
            HbHeader(
                title = stringResource(R.string.settings_title),
                type = HbHeaderType.Nav,
                onBack = { onAction(SettingsAction.Back) },
            )
            SettingsList(state, onAction)
        }
        if (state.deleting) DeletingOverlay()
    }

    if (state.measureSheet) MeasureSystemSheet(state.sheetSelection, sheetState, onAction)
    if (!state.measureSheet) state.dialog?.let { SettingsDialogs(it, onAction) }
}

@Composable
private fun SettingsList(state: SettingsUiState, onAction: (SettingsAction) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HbSpacing.screenHorizontal)
            .padding(bottom = HbSpacing.xl)
            .navigationBarsPadding()
            .testTag(SETTINGS_LIST_TAG),
    ) {
        val pending = state.pendingHits
        val pendingSpoken = pluralStringResource(R.plurals.upload_pending_count, pending, pending)
        SettingsGroup(
            stringResource(R.string.settings_section_account),
            first = true,
            rows = listOf(
                settingsRow(
                    label = stringResource(R.string.settings_edit_profile),
                    icon = HbIcons.EditFill,
                    note = stringResource(R.string.settings_edit_profile_note),
                    onClick = { onAction(SettingsAction.EditProfile) },
                ),
                settingsRow(
                    label = stringResource(R.string.settings_language),
                    icon = HbIcons.Language,
                    value = stringResource(R.string.settings_language_current),
                    tag = SETTINGS_LANGUAGE_TAG,
                    onClick = { onAction(SettingsAction.OpenLanguage) },
                ),
                settingsRow(
                    label = stringResource(R.string.settings_measurement),
                    icon = HbIcons.WeightFill,
                    value = state.system?.let { stringResource(it.valueRes()) },
                    tag = SETTINGS_MEASUREMENT_TAG,
                    onClick = { onAction(SettingsAction.OpenMeasureSheet) },
                ),
                settingsRow(
                    label = stringResource(R.string.settings_privacy),
                    icon = HbIcons.LockFill,
                    onClick = { onAction(SettingsAction.Privacy) },
                ),
            ),
        )
        SettingsGroup(
            stringResource(R.string.settings_section_compete),
            rows = listOf(
                settingsRow(
                    label = stringResource(R.string.upload_pending_title),
                    icon = HbIcons.History,
                    trailing = if (pending > 0) {
                        { HbBadge(HbBadgeValue.Count(pending), Modifier.semantics { contentDescription = pendingSpoken }) }
                    } else {
                        null
                    },
                    onClick = { onAction(SettingsAction.PendingHits) },
                ),
                settingsRow(
                    label = stringResource(R.string.settings_hidden_hits),
                    icon = HbIcons.VisibilityOff,
                    onClick = { onAction(SettingsAction.HiddenHits) },
                ),
                settingsRow(
                    label = stringResource(R.string.settings_rules),
                    icon = HbIcons.Gavel,
                    onClick = { onAction(SettingsAction.Rules) },
                ),
                settingsRow(
                    label = stringResource(R.string.settings_record_guide),
                    icon = HbIcons.VideocamFill,
                    onClick = { onAction(SettingsAction.RecordGuide) },
                ),
                settingsRow(
                    label = stringResource(R.string.settings_calculator),
                    icon = HbIcons.CalculateFill,
                    onClick = { onAction(SettingsAction.Calculator) },
                ),
            ),
        )
        SettingsGroup(
            stringResource(R.string.settings_section_community),
            rows = listOf(
                settingsRow(
                    label = stringResource(R.string.settings_feedback),
                    icon = HbIcons.ForumFill,
                    onClick = { onAction(SettingsAction.Feedback) },
                ),
                settingsRow(
                    label = stringResource(R.string.settings_support),
                    icon = HbIcons.HelpFill,
                    onClick = { onAction(SettingsAction.Support) },
                ),
                settingsRow(
                    label = stringResource(R.string.settings_invite),
                    icon = HbIcons.PersonAddFill,
                    onClick = { onAction(SettingsAction.Invite) },
                ),
            ),
        )
        SettingsGroup(
            stringResource(R.string.settings_section_session),
            rows = listOf(
                settingsRow(
                    label = stringResource(R.string.settings_logout),
                    icon = HbIcons.Logout,
                    chevron = false,
                    tag = SETTINGS_LOGOUT_TAG,
                    onClick = { onAction(SettingsAction.OpenLogout) },
                ),
                settingsRow(
                    label = stringResource(R.string.settings_delete_account),
                    icon = HbIcons.DeleteFill,
                    destructive = true,
                    chevron = false,
                    tag = SETTINGS_DELETE_TAG,
                    onClick = { onAction(SettingsAction.OpenDeleteAccount) },
                ),
            ),
        )
        HbText(
            text = stringResource(R.string.settings_version, state.versionName),
            style = HbTheme.type.labelS,
            color = HbTheme.colors.contentTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = HbSpacing.xl),
        )
    }
}

/** Una fila de una tarjeta de Ajustes (la tarjeta le da su forma y el divisor). */
private class SettingsRow(
    val label: String,
    val icon: Int,
    val note: String?,
    val value: String?,
    val trailing: (@Composable () -> Unit)?,
    val destructive: Boolean,
    val chevron: Boolean,
    val tag: String?,
    val onClick: () -> Unit,
)

private fun settingsRow(
    label: String,
    icon: Int,
    onClick: () -> Unit,
    note: String? = null,
    value: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    destructive: Boolean = false,
    chevron: Boolean = true,
    tag: String? = null,
) = SettingsRow(label, icon, note, value, trailing, destructive, chevron, tag, onClick)

/**
 * Título del grupo (Label/S `content/tertiary`, sin caja: no es un Section Header, ds-content P10d) y su tarjeta: radio
 * 12, borde `border/default` y sombra suave. La tarjeta no recorta las filas (cortaría el anillo de foco, que va por
 * fuera): la primera y la última llevan sus esquinas.
 */
@Composable
private fun ColumnScope.SettingsGroup(title: String, rows: List<SettingsRow>, first: Boolean = false) {
    HbText(
        text = title,
        style = HbTheme.type.labelS,
        color = HbTheme.colors.contentTertiary,
        modifier = Modifier
            .padding(top = if (first) HbSpacing.md else HbSpacing.xl, bottom = HbSpacing.xs)
            .semantics { heading() },
    )
    val radius = HbRadius.sm
    val shape = RoundedCornerShape(radius)
    Column(
        Modifier
            .fillMaxWidth()
            .hbElevation(HbElevation.Raised, shape)
            .border(HbBorder.thin, HbTheme.colors.borderDefault, shape),
    ) {
        val last = rows.lastIndex
        rows.forEachIndexed { index, row ->
            val rowShape: Shape = when {
                last == 0 -> shape
                index == 0 -> RoundedCornerShape(topStart = radius, topEnd = radius)
                index == last -> RoundedCornerShape(bottomStart = radius, bottomEnd = radius)
                else -> RectangleShape
            }
            HbListItem(
                label = row.label,
                onClick = row.onClick,
                type = if (row.destructive) HbListItemType.Destructive else HbListItemType.Default,
                icon = painterResource(row.icon),
                note = row.note,
                value = row.value,
                trailing = row.trailing,
                showChevron = row.chevron,
                showDivider = index != last,
                shape = rowShape,
                // Ajustes pinta en rojo también el icono de «Eliminar cuenta» (ds-content P7).
                iconTint = if (row.destructive) HbTheme.colors.contentError else null,
                modifier = row.tag?.let { Modifier.testTag(it) } ?: Modifier,
            )
        }
    }
}

/** SET-04.1: «Sistema métrico» / «Sistema imperial», el actual (o el recién elegido) marcado. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MeasureSystemSheet(selected: MeasureSystem?, sheetState: SheetState, onAction: (SettingsAction) -> Unit) {
    val scope = rememberCoroutineScope()
    val choose: (MeasureSystem) -> Unit = { system ->
        scope.launch { sheetState.hide() }.invokeOnCompletion { onAction(SettingsAction.SelectSystem(system)) }
    }
    HbModalSheet(
        onDismissRequest = { onAction(SettingsAction.CloseMeasureSheet) },
        title = stringResource(R.string.settings_measurement_sheet_title),
        sheetState = sheetState,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(bottom = HbSpacing.xl3)
                .selectableGroup()
                .testTag(SETTINGS_MEASURE_SHEET_TAG),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        ) {
            HbOptionRow(
                label = stringResource(R.string.settings_measurement_metric_option),
                note = stringResource(R.string.settings_measurement_metric_note),
                selected = selected == MeasureSystem.Metric,
                onClick = { choose(MeasureSystem.Metric) },
            )
            HbOptionRow(
                label = stringResource(R.string.settings_measurement_imperial_option),
                note = stringResource(R.string.settings_measurement_imperial_note),
                selected = selected == MeasureSystem.Imperial,
                onClick = { choose(MeasureSystem.Imperial) },
            )
        }
    }
}

@Composable
private fun SettingsDialogs(dialog: SettingsDialog, onAction: (SettingsAction) -> Unit) {
    val dismiss = { onAction(SettingsAction.DismissDialog) }
    when (dialog) {
        SettingsDialog.Language -> HbDialog(
            type = HbDialogType.Default,
            title = stringResource(R.string.settings_language_title),
            message = stringResource(R.string.settings_language_message),
            confirmText = stringResource(R.string.common_continue),
            onConfirm = { onAction(SettingsAction.ConfirmLanguage) },
            onDismissRequest = dismiss,
        )
        is SettingsDialog.ConfirmSystem -> HbDialog(
            type = HbDialogType.Default,
            title = stringResource(R.string.settings_measurement_confirm_title),
            message = stringResource(R.string.settings_measurement_confirm_message),
            confirmText = stringResource(R.string.settings_measurement_confirm),
            onConfirm = { onAction(SettingsAction.ConfirmSystem) },
            onDismissRequest = dismiss,
        )
        SettingsDialog.Logout -> HbDialog(
            type = HbDialogType.Default,
            title = stringResource(R.string.settings_logout_title),
            message = stringResource(R.string.settings_logout_message),
            confirmText = stringResource(R.string.settings_logout),
            onConfirm = { onAction(SettingsAction.ConfirmLogout) },
            onDismissRequest = dismiss,
        )
        SettingsDialog.DeleteAccount -> HbDialog(
            type = HbDialogType.Destructive,
            title = stringResource(R.string.settings_delete_title),
            message = stringResource(R.string.settings_delete_message),
            confirmText = stringResource(R.string.settings_delete_confirm),
            onConfirm = { onAction(SettingsAction.ConfirmDeleteAccount) },
            onDismissRequest = dismiss,
        )
    }
}

/**
 * Borrando la cuenta (no dibujado, propuesta de SET-13.1): velo `bg/overlay` que no deja tocar nada y el Spinner; TalkBack
 * anuncia «Eliminando cuenta…».
 */
@Composable
private fun DeletingOverlay() {
    val label = stringResource(R.string.settings_deleting_account)
    Box(
        Modifier
            .fillMaxSize()
            .background(HbTheme.colors.bgOverlay)
            .pointerInput(Unit) { detectTapGestures { } }
            .semantics {
                contentDescription = label
                liveRegion = LiveRegionMode.Polite
            }
            .testTag(SETTINGS_DELETING_TAG),
        contentAlignment = Alignment.Center,
    ) {
        HbSpinner(size = HbSpinnerSize.L)
    }
}

private fun MeasureSystem.valueRes(): Int = when (this) {
    MeasureSystem.Metric -> R.string.settings_measurement_metric
    MeasureSystem.Imperial -> R.string.settings_measurement_imperial
}

/** Correo a [recipient] con [subject] (Feedback y Soporte de la 3.x, B27; las hojas del Figma llegan en F8.4). */
private fun sendMail(context: Context, recipient: String, subject: String) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient))
        putExtra(Intent.EXTRA_SUBJECT, subject)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, subject)) }
}

/** Hoja de compartir del sistema con el enlace de Google Play (3.x, B26; la hoja del Figma llega en F8.4). */
private fun shareApp(context: Context, title: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, title)) }
}

private const val FEEDBACK_EMAIL = "feedback@hitbosss.com"
private const val SUPPORT_EMAIL = "help@hitbosss.com"

/** Etiquetas de prueba (tests de interacción y `emu.py`). */
const val SETTINGS_LIST_TAG = "settings_list"
const val SETTINGS_LANGUAGE_TAG = "settings_language"
const val SETTINGS_MEASUREMENT_TAG = "settings_measurement"
const val SETTINGS_LOGOUT_TAG = "settings_logout"
const val SETTINGS_DELETE_TAG = "settings_delete_account"
const val SETTINGS_MEASURE_SHEET_TAG = "settings_measure_sheet"
const val SETTINGS_DELETING_TAG = "settings_deleting"

@Preview(name = "Claro", widthDp = 390, heightDp = 1100)
@Preview(name = "Oscuro", widthDp = 390, heightDp = 1100, uiMode = Configuration.UI_MODE_NIGHT_YES)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreenPreview() {
    HbTheme {
        SettingsScreen(
            state = SettingsUiState(system = MeasureSystem.Metric, pendingHits = 3, versionName = "2.4"),
            onAction = {},
        )
    }
}
