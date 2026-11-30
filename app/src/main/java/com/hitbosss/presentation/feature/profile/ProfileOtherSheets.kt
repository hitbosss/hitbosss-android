package com.hitbosss.presentation.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbOptionRow
import com.hitbosss.presentation.designsystem.components.HbTextField
import com.hitbosss.presentation.designsystem.icons.HbIcons
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.report.ReportReasonSheet

/** La hoja abierta del perfil de otro ([ProfileUiState.sheet]): Opciones, Compartir por enlace o Denunciar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileOtherSheets(state: ProfileUiState, onAction: (ProfileAction) -> Unit) {
    when (state.sheet) {
        ProfileSheet.Options -> ProfileOptionsSheet(onAction)
        ProfileSheet.Share -> state.profileLinkDisplay?.let { ProfileShareLinkSheet(it, state.linkCopied, onAction) }
        ProfileSheet.Report -> ReportReasonSheet(
            title = stringResource(R.string.profile_options_report),
            selected = state.report.reason,
            sending = state.report.sending,
            comment = state.report.comment,
            onSelect = { onAction(ProfileAction.SelectReportReason(it)) },
            onCommentChange = { onAction(ProfileAction.ChangeReportComment(it)) },
            onSend = { onAction(ProfileAction.SendReport) },
            onDismissRequest = { onAction(ProfileAction.CloseSheet) },
        )
        null -> Unit
    }
}

/**
 * Opciones del perfil (profile.md PRF-09.1): Sheet Header «Opciones del perfil» + «Cerrar» y dos filas opción sin
 * selección: «Compartir perfil» (→ PRF-09.4) y «Denunciar perfil» (→ PRF-09.2). Sin fila «Cancelar».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileOptionsSheet(onAction: (ProfileAction) -> Unit) {
    HbModalSheet(
        onDismissRequest = { onAction(ProfileAction.CloseSheet) },
        title = stringResource(R.string.profile_options_title),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = HbSpacing.md)
                .padding(bottom = HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.sm),
        ) {
            HbOptionRow(
                label = stringResource(R.string.profile_action_share),
                note = stringResource(R.string.profile_options_share_note),
                selected = false,
                onClick = { onAction(ProfileAction.OpenShare) },
                modifier = Modifier.testTag("profile_options_share"),
            )
            HbOptionRow(
                label = stringResource(R.string.profile_options_report),
                note = stringResource(R.string.profile_options_report_note),
                selected = false,
                onClick = { onAction(ProfileAction.OpenReport) },
                modifier = Modifier.testTag("profile_options_report"),
            )
        }
    }
}

/**
 * Compartir perfil de otro, solo enlace (profile.md PRF-09.4): Sheet Header «Compartir perfil» + «Cerrar», el texto, el
 * enlace en un Text Field de solo lectura con el icono de compartir (hace lo mismo que «Compartir enlace», se deduce),
 * «Compartir enlace» (primario) y «Copiar enlace» (Secondary, negro), que pasa a «Enlace copiado» y deja la hoja abierta.
 * El campo enseña el enlace del API (`<api>/deeplink/profile/<id>`, F15.18) sin el esquema; se comparte y se copia con
 * él (Q20).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileShareLinkSheet(linkDisplay: String, copied: Boolean, onAction: (ProfileAction) -> Unit) {
    HbModalSheet(
        onDismissRequest = { onAction(ProfileAction.CloseSheet) },
        title = stringResource(R.string.profile_action_share),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.md)
                .padding(bottom = HbSpacing.md),
        ) {
            HbText(
                stringResource(R.string.profile_share_other_message),
                HbTheme.type.bodyM,
                color = HbTheme.colors.contentSecondary,
            )
            Spacer(Modifier.height(HbSpacing.sm))
            HbTextField(
                value = linkDisplay,
                onValueChange = {},
                modifier = Modifier.testTag("profile_share_link_field"),
                accessibilityLabel = stringResource(R.string.profile_share_link_label),
                label = null,
                trailingIcon = painterResource(HbIcons.ShareFill),
                trailingIconContentDescription = stringResource(R.string.profile_share_link),
                onTrailingIconClick = { onAction(ProfileAction.ShareLink) },
                readOnly = true,
            )
            // Del campo a «Compartir enlace», 44 en el .fig (10.5): los 32 de la ayuda oculta del Text Field y 12.
            Spacer(Modifier.height(HbSpacing.xl2 + HbSpacing.sm))
            HbButton(
                text = stringResource(R.string.profile_share_link),
                onClick = { onAction(ProfileAction.ShareLink) },
                modifier = Modifier.fillMaxWidth().testTag("profile_share_link"),
            )
            Spacer(Modifier.height(HbSpacing.sm))
            HbButton(
                text = stringResource(if (copied) R.string.profile_share_copied else R.string.profile_share_copy),
                onClick = { onAction(ProfileAction.CopyLink) },
                modifier = Modifier.fillMaxWidth().testTag("profile_share_copy"),
                type = HbButtonType.Secondary,
            )
        }
    }
}
