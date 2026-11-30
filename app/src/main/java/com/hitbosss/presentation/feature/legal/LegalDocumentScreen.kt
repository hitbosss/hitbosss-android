package com.hitbosss.presentation.feature.legal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbEdgeToEdgeDialogWindow
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale

/** Etiqueta del área que se desplaza (tests). */
const val LEGAL_DOCUMENT_TAG = "legal_document"

/**
 * Política de privacidad (settings.md SET-02.2) o Términos y condiciones de uso (SET-02.3), pasiva: Header Nav con el
 * título y, sobre `bg/canvas` (como la Header: blanco en claro y sin corte en oscuro), el título en Display/M, la fecha
 * de entrada en vigor, la introducción y las secciones numeradas (encabezado Title/S y cuerpo Body/M
 * `content/secondary`). Solo lectura, con el texto completo de iOS en el idioma de la app (B28).
 */
@Composable
fun LegalDocumentScreen(document: LegalSheet, onBack: () -> Unit, modifier: Modifier = Modifier) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    val colors = HbTheme.colors
    val title = stringResource(document.titleRes())
    val language = hbResourceLocale().language
    val content = remember(document, language) { document.document(language) }
    Column(
        modifier
            .fillMaxSize()
            .background(colors.bgCanvas),
    ) {
        HbHeader(title = title, type = HbHeaderType.Nav, onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(top = HbSpacing.xs, bottom = HbSpacing.xl3)
                .navigationBarsPadding()
                .testTag(LEGAL_DOCUMENT_TAG),
        ) {
            HbText(
                text = title,
                style = HbTheme.type.displayM,
                modifier = Modifier.semantics { heading() },
            )
            LegalParagraph(
                text = content.effectiveDate,
                small = true,
                modifier = Modifier.padding(top = HbSpacing.lg),
            )
            LegalParagraph(content.intro, Modifier.padding(top = HbSpacing.lg))
            content.sections.forEach { section ->
                HbText(
                    text = section.heading,
                    style = HbTheme.type.titleS,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = HbSpacing.md)
                        .semantics { heading() },
                )
                LegalParagraph(section.body, Modifier.padding(top = HbSpacing.xs2))
            }
        }
    }
}

/** Párrafo con el markdown en línea de iOS: Body/M `content/secondary` (la fecha, Body/S `content/tertiary`). */
@Composable
private fun LegalParagraph(text: String, modifier: Modifier = Modifier, small: Boolean = false) {
    val annotated = remember(text) { text.parseLegalMarkdown() }
    HbText(
        text = annotated,
        style = if (small) HbTheme.type.bodyS else HbTheme.type.bodyM,
        color = if (small) HbTheme.colors.contentTertiary else HbTheme.colors.contentSecondary,
        modifier = modifier.fillMaxWidth(),
    )
}

private fun LegalSheet.titleRes(): Int = when (this) {
    LegalSheet.Privacy -> R.string.legal_privacy_policy
    LegalSheet.Terms -> R.string.settings_terms_of_use
}

/**
 * El documento [sheet] (`null` = cerrado) a pantalla completa encima de lo que haya, desde los enlaces de Login (nota
 * de Acceso, casillas de Crear cuenta y de la hoja de términos, LOG-07.3): la misma pantalla que abre Privacidad y
 * seguridad (SET-02.2/02.3, «un solo componente de documento legal»), en un diálogo a sangre para no tocar la pila de
 * navegación ni el estado del formulario de debajo. Atrás (flecha o gesto) lo cierra.
 */
@Composable
fun LegalSheetHost(sheet: LegalSheet?, onDismiss: () -> Unit) {
    sheet ?: return
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        HbEdgeToEdgeDialogWindow()
        LegalDocumentScreen(sheet, onBack = onDismiss)
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun LegalDocumentScreenPreview() {
    HbTheme { LegalDocumentScreen(LegalSheet.Terms, onBack = {}) }
}
