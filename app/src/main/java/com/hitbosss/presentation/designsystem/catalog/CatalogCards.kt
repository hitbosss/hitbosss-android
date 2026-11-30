// Herramienta de desarrollo (A25): rótulos y datos de ejemplo, no textos de usuario.
@file:Suppress("HardCodedStringLiteral")

package com.hitbosss.presentation.designsystem.catalog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.hitbosss.presentation.designsystem.components.HbAvatarRing
import com.hitbosss.presentation.designsystem.components.HbButton
import com.hitbosss.presentation.designsystem.components.HbButtonType
import com.hitbosss.presentation.designsystem.components.HbChartColor
import com.hitbosss.presentation.designsystem.components.HbChartGlyph
import com.hitbosss.presentation.designsystem.components.HbChartLegend
import com.hitbosss.presentation.designsystem.components.HbChartLegendEntry
import com.hitbosss.presentation.designsystem.components.HbChartMarker
import com.hitbosss.presentation.designsystem.components.HbChartPoint
import com.hitbosss.presentation.designsystem.components.HbLineChart
import com.hitbosss.presentation.designsystem.components.HbDiscipline
import com.hitbosss.presentation.designsystem.components.HbDisciplineShare
import com.hitbosss.presentation.designsystem.components.HbHero
import com.hitbosss.presentation.designsystem.components.HbPhotoViewerOrigin
import com.hitbosss.presentation.designsystem.components.HbProfilePhotoViewer
import com.hitbosss.presentation.designsystem.components.HbStat
import com.hitbosss.presentation.designsystem.components.HbStatSize
import com.hitbosss.presentation.designsystem.components.HbStatsCard
import com.hitbosss.presentation.designsystem.components.HbStatsUnit
import com.hitbosss.presentation.designsystem.components.hbLineChartHeight

/**
 * Cards (ds-content.md): Stat, Ficha de estadísticas, Hero y Visor · Foto de perfil (sin Group/Event Card). Más la
 * gráfica de evolución (metrics-physical.md M4), que no tiene ficha propia.
 */
