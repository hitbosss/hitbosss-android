package com.hitbosss.presentation.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

/**
 * Cada token semántico resuelve al hex de la tabla de foundations.md §1.3 y §1.2 (copiada aquí a mano; bg/media y
 * content/on-media, de la colección «Semantic» de la LIBRARY, design/fig-tokens.md), en claro y en oscuro. Donde
 * rótulo y muestra no coinciden vale la muestra (B7): content/tertiary claro, content/warning oscuro y el surface de
 * cada metal en oscuro. Las alfas van como «#111111·8%».
 */
class HbColorsTest {

    private class Row(val token: String, val light: String, val dark: String, val get: (HbColors) -> Color)

    private val table = listOf(
        // bg (19)
        Row("bg/canvas", "#FFFFFF", "#111111") { it.bgCanvas },
        Row("bg/surface", "#FFFFFF", "#1C1C1C") { it.bgSurface },
        Row("bg/subtle", "#F4F4F4", "#2B2B2B") { it.bgSubtle },
        Row("bg/muted", "#E6E6E6", "#4D4D4D") { it.bgMuted },
        Row("bg/inverse", "#111111", "#F4F4F4") { it.bgInverse },
        Row("bg/inverse-pressed", "#2B2B2B", "#CCCCCC") { it.bgInversePressed },
        Row("bg/pressed", "#111111·8%", "#FFFFFF·8%") { it.bgPressed },
        Row("bg/brand", "#E00038", "#E00038") { it.bgBrand },
        Row("bg/brand-pressed", "#B2032B", "#B2032B") { it.bgBrandPressed },
        Row("bg/brand-subtle", "#FEF0EF", "#55000F") { it.bgBrandSubtle },
        Row("bg/disabled", "#F4F4F4", "#2B2B2B") { it.bgDisabled },
        Row("bg/overlay", "#111111·56%", "#111111·72%") { it.bgOverlay },
        Row("bg/error", "#D63A10", "#D63A10") { it.bgError },
        Row("bg/error-pressed", "#AD2800", "#AD2800") { it.bgErrorPressed },
        Row("bg/error-subtle", "#FEF0EC", "#530E00") { it.bgErrorSubtle },
        Row("bg/success-subtle", "#E8F8EC", "#012811") { it.bgSuccessSubtle },
        Row("bg/warning-subtle", "#FEF1E1", "#805300") { it.bgWarningSubtle },
        Row("bg/info-subtle", "#EEF4FE", "#00195F") { it.bgInfoSubtle },
        Row("bg/media", "#111111", "#2B2B2B") { it.bgMedia },
        // content (14)
        Row("content/primary", "#111111", "#FFFFFF") { it.contentPrimary },
        Row("content/secondary", "#4D4D4D", "#CCCCCC") { it.contentSecondary },
        Row("content/tertiary", "#6B6B6B", "#949494") { it.contentTertiary },
        Row("content/disabled", "#CCCCCC", "#4D4D4D") { it.contentDisabled },
        Row("content/inverse", "#FFFFFF", "#111111") { it.contentInverse },
        Row("content/inverse-secondary", "#CCCCCC", "#4D4D4D") { it.contentInverseSecondary },
        Row("content/on-brand", "#FFFFFF", "#FFFFFF") { it.contentOnBrand },
        Row("content/on-color", "#111111", "#111111") { it.contentOnColor },
        Row("content/brand", "#E00038", "#FF7D7F") { it.contentBrand },
        Row("content/error", "#AD2800", "#FF8063") { it.contentError },
        Row("content/success", "#016533", "#6EC088") { it.contentSuccess },
        Row("content/warning", "#805300", "#FDDDB6") { it.contentWarning },
        Row("content/info", "#0E47C6", "#7EA9FF") { it.contentInfo },
        Row("content/on-media", "#FFFFFF", "#FFFFFF") { it.contentOnMedia },
        // border (9)
        Row("border/default", "#E6E6E6", "#2B2B2B") { it.borderDefault },
        Row("border/strong", "#CCCCCC", "#4D4D4D") { it.borderStrong },
        Row("border/inverse", "#111111", "#FFFFFF") { it.borderInverse },
        Row("border/brand", "#E00038", "#E00038") { it.borderBrand },
        Row("border/error", "#D63A10", "#FF8063") { it.borderError },
        Row("border/gold", "#C9A227", "#D6B558") { it.borderGold },
        Row("border/silver", "#9AA3AE", "#AFB7C1") { it.borderSilver },
        Row("border/bronze", "#B5764A", "#D59D77") { it.borderBronze },
        Row("border/focus", "#0E47C6", "#7EA9FF") { it.borderFocus },
        // metal (15)
        Row("metal/gold-surface", "#F7EDD4", "#4E4731") { it.gold.surface },
        Row("metal/gold-start", "#F2D992", "#F2D992") { it.gold.start },
        Row("metal/gold-end", "#DEC16B", "#DEC16B") { it.gold.end },
        Row("metal/gold-edge", "#C7A653", "#C7A653") { it.gold.edge },
        Row("metal/gold-ink", "#2B1F00", "#2B1F00") { it.gold.ink },
        Row("metal/silver-surface", "#EEF2F7", "#484B4E") { it.silver.surface },
        Row("metal/silver-start", "#E7ECF1", "#E7ECF1") { it.silver.start },
        Row("metal/silver-end", "#C7D0DC", "#C7D0DC") { it.silver.end },
        Row("metal/silver-edge", "#A9B4C3", "#A9B4C3") { it.silver.edge },
        Row("metal/silver-ink", "#111827", "#111827") { it.silver.ink },
        Row("metal/bronze-surface", "#F7E4D4", "#4B4137") { it.bronze.surface },
        Row("metal/bronze-start", "#E6C7A7", "#E6C7A7") { it.bronze.start },
        Row("metal/bronze-end", "#D1AA83", "#D1AA83") { it.bronze.end },
        Row("metal/bronze-edge", "#BD9773", "#BD9773") { it.bronze.edge },
        Row("metal/bronze-ink", "#000000", "#000000") { it.bronze.ink },
    )

