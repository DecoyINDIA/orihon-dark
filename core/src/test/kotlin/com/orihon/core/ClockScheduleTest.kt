package com.orihon.core

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class ClockTest {
    @Test fun `occlusion uses actual alpha not the bounding rectangle`() {
        val glyph = AlphaMask.opaqueRect(10, 10)
        val alpha = ByteArray(100).apply { repeat(25) { this[it] = 255.toByte() } }
        assertEquals(.25, glyph.occludedBy(AlphaMask(10, 10, alpha)), 0.000001)
        assertEquals(0.0, glyph.occludedBy(AlphaMask(10, 10, ByteArray(100))), 0.0)
    }

    @Test fun `partially transparent masks are weighted and spatial offsets respected`() {
        val glyph = AlphaMask.opaqueRect(2, 1, 10, 10)
        val subject = AlphaMask(1, 1, byteArrayOf(128.toByte()), 11, 10)
        assertEquals(128.0 / 510, glyph.occludedBy(subject), 0.000001)
        assertEquals(0.0, glyph.occludedBy(AlphaMask.opaqueRect(2, 1, 12, 10)), 0.0)
    }

    @Test fun `repositioned glyph preserves exact alpha weights and viewport bounds`() {
        val pixels = byteArrayOf(0, 64, 192.toByte(), 128.toByte())
        val glyph = AlphaMask(2, 2, pixels)
        val placed = glyph.withOrigin(-1, 2)
        pixels.fill(0)
        val subject = AlphaMask(1, 2, byteArrayOf(128.toByte(), 255.toByte()), 0, 2)
        assertEquals(384L, placed.alphaArea)
        assertEquals(64, placed.alphaAt(0, 2))
        assertEquals(40832.0 / (255 * 384), placed.occludedBy(subject), 0.0)
        assertTrue(glyph.fitsInside(2, 2))
        assertFalse(placed.fitsInside(2, 4))
    }

    @Test fun `overlapping one small digit cannot be hidden by average area of larger digits`() {
        val subject = AlphaMask.opaqueRect(10, 10, 0, 180)
        val result = DepthSolver.resolve(ClockSettings(), 1000, 1000, 1f, subject) { placement ->
            listOf(AlphaMask.opaqueRect(10, 10, 0, placement.topPx.toInt()), AlphaMask.opaqueRect(100, 100, 100, placement.topPx.toInt()))
        }
        assertEquals(DepthReason.NUDGED_UP, result.reason)
        assertTrue(result.maxOcclusion <= .25)
        assertEquals(172f, result.placement.topPx, 0f)
    }

    @Test fun `solver reduces size when nudging reaches the top limit`() {
        val subject = AlphaMask.opaqueRect(100, 1000)
        val result = DepthSolver.resolve(ClockSettings(), 1000, 1000, 1f, subject) { placement ->
            val x = if (placement.sizeScale > .75f) 0 else 150
            listOf(AlphaMask.opaqueRect(10, 10, x, placement.topPx.toInt()))
        }
        assertEquals(DepthReason.REDUCED_SIZE, result.reason)
        assertTrue(result.placement.sizeScale <= .75f)
        assertFalse(result.placement.inFront)
    }

    @Test fun `solver puts clock in front if all behind placements fail`() {
        val subject = AlphaMask.opaqueRect(1000, 1000)
        val result = DepthSolver.resolve(ClockSettings(), 1000, 1000, 1f, subject) { placement ->
            listOf(AlphaMask.opaqueRect(30, 30, 100, placement.topPx.toInt()))
        }
        assertEquals(DepthReason.FOREGROUND_FALLBACK, result.reason)
        assertTrue(result.placement.inFront)
        assertEquals(0.0, result.maxOcclusion, 0.0)
        assertEquals(.18f * 1000, result.placement.topPx, 0f)
        assertTrue(result.attempts < 40)
    }

    @Test fun `explicit foreground also shrinks to fit the viewport`() {
        val result = DepthSolver.resolve(ClockSettings(depth = ClockDepth.IN_FRONT), 100, 100, 1f,
            AlphaMask.opaqueRect(1, 1)) { placement ->
            listOf(AlphaMask.opaqueRect((150 * placement.sizeScale).toInt(), 20, 0, placement.topPx.toInt()))
        }
        assertTrue(result.placement.inFront)
        assertTrue(result.fitsViewport)
        assertEquals(DepthReason.REDUCED_SIZE, result.reason)
    }

    @Test fun `unrenderable glyph does not produce a false fit pass`() {
        val subject = AlphaMask.opaqueRect(1, 1)
        val result = DepthSolver.resolve(ClockSettings(), 100, 100, 1f, subject) {
            listOf(AlphaMask.opaqueRect(200, 200))
        }
        assertFalse(result.fitsViewport)
    }

    @Test fun `corrupt numeric preferences are clamped before graphics use`() {
        val settings = ClockSettings(sizeScale = Float.NaN, verticalFraction = 100f, occlusionBudget = -.5f).normalized()
        assertEquals(1f, settings.sizeScale, 0f)
        assertEquals(.45f, settings.verticalFraction, 0f)
        assertEquals(0f, settings.occlusionBudget, 0f)
    }

    @Test fun `Arabic digits and explicit Latin override format correctly`() {
        val now = LocalDateTime.of(2028, 2, 29, 15, 7)
        val arabic = ClockFormatter.format(now, ClockSettings(), Locale.forLanguageTag("ar-EG"))
        assertEquals("١٥", arabic.hours)
        assertEquals("٠٧", arabic.minutes)
        val latin = ClockFormatter.format(now, ClockSettings(latinDigits = true), Locale.forLanguageTag("ar-EG"))
        assertEquals("15:07", latin.inline)
    }

    @Test fun `twelve hour clock distinguishes midnight noon and system preference`() {
        val date = LocalDate.of(2028, 1, 1)
        val config = ClockSettings(hourFormat = HourFormat.H12)
        assertEquals("12", ClockFormatter.format(date.atStartOfDay(), config, Locale.UK).hours)
        assertEquals("am", ClockFormatter.format(date.atStartOfDay(), config, Locale.UK).period?.lowercase(Locale.UK))
        assertEquals("pm", ClockFormatter.format(date.atTime(12, 0), config, Locale.UK).period?.lowercase(Locale.UK))
        assertEquals("01", ClockFormatter.format(date.atTime(13, 0), ClockSettings(), Locale.UK, false).hours)
    }
}

