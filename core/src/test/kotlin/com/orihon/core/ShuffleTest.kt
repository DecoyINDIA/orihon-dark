package com.orihon.core

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ShuffleTest {
    private val ids = (1..366).toSet()
    private val start = LocalDate.of(2028, 1, 1)

    @Test fun `all 366 days draw different folds and recomposition cannot advance the deck`() {
        var state: ShuffleState? = null
        val seen = mutableSetOf<Int>()
        repeat(366) { day ->
            val date = start.plusDays(day.toLong())
            val result = ShuffleEngine.advance(date, 2028, ids, 781L, state)
            assertEquals(ShuffleStatus.SELECTED, result.status)
            assertTrue(seen.add(result.foldNumber!!))
            val repeated = ShuffleEngine.advance(date, 2028, ids, 781L, result.state)
            assertEquals(ShuffleStatus.ALREADY_SELECTED, repeated.status)
            assertEquals(result.state, repeated.state)
            assertEquals(result.foldNumber, repeated.foldNumber)
            state = repeated.state
        }
        assertEquals(ids, seen)
    }

    @Test fun `next year may repeat but starts another distinct deterministic order`() {
        val old = ShuffleState(2028, 2028, 9L, ids, LocalDate.of(2028, 12, 31), 366)
        val next = ShuffleEngine.advance(LocalDate.of(2029, 1, 1), 2028, ids, 9L, old)
        assertEquals(ShuffleStatus.SELECTED, next.status)
        assertEquals(2029, next.state.cycleYear)
        assertEquals(1, next.state.usedNumbers.size)
        assertNotEquals(ShuffleEngine.order(2028, 2028, 9L), ShuffleEngine.order(2028, 2029, 9L))
    }

    @Test fun `missed days do not burn unseen folds`() {
        val first = ShuffleEngine.advance(start, 2028, ids, 1L)
        val later = ShuffleEngine.advance(start.plusDays(170), 2028, ids, 1L, first.state)
        assertEquals(2, later.state.usedNumbers.size)
        assertEquals(ShuffleEngine.order(2028, 2028, 1L)[1], later.foldNumber)
    }

    @Test fun `new content joins without resetting seen pages`() {
        val first = ShuffleEngine.advance(start, 2028, setOf(1, 35), 27L)
        val second = ShuffleEngine.advance(start.plusDays(1), 2028, setOf(1, 35), 27L, first.state)
        val waiting = ShuffleEngine.advance(start.plusDays(2), 2028, setOf(1, 35), 27L, second.state)
        assertEquals(ShuffleStatus.WAITING_FOR_CONTENT, waiting.status)
        assertEquals(second.foldNumber, waiting.foldNumber)
        assertEquals(second.state, waiting.state)
        val updated = ShuffleEngine.advance(start.plusDays(2), 2028, ids, 27L, waiting.state)
        assertEquals(ShuffleStatus.SELECTED, updated.status)
        assertFalse(updated.foldNumber in setOf(1, 35))
        assertEquals(3, updated.state.usedNumbers.size)
    }

    @Test fun `clock rollback cannot reset or consume a page`() {
        val first = ShuffleEngine.advance(start.plusDays(1), 2028, ids, 1L)
        for (date in listOf(start, start.minusDays(1))) {
            val rolled = ShuffleEngine.advance(date, 2028, ids, 99L, first.state)
            assertEquals(ShuffleStatus.DATE_ROLLED_BACK, rolled.status)
            assertEquals(first.state, rolled.state)
        }
    }

    @Test fun `fully exhausted edition stays put until next year`() {
        val state = ShuffleState(2028, 2028, 1L, ids, LocalDate.of(2028, 12, 30), 50)
        val result = ShuffleEngine.advance(LocalDate.of(2028, 12, 31), 2028, ids, 1L, state)
        assertEquals(ShuffleStatus.EXHAUSTED, result.status)
        assertEquals(50, result.foldNumber)
        assertEquals(state, result.state)
    }

    @Test fun `empty content is explicit and does not consume a page`() {
        val result = ShuffleEngine.advance(start, 2028, emptySet(), 3L)
        assertNull(result.foldNumber)
        assertTrue(result.state.usedNumbers.isEmpty())
        assertEquals(ShuffleStatus.WAITING_FOR_CONTENT, result.status)
    }

    @Test fun `empty future-dated deck can recover after correcting the clock`() {
        val empty = ShuffleEngine.advance(start.plusYears(1), 2028, emptySet(), 3L)
        val corrected = ShuffleEngine.advance(start, 2028, ids, 3L, empty.state)
        assertEquals(ShuffleStatus.SELECTED, corrected.status)
        assertEquals(2028, corrected.state.cycleYear)
    }

    @Test fun `first shuffle can exclude lived Almanac pages without inventing a past draw`() {
        val history = setOf(1, 35, 189)
        val initial = ShuffleState(2028, 2028, 9L, usedNumbers = history)
        val result = ShuffleEngine.advance(start, 2028, ids, 9L, initial)
        assertEquals(ShuffleStatus.SELECTED, result.status)
        assertFalse(result.foldNumber in history)
        assertEquals(4, result.state.usedNumbers.size)
        val rolled = ShuffleEngine.advance(start.minusDays(1), 2028, ids, 9L, initial)
        assertEquals(ShuffleStatus.DATE_ROLLED_BACK, rolled.status)
    }

    @Test fun `deck order remains compatible with saved installation seeds`() {
        assertEquals(
            listOf(365, 109, 247, 351, 286, 346, 25, 213, 180, 267, 184, 251, 241, 114, 208),
            ShuffleEngine.order(2028, 2028, 99L).take(15),
        )
    }

    @Test fun `deck is stable and changes between users and editions`() {
        assertEquals(ShuffleEngine.order(2028, 2028, 99L), ShuffleEngine.order(2028, 2028, 99L))
        assertNotEquals(ShuffleEngine.order(2028, 2028, 99L), ShuffleEngine.order(2028, 2028, 100L))
        assertNotEquals(ShuffleEngine.order(2028, 2028, 99L), ShuffleEngine.order(2029, 2028, 99L))
    }
}


