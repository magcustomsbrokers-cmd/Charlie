package com.creatordesk.app

import com.creatordesk.app.data.Progress
import com.creatordesk.app.data.ScheduledPost
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

class ProgressTest {
    private val monday = DayOfWeek.MONDAY
    private val today = LocalDate.of(2026, 12, 9) // a Wednesday

    @Test
    fun weekStartUsesFirstDayOfWeek() {
        assertEquals(LocalDate.of(2026, 12, 7), Progress.weekStart(today, monday))
        assertEquals(LocalDate.of(2026, 12, 6), Progress.weekStart(today, DayOfWeek.SUNDAY))
    }

    @Test
    fun streakCountsConsecutiveWeeksIncludingThisWeek() {
        val dates = listOf(today, today.minusWeeks(1), today.minusWeeks(2), today.minusWeeks(4))
        assertEquals(3, Progress.weeklyStreak(dates, today, monday))
    }

    @Test
    fun streakStaysAliveWhenThisWeekHasNoPostYet() {
        val dates = listOf(today.minusWeeks(1), today.minusWeeks(2))
        assertEquals(2, Progress.weeklyStreak(dates, today, monday))
    }

    @Test
    fun streakIsZeroAfterAMissedWeek() {
        val dates = listOf(today.minusWeeks(2))
        assertEquals(0, Progress.weeklyStreak(dates, today, monday))
    }

    @Test
    fun countInWeekOnlyCountsThatWeek() {
        val start = Progress.weekStart(today, monday)
        val dates = listOf(start, start.plusDays(6), start.plusDays(7), start.minusDays(1))
        assertEquals(2, Progress.countInWeek(dates, start))
    }

    @Test
    fun latePostCountsForItsScheduledDay() {
        val scheduled = LocalDateTime.of(2026, 12, 1, 18, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val markedLate = LocalDateTime.of(2026, 12, 9, 9, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val post = ScheduledPost(title = "x", scheduledAt = scheduled, posted = true, postedAt = markedLate)
        assertEquals(LocalDate.of(2026, 12, 1), Progress.publishedDate(post, ZoneOffset.UTC))
    }
}
