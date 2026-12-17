package com.project.finapp.domain

import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import java.time.LocalDate

data class Summary(
    val totalsByType: Map<String, Double>,
    val available: Double
)

// Counts every occurrence that has happened up to and including today.
// Money in adds to the balance; money out subtracts from it.
fun summarize(txs: List<Transaction>, types: List<TransactionType>): Summary {
    val today = LocalDate.now()
    val directions = types.associate { it.id to it.direction }
    val totals = mutableMapOf<String, Double>()
    var available = 0.0

    for (t in txs) {
        val direction = directions[t.type] ?: continue
        val count = occurrenceDates(t, t.date.toLocalDate(), today).size
        if (count == 0) continue
        val amount = t.amount * count
        totals[t.type] = (totals[t.type] ?: 0.0) + amount
        available += if (direction == Direction.IN) amount else -amount
    }
    return Summary(totals, available)
}