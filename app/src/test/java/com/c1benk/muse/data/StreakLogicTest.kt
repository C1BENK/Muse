package com.c1benk.muse.data

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * The pure arithmetic behind the streak, away from any preferences file or
 * system clock: every day, instant, and zone is fixed by the test, so the
 * answers are the same whenever and wherever it runs.
 */
class StreakLogicTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private val today = LocalDate.of(2026, 12, 7)
    private val yesterday = today.minusDays(1)

    /** [day] at [hour]:[minute] in the test zone, as an instant. */
    private fun at(day: LocalDate, hour: Int, minute: Int = 0): Instant =
        day.atTime(hour, minute).atZone(zone).toInstant()

    @Test fun noDaysMeansNoStreakAnywhere() {
        assertEquals(0, StreakLogic.runLength(emptyList(), today))
        assertEquals(0, StreakLogic.best(emptyList()))
        assertEquals(0, StreakLogic.daysLeft(at(today, 12), null, zone))
    }
    @Test fun listeningTodayAloneIsAStreakOfOne() {
        assertEquals(1, StreakLogic.runLength(listOf(today), today))
        assertEquals(1, StreakLogic.best(listOf(today)))
    }
    @Test fun fiveDaysInARowCountAsFive() {
        val days = (0..4L).map { today.minusDays(it) }
        assertEquals(5, StreakLogic.runLength(days, today))
        assertEquals(5, StreakLogic.best(days))
    }
    @Test fun notListeningYetTodayKeepsTheRunAliveThroughYesterday() {
        val days = listOf(yesterday, yesterday.minusDays(1), yesterday.minusDays(2))
        assertEquals(3, StreakLogic.runLength(days, today))
        assertTrue(StreakLogic.daysLeft(at(today, 12), yesterday, zone) > 0)
    }
    @Test fun aGapOfMoreThanOneDayEndsTheStreak() {
        assertEquals(0, StreakLogic.runLength(listOf(today.minusDays(2), today.minusDays(3)), today))
        assertEquals(0, StreakLogic.daysLeft(at(today, 12), today.minusDays(2), zone))
        assertEquals(0, StreakLogic.daysLeft(at(today, 12), today.minusDays(3), zone))
    }
    @Test fun bestRemembersARunThatCurrentHasAlreadyLeft() {
        // Three days, a missed day, then two more ending today.
        val days = listOf(today, yesterday, today.minusDays(3), today.minusDays(4), today.minusDays(5))
        assertEquals(2, StreakLogic.runLength(days, today))
        assertEquals(3, StreakLogic.best(days))
        assertTrue(StreakLogic.best(days) > StreakLogic.runLength(days, today))
    }
    @Test fun repeatedDaysDoNotCountTwice() {
        assertEquals(2, StreakLogic.runLength(listOf(today, today, yesterday), today))
        assertEquals(1, StreakLogic.runLength(listOf(today, today), today))
        assertEquals(1, StreakLogic.best(listOf(today, today)))
    }
    @Test fun aSkippedDayStopsTheRunRatherThanBridgingIt() {
        assertEquals(1, StreakLogic.runLength(listOf(today, today.minusDays(3)), today))
        assertEquals(2, StreakLogic.runLength(listOf(today, yesterday, today.minusDays(3), today.minusDays(4)), today))
        assertEquals(1, StreakLogic.best(listOf(today, today.minusDays(2), today.minusDays(4))))
    }
    @Test fun eventsAroundMidnightFallOnDifferentDaysInTheSameZone() {
        val lateNight = at(LocalDate.of(2026, 12, 6), 23, 50)
        val earlyMorning = at(LocalDate.of(2026, 12, 7), 0, 10)
        assertNotEquals(StreakLogic.dayOf(lateNight, zone), StreakLogic.dayOf(earlyMorning, zone))
        // Both fall on the same UTC day: the listener's zone draws the line.
        assertEquals(StreakLogic.dayOf(lateNight, ZoneId.of("UTC")), StreakLogic.dayOf(earlyMorning, ZoneId.of("UTC")))
        val days = listOf(StreakLogic.dayOf(earlyMorning, zone), StreakLogic.dayOf(lateNight, zone))
        assertEquals(2, StreakLogic.runLength(days, today))
    }
    @Test fun yesterdayAtEightInTheEveningStillLeavesTimeButThreeDaysAgoLeavesNone() {
        assertTrue(StreakLogic.daysLeft(at(today, 20), today, zone) >= 1)
        assertTrue(StreakLogic.daysLeft(at(today, 20), yesterday, zone) >= 1)
        assertEquals(0, StreakLogic.daysLeft(at(today, 20), today.minusDays(3), zone))
    }
}
