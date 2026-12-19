package com.project.finapp.domain

import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import java.time.LocalDate

data class Summary(
    val totalsByType: Map<String, Double>,
    val available: Double
)

// Card bill payments are transfers from an account to a card, so they're left out of
// the totals and the available balance. Their effect shows up in account balances and card dues.
fun summarize(txs: List<Transaction>, types: List<TransactionType>): Summary {
    val today = LocalDate.now()
    val directions = types
        .filter { it.id != TransactionType.CARD_PAYMENT }
        .associate { it.id to it.direction }
    val totals = mutableMapOf<String, Double>()
    var available = 0.0

    for (t in txs) {
        if (t.balanceExcluded) continue
        val direction = directions[t.type] ?: continue
        val count = occurrenceDates(t, t.date.toLocalDate(), today).size
        if (count == 0) continue
        val amount = t.amount * count
        totals[t.type] = (totals[t.type] ?: 0.0) + amount
        available += if (direction == Direction.IN) amount else -amount
    }
    return Summary(totals, available)
}