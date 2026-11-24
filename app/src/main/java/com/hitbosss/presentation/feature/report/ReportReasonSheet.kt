package com.hitbosss.presentation.feature.report

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.hitbosss.R
import com.hitbosss.domain.model.ReportReason
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.components.HbOptionRow
import com.hitbosss.presentation.designsystem.components.HbTextField
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Hoja de denuncia (profile.md PRF-09.2, «Denunciar perfil»; ranking.md H14 la reutiliza para un Hit): título, texto,
 * los cuatro motivos de la lista cerrada (API·P15) como opciones de selección única y «Enviar denuncia». Sin motivo
 * elegido el botón está deshabilitado (B45; Q28); mientras se envía, en espera. Con «Otro motivo», debajo de las
 * opciones, el Text Field del DS para un comentario opcional (Q28, decisión de José; no dibujado, «Para diseño»): una
 * línea como la ficha, contador «n/1000» de ayuda (el máximo del API, `RANK_COMMENT_INVALID`) y deshabilitado mientras
 * se envía. Quién la usa decide qué se envía: el comentario solo va con «Otro motivo» y con texto.
 *
 * @param title «Denunciar Hit» o «Denunciar perfil».
 * @param selected el motivo elegido (`null` al abrir).
 * @param comment lo escrito en el comentario; [onCommentChange] recibe el texto entero (el ViewModel lo corta).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportReasonSheet(
    title: String,
    selected: ReportReason?,
    sending: Boolean,
    comment: String,
    onSelect: (ReportReason) -> Unit,
    onCommentChange: (String) -> Unit,
    onSend: () -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    HbModalSheet(onDismissRequest = onDismissRequest, title = title, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.md)
                .padding(bottom = HbSpacing.md),
        ) {
            HbText(stringResource(R.string.report_intro), HbTheme.type.bodyM, color = HbTheme.colors.contentSecondary)
            Spacer(Modifier.height(HbSpacing.sm))
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(HbSpacing.sm)) {
                ReportReason.entries.forEach { reason ->
                    HbOptionRow(
                        label = stringResource(reason.labelRes),
                        note = stringResource(reason.noteRes),
                        selected = reason == selected,
                        onClick = { onSelect(reason) },
                        modifier = Modifier.testTag("report_reason_${reason.apiName}"),
                    )
                }
            }
            if (selected == ReportReason.Other) {
                Spacer(Modifier.height(HbSpacing.md))
                HbTextField(
                    value = comment,
                    onValueChange = onCommentChange,
                    modifier = Modifier.testTag("report_comment"),
                    label = stringResource(R.string.report_comment_label),
                    placeholder = stringResource(R.string.report_comment_placeholder),
                    helperText = stringResource(
                        R.string.report_comment_counter,
                        comment.length,
                        ReportReason.COMMENT_MAX_LENGTH,
                    ),
                    enabled = !sending,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                )
            }
            Spacer(Modifier.height(HbSpacing.sm))
            HbButton(
                text = stringResource(R.string.report_send),
                onClick = onSend,
                modifier = Modifier.fillMaxWidth().testTag("report_send"),
                enabled = selected != null,
                loading = sending,
            )
        }
    }
}

@get:StringRes
private val ReportReason.labelRes: Int
    get() = when (this) {
        ReportReason.InappropriateContent -> R.string.report_reason_inappropriate
        ReportReason.Spam -> R.string.report_reason_spam
        ReportReason.OffensiveLanguage -> R.string.report_reason_offensive
        ReportReason.Other -> R.string.report_reason_other
    }

@get:StringRes
private val ReportReason.noteRes: Int
    get() = when (this) {
        ReportReason.InappropriateContent -> R.string.report_reason_inappropriate_note
        ReportReason.Spam -> R.string.report_reason_spam_note
        ReportReason.OffensiveLanguage -> R.string.report_reason_offensive_note
        ReportReason.Other -> R.string.report_reason_other_note
    }
