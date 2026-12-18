package com.project.finapp.domain

import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import java.time.LocalDate

// Scheduled entries look this far ahead
const val SCHEDULE_MONTHS = 12L

// One row per saved entry, showing its next date.
// A recurring entry appears once, with its next occurrence and repeat rule.
// A one-time entry appears once, if its date falls inside the window.
fun scheduledUpcoming(
    txs: List<Transaction>,
    types: List<TransactionType>,
    today: LocalDate = LocalDate.now()
): List<UpcomingItem> {
    val directions = types.associate { it.id to it.direction }
    val end = today.plusMonths(SCHEDULE_MONTHS)
    return txs.mapNotNull { t ->
        val direction = directions[t.type] ?: return@mapNotNull null
        val next = occurrenceDates(t, today.plusDays(1), end).firstOrNull()
            ?: return@mapNotNull null
        UpcomingItem(
            title = t.category,
            amount = t.amount,
            date = next,
            typeId = t.type,
            direction = direction,
            sourceId = t.id,
            frequency = t.frequency
        )
    }.sortedBy { it.date }
}