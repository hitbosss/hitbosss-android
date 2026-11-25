package com.hitbosss.presentation.feature.legal

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink

/**
 * Texto legal con la maqueta del Figma (settings.md SET-02.2/02.3): fecha de entrada en vigor, introducción y secciones
 * numeradas. Los textos son los completos de iOS (B28), generados en [LegalTexts]; el título lo pone la pantalla.
 */
internal data class LegalDocument(
    val effectiveDate: String,
    val intro: String,
    val sections: List<LegalSection>,
)

/** Una sección numerada: encabezado («1. Responsable del tratamiento de los datos») y cuerpo en markdown en línea. */
internal data class LegalSection(val heading: String, val body: String)

/**
 * Documento legal que se abre: desde Privacidad y seguridad (Ajustes) y desde los enlaces de Acceso, Crear cuenta y la
 * hoja de términos (Login), que abren la misma pantalla ([LegalSheetHost]).
 */
enum class LegalSheet { Privacy, Terms }

/** El texto del documento en el idioma de los recursos ([language] = `ds_language_tag`): inglés o, si no, español. */
internal fun LegalSheet.document(language: String): LegalDocument {
    val english = language == "en"
    return when (this) {
        LegalSheet.Privacy -> if (english) LegalTexts.privacyPolicyEn else LegalTexts.privacyPolicyEs
        LegalSheet.Terms -> if (english) LegalTexts.termsEn else LegalTexts.termsEs
    }
}

private val LINK = Regex("""\[([^\]\n]+)]\((https?://[^)\s]+)\)""")

/**
 * Markdown en línea de los textos de iOS, como lo pinta `Text(.init())` de SwiftUI: `**negrita**` (SemiBold) y
 * `[texto](url)` (enlace subrayado que abre el navegador). Lo demás queda tal cual.
 *
 * Como CommonMark, `**` abre si le sigue algo que no es espacio y cierra si le precede algo que no es espacio; un `**`
 * suelto se queda como texto (la política en español trae uno en «tratados:** ID»). Dentro de `buildAnnotatedString`,
 * un `length` suelto es el del Builder, no el del texto: por eso [source].
 */
internal fun String.parseLegalMarkdown(): AnnotatedString {
    val source = this
    fun opensAt(p: Int) = p + 2 < source.length && !source[p + 2].isWhitespace()
    fun closesAt(p: Int) = !source[p - 1].isWhitespace()
    val linkStyles = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))
    return buildAnnotatedString {
        var i = 0
        while (i < source.length) {
            var open = source.indexOf("**", i)
            while (open >= 0 && !opensAt(open)) open = source.indexOf("**", open + 2)
            var close = if (open < 0) -1 else source.indexOf("**", open + 2)
            while (close >= 0 && !closesAt(close)) close = source.indexOf("**", close + 2)
            if (close < 0) open = -1
            val link = LINK.find(source, i)
            when {
                link != null && (open < 0 || link.range.first < open) -> {
                    append(source.substring(i, link.range.first))
                    withLink(LinkAnnotation.Url(link.groupValues[2], linkStyles)) { append(link.groupValues[1]) }
                    i = link.range.last + 1
                }
                open >= 0 -> {
                    append(source.substring(i, open))
                    val start = length
                    append(source.substring(open + 2, close))
                    addStyle(SpanStyle(fontWeight = FontWeight.SemiBold), start, length)
                    i = close + 2
                }
                else -> {
                    append(source.substring(i))
                    i = source.length
                }
            }
        }
    }
}
