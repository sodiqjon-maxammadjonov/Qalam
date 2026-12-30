package com.mukhammadsodikh.uz.qalam.domain.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

fun now() = System.currentTimeMillis()

// Match the minute shown by the picker, even when it opens halfway through a minute.
internal fun defaultReminder(at: Long): Long = Math.floorDiv(at, 60_000L) * 60_000L + 3_600_000L

fun Long.local() = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDateTime()

fun LocalDateTime.millis() = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun LocalDate.millis() = atStartOfDay().millis()

data class Span(val start: Long, val end: Long) {
    val days
        get() = end.local().toLocalDate().toEpochDay() - start.local().toLocalDate().toEpochDay()
}

fun span(unit: String, date: LocalDate, sunday: Boolean = false): Span {
    val start =
        when (unit) {
            "week" ->
                date.with(
                    TemporalAdjusters.previousOrSame(
                        if (sunday) DayOfWeek.SUNDAY else DayOfWeek.MONDAY
                    )
                )
            "month" -> date.withDayOfMonth(1)
            "year" -> date.withDayOfYear(1)
            else -> date
        }
    return Span(start.millis(), start.shift(unit, 1).millis())
}

fun LocalDate.shift(period: String, n: Long) =
    when (period) {
        "week" -> plusWeeks(n)
        "month" -> plusMonths(n)
        "year" -> plusYears(n)
        else -> plusDays(n)
    }
