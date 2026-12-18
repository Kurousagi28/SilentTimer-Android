package com.proyek.silenttimer.domain

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class DurationCalculatorTest {

    private val jakartaZone: ZoneId = ZoneId.of("Asia/Jakarta")

    @Test
    fun computeTargetEndTimeMillis_addsPresetDuration() {
        val now = 1_700_000_000_000L
        val fifteenMin = 15 * 60_000L
        assertEquals(now + fifteenMin, DurationCalculator.computeTargetEndTimeMillis(now, fifteenMin))
    }

    @Test
    fun computeEndTimeForClockTime_sameDayWhenTargetIsLater() {
        val now = ZonedDateTime.of(2026, 12, 18, 10, 15, 0, 0, jakartaZone)
        val result = DurationCalculator.computeEndTimeForClockTime(now, 12, 30)
        val expected = ZonedDateTime.of(2026, 12, 18, 12, 30, 0, 0, jakartaZone)
            .toInstant()
            .toEpochMilli()
        assertEquals(expected, result)
    }

    @Test
    fun computeEndTimeForClockTime_rollsToNextDayWhenTargetAlreadyPassed() {
        val now = ZonedDateTime.of(2026, 12, 18, 22, 15, 0, 0, jakartaZone)
        val result = DurationCalculator.computeEndTimeForClockTime(now, 6, 0)
        val expected = ZonedDateTime.of(2026, 12, 19, 6, 0, 0, 0, jakartaZone)
            .toInstant()
            .toEpochMilli()
        assertEquals(expected, result)
    }

    @Test
    fun extendEndTimeMillis_addsExtraMinutesFromCurrentEnd() {
        val now = 1_000_000L
        val currentEnd = 1_500_000L
        val extra = 15 * 60_000L
        assertEquals(
            currentEnd + extra,
            DurationCalculator.extendEndTimeMillis(currentEnd, now, extra),
        )
    }

    @Test
    fun formatCountdown_formatsSubHourAndMultiHourCleanly() {
        assertEquals("00:00", DurationCalculator.formatCountdown(0L))
        assertEquals("15:00", DurationCalculator.formatCountdown(15 * 60_000L))
        assertEquals("00:01", DurationCalculator.formatCountdown(250L))
        assertEquals("01:05:09", DurationCalculator.formatCountdown((3600 + 300 + 9) * 1000L))
    }

    @Test
    fun progressFraction_clampsWithinZeroAndOne() {
        assertEquals(0.5f, DurationCalculator.progressFraction(30_000L, 60_000L), 0.001f)
        assertEquals(1.0f, DurationCalculator.progressFraction(90_000L, 60_000L), 0.001f)
        assertEquals(0.0f, DurationCalculator.progressFraction(0L, 60_000L), 0.001f)
        assertEquals(0.0f, DurationCalculator.progressFraction(10_000L, 0L), 0.001f)
    }

    @Test
    fun formatClockTime_formats24HourTime() {
        val instant = ZonedDateTime.of(2026, 12, 18, 14, 5, 0, 0, jakartaZone)
            .toInstant()
            .toEpochMilli()
        assertEquals("14:05", DurationCalculator.formatClockTime(instant, jakartaZone))
    }
}
