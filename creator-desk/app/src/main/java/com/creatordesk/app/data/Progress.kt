package com.creatordesk.app.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** Pure helpers for progress tracking, kept free of Android types so they are unit tested. */
object Progress {
    fun weekStart(date: LocalDate, firstDay: DayOfWeek): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(firstDay))

    /**
     * The day a post counts as published: the earlier of its scheduled time and when it was
     * marked as posted, so marking last week's post late still credits last week.
     */
    fun publishedDate(post: ScheduledPost, zone: ZoneId): LocalDate {
        val millis = minOf(post.scheduledAt, post.postedAt ?: post.scheduledAt)
        return Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    }

    fun countInWeek(dates: Collection<LocalDate>, weekStart: LocalDate): Int {
        val end = weekStart.plusWeeks(1)
        return dates.count { !it.isBefore(weekStart) && it.isBefore(end) }
    }

    /**
     * Consecutive weeks with at least one published post. The current week does not break the
     * streak until it is over, so a streak that ended last week is still alive.
     */
    fun weeklyStreak(publishedDates: Collection<LocalDate>, today: LocalDate, firstDay: DayOfWeek): Int {
        val weeks = publishedDates.map { weekStart(it, firstDay) }.toSet()
        var cursor = weekStart(today, firstDay)
        if (cursor !in weeks) cursor = cursor.minusWeeks(1)
        var streak = 0
        while (cursor in weeks) {
            streak++
            cursor = cursor.minusWeeks(1)
        }
        return streak
    }
}
