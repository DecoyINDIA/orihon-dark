package com.orihon.app.data

import java.time.LocalDate
import java.util.Locale

/** A translation identifies the exact English editorial revision it was reviewed against. */
internal data class CatalogueTranslation(
    val edition: Int,
    val foldNo: Int,
    val foldId: String,
    val family: String,
    val sourceName: String,
    val sourceFieldNote: String,
    val fieldNoteSource: String,
    val name: String?,
    val fieldNote: String?,
    val status: String,
    val nativeReviewer: String?,
    val reviewedOn: String?,
) {
    fun applyTo(editionYear: Int, original: FoldContent, today: LocalDate): FoldContent {
        val reviewDate = reviewedOn?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (status != "reviewed" || nativeReviewer.isNullOrBlank() || reviewDate == null || reviewDate > today ||
            name.isNullOrBlank() || fieldNote.isNullOrBlank()) return original
        if (fieldNote.codePointCount(0, fieldNote.length) >= 120) return original
        if (edition != editionYear || foldNo != original.fold.number || foldId != original.fold.id ||
            family != original.fold.family || sourceName != original.fold.name ||
            sourceFieldNote != original.note || fieldNoteSource != original.noteSource) return original
        // A translated note cannot invent a fact where the English source is still missing.
        if (original.note.isBlank() || !original.noteSource.startsWith("https://")) return original
        return original.copy(displayName = name, note = fieldNote)
    }
}

internal data class CatalogueTranslationDocument(
    val schemaVersion: Int,
    val locale: String,
    val entries: List<CatalogueTranslation>,
)

/** Immutable English sources; display maps reload when Android's configured locales change. */
internal class CatalogueLocalizer(
    private val english: Map<Int, Map<Int, FoldContent>>,
    private val configurationLocales: () -> String,
    private val readDocument: (String) -> CatalogueTranslationDocument?,
    private val today: () -> LocalDate = LocalDate::now,
) {
    private var cachedLocales: String? = null
    private var cachedDate: LocalDate? = null
    private var localized: Map<Int, Map<Int, FoldContent>> = english

    @Synchronized
    fun content(edition: Int): Map<Int, FoldContent> {
        val locales = configurationLocales()
        val date = today()
        if (cachedLocales != locales || cachedDate != date) {
            val locale = preferredLocale(locales)
            val document = locale?.let { runCatching { readDocument(it) }.getOrNull() }
                ?.takeIf { it.schemaVersion == 1 && it.locale == locale }
            val rows = document?.entries.orEmpty()
            // Conflicting duplicate identities must not silently select one translation.
            val unique = rows.map { it.edition to it.foldNo }.distinct().size == rows.size
            val byIdentity = if (unique) rows.associateBy { it.edition to it.foldNo } else emptyMap()
            localized = english.mapValues { (year, entries) ->
                entries.mapValues { (number, entry) -> byIdentity[year to number]?.applyTo(year, entry, date) ?: entry }
            }
            cachedLocales = locales
            cachedDate = date
        }
        return localized[edition].orEmpty()
    }

    companion object {
        /** English preference wins over lower-priority languages; unsupported tags fall back. */
        fun preferredLocale(tags: String): String? {
            for (tag in tags.split(',')) {
                val language = Locale.forLanguageTag(tag.trim()).language.lowercase(Locale.ROOT)
                if (language == "en") return null
                when (language) {
                    "hi", "es", "de", "fr", "ja" -> return language
                    "pt" -> return "pt-BR" // The only specified Portuguese edition is Brazilian.
                    "id", "in" -> return "id"
                }
            }
            return null
        }
    }
}
