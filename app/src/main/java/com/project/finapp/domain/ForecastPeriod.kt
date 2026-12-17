package com.project.finapp.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

data class DateRange(val start: LocalDate, val end: LocalDate)

enum class ForecastPeriod(val key: String, val label: String) {
    DAYS_7("7", "Next 7 days"),
    DAYS_30("30", "Next 30 days"),
    DAYS_60("60", "Next 60 days"),
    DAYS_90("90", "Next 90 days"),
    WEEK("WEEK", "Next week"),
    MONTH("MONTH", "Next month");

    fun range(today: LocalDate): DateRange = when (this) {
        DAYS_7 -> DateRange(today.plusDays(1), today.plusDays(7))
        DAYS_30 -> DateRange(today.plusDays(1), today.plusDays(30))
        DAYS_60 -> DateRange(today.plusDays(1), today.plusDays(60))
        DAYS_90 -> DateRange(today.plusDays(1), today.plusDays(90))
        WEEK -> {
            val monday = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
            DateRange(monday, monday.plusDays(6))
        }
        MONTH -> {
            val first = today.withDayOfMonth(1).plusMonths(1)
            DateRange(first, first.plusMonths(1).minusDays(1))
        }
    }

    // Heading shown on the card, e.g. "January 2027" or "Week of 21 Dec 2026"
    fun title(range: DateRange): String = when (this) {
        WEEK -> "Week of " + range.start.format(DateTimeFormatter.ofPattern("d MMM yyyy"))
        MONTH -> range.start.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
        else -> label
    }

    companion object {
        fun fromKey(key: String?): ForecastPeriod = entries.firstOrNull { it.key == key } ?: DAYS_30
    }
}