package com.project.finapp.domain

import com.project.finapp.data.model.Frequency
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