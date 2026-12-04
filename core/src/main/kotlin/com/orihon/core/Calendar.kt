package com.orihon.core

import java.time.LocalDate
import java.time.MonthDay
import java.time.Year
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class Hemisphere {
    NORTH, SOUTH;

    companion object {
        /** A suggestion only. Some timezones span the equator; onboarding always allows a choice. */
        fun suggested(zone: ZoneId): Hemisphere {
            val id = zone.id
            val southern = id.startsWith("Australia/") || id.startsWith("America/Argentina/") || id in setOf(
                "Pacific/Auckland", "Pacific/Chatham", "Pacific/Fiji", "Pacific/Tongatapu", "Pacific/Noumea",
                "Pacific/Tahiti", "Pacific/Gambier", "Pacific/Pitcairn", "Pacific/Apia", "Pacific/Pago_Pago",
                "Pacific/Rarotonga", "Pacific/Galapagos", "Pacific/Marquesas", "Pacific/Port_Moresby",
                "Pacific/Guadalcanal", "Pacific/Efate", "Indian/Mauritius", "Indian/Reunion", "Indian/Antananarivo",
                "Indian/Mahe", "Indian/Christmas", "Indian/Cocos", "Indian/Comoro", "Indian/Mayotte",
                "Africa/Johannesburg", "Africa/Windhoek", "Africa/Maseru", "Africa/Mbabane", "Africa/Maputo",
                "Africa/Gaborone", "Africa/Harare", "Africa/Lusaka", "Africa/Lubumbashi", "Africa/Dar_es_Salaam",
                "Africa/Kigali", "Africa/Bujumbura", "Africa/Blantyre", "Africa/Nairobi", "Africa/Luanda",
                "America/Sao_Paulo", "America/Campo_Grande", "America/Cuiaba", "America/Bahia",
                "America/Fortaleza", "America/Recife", "America/Maceio", "America/Araguaina", "America/Belem",
                "America/Santarem", "America/Manaus", "America/Porto_Velho", "America/Rio_Branco",
                "America/Santiago", "America/Punta_Arenas", "America/Lima", "America/La_Paz",
                "America/Asuncion", "America/Montevideo", "America/Guayaquil", "Antarctica/McMurdo",
            )
            return if (southern) SOUTH else NORTH
        }
    }
}

data class Fold(
    val number: Int,
    val name: String,
    val family: String,
    val northDate: MonthDay,
    val southDate: MonthDay,
    val paperPrimary: String,
    val paperAccent: String? = null,
    val pose: String = "",
    val draftFieldNote: String = "",
    val provenance: String = "",
    val nativeRegion: String = "",
    val peakBloomMonthNorth: Int? = null,
    val anchor: String = "",
) {
    val id: String get() = "No. ${number.toString().padStart(3, '0')}"
    fun monthDay(hemisphere: Hemisphere): MonthDay = if (hemisphere == Hemisphere.NORTH) northDate else southDate
    fun dateIn(year: Int, hemisphere: Hemisphere): LocalDate? {
        val day = monthDay(hemisphere)
        // MonthDay.atYear silently moves 29 February to 28 February. Never use it without this check.
        return if (day.isValidYear(year)) day.atYear(year) else null
    }
}

data class DatedFold(val date: LocalDate, val fold: Fold)

class Catalogue private constructor(folds: List<Fold>) {
    val folds: List<Fold> = folds.sortedBy { it.number }.toList()
    private val byNumber = this.folds.associateBy { it.number }
    private val north = this.folds.associateBy { it.northDate }
    private val south = this.folds.associateBy { it.southDate }

    init {
        require(this.folds.size == 366 && byNumber.keys == (1..366).toSet()) { "An Edition must have 366 distinct fold numbers" }
        require(north.size == 366 && south.size == 366) { "Every month/day must map to exactly one fold in each hemisphere" }
        require(this.folds.map { it.name.lowercase(Locale.ROOT) }.distinct().size == 366) { "Fold names must be unique" }
        require(this.folds.all { it.name.isNotBlank() && it.family in setOf("Bird", "Animal", "Insect", "Flower") })
        val paperTokens = setOf("kozo", "washi", "kuro", "ai", "jade", "kraft", "gold", "sakura", "beni")
        require(this.folds.all { it.paperPrimary in paperTokens && (it.paperAccent == null || it.paperAccent in paperTokens) }) {
            "Only catalogue paper tokens may colour a subject"
        }
        require(this.folds.all { it.northDate.atYear(2000).dayOfYear == it.number }) { "Fold number must be the leap-year Northern date index" }
        for ((number, day) in listOf(1 to MonthDay.of(1, 1), 60 to MonthDay.of(2, 29), 366 to MonthDay.of(12, 31))) {
            require(fold(number).northDate == day && fold(number).southDate == day) { "The shared date anchors must remain pinned" }
        }
    }

    fun fold(number: Int): Fold = byNumber[number] ?: throw IllegalArgumentException("Unknown fold number: $number")
    fun foldOrNull(number: Int): Fold? = byNumber[number]
    fun foldOn(date: LocalDate, hemisphere: Hemisphere): Fold =
        (if (hemisphere == Hemisphere.NORTH) north else south).getValue(MonthDay.from(date))

