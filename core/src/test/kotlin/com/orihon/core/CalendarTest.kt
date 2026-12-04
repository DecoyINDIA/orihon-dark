package com.orihon.core

import java.time.LocalDate
import java.time.MonthDay
import java.time.Year
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

internal fun catalogueFixture(): Catalogue = Catalogue.fromCsv(
    requireNotNull(Catalogue::class.java.getResourceAsStream("/orihon_almanac_2028.csv")) {
        "Canonical catalogue test resource is missing"
    }.bufferedReader().use { it.readText() },
)

class CalendarTest {
    private val catalogue = catalogueFixture()

    @Test fun `canonical catalogue retains all species and number labels`() {
        assertEquals(366, catalogue.folds.size)
        assertEquals("Red-crowned Crane", catalogue.fold(1).name)
        assertEquals("No. 001", catalogue.fold(1).id)
        assertEquals("Red-eyed Tree Frog", catalogue.fold(60).name)
        assertEquals("Arctic Tern", catalogue.fold(366).name)
        assertEquals(mapOf("Bird" to 100, "Animal" to 110, "Insect" to 66, "Flower" to 90), catalogue.folds.groupingBy { it.family }.eachCount())
    }

    @Test fun `every date in both hemispheres maps exactly once across ordinary leap and century years`() {
        for (year in listOf(2027, 2028, 2029, 2030, 2100, 2400)) for (hemisphere in Hemisphere.entries) {
            val entries = catalogue.entries(year, hemisphere)
            assertEquals(Year.of(year).length(), entries.size)
            assertEquals(entries.size, entries.map { it.fold.number }.distinct().size)
            for ((index, entry) in entries.withIndex()) {
                assertEquals(LocalDate.of(year, 1, 1).plusDays(index.toLong()), entry.date)
                assertEquals(entry.fold, catalogue.foldOn(entry.date, hemisphere))
                assertEquals(MonthDay.from(entry.date), entry.fold.monthDay(hemisphere))
            }
            assertEquals(1, catalogue.foldOn(LocalDate.of(year, 1, 1), hemisphere).number)
            assertEquals(366, catalogue.foldOn(LocalDate.of(year, 12, 31), hemisphere).number)
            assertEquals(Year.isLeap(year.toLong()), entries.any { it.fold.number == 60 })
            if (Year.isLeap(year.toLong())) assertEquals(60, catalogue.foldOn(LocalDate.of(year, 2, 29), hemisphere).number)
        }
    }

    @Test fun `march number does not drift after skipped leap day`() {
        for (year in listOf(2027, 2028, 2029, 2100, 2400)) {
            assertEquals(61, catalogue.foldOn(LocalDate.of(year, 3, 1), Hemisphere.NORTH).number)
        }
        assertEquals(2, catalogue.foldOn(LocalDate.of(2028, 7, 3), Hemisphere.SOUTH).number)
    }

    @Test fun `year book never exposes future folds with future opened records`() {
        val today = LocalDate.of(2028, 6, 1)
        val opened = setOf(today.minusDays(1), today.plusDays(1))
        for (hemisphere in Hemisphere.entries) {
            val pages = YearBook.pages(catalogue, 2028, today, hemisphere, opened)
            assertTrue(pages.filter { it.date!! > today }.all { it.status == YearBookStatus.FUTURE && it.fold == null })
            assertEquals(YearBookStatus.OPENED, pages.single { it.date == today.minusDays(1) }.status)
            assertEquals(YearBookStatus.TODAY, pages.single { it.date == today }.status)
        }
    }

    @Test fun `missed pages can be revisited while future pages stay blank`() {
        val today = LocalDate.of(2028, 1, 3)
        val pages = YearBook.pages(catalogue, 2028, today, Hemisphere.NORTH, setOf(today.minusDays(2)))
        assertEquals(1, pages[0].fold!!.number)
        assertEquals(YearBookStatus.MISSED, pages[1].status)
        assertEquals(2, pages[1].fold!!.number)
        assertNull(pages[3].fold)
    }

    @Test fun `non-leap year book keeps a distinct awaiting placeholder`() {
        val pages = YearBook.pages(catalogue, 2100, LocalDate.of(2100, 12, 31), Hemisphere.SOUTH, emptySet())
        assertEquals(366, pages.size)
        val leap = pages.single { it.status == YearBookStatus.AWAITING_LEAP_DAY }
        assertEquals(MonthDay.of(2, 29), leap.monthDay)
        assertNull(leap.date)
        assertNull(leap.fold)
        assertEquals(1, pages.count { it.date == LocalDate.of(2100, 2, 28) })
    }

    @Test fun `past edition exposes its past pages and future edition remains blank`() {
        val today = LocalDate.of(2029, 1, 1)
        assertTrue(YearBook.pages(catalogue, 2028, today, Hemisphere.NORTH, emptySet()).all { it.fold != null })
        assertTrue(YearBook.pages(catalogue, 2030, today, Hemisphere.NORTH, emptySet()).all { it.fold == null })
    }

    @Test fun `CSV parser handles escaped quotes commas and multiline fields`() {
        assertEquals(listOf(listOf("a", "b"), listOf("one, two", "a \"quote\"\nand a line")), Csv.rows("a,b\r\n\"one, two\",\"a \"\"quote\"\"\nand a line\"\r\n"))
    }

    @Test(expected = IllegalArgumentException::class) fun `CSV parser rejects unterminated strings`() { Csv.rows("a,\"unfinished") }
    @Test(expected = IllegalArgumentException::class) fun `catalogue rejects duplicate numbers`() {
        Catalogue.fromFolds(catalogue.folds.dropLast(1) + catalogue.fold(1))
    }
    @Test(expected = IllegalArgumentException::class) fun `catalogue rejects drifted date labels`() {
        Catalogue.fromFolds(catalogue.folds.map { if (it.number == 2) it.copy(northDate = MonthDay.of(1, 3)) else it })
    }

    @Test fun `hemisphere suggestion does not require location permission`() {
        assertEquals(Hemisphere.NORTH, Hemisphere.suggested(ZoneId.of("Asia/Kolkata")))
        assertEquals(Hemisphere.SOUTH, Hemisphere.suggested(ZoneId.of("Australia/Sydney")))
        assertEquals(Hemisphere.SOUTH, Hemisphere.suggested(ZoneId.of("America/Sao_Paulo")))
        assertEquals(Hemisphere.NORTH, Hemisphere.suggested(ZoneId.of("Pacific/Honolulu")))
    }
}
