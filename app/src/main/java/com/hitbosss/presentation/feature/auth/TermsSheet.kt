package com.hitbosss.presentation.feature.auth

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbCheckbox
import com.hitbosss.presentation.designsystem.components.HbModalSheet
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.feature.legal.LegalSheet

/** Las dos casillas de los consentimientos (LOG-05 y la hoja de LOG-07): política de privacidad y términos de uso. */
data class TermsConsent(val privacy: Boolean = false, val terms: Boolean = false) {
    /** Las dos marcadas: «Crear cuenta» / «Continuar» se activan (B45). */
    val accepted: Boolean get() = privacy && terms
}

/**
 * «Acepto la Política de privacidad» y «Acepto los Términos y condiciones de uso» (DS `Checkbox`, 32 de una a otra,
 * medido en LOG-05.2 y LOG-07.3). «Política de privacidad» y «Términos y condiciones de uso» son enlaces (subrayados)
 * a los textos legales, como la nota de Acceso (el Figma no los dibuja como enlace, Pregunta 19): tocarlos abre el
 * texto ([onOpenLegal]) sin marcar la casilla.
 */
@Composable
internal fun ConsentCheckboxes(
    consent: TermsConsent,
    onPrivacyChange: (Boolean) -> Unit,
    onTermsChange: (Boolean) -> Unit,
    onOpenLegal: (LegalSheet) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        HbCheckbox(
            checked = consent.privacy,
            onCheckedChange = onPrivacyChange,
            label = legalLabel(R.string.auth_accept_privacy, onOpenLegal),
            modifier = Modifier.testTag(ConsentTags.PRIVACY),
        )
        Spacer(Modifier.height(HbSpacing.sm))
        HbCheckbox(
            checked = consent.terms,
            onCheckedChange = onTermsChange,
            label = legalLabel(R.string.auth_accept_terms, onOpenLegal),
            modifier = Modifier.testTag(ConsentTags.TERMS),
        )
    }
}

/** La etiqueta de una casilla con su enlace (`<a href="privacy|terms">` en el recurso, como `auth_access_legal`). */
@Composable
private fun legalLabel(resource: Int, onOpenLegal: (LegalSheet) -> Unit): AnnotatedString {
    val html = stringResource(resource)
    val open by rememberUpdatedState(onOpenLegal)
    return remember(html) {
        AnnotatedString.fromHtml(
            htmlString = html,
            linkStyles = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline)),
            linkInteractionListener = { link ->
                when ((link as? LinkAnnotation.Url)?.url) {
                    LEGAL_LINK_PRIVACY -> open(LegalSheet.Privacy)
                    LEGAL_LINK_TERMS -> open(LegalSheet.Terms)
                }
            },
        )
    }
}

/**
 * Hoja «Términos y condiciones» (login.md LOG-07.3/07.4; medida en Login/Flujo 07 x1540 y x2050): tras entrar con
 * Google con una cuenta sin ficha, y sobre la ficha si la cuenta no los aceptó en este móvil. `HbModalSheet` con el
 * título y «Cerrar»; el texto (Body/M, `content/secondary`), a 20 las dos casillas ([ConsentCheckboxes]) y a 20
 * «Continuar» (Button Primary L a todo el ancho), activo solo con las dos marcadas (B45; el dibujo de 07.3 lo pinta
 * activo). Debajo, 24 (más la barra del sistema, que pone la hoja).
 *
 * «Cerrar», atrás, tocar fuera y deslizar hacia abajo son [onDismiss] (sin dibujo, Pregunta 19). La aceptación no va al
 * API (hueco 10): se recuerda en el móvil por cuenta (`TermsRepository`) y la ficha vuelve a pedirla si falta.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TermsSheet(
    consent: TermsConsent,
    onPrivacyChange: (Boolean) -> Unit,
    onTermsChange: (Boolean) -> Unit,
    onOpenLegal: (LegalSheet) -> Unit,
    onContinue: () -> Unit,
    onDismiss: () -> Unit,
) {
    HbModalSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.legal_terms),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        TermsSheetContent(consent, onPrivacyChange, onTermsChange, onOpenLegal, onContinue)
    }
}

@Composable
private fun TermsSheetContent(
    consent: TermsConsent,
    onPrivacyChange: (Boolean) -> Unit,
    onTermsChange: (Boolean) -> Unit,
    onOpenLegal: (LegalSheet) -> Unit,
    onContinue: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = HbSpacing.screenHorizontal)
            .padding(bottom = HbSpacing.xl),
    ) {
        HbText(
            text = stringResource(R.string.auth_terms_sheet_message),
            style = HbTheme.type.bodyM,
            color = HbTheme.colors.contentSecondary,
        )
        Spacer(Modifier.height(HbSpacing.lg))
        ConsentCheckboxes(consent, onPrivacyChange, onTermsChange, onOpenLegal)
        Spacer(Modifier.height(HbSpacing.lg))
        HbButton(
            text = stringResource(R.string.common_continue),
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth(),
            enabled = consent.accepted,
        )
    }
}

/** `testTag` de las casillas (pruebas y `emu.py --id` en las builds con `DEV_HOOKS`). */
internal object ConsentTags {
    const val PRIVACY = "consent_privacy"
    const val TERMS = "consent_terms"
}

/** `href` de los enlaces de `auth_accept_privacy` y `auth_accept_terms`. */
private const val LEGAL_LINK_PRIVACY = "privacy"
private const val LEGAL_LINK_TERMS = "terms"

// La hoja vive en su propia ventana y no se pinta en la vista previa: aquí, su contenido sobre la superficie.
@Preview(name = "Claro", widthDp = 390)
@Preview(name = "Oscuro", widthDp = 390, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TermsSheetPreview() {
    HbTheme {
        Column(Modifier.background(HbTheme.colors.bgSurface)) {
            TermsSheetContent(TermsConsent(privacy = true), {}, {}, {}, {})
        }
    }
}
