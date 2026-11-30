package com.hitbosss.presentation.feature.settings

import android.content.res.Configuration
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hitbosss.R
import com.hitbosss.domain.model.MeasureSystem
import com.hitbosss.domain.model.ThemeMode
import com.hitbosss.presentation.designsystem.components.HbBadge
import com.hitbosss.presentation.designsystem.components.HbBadgeValue
import com.hitbosss.presentation.designsystem.components.HbDialog
import com.hitbosss.presentation.designsystem.components.HbDialogType
import com.hitbosss.presentation.designsystem.components.HbListItem
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbOptionRow
import com.hitbosss.presentation.designsystem.components.HbSpinner
import com.hitbosss.presentation.designsystem.components.HbSpinnerSize
import com.hitbosss.presentation.designsystem.components.HbToastType
import com.hitbosss.presentation.designsystem.components.LocalHbToastHostState
import com.hitbosss.presentation.designsystem.components.showHbToast
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import kotlinx.coroutines.launch

/**
 * Conecta Ajustes con su ViewModel: navega con los callbacks, abre los ajustes de idioma del sistema (B24), lanza lo que
 * sale de las hojas de «Comunidad y ayuda» a otras apps (correo de soporte y de feedback, mensaje de Instagram,
 * compartir la app por cada acceso, copiar el enlace con háptica de éxito) y pone los Toast de error con «Reintentar»
 * en la cola global. Sin app de correo, copia la dirección y lo avisa en la hoja (SET-09.1, no dibujado).
 *
 * @param onLeaveToAccess sesión cerrada o cuenta eliminada: a Acceso vaciando la pila.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onPrivacy: () -> Unit,
    onPendingHits: () -> Unit,
    onArchivedHits: () -> Unit,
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
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    val sheetToasts = remember { SnackbarHostState() }
    val feedbackLabel = stringResource(R.string.settings_feedback)
    val supportLabel = stringResource(R.string.settings_support)
    val inviteLabel = stringResource(R.string.settings_invite_title)
    val shareText = stringResource(R.string.settings_share_text, INVITE_LINK)
    val mailCopied = stringResource(R.string.settings_mail_copied)
    val linkCopied = stringResource(R.string.profile_share_copied)
    // Sin app de correo: la dirección al portapapeles y el aviso en la hoja.
    val mailTo: (String, String) -> Unit = { address, subject ->
        if (!context.sendMail(address, subject)) {
            clipboard.setText(AnnotatedString(address))
            scope.launch { sheetToasts.showHbToast(HbToastType.Info, mailCopied.format(address)) }
        }
    }
    SettingsScreen(
        state = state,
        sheetToasts = sheetToasts,
        onAction = { action ->
            when (action) {
                SettingsAction.Back -> onBack()
                SettingsAction.EditProfile -> onEditProfile()
                SettingsAction.Privacy -> onPrivacy()
                SettingsAction.PendingHits -> onPendingHits()
                SettingsAction.ArchivedHits -> onArchivedHits()
                SettingsAction.Rules -> onRules()
                SettingsAction.RecordGuide -> onRecordGuide()
                SettingsAction.Calculator -> onCalculator()
                SettingsAction.SupportWrite -> mailTo(SUPPORT_EMAIL, supportLabel)
                SettingsAction.SupportRules -> {
                    viewModel.onAction(action)
                    onRules()
                }
                SettingsAction.FeedbackMail -> mailTo(FEEDBACK_EMAIL, feedbackLabel)
                SettingsAction.FeedbackInstagram -> INSTAGRAM_DM_ACCOUNT?.let { context.openInstagramMessage(it) }
                is SettingsAction.InviteShare -> context.shareInvite(action.target, shareText, INVITE_LINK, inviteLabel)
                SettingsAction.InviteCopy -> {
                    clipboard.setText(AnnotatedString(INVITE_LINK))
                    view.performHapticFeedback(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
                        else HapticFeedbackConstants.CONTEXT_CLICK,
                    )
                    // En Android 13+ ya avisa el sistema al copiar (Q20 de profile.md).
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        scope.launch { sheetToasts.showHbToast(HbToastType.Success, linkCopied) }
                    }
                    viewModel.onAction(action)
                }
                else -> viewModel.onAction(action)
            }
        },
    )
}

/**
 * Ajustes (settings.md SET-00.1), pasiva: Header Nav «Ajustes» y, sobre gris, los grupos Cuenta, Competir, Comunidad y
 * ayuda y Sesión (título Label/S `content/tertiary` y tarjeta redondeada de [HbListItem]) y la versión al pie. Encima,
 * según [SettingsUiState]: la hoja «Elige sistema de medida» (SET-04.1), la de «Elige la apariencia» (F15.25), las
 * hojas de Soporte, Feedback y Compartir app
 * (SET-09.1–11.1, [SettingsHelpSheet], con sus avisos en [sheetToasts]), los diálogos de idioma (SET-03.1), cambio de
 * sistema (SET-04.2), cerrar sesión (SET-12.1) y eliminar cuenta (SET-13.1), y el bloqueo mientras se borra la cuenta.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    themeSheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    helpSheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    sheetToasts: SnackbarHostState = remember { SnackbarHostState() },
) {
    Box(modifier.fillMaxSize()) {
        SettingsFrame(title = stringResource(R.string.settings_title), onBack = { onAction(SettingsAction.Back) }) {
            SettingsList(state, onAction)
        }
        if (state.deleting) DeletingOverlay()
    }

    if (state.measureSheet) MeasureSystemSheet(state.sheetSelection, sheetState, onAction)
    if (state.themeSheet) ThemeSheet(state.theme, themeSheetState, onAction)
    state.sheet?.let { SettingsHelpSheet(it, state, helpSheetState, sheetToasts, onAction) }
    if (!state.measureSheet) state.dialog?.let { SettingsDialogs(it, onAction) }
}

@Composable
private fun SettingsList(state: SettingsUiState, onAction: (SettingsAction) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HbSpacing.screenHorizontal)
            .padding(bottom = HbSpacing.xl3)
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
                // F15.25 (sin dibujo, A26): como Sistema de medida, con el tema elegido de valor.
                settingsRow(
                    label = stringResource(R.string.settings_theme),
                    icon = HbIcons.ContrastFill,
                    value = stringResource(state.theme.valueRes()),
                    tag = SETTINGS_THEME_TAG,
                    onClick = { onAction(SettingsAction.OpenThemeSheet) },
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
                // Ajustes · 09.1: siempre, justo bajo Hits pendientes.
                settingsRow(
                    label = stringResource(R.string.settings_archived_hits),
                    icon = HbIcons.ArchiveFill,
                    onClick = { onAction(SettingsAction.ArchivedHits) },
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

/**
 * «Elige la apariencia» (F15.25, sin dibujo, A26): la hoja de SET-04.1 con Sistema (con su nota), Claro y Oscuro, el
 * elegido marcado. Tocar uno cierra la hoja y lo aplica al momento (sin confirmación: es local y se deshace igual).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeSheet(selected: ThemeMode, sheetState: SheetState, onAction: (SettingsAction) -> Unit) {
    val scope = rememberCoroutineScope()
    val choose: (ThemeMode) -> Unit = { mode ->
        scope.launch { sheetState.hide() }.invokeOnCompletion { onAction(SettingsAction.SelectTheme(mode)) }
    }
    HbModalSheet(
        onDismissRequest = { onAction(SettingsAction.CloseThemeSheet) },
        title = stringResource(R.string.settings_theme_sheet_title),
        sheetState = sheetState,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(bottom = HbSpacing.xl3)
                .selectableGroup()
                .testTag(SETTINGS_THEME_SHEET_TAG),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        ) {
            ThemeMode.entries.forEach { mode ->
                HbOptionRow(
                    label = stringResource(mode.valueRes()),
                    note = if (mode == ThemeMode.System) stringResource(R.string.settings_theme_system_note) else null,
                    selected = selected == mode,
                    onClick = { choose(mode) },
                )
            }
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

private fun ThemeMode.valueRes(): Int = when (this) {
    ThemeMode.System -> R.string.settings_theme_system
    ThemeMode.Light -> R.string.settings_theme_light
    ThemeMode.Dark -> R.string.settings_theme_dark
}

/** Etiquetas de prueba (tests de interacción y `emu.py`). */
const val SETTINGS_LIST_TAG = "settings_list"
const val SETTINGS_LANGUAGE_TAG = "settings_language"
const val SETTINGS_MEASUREMENT_TAG = "settings_measurement"
const val SETTINGS_LOGOUT_TAG = "settings_logout"
const val SETTINGS_DELETE_TAG = "settings_delete_account"
const val SETTINGS_MEASURE_SHEET_TAG = "settings_measure_sheet"
const val SETTINGS_THEME_TAG = "settings_theme"
const val SETTINGS_THEME_SHEET_TAG = "settings_theme_sheet"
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
