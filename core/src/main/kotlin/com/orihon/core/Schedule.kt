package com.orihon.core

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

object CoreSchedule {
    fun nextMinute(now: Instant): Instant = now.truncatedTo(ChronoUnit.MINUTES).plus(1, ChronoUnit.MINUTES)

    /** Calendar midnight, rather than a fixed 24-hour delay, handles DST and zone changes. */
    fun nextMidnight(now: ZonedDateTime): ZonedDateTime = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)

    /** Gaps move forward to a valid local time; overlaps choose the earlier occurrence. */
    fun nextReminder(now: ZonedDateTime, localTime: LocalTime): ZonedDateTime {
        val time = localTime.withSecond(0).withNano(0)
        val today = now.toLocalDate().atTime(time).atZone(now.zone)
        return if (today.isAfter(now)) today else now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
    }
}

/** Persist this date only after posting succeeds. Moving the clock back cannot resend a page. */
data class ReminderLedger(val lastSentDate: LocalDate? = null) {
    fun canSend(today: LocalDate): Boolean = lastSentDate == null || today.isAfter(lastSentDate)
    fun record(today: LocalDate): ReminderLedger = if (canSend(today)) copy(lastSentDate = today) else this
}