    fun entries(year: Int, hemisphere: Hemisphere): List<DatedFold> = folds.mapNotNull { fold ->
        fold.dateIn(year, hemisphere)?.let { DatedFold(it, fold) }
    }.sortedBy { it.date }

    companion object {
        private val dateParser = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)
        fun fromFolds(folds: List<Fold>): Catalogue = Catalogue(folds)

        /** Reads the canonical handoff format; no Android or JSON library required. */
        fun fromCsv(csv: String): Catalogue {
            val rows = Csv.rows(csv.removePrefix("\uFEFF"))
            require(rows.isNotEmpty()) { "Empty catalogue" }
            val headers = rows.first()
            require(headers.distinct().size == headers.size) { "Duplicate catalogue column" }
            val required = setOf(
                "fold_no", "fold_id", "north_date", "south_date", "name", "family", "native_region",
                "peak_bloom_month_north", "paper_primary", "paper_accent", "pose", "anchor", "field_note_draft", "provenance",
            )
            require(headers.containsAll(required)) { "Missing catalogue columns: ${required - headers.toSet()}" }
            val positions = headers.withIndex().associate { it.value to it.index }
            val folds = rows.drop(1).filterNot { it.all(String::isBlank) }.mapIndexed { index, row ->
                require(row.size == headers.size) { "Wrong column count on catalogue row ${index + 2}" }
                fun value(name: String) = row[positions.getValue(name)]
                val number = value("fold_no").toInt()
                require(value("fold_id") == "No. ${number.toString().padStart(3, '0')}") { "Fold label disagrees with number" }
                Fold(
                    number = number,
                    name = value("name"),
                    family = value("family"),
                    northDate = MonthDay.parse(value("north_date"), dateParser),
                    southDate = MonthDay.parse(value("south_date"), dateParser),
                    paperPrimary = value("paper_primary"),
                    paperAccent = value("paper_accent").ifBlank { null },
                    pose = value("pose"),
                    draftFieldNote = value("field_note_draft"),
                    provenance = value("provenance"),
                    nativeRegion = value("native_region"),
                    peakBloomMonthNorth = value("peak_bloom_month_north").toIntOrNull(),
                    anchor = value("anchor"),
                )
            }
            return Catalogue(folds)
        }
    }
}

/** RFC 4180 fields including escaped quotes, CRLF, quoted commas, and multiline values. */
internal object Csv {
    fun rows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var closedQuote = false
        var index = 0
        fun endField() { row += field.toString(); field.setLength(0); closedQuote = false }
        fun endRow() { endField(); rows += row; row = mutableListOf() }
        while (index < input.length) {
            val char = input[index]
            if (quoted) {
                if (char == '"') {
                    if (index + 1 < input.length && input[index + 1] == '"') { field.append('"'); index++ }
                    else { quoted = false; closedQuote = true }
                } else field.append(char)
            } else when (char) {
                '"' -> { require(field.isEmpty() && !closedQuote) { "Quote inside unquoted CSV field" }; quoted = true }
                ',' -> endField()
                '\r', '\n' -> {
                    endRow()
                    if (char == '\r' && index + 1 < input.length && input[index + 1] == '\n') index++
                }
                else -> { require(!closedQuote) { "Characters after a closed CSV quote" }; field.append(char) }
            }
            index++
        }
        require(!quoted) { "Unterminated quoted CSV field" }
        if (field.isNotEmpty() || row.isNotEmpty() || closedQuote) endRow()
        return rows
    }
}

enum class YearBookStatus { OPENED, TODAY, MISSED, FUTURE, AWAITING_LEAP_DAY }
data class YearBookPage(
    val key: String,
    val date: LocalDate?,
    val monthDay: MonthDay,
    val status: YearBookStatus,
    /** Intentionally absent on future and non-leap placeholder pages. */
    val fold: Fold?,
)

object YearBook {
    fun pages(
        catalogue: Catalogue,
        editionYear: Int,
        today: LocalDate,
        hemisphere: Hemisphere,
        openedDates: Set<LocalDate>,
    ): List<YearBookPage> = catalogue.folds.map { fold ->
        val monthDay = fold.monthDay(hemisphere)
        val date = fold.dateIn(editionYear, hemisphere)
        val status = when {
            date == null -> YearBookStatus.AWAITING_LEAP_DAY
            date > today -> YearBookStatus.FUTURE
            date in openedDates -> YearBookStatus.OPENED
            date == today -> YearBookStatus.TODAY
            else -> YearBookStatus.MISSED
        }
        val visible = when (status) {
            YearBookStatus.OPENED, YearBookStatus.TODAY, YearBookStatus.MISSED -> fold
            YearBookStatus.FUTURE, YearBookStatus.AWAITING_LEAP_DAY -> null
        }
        YearBookPage("$editionYear-$monthDay", date, monthDay, status, visible)
    }.sortedBy { it.monthDay }

    fun openedCount(editionYear: Int, openedDates: Set<LocalDate>): Int = openedDates.count { it.year == editionYear }
    fun totalPages(editionYear: Int): Int = Year.of(editionYear).length()
}
