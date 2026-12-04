package com.orihon.core

import java.time.LocalDate

enum class RotationMode { ALMANAC, SHUFFLE }
data class ActivePage(val editionYear: Int, val foldNumber: Int, val selectedOn: LocalDate)
enum class PageStatus { READY, UPDATE_REQUIRED, NO_CONTENT, EDITION_NOT_STARTED, EDITION_ENDED, SHUFFLE_EXHAUSTED, CLOCK_ROLLED_BACK }
data class PageSelection(
    val active: ActivePage?,
    val expectedFoldNumber: Int?,
    val mode: RotationMode,
    val status: PageStatus,
    val shuffleState: ShuffleState? = null,
) {
    val needsUpdate: Boolean get() = status == PageStatus.UPDATE_REQUIRED || status == PageStatus.NO_CONTENT
}

object DailyPageSelector {
    /**
     * Call for wallpaper selection, not for a future-art preview. Persist active and shuffleState
     * together after a successful wallpaper change. Today UI may show expectedFoldNumber separately.
     */
    fun select(
        catalogue: Catalogue,
        editionYear: Int,
        today: LocalDate,
        hemisphere: Hemisphere,
        requestedMode: RotationMode,
        availableIds: Set<Int>,
        active: ActivePage?,
        seed: Long,
        shuffleState: ShuffleState? = null,
    ): PageSelection {
        val currentActive = active?.takeIf { it.editionYear == editionYear && it.foldNumber in availableIds }
        if (today.year < editionYear) {
            return PageSelection(currentActive, null, RotationMode.ALMANAC, PageStatus.EDITION_NOT_STARTED, shuffleState)
        }
        val effectiveMode = if (today.year > editionYear) RotationMode.SHUFFLE else requestedMode
        if (effectiveMode == RotationMode.SHUFFLE) {
            val result = ShuffleEngine.advance(today, editionYear, availableIds, seed, shuffleState)
            val selection = when (result.status) {
                ShuffleStatus.SELECTED, ShuffleStatus.ALREADY_SELECTED -> result.foldNumber?.let {
                    if (it in availableIds) ActivePage(editionYear, it, result.state.lastDate ?: today) else currentActive
                }
                else -> currentActive
            }
            val status = when (result.status) {
                ShuffleStatus.SELECTED, ShuffleStatus.ALREADY_SELECTED -> if (selection != null) PageStatus.READY else PageStatus.UPDATE_REQUIRED
                ShuffleStatus.EXHAUSTED -> PageStatus.SHUFFLE_EXHAUSTED
                ShuffleStatus.WAITING_FOR_CONTENT -> if (currentActive == null) PageStatus.NO_CONTENT else PageStatus.UPDATE_REQUIRED
                ShuffleStatus.DATE_ROLLED_BACK -> PageStatus.CLOCK_ROLLED_BACK
            }
            return PageSelection(selection, result.foldNumber, effectiveMode, status, result.state)
        }
        val expected = catalogue.foldOn(today, hemisphere)
        return if (expected.number in availableIds) {
            PageSelection(ActivePage(editionYear, expected.number, today), expected.number, effectiveMode, PageStatus.READY, shuffleState)
        } else {
            PageSelection(currentActive, expected.number, effectiveMode, if (currentActive == null) PageStatus.NO_CONTENT else PageStatus.UPDATE_REQUIRED, shuffleState)
        }
    }
}
