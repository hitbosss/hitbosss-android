// Herramienta de desarrollo (A25): rótulos y datos de ejemplo, no textos de usuario.
@file:Suppress("HardCodedStringLiteral")

package com.hitbosss.presentation.designsystem.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hitbosss.presentation.designsystem.components.HbCountryLabel
import com.hitbosss.presentation.designsystem.components.HbFlag
import com.hitbosss.presentation.designsystem.components.HbLevel
import com.hitbosss.presentation.designsystem.components.HbLevelLabel
import com.hitbosss.presentation.designsystem.components.HbRankingCard
import com.hitbosss.presentation.designsystem.components.HbRankingCardType
import com.hitbosss.presentation.designsystem.components.HbStatsUnit
import com.hitbosss.presentation.designsystem.components.HbYourPosition
import com.hitbosss.presentation.designsystem.icons.HbFlags
import com.hitbosss.presentation.designsystem.theme.HbSpacing
import com.hitbosss.presentation.designsystem.theme.HbText
import com.hitbosss.presentation.designsystem.theme.HbTheme

/** Ranking (ranking.md, grupo 07): Ranking Card, País, Nivel, banderas y Tu posición. */
@Composable
internal fun CatalogRanking() {
    val photo = catalogPhotoUrl()

    CatalogComponent("Ranking Card") {
        CatalogVariant("Podio, resto y la tuya (toca la fila o la foto)", padded = false) {
            Column {
                HbRankingCard(1, "TOMAS_REY", photo, "ES", "220", HbStatsUnit.KG, "142,30", HbStatsUnit.HP, onClick = {},
                    level = HbLevel.Elite, onAvatarClick = {})
                HbRankingCard(2, "MARCOS_VIDAL", null, "ES", "205", HbStatsUnit.KG, "135,80", HbStatsUnit.HP, onClick = {},
                    level = HbLevel.Advanced)
                HbRankingCard(3, "KUBA_NOWAK", photo, "PL", "197,5", HbStatsUnit.KG, "129,60", HbStatsUnit.HP,
                    onClick = {}, level = HbLevel.Advanced, onAvatarClick = {})
                HbRankingCard(4, "OWEN_LIFTS", null, "GB", "190", HbStatsUnit.KG, "124,10", HbStatsUnit.HP, onClick = {},
                    level = HbLevel.Intermediate)
                HbRankingCard(16, "MARCOS_VIDAL", photo, "ES", "152,5", HbStatsUnit.KG, "90,20", HbStatsUnit.HP,
                    onClick = {}, type = HbRankingCardType.Mine, level = HbLevel.Beginner, onAvatarClick = {})
            }
        }
        CatalogVariant("Casos: sin país, sin bandera (XK), nombre largo, sin nivel con orden HitPoints, lbs, 6 cifras",
            padded = false) {
            Column {
                HbRankingCard(7, "THEO_MARCHAND", null, null, "172,5", HbStatsUnit.KG, "112,40", HbStatsUnit.HP,
                    onClick = {}, level = HbLevel.Advanced)
                HbRankingCard(8, "NICO_FERRARI", null, "XK", "165", HbStatsUnit.KG, "109,30", HbStatsUnit.HP, onClick = {},
                    level = HbLevel.Intermediate)
                HbRankingCard(9, "ALEXANDRA_SOLER_DOMINGUEZ", null, "MX", "160", HbStatsUnit.KG, "105,70",
                    HbStatsUnit.HP, onClick = {}, level = HbLevel.Noob)
                HbRankingCard(10, "LUCIA_MORA", null, "AR", "102,10", HbStatsUnit.HP, "155", HbStatsUnit.KG, onClick = {})
                HbRankingCard(12345, "LUKA_BERG", null, "SE", "335,98", HbStatsUnit.LBS, "90,20", HbStatsUnit.HP,
                    onClick = {}, level = HbLevel.Beginner)
                HbRankingCard(123456, "IKER_SOLA", null, "ES", "116,2", HbStatsUnit.KG, "120,50", HbStatsUnit.HP,
                    onClick = {})
            }
        }
    }

    CatalogComponent("Tu posición") {
        CatalogVariant("Inicial (encima de la lista) · Fija (abajo, con divisor) · sin foto", padded = false) {
            HbYourPosition(16, "MARCOS_VIDAL", photo, "ES", "152,5", HbStatsUnit.KG, "90,20", HbStatsUnit.HP,
                pinned = false, onSeeClick = {})
            HbYourPosition(16, "MARCOS_VIDAL", null, "ES", "152,5", HbStatsUnit.KG, "90,20", HbStatsUnit.HP,
                pinned = true, onSeeClick = {}, onClick = {})
        }
    }

    CatalogComponent("Ranking Card / País") {
        CatalogVariant("ES, GB, US, BR, XK (sin bandera), nulo (no pinta nada)") {
            CatalogRow {
                listOf("ES", "GB", "US", "BR", "XK", null).forEach { HbCountryLabel(it) }
            }
        }
    }

    CatalogComponent("Ranking Card / Nivel") {
        CatalogVariant("Completo y abreviado") {
            HbLevel.entries.forEach { level ->
                Row(horizontalArrangement = Arrangement.spacedBy(HbSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                    HbLevelLabel(level, Modifier.width(LEVEL_COLUMN))
                    HbLevelLabel(level, full = false)
                }
            }
        }
    }

    CatalogComponent("FLAGS") {
        CatalogVariant("Las ${HbFlags.codes.size} banderas del Figma (11 × 8)") {
            CatalogRow(spacing = HbSpacing.xs) {
                HbFlags.codes.sorted().forEach { code ->
                    Row(Modifier.width(FLAG_CELL), verticalAlignment = Alignment.CenterVertically) {
                        HbFlag(code)
                        HbText(" $code", HbTheme.type.labelS, color = HbTheme.colors.contentSecondary)
                    }
                }
            }
        }
    }
}

/** Columna del nivel completo («Intermedio», el más largo) para alinear el abreviado. */
private val LEVEL_COLUMN = 96.dp

/** Celda de bandera + código: seis por fila en 390. */
private val FLAG_CELL = 48.dp
