package com.project.finapp.domain

import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.Transaction
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

fun Long.toLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

fun LocalDate.toStartOfDayMillis(): Long =
    atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun LocalDate.step(f: Frequency): LocalDate = when (f) {
    Frequency.WEEKLY -> plusWeeks(1)
    Frequency.MONTHLY -> plusMonths(1)
    Frequency.YEARLY -> plusYears(1)
    Frequency.NONE -> this
}

// How many times this entry has happened on or before today
fun occurrencesThrough(t: Transaction, today: LocalDate): Int {
    val start = t.date.toLocalDate()
    if (t.frequency == Frequency.NONE) return if (start.isAfter(today)) 0 else 1
    var count = 0
    var d = start
    while (!d.isAfter(today)) {
        count++
        d = d.step(t.frequency)
    }
    return count
}