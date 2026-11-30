package com.hitbosss.presentation.designsystem.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Los 40 estilos de foundations.md §2.2 y de la LIBRARY (Figure/…/ExtraBold y Display/2XL, design/fig-tokens.md),
 * copiados aquí a mano, y la construcción de §2.3.
 */
class HbTypographyTest {

    private class Row(
        val name: String,
        val family: FontFamily,
        val weight: FontWeight,
        val size: Int,
        val line: Int,
        val trackingEm: Float,
        val caps: Boolean,
        val underline: Boolean,
        val get: (HbTypography) -> HbTextStyle,
    )

    private val saira = SairaCondensed
    private val barlow = Barlow
    private val xBold = FontWeight.ExtraBold
    private val bold = FontWeight.Bold
    private val semi = FontWeight.SemiBold
    private val medium = FontWeight.Medium
    private val regular = FontWeight.Normal

    private val table = listOf(
        Row("Display/2XL", saira, xBold, 96, 96, -0.01f, caps = true, underline = false) { it.display2xl },
        Row("Display/XL", saira, xBold, 48, 48, -0.01f, caps = true, underline = false) { it.displayXl },
        Row("Display/L", saira, xBold, 36, 40, -0.005f, caps = true, underline = false) { it.displayL },
        Row("Display/M", saira, xBold, 28, 32, 0f, caps = true, underline = false) { it.displayM },
        Row("Title/L", saira, bold, 24, 28, 0f, caps = true, underline = false) { it.titleL },
        Row("Title/M", saira, bold, 20, 24, 0f, caps = true, underline = false) { it.titleM },
        Row("Title/S", saira, bold, 16, 20, 0.005f, caps = true, underline = false) { it.titleS },
        Row("Figure/XL", saira, bold, 40, 40, 0f, caps = false, underline = false) { it.figureXl },
        Row("Figure/L", saira, bold, 28, 32, 0f, caps = false, underline = false) { it.figureL },
        Row("Figure/M", saira, bold, 20, 24, 0f, caps = false, underline = false) { it.figureM },
        Row("Figure/S", saira, bold, 16, 20, 0f, caps = false, underline = false) { it.figureS },
        Row("Figure/XL/ExtraBold", saira, xBold, 40, 40, 0f, caps = false, underline = false) { it.figureXlExtraBold },
        Row("Figure/L/ExtraBold", saira, xBold, 28, 32, 0f, caps = false, underline = false) { it.figureLExtraBold },
        Row("Figure/M/ExtraBold", saira, xBold, 20, 24, 0f, caps = false, underline = false) { it.figureMExtraBold },
        Row("Figure/S/ExtraBold", saira, xBold, 16, 20, 0f, caps = false, underline = false) { it.figureSExtraBold },
        Row("Figure/XS/ExtraBold", saira, xBold, 14, 20, 0f, caps = false, underline = false) { it.figureXsExtraBold },
        Row("Figure/2XS/ExtraBold", saira, xBold, 12, 16, 0f, caps = false, underline = false) {
            it.figure2xsExtraBold
        },
        Row("Body/L/Regular", barlow, regular, 17, 24, 0f, caps = false, underline = false) { it.bodyL },
        Row("Body/L/SemiBold", barlow, semi, 17, 24, 0f, caps = false, underline = false) { it.bodyLSemiBold },
        Row("Body/L/Bold", barlow, bold, 17, 24, 0f, caps = false, underline = false) { it.bodyLBold },
        Row("Body/L/Underline", barlow, regular, 17, 24, 0f, caps = false, underline = true) { it.bodyLUnderline },
        Row("Body/M/Regular", barlow, regular, 15, 20, 0f, caps = false, underline = false) { it.bodyM },
        Row("Body/M/SemiBold", barlow, semi, 15, 20, 0f, caps = false, underline = false) { it.bodyMSemiBold },
        Row("Body/M/Bold", barlow, bold, 15, 20, 0f, caps = false, underline = false) { it.bodyMBold },
        Row("Body/M/Underline", barlow, regular, 15, 20, 0f, caps = false, underline = true) { it.bodyMUnderline },
        Row("Body/S/Regular", barlow, regular, 13, 16, 0f, caps = false, underline = false) { it.bodyS },
        Row("Body/S/SemiBold", barlow, semi, 13, 16, 0f, caps = false, underline = false) { it.bodySSemiBold },
        Row("Body/S/Bold", barlow, bold, 13, 16, 0f, caps = false, underline = false) { it.bodySBold },
        Row("Body/S/Underline", barlow, regular, 13, 16, 0f, caps = false, underline = true) { it.bodySUnderline },
        Row("Label/L/Medium", barlow, medium, 15, 20, 0.04f, caps = true, underline = false) { it.labelL },
        Row("Label/L/SemiBold", barlow, semi, 15, 20, 0.04f, caps = true, underline = false) { it.labelLSemiBold },
        Row("Label/L/Bold", barlow, bold, 15, 20, 0.04f, caps = true, underline = false) { it.labelLBold },
        Row("Label/L/Underline", barlow, semi, 15, 20, 0.04f, caps = true, underline = true) { it.labelLUnderline },
        Row("Label/M/Medium", barlow, medium, 13, 16, 0.04f, caps = true, underline = false) { it.labelM },
        Row("Label/M/SemiBold", barlow, semi, 13, 16, 0.04f, caps = true, underline = false) { it.labelMSemiBold },
        Row("Label/M/Bold", barlow, bold, 13, 16, 0.04f, caps = true, underline = false) { it.labelMBold },
        Row("Label/M/Underline", barlow, semi, 13, 16, 0.04f, caps = true, underline = true) { it.labelMUnderline },
        Row("Label/S/Medium", barlow, medium, 11, 16, 0.06f, caps = true, underline = false) { it.labelS },
        Row("Label/S/SemiBold", barlow, semi, 11, 16, 0.06f, caps = true, underline = false) { it.labelSSemiBold },
        Row("Label/S/Bold", barlow, bold, 11, 16, 0.06f, caps = true, underline = false) { it.labelSBold },
    )

