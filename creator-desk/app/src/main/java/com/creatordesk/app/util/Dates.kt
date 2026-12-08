package com.creatordesk.app.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.WeekFields
import java.util.Locale

fun Long.toLocalDateTime(): LocalDateTime =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDateTime()

fun Long.toLocalDate(): LocalDate = toLocalDateTime().toLocalDate()

fun LocalDateTime.toEpochMillis(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun firstDayOfWeek(): DayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek

fun LocalDate.friendly(today: LocalDate = LocalDate.now()): String = when (this) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    today.minusDays(1) -> "Yesterday"
    else -> format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
}

fun LocalDate.longLabel(): String =
    format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()))

fun LocalTime.friendly(): String = format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

fun Long.friendlyDateTime(): String {
    val dt = toLocalDateTime()
    return "${dt.toLocalDate().friendly()} · ${dt.toLocalTime().friendly()}"
}

fun Long.friendlyTime(): String = toLocalDateTime().toLocalTime().friendly()

fun YearMonth.label(): String = format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