class ScheduleTest {
    @Test fun `minute wake is aligned and always in the future`() {
        assertEquals(Instant.parse("2028-01-01T00:01:00Z"), CoreSchedule.nextMinute(Instant.parse("2028-01-01T00:00:00Z")))
        assertEquals(Instant.parse("2028-01-02T00:00:00Z"), CoreSchedule.nextMinute(Instant.parse("2028-01-01T23:59:59.999Z")))
    }

    @Test fun `midnight honors 23 and 25 hour days`() {
        val zone = ZoneId.of("America/New_York")
        val spring = LocalDate.of(2028, 3, 12).atStartOfDay(zone)
        val autumn = LocalDate.of(2028, 11, 5).atStartOfDay(zone)
        assertEquals(23, Duration.between(spring, CoreSchedule.nextMidnight(spring)).toHours())
        assertEquals(25, Duration.between(autumn, CoreSchedule.nextMidnight(autumn)).toHours())
        assertEquals(LocalTime.MIDNIGHT, CoreSchedule.nextMidnight(spring).toLocalTime())
    }

    @Test fun `reminder in DST gap moves to valid local time`() {
        val zone = ZoneId.of("America/New_York")
        val now = LocalDate.of(2028, 3, 12).atStartOfDay(zone)
        val reminder = CoreSchedule.nextReminder(now, LocalTime.of(2, 30))
        assertEquals(LocalTime.of(3, 30), reminder.toLocalTime())
        assertEquals(now.toLocalDate(), reminder.toLocalDate())
    }

    @Test fun `reminder in autumn overlap schedules once then tomorrow`() {
        val zone = ZoneId.of("America/New_York")
        val now = LocalDate.of(2028, 11, 5).atStartOfDay(zone)
        val first = CoreSchedule.nextReminder(now, LocalTime.of(1, 30))
        val after = CoreSchedule.nextReminder(first.plusMinutes(1), LocalTime.of(1, 30))
        assertEquals(now.toLocalDate().plusDays(1), after.toLocalDate())
    }

    @Test fun `skipped civil date does not result in a past midnight`() {
        val now = ZonedDateTime.of(2011, 12, 29, 12, 0, 0, 0, ZoneId.of("Pacific/Apia"))
        assertEquals(LocalDate.of(2011, 12, 31), CoreSchedule.nextMidnight(now).toLocalDate())
        assertTrue(CoreSchedule.nextMidnight(now).isAfter(now))
    }

    @Test fun `notification ledger suppresses duplicates and clock rollback`() {
        val today = LocalDate.of(2028, 1, 2)
        val recorded = ReminderLedger().record(today)
        assertFalse(recorded.canSend(today))
        assertFalse(recorded.canSend(today.minusDays(1)))
        assertTrue(recorded.canSend(today.plusDays(1)))
        assertEquals(recorded, recorded.record(today.minusDays(1)))
    }
}