    @Test
    fun `la tabla tiene los 40 estilos sin repetir`() {
        assertEquals(40, table.size)
        assertEquals(40, table.map { it.get(DefaultHbTypography) }.toSet().size)
    }

    @Test
    fun `cada estilo tiene la familia, el peso, el tamano, el interlineado y el tracking de la spec`() {
        table.forEach { row ->
            val style = row.get(DefaultHbTypography).style
            assertEquals("${row.name}: familia", row.family, style.fontFamily)
            assertEquals("${row.name}: peso", row.weight, style.fontWeight)
            assertEquals("${row.name}: tamaño", row.size.sp, style.fontSize)
            assertEquals("${row.name}: interlineado", row.line.sp, style.lineHeight)
            assertEquals("${row.name}: tracking", row.trackingEm.em, style.letterSpacing)
        }
    }

    @Test
    fun `mayusculas y subrayado como en la spec`() {
        table.forEach { row ->
            val style = row.get(DefaultHbTypography)
            assertEquals("${row.name}: MAYÚS", row.caps, style.allCaps)
            val expected = if (row.underline) TextDecoration.Underline else null
            assertEquals("${row.name}: subrayado", expected, style.style.textDecoration)
        }
    }

    @Test
    fun `todos centran el texto en la linea sin recortes y sin padding de fuente`() {
        val expected = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
        table.forEach { row ->
            val style = row.get(DefaultHbTypography).style
            assertEquals("${row.name}: lineHeightStyle", expected, style.lineHeightStyle)
            assertFalse("${row.name}: includeFontPadding", style.platformStyle?.paragraphStyle?.includeFontPadding ?: true)
        }
    }

    @Test
    fun `la tipografia de Material sale de los estilos del DS`() {
        val material = DefaultHbTypography.toMaterial()
        assertEquals(DefaultHbTypography.displayXl.style, material.displayLarge)
        assertEquals(DefaultHbTypography.titleL.style, material.headlineLarge)
        assertEquals(DefaultHbTypography.bodyMSemiBold.style, material.titleMedium)
        assertEquals(DefaultHbTypography.bodyM.style, material.bodyMedium)
        assertEquals(DefaultHbTypography.labelLBold.style, material.labelLarge)
        assertEquals(DefaultHbTypography.labelS.style, material.labelSmall)
    }
}