class ShuffleHistoryTest {
    private val date = LocalDate.of(2028, 6, 1)
    private val all = (1..366).toSet()

    @Test fun `first Shuffle excludes previously opened Almanac folds`() {
        val history = mapOf(date.minusDays(2) to 1, date.minusDays(1) to 35)
        val state = ShuffleHistory.resume(2028, date, 3L, null, history, setOf(189), all)
        assertNull(state.lastDate)
        val selected = ShuffleEngine.advance(date, 2028, all, 3L, state)
        assertFalse(selected.foldNumber in setOf(1, 35, 189))
        assertEquals(4, selected.state.usedNumbers.size)
    }

    @Test fun `opening Today keeps its proposed page stable across mode switch and process recreation`() {
        val first = ShuffleEngine.advance(date, 2028, all, 3L)
        val opened = mapOf(date to first.foldNumber!!)
        val resumed = ShuffleHistory.resume(2028, date, 3L, null, opened, opened.values.toSet(), all)
        val selected = ShuffleEngine.advance(date, 2028, all, 3L, resumed)
        assertEquals(ShuffleStatus.ALREADY_SELECTED, selected.status)
        assertEquals(first.foldNumber, selected.foldNumber)
        assertEquals(1, selected.state.usedNumbers.size)
    }

    @Test fun `actual current-day Shuffle draw wins over later history edits`() {
        val state = ShuffleState(2028, 2028, 3L, setOf(1), date, 1)
        val resumed = ShuffleHistory.resume(2028, date, 3L, state, mapOf(date to 35), setOf(35), all)
        assertEquals(1, resumed.lastFoldNumber)
        assertEquals(setOf(1, 35), resumed.usedNumbers)
    }

    @Test fun `previous calendar year subjects do not exhaust the new year`() {
        val old = ShuffleState(2028, 2028, 3L, all, LocalDate.of(2028, 12, 31), 1)
        val today = LocalDate.of(2029, 1, 2)
        val resumed = ShuffleHistory.resume(2028, today, 3L, old,
            mapOf(LocalDate.of(2028, 6, 1) to 35, today.minusDays(1) to 189), setOf(189), all)
        assertEquals(2029, resumed.cycleYear)
        assertEquals(setOf(189), resumed.usedNumbers)
        assertNull(resumed.lastDate)
    }

    @Test fun `history cannot overwrite a future-dated deck after clock rollback`() {
        val future = ShuffleState(2028, 2028, 3L, setOf(35), date.plusDays(1), 35)
        val resumed = ShuffleHistory.resume(2028, date, 3L, future, mapOf(date to 1), setOf(1), all)
        assertEquals(date.plusDays(1), resumed.lastDate)
        assertEquals(35, resumed.lastFoldNumber)
        assertEquals(ShuffleStatus.DATE_ROLLED_BACK, ShuffleEngine.advance(date, 2028, all, 3L, resumed).status)
    }

    @Test fun `switching edition cannot import another editions persisted deck`() {
        val other = ShuffleState(2027, 2028, 3L, setOf(35), date, 35)
        val resumed = ShuffleHistory.resume(2028, date, 3L, other, emptyMap(), emptySet(), all)
        assertEquals(2028, resumed.editionYear)
        assertTrue(resumed.usedNumbers.isEmpty())
    }
}
