package com.project.finapp.domain

import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.Transaction
import java.time.LocalDate

// One dated happening of a transaction. A recurring entry produces one per repeat.
data class Occurrence(val source: Transaction, val date: LocalDate)

fun Transaction.skippedSet(): Set<Long> =
    skippedDates.split(",").mapNotNull { it.trim().toLongOrNull() }.toSet()

fun Transaction.withSkipped(date: LocalDate): Transaction =
    copy(skippedDates = (skippedSet() + date.toEpochDay()).joinToString(","))

// Every date an entry happens on within [from, to], skipping deleted single occurrences.
// Repeats are calculated from the start date (start + n months, etc.), so a monthly entry
// starting on the 31st stays on the last valid day of each month instead of drifting.
fun occurrenceDates(t: Transaction, from: LocalDate, to: LocalDate): List<LocalDate> {
    val start = t.date.toLocalDate()
    val result = mutableListOf<LocalDate>()

    if (t.frequency == Frequency.NONE) {
        if (!start.isBefore(from) && !start.isAfter(to)) result += start
        return result
    }

    val skipped = t.skippedSet()
    var n = 0L
    while (true) {
        val d = when (t.frequency) {
            Frequency.WEEKLY -> start.plusWeeks(n)
            Frequency.MONTHLY -> start.plusMonths(n)
            Frequency.YEARLY -> start.plusYears(n)
            Frequency.NONE -> start
        }
        if (d.isAfter(to)) break
        if (!d.isBefore(from) && d.toEpochDay() !in skipped) result += d
        n++
    }
    return result
}

fun occurrencesBetween(txs: List<Transaction>, from: LocalDate, to: LocalDate): List<Occurrence> =
    txs.flatMap { t -> occurrenceDates(t, from, to).map { Occurrence(t, it) } }

fun List<Transaction>.occurrenceFor(sourceId: Long, date: LocalDate): Occurrence? =
    firstOrNull { it.id == sourceId }?.let { Occurrence(it, date) }