    @Test
    fun `la tabla tiene los 57 tokens semanticos sin repetir`() {
        assertEquals(57, table.size)
        assertEquals(57, table.map { it.token }.toSet().size)
    }

    @Test
    fun `cada token resuelve al hex de la spec en claro`() {
        table.forEach { row ->
            assertEquals("${row.token} (claro)", hex(row.light), hex(row.get(LightHbColors)))
        }
    }

    @Test
    fun `cada token resuelve al hex de la spec en oscuro`() {
        table.forEach { row ->
            assertEquals("${row.token} (oscuro)", hex(row.dark), hex(row.get(DarkHbColors)))
        }
    }

    @Test
    fun `isDark distingue los dos juegos`() {
        assertFalse(LightHbColors.isDark)
        assertTrue(DarkHbColors.isDark)
    }

    @Test
    fun `el borde de la medalla es el edge al 70 por ciento`() {
        assertEquals(hex("#C7A653·70%"), hex(LightHbColors.gold.medalBorder))
        assertEquals(hex("#BD9773·70%"), hex(DarkHbColors.bronze.medalBorder))
    }

    @Test
    fun `el ColorScheme de Material sale de los tokens sin tinte de elevacion`() {
        listOf(LightHbColors, DarkHbColors).forEach { colors ->
            val scheme = colors.toColorScheme()
            assertEquals(colors.bgBrand, scheme.primary)
            assertEquals(colors.contentOnBrand, scheme.onPrimary)
            assertEquals(colors.bgCanvas, scheme.background)
            assertEquals(colors.contentPrimary, scheme.onBackground)
            assertEquals(colors.bgSurface, scheme.surface)
            assertEquals(colors.contentPrimary, scheme.onSurface)
            assertEquals(colors.bgSubtle, scheme.surfaceVariant)
            assertEquals(colors.bgInverse, scheme.inverseSurface)
            assertEquals(colors.contentError, scheme.error)
            assertEquals(colors.borderStrong, scheme.outline)
            assertEquals(colors.borderDefault, scheme.outlineVariant)
            assertEquals(colors.bgOverlay, scheme.scrim)
            assertEquals(colors.contentSecondary, scheme.onSurfaceVariant)
            assertEquals(colors.bgInverse, scheme.secondary)
            assertEquals(colors.contentInfo, scheme.tertiary)
            assertEquals(colors.bgErrorSubtle, scheme.errorContainer)
            assertEquals(colors.bgSubtle, scheme.surfaceBright)
            assertEquals(colors.bgCanvas, scheme.surfaceDim)
            assertEquals(colors.bgCanvas, scheme.surfaceContainerLowest)
            assertEquals(colors.bgSurface, scheme.surfaceContainerLow)
            assertEquals(colors.bgSurface, scheme.surfaceContainer)
            assertEquals(colors.bgSurface, scheme.surfaceContainerHigh)
            assertEquals(colors.bgMuted, scheme.surfaceContainerHighest)
            assertEquals(Color.Transparent, scheme.surfaceTint)
        }
        assertEquals(hex("#FF7D7F"), hex(LightHbColors.toColorScheme().inversePrimary))
        assertEquals(hex("#E00038"), hex(DarkHbColors.toColorScheme().inversePrimary))
    }

    /** «#RRGGBB» o «#RRGGBB·N%» → «#AARRGGBB» (alfa a 8 bits, como la guarda Compose). */
    private fun hex(spec: String): String {
        val parts = spec.split("·")
        val rgb = parts[0].removePrefix("#").toLong(16).toInt()
        val alpha = if (parts.size == 2) (parts[1].removeSuffix("%").toFloat() / 100f * 255f).roundToInt() else 255
        return "#%08X".format((alpha shl 24) or rgb)
    }

    private fun hex(color: Color): String = "#%08X".format(color.toArgb())
}
