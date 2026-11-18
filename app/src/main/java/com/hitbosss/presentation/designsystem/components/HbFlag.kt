package com.hitbosss.presentation.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.hitbosss.presentation.designsystem.icons.HbFlags
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbTheme

/**
 * Bandera de un país (ranking.md 6.04, FLAGS): el vector del Figma por su código ISO 3166-1 alfa-2 (201 países,
 * [HbFlags]), rectangular de 11 × 8 con esquinas de 1 (Vaticano 9 × 8 y Nepal 7 × 8, como en el Figma), con el filo
 * oscuro al 10 % del Figma. Sustituye a los emoji de bandera de la 3.x. «Componente protegido»: no se tiñe ni se edita.
 *
 * Decorativa (el país lo dice el texto de al lado): no se anuncia. Un código sin bandera, nulo o mal formado no pinta
 * nada (ni ocupa sitio): quien la usa sigue con su texto (el código).
 *
 * @param countryCode código del país («ES», «es», « ES »: se normaliza).
 * @param modifier con ancho y alto (`size`) escala la bandera; sin ellos mide lo que su vector (11 × 8).
 */
@Composable
fun HbFlag(countryCode: String?, modifier: Modifier = Modifier) {
    val flag = HbFlags.forCode(countryCode) ?: return
    Image(painter = painterResource(flag), contentDescription = null, modifier = modifier)
}

@Preview(name = "Claro")
@Preview(name = "Oscuro", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HbFlagPreview() {
    HbTheme {
        Row(
            Modifier.background(HbTheme.colors.bgSurface).padding(HbSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(HbSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("ES", "AD", "AE", "GB", "US", "VA", "NP").forEach { HbFlag(it) }
        }
    }
}
