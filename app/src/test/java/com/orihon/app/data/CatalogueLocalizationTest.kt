package com.orihon.app.data

import com.orihon.core.Fold
import java.time.LocalDate
import java.time.MonthDay
import org.junit.Assert.*
import org.junit.Test

class CatalogueLocalizationTest {
    private val today = LocalDate.of(2028, 1, 2)
    private val english = FoldContent(
        fold = Fold(1, "Red-crowned Crane", "Bird", MonthDay.of(1, 1), MonthDay.of(1, 1), "kozo", "beni"),
        note = "An English test note.", noteSource = "https://example.test/crane", artAvailable = true, artStatus = "approved",
    )
    // Synthetic fixture labels are test data only, never packaged translations or review evidence.
    private val reviewed = CatalogueTranslation(2028, 1, english.fold.id, "Bird", english.fold.name,
        english.note, english.noteSource, "Translated fixture name", "Translated fixture note.",
        "reviewed", "Test fixture reviewer", "2028-01-01")

    private fun document(row: CatalogueTranslation = reviewed, locale: String = "fr") =
        CatalogueTranslationDocument(1, locale, listOf(row))

    @Test fun `reviewed display text preserves canonical identity and source URL`() {
        val localized = reviewed.applyTo(2028, english, today)
        assertEquals("Translated fixture name", localized.displayName)
        assertEquals("Translated fixture note.", localized.note)
        assertSame(english.fold, localized.fold)
        assertEquals(english.noteSource, localized.noteSource)
        assertEquals(english.assetDirectory, localized.assetDirectory)
        assertEquals("Red-crowned Crane", localized.fold.name)
    }

    @Test fun `unreviewed or incomplete review evidence keeps English`() {
        val rejected = listOf(
            reviewed.copy(status = "draft"), reviewed.copy(nativeReviewer = null),
            reviewed.copy(reviewedOn = "not a date"), reviewed.copy(reviewedOn = "2028-01-03"),
            reviewed.copy(name = " "), reviewed.copy(fieldNote = null), reviewed.copy(fieldNote = "x".repeat(120)),
        )
        rejected.forEach { assertSame(english, it.applyTo(2028, english, today)) }
        assertEquals("x".repeat(119), reviewed.copy(fieldNote = "x".repeat(119)).applyTo(2028, english, today).note)
    }

    @Test fun `changed identity English note or source rejects stale translations`() {
        val rejected = listOf(
            reviewed.copy(edition = 2027), reviewed.copy(foldNo = 2), reviewed.copy(foldId = "No. 002"),
            reviewed.copy(family = "Flower"), reviewed.copy(sourceName = "Old species name"),
            reviewed.copy(sourceFieldNote = "Old English note."), reviewed.copy(fieldNoteSource = "https://example.test/other"),
        )
        rejected.forEach { assertSame(english, it.applyTo(2028, english, today)) }
        val unsourced = english.copy(note = "", noteSource = "")
        assertSame(unsourced, reviewed.copy(sourceFieldNote = "", fieldNoteSource = "").applyTo(2028, unsourced, today))
    }

    @Test fun `missing wrong locale and duplicate documents keep English`() {
        val invalid = listOf(null, document(locale = "es"), document().copy(schemaVersion = 2),
            document().copy(entries = listOf(reviewed, reviewed)))
        invalid.forEach { candidate ->
            val localizer = CatalogueLocalizer(mapOf(2028 to mapOf(1 to english)), { "fr-CA" }, { candidate }, { today })
            assertSame(english, localizer.content(2028)[1])
        }
    }

    @Test fun `configuration change reloads display maps and English preference clears them`() {
        var configured = "fr-CA,en-US"
        val loads = mutableListOf<String>()
        val localizer = CatalogueLocalizer(mapOf(2028 to mapOf(1 to english)), { configured }, { locale ->
            loads += locale
            document(reviewed.copy(name = "$locale fixture name"), locale)
        }, { today })
        assertEquals("fr fixture name", localizer.content(2028)[1]?.displayName)
        localizer.content(2028)
        assertEquals(listOf("fr"), loads)
        configured = "de-DE,en-US"
        assertEquals("de fixture name", localizer.content(2028)[1]?.displayName)
        assertEquals(listOf("fr", "de"), loads)
        configured = "en-US,fr"
        assertSame(english, localizer.content(2028)[1])
        assertEquals(listOf("fr", "de"), loads)
        assertEquals("pt-BR", CatalogueLocalizer.preferredLocale("pt-BR"))
    }

    @Test fun `Prelude and main edition never share a translated editorial revision`() {
        val prelude = english.copy(note = "A distinct Prelude note.", assetDirectory = "prelude-2027/001")
        val localizer = CatalogueLocalizer(mapOf(2028 to mapOf(1 to english), 2027 to mapOf(1 to prelude)),
            { "fr" }, { document() }, { today })
        assertEquals("Translated fixture name", localizer.content(2028)[1]?.displayName)
        assertSame(prelude, localizer.content(2027)[1])
    }
}
