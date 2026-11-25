package com.hitbosss.presentation.feature.settings

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

/** Países ISO 3166-1 alfa-2: la lista de la ficha y de Editar perfil, el buscador y la etiqueta del campo. */
object CountryData {
    data class Country(val code: String, val name: String)

    /**
     * Etiqueta del campo País de Editar perfil (SET-01.1): «ES (España)», el código en mayúsculas y el nombre en [locale]
     * (el idioma de la app). Vacía sin país; un código que el sistema no conoce, solo el código.
     */
    fun label(code: String, locale: Locale): String {
        if (code.isBlank()) return ""
        val upper = code.uppercase(Locale.ROOT)
        val name = runCatching { Locale.Builder().setRegion(upper).build().getDisplayCountry(locale) }.getOrDefault("")
        return if (name.isBlank() || name.equals(upper, ignoreCase = true)) upper else "$upper ($name)"
    }

    /**
     * Los países ISO 3166-1 alfa-2 con el nombre en [locale] (el idioma de la app) y el código **en mayúsculas**, como lo
     * pide el API (`countryCode`), en el orden alfabético de ese idioma (la «Ñ» y las tildes donde tocan).
     */
    fun countries(locale: Locale): List<Country> {
        val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
        return Locale.getISOCountries()
            .map { Country(it.uppercase(Locale.ROOT), Locale.Builder().setRegion(it).build().getDisplayCountry(locale)) }
            .filter { it.name.isNotBlank() && !it.name.equals(it.code, ignoreCase = true) }
            .sortedWith { a, b -> collator.compare(a.name, b.name) }
    }

    /**
     * Buscador de país (login.md LOG-06.7): sin distinguir mayúsculas ni tildes, por nombre (que contenga lo escrito) o
     * por código (igual). Primero los que empiezan por lo escrito y después el resto, cada grupo en el orden de [countries].
     * Vacío o solo espacios: ninguno.
     */
    fun search(countries: List<Country>, query: String): List<Country> {
        val q = fold(query.trim())
        if (q.isEmpty()) return emptyList()
        val matches = countries.filter { fold(it.name).contains(q) || it.code.equals(q, ignoreCase = true) }
        val (starting, rest) = matches.partition { fold(it.name).startsWith(q) || it.code.equals(q, ignoreCase = true) }
        return starting + rest
    }

    /** Minúsculas y sin tildes («España» → «espana»). */
    private fun fold(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD).replace(DIACRITICS, "").lowercase(Locale.ROOT)

    private val DIACRITICS = Regex("\\p{Mn}+")
}