@Composable
internal fun CatalogCards() {
    CatalogComponent("Stat") {
        CatalogVariant("L, M, S con etiqueta y unidad") {
            CatalogRow { HbStatSize.entries.forEach { HbStat("180", size = it, label = "Peso levantado", unit = "kg") } }
        }
        CatalogVariant("Partes opcionales") {
            CatalogRow {
                HbStat("#7", size = HbStatSize.L)
                HbStat("152,5", size = HbStatSize.M, unit = "kg")
                HbStat("90,20", size = HbStatSize.S, label = "HitPoints", unit = "HP")
                HbStat("24,1", size = HbStatSize.S, label = "IMC")
                HbStat("1.269,8", size = HbStatSize.L, label = "Peso total", unit = "lbs")
            }
        }
    }

    CatalogComponent("Ficha de estadísticas") {
        CatalogVariant("KG · HP · LBS · sin marcas") {
            HbStatsCard(HbStatsUnit.KG, "1.269,8", 9, shares(49, 26), "Peso muerto", "262,5 kg")
            HbStatsCard(HbStatsUnit.HP, "12.000", 9, shares(56, 22), "Peso muerto", "1.980 HP")
            HbStatsCard(HbStatsUnit.LBS, "2.099,5", 7, shares(66, 34), "Peso muerto sumo", "573,2 lbs")
            HbStatsCard(HbStatsUnit.HP, "0", 0, shares(0, 0), "—", "—")
        }
    }

    CatalogComponent("Gráfica de evolución") {
        val week = listOf("L", "M", "X", "J", "V", "S", "D")
        val goal = HbChartLegendEntry(HbChartGlyph.Goal, "Objetivo")
        val points = listOf(0 to 72.5, 1 to 70.6, 3 to 70.6, 4 to 71.0).map { (d, v) -> HbChartPoint(d / 6f, v) }
        listOf(HbChartColor.Weight to "Peso", HbChartColor.Fat to "Grasa", HbChartColor.Muscle to "Músculo").forEach {
            (color, label) ->
            CatalogVariant("$label · semana con objetivo") {
                HbLineChart(
                    points, week, color, Modifier.fillMaxWidth().height(hbLineChartHeight(132.dp)), goal = 75.0,
                )
                HbChartLegend(listOf(HbChartLegendEntry(HbChartGlyph.Record, label), goal), color)
            }
        }
        CatalogVariant("Fuerza · registros y Hit, 4 marcas") {
            val strength = listOf(
                HbChartPoint(0f, 120.0), HbChartPoint(1 / 6f, 118.0), HbChartPoint(3 / 6f, 124.0, HbChartMarker.Hit),
                HbChartPoint(4 / 6f, 121.0), HbChartPoint(1f, 125.0),
            )
            HbLineChart(
                strength, week, HbChartColor.Strength, Modifier.fillMaxWidth().height(hbLineChartHeight(139.dp)),
                goal = 135.0, tickCount = 4,
            )
            HbChartLegend(
                listOf(
                    HbChartLegendEntry(HbChartGlyph.Record, "Registro"),
                    HbChartLegendEntry(HbChartGlyph.Hit, "Hit"),
                    goal,
                ),
                HbChartColor.Strength,
            )
        }
        CatalogVariant("Mes · un solo punto sin objetivo") {
            HbLineChart(
                listOf(HbChartPoint(0.4f, 70.4)), listOf("1", "5", "10", "15", "20", "25", "30"), HbChartColor.Weight,
                Modifier.fillMaxWidth().height(hbLineChartHeight(132.dp)),
            )
        }
    }

    CatalogComponent("Hero") {
        CatalogVariant("Con foto («Ver todos» avanza de página) · sin foto ni indicador", padded = false) {
            var page by remember { mutableIntStateOf(0) }
            HbHero(
                overline = "PowerHit",
                title = "Sentadilla",
                subtitle = "1.412 competidores",
                onSeeAll = { page = (page + 1) % HERO_PAGES },
                photo = rememberCatalogHeroPhoto(),
                pageCount = HERO_PAGES,
                currentPage = page,
            )
            HbHero("Sumatorio", "Powerhit", "874 competidores · 3 ejercicios", onSeeAll = {})
            HbHero("Powerhit", "Peso muerto sumo con déficit y pausa", "1.248 competidores", onSeeAll = {},
                photo = rememberCatalogHeroPhoto(), pageCount = HERO_PAGES, currentPage = HERO_PAGES - 1)
        }
    }

    CatalogComponent("Visor · Foto de perfil") {
        var origin by remember { mutableStateOf<HbPhotoViewerOrigin?>(null) }
        CatalogVariant("Otra ventana, a sangre y siempre oscuro: X, atrás o deslizar en vertical para cerrar") {
            HbButton("Abrir visor · Ranking", onClick = { origin = HbPhotoViewerOrigin.Ranking },
                modifier = Modifier.fillMaxWidth().testTag(CatalogTags.OPEN_VIEWER_RANKING), type = HbButtonType.Secondary)
            HbButton("Abrir visor · Perfil", onClick = { origin = HbPhotoViewerOrigin.Profile },
                modifier = Modifier.fillMaxWidth().testTag(CatalogTags.OPEN_VIEWER_PROFILE), type = HbButtonType.Secondary)
        }
        val photo = catalogPhotoUrl()
        when (origin) {
            HbPhotoViewerOrigin.Ranking -> HbProfilePhotoViewer(
                photoUrl = photo,
                origin = HbPhotoViewerOrigin.Ranking,
                onClose = { origin = null },
                username = "OWEN_LIFTS",
                detail = "ES · Principiante · #1 en Sentadilla",
                ring = HbAvatarRing.Gold,
                onViewProfile = { origin = null },
            )
            HbPhotoViewerOrigin.Profile -> HbProfilePhotoViewer(
                photoUrl = photo,
                origin = HbPhotoViewerOrigin.Profile,
                onClose = { origin = null },
                username = "laser",
            )
            null -> Unit
        }
    }
}

private fun shares(power: Int, cross: Int) =
    listOf(HbDisciplineShare(HbDiscipline.PowerHit, power), HbDisciplineShare(HbDiscipline.CrossHit, cross))

/** Páginas del carrusel del ranking en la 4.0.0 (B3). */
private const val HERO_PAGES = 9
