package com.hitbosss.presentation.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.hitbosss.R
import com.hitbosss.presentation.designsystem.components.HbHeader
import com.hitbosss.presentation.designsystem.components.HbHeaderType
import com.hitbosss.presentation.designsystem.components.HbStatusBarStyle
import com.hitbosss.presentation.designsystem.components.HbSystemBars
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Etiquetas de las filas de Privacidad y seguridad (tests). */
const val PRIVACY_POLICY_ROW_TAG = "privacy_policy_row"
const val PRIVACY_TERMS_ROW_TAG = "privacy_terms_row"
const val PRIVACY_HIDDEN_HITS_ROW_TAG = "privacy_hidden_hits_row"

/**
 * Privacidad y seguridad (settings.md SET-02.1), pasiva y sin datos: Header Nav, la introducción en Body/M
 * `content/secondary` y la tarjeta de Ajustes con «Política de privacidad» y «Términos y condiciones de uso», sin
 * icono. Cada fila abre su documento (SET-02.2/02.3). Tercera fila, «Hits ocultos» (SET-14.1, B5: propuesta sin Figma;
 * el dibujo de SET-02.1 no la tiene, manda la decisión B5, A20), que abre su lista.
 */
@Composable
fun PrivacyScreen(
    onBack: () -> Unit,
    onPrivacyPolicy: () -> Unit,
    onTerms: () -> Unit,
    onHiddenHits: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HbSystemBars(style = HbStatusBarStyle.Default)
    val colors = HbTheme.colors
    val rows = listOf(
        settingsRow(
            label = stringResource(R.string.legal_privacy_policy),
            icon = null,
            tag = PRIVACY_POLICY_ROW_TAG,
            onClick = onPrivacyPolicy,
        ),
        settingsRow(
            label = stringResource(R.string.settings_terms_of_use),
            icon = null,
            tag = PRIVACY_TERMS_ROW_TAG,
            onClick = onTerms,
        ),
        settingsRow(
            label = stringResource(R.string.settings_hidden_hits),
            icon = null,
            tag = PRIVACY_HIDDEN_HITS_ROW_TAG,
            onClick = onHiddenHits,
        ),
    )
    Column(
        modifier
            .fillMaxSize()
            // Como Ajustes: gris de «zonas sutiles» con la tarjeta `bg/surface`; en oscuro, el lienzo.
            .background(if (colors.isDark) colors.bgCanvas else colors.bgSubtle),
    ) {
        HbHeader(title = stringResource(R.string.settings_privacy), type = HbHeaderType.Nav, onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HbSpacing.screenHorizontal)
                .padding(top = HbSpacing.md, bottom = HbSpacing.xl)
                .navigationBarsPadding(),
        ) {
            HbText(
                text = stringResource(R.string.settings_privacy_intro),
                style = HbTheme.type.bodyM,
                color = colors.contentSecondary,
                modifier = Modifier.fillMaxWidth(),
            )
            SettingsCard(rows, Modifier.padding(top = HbSpacing.md))
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun PrivacyScreenPreview() {
    HbTheme { PrivacyScreen(onBack = {}, onPrivacyPolicy = {}, onTerms = {}, onHiddenHits = {}) }
}
