package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.hitbosss.presentation.designsystem.icons.HbFlags
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme
import com.hitbosss.presentation.designsystem.theme.hbResourceLocale
import java.util.Locale

/**
 * País de la Ranking Card (ranking.md 6.02): bandera ([HbFlag]) + 4 + código de dos letras en Label/M (mayúsculas).
 * La bandera se apoya en la línea base del código (medido: Ranking Card y Tu posición).
 *
 * - Código nulo, vacío o que no son dos letras: no pinta nada.
 * - Código sin bandera en el Figma (el selector de la 3.x ofrece todos los ISO; FLAGS trae 201): solo el código.
 * - TalkBack lee el **nombre** del país en el idioma de la app («Reino Unido»), no el código.
 *
 * @param color `content/secondary` (en la fila «Mi», `content/inverse-secondary`).
 */
@Composable
fun HbCountryLabel(
    countryCode: String?,
    modifier: Modifier = Modifier,
    color: Color = HbTheme.colors.contentSecondary,
) {
    val code = HbFlags.normalize(countryCode) ?: return
    val name = hbCountryName(code, hbResourceLocale()) ?: code
    Row(modifier.clearAndSetSemantics { contentDescription = name }) {
        if (HbFlags.forCode(code) != null) {
            // El borde de abajo de la bandera en la línea base del texto.
            HbFlag(code, Modifier.alignBy { it.measuredHeight })
            Spacer(Modifier.width(FLAG_GAP))
        }
        HbText(code, HbTheme.type.labelM, Modifier.alignByBaseline(), color = color, softWrap = false, maxLines = 1)
    }
}

/**
 * Nombre del país [countryCode] (ISO 3166-1 alfa-2) en [locale] para TalkBack («ES» → «España», «GB» → «Reino Unido»).
 * Código nulo o mal formado → `null`; código que el sistema no conoce → el propio código.
 */
fun hbCountryName(countryCode: String?, locale: Locale): String? {
    val code = HbFlags.normalize(countryCode) ?: return null
    return Locale.Builder().setRegion(code).build().getDisplayCountry(locale).takeUnless { it.isBlank() } ?: code
}

/** Separación entre la bandera y el código (medida en la Ranking Card y en Tu posición). */
internal val FLAG_GAP = HbSpacing.xs2

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbCountryLabelPreview() {
    HbTheme {
        Column(
            Modifier.background(HbTheme.colors.bgSurface).padding(HbSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HbSpacing.xs),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.md)) {
                listOf("ES", "AD", "AE", "GB", "VA").forEach { HbCountryLabel(it) }
            }
            // Sin bandera en el Figma: solo el código.
            HbCountryLabel("XK")
        }
    }
}
