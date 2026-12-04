package com.orihon.core

import java.time.LocalDate

/** Persist one state per Edition. Dates and numbers, rather than bitmap paths, survive content updates. */
data class ShuffleState(
    val editionYear: Int,
    val cycleYear: Int,
    val seed: Long,
    val usedNumbers: Set<Int> = emptySet(),
    val lastDate: LocalDate? = null,
    val lastFoldNumber: Int? = null,
) {
    init {
        require(usedNumbers.all { it in 1..366 })
        require(lastFoldNumber == null || lastFoldNumber in usedNumbers)
        require((lastDate == null) == (lastFoldNumber == null))
        require(lastDate == null || lastDate.year == cycleYear)
    }
}

enum class ShuffleStatus { SELECTED, ALREADY_SELECTED, DATE_ROLLED_BACK, WAITING_FOR_CONTENT, EXHAUSTED }
data class ShuffleResult(val foldNumber: Int?, val state: ShuffleState, val status: ShuffleStatus)

object ShuffleEngine {
    /**
     * The same local day always returns the same page; missed days do not consume pages.
     * New content is merged by stable shuffled order without forgetting already seen folds.
     * Exhaustion holds the last page; the next calendar year starts a new non-repeating cycle.
     */
    fun advance(
        date: LocalDate,
        editionYear: Int,
        availableIds: Set<Int>,
        seed: Long,
        state: ShuffleState? = null,
    ): ShuffleResult {
        require(availableIds.all { it in 1..366 })
        val previous = state?.takeIf { it.editionYear == editionYear }
        // A backwards wall-clock change never resets a deck or consumes another page.
        if (previous != null && ((previous.lastDate != null && date < previous.lastDate) ||
                (date.year < previous.cycleYear && previous.usedNumbers.isNotEmpty()))) {
            return ShuffleResult(previous.lastFoldNumber, previous, ShuffleStatus.DATE_ROLLED_BACK)
        }
        val current = if (previous == null || date.year > previous.cycleYear ||
            (date.year < previous.cycleYear && previous.usedNumbers.isEmpty())) {
            ShuffleState(editionYear, date.year, seed)
        } else previous
        if (current.lastDate == date) return ShuffleResult(current.lastFoldNumber, current, ShuffleStatus.ALREADY_SELECTED)
        val number = order(editionYear, current.cycleYear, current.seed)
            .firstOrNull { it in availableIds && it !in current.usedNumbers }
        if (number == null) {
            val reason = if (current.usedNumbers.size == 366) ShuffleStatus.EXHAUSTED else ShuffleStatus.WAITING_FOR_CONTENT
            return ShuffleResult(current.lastFoldNumber, current, reason)
        }
        return ShuffleResult(
            number,
            current.copy(usedNumbers = current.usedNumbers + number, lastDate = date, lastFoldNumber = number),
            ShuffleStatus.SELECTED,
        )
    }

    /** Explicit stable PRNG: deck order cannot change when Kotlin's Random implementation changes. */
    fun order(editionYear: Int, cycleYear: Int, seed: Long): List<Int> {
        val random = SplitMix64(seed xor (editionYear.toLong() shl 32) xor cycleYear.toLong())
        val numbers = (1..366).toMutableList()
        for (i in numbers.lastIndex downTo 1) {
            val j = random.nextIndex(i + 1)
            val old = numbers[i]
            numbers[i] = numbers[j]
            numbers[j] = old
        }
        return numbers
    }

    private class SplitMix64(private var state: Long) {
        private fun nextLong(): Long {
            state += -7046029254386353131L
            var value = state
            value = (value xor (value ushr 30)) * -4658895280553007687L
            value = (value xor (value ushr 27)) * -7723592293110705685L
            return value xor (value ushr 31)
        }
        fun nextIndex(bound: Int): Int {
            // Rejection sampling avoids modulo bias, even though it would be tiny for 366 items.
            var bits: Long
            var remainder: Long
            do {
                bits = nextLong() ushr 1
                remainder = bits % bound
            } while (bits - remainder + bound - 1L < 0L)
            return remainder.toInt()
        }
    }
}

/** Reconcile lived pages from any mode before choosing a Shuffle page. This does not draw a page. */
object ShuffleHistory {
    fun resume(
        editionYear: Int,
        today: LocalDate,
        seed: Long,
        persisted: ShuffleState?,
        history: Map<LocalDate, Int>,
        livedIds: Set<Int>,
        availableIds: Set<Int>,
    ): ShuffleState {
        require(livedIds.all { it in 1..366 })
        require(history.values.all { it in 1..366 })
        val saved = persisted?.takeIf { it.editionYear == editionYear }
        val current = saved?.takeIf { it.cycleYear >= today.year } ?: ShuffleState(editionYear, today.year, seed)
        if (current.cycleYear > today.year) return current
        val thisYear = history.filterKeys { it.year == today.year }
        val merged = current.copy(usedNumbers = current.usedNumbers + livedIds + thisYear.values)
        val openedToday = thisYear[today]?.takeIf { it in availableIds }
        return if (openedToday != null && (merged.lastDate == null || merged.lastDate < today)) {
            merged.copy(usedNumbers = merged.usedNumbers + openedToday, lastDate = today, lastFoldNumber = openedToday)
        } else merged
    }
}
