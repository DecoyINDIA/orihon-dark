package com.orihon.core

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class PageTurnTest {
    private val catalogue = catalogueFixture()
    private val first = LocalDate.of(2028, 1, 1)
    private val active = ActivePage(2028, 1, first)
    private val all = (1..366).toSet()
    private fun select(
        date: LocalDate = first.plusDays(1),
        available: Set<Int> = all,
        activePage: ActivePage? = active,
        mode: RotationMode = RotationMode.ALMANAC,
    ) = DailyPageSelector.select(
        catalogue, 2028, date, Hemisphere.NORTH, mode,
        available, activePage, 9L,
    )

    @Test fun `wallpaper automatically selects the next day`() {
        assertEquals(PageStatus.READY, select().status)
        assertEquals(2, select().active!!.foldNumber)
    }
    @Test fun `past edition switches to shuffle at rollover`() {
        val result = select(date = LocalDate.of(2029, 1, 1))
        assertEquals(RotationMode.SHUFFLE, result.mode)
        assertEquals(2028, result.active!!.editionYear)
        assertEquals(2029, result.shuffleState!!.cycleYear)
    }
    @Test fun `future edition cannot expose tomorrow`() {
        val result = select(date = LocalDate.of(2027, 12, 31), activePage = null)
        assertNull(result.active)
        assertNull(result.expectedFoldNumber)
        assertEquals(PageStatus.EDITION_NOT_STARTED, result.status)
    }
    @Test fun `missing asset keeps actual old label separate from expected fold`() {
        val result = select(available = setOf(1))
        assertEquals(PageStatus.UPDATE_REQUIRED, result.status)
        assertEquals(1, result.active!!.foldNumber)
        assertEquals(2, result.expectedFoldNumber)
        assertTrue(result.needsUpdate)
    }
    @Test fun `no available content returns explicit empty state`() {
        val result = select(available = emptySet(), activePage = null)
        assertNull(result.active)
        assertEquals(PageStatus.NO_CONTENT, result.status)
        assertEquals(2, result.expectedFoldNumber)
    }
    @Test fun `wallpaper can select the Shuffle deck`() {
        val result = select(mode = RotationMode.SHUFFLE)
        assertEquals(RotationMode.SHUFFLE, result.mode)
        assertEquals(result.active!!.foldNumber, result.shuffleState!!.lastFoldNumber)
    }
}
