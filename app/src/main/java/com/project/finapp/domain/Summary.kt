package com.project.finapp.domain

import com.project.finapp.data.model.BankAccount
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import java.time.LocalDate

data class Summary(
    val totalsByType: Map<String, Double>,
    // All accounts and cash, plus entries not linked to any account
    val available: Double,
    val accountBalances: Map<String, Double>,
    // Net of entries with neither an account nor a card
    val unassigned: Double
)

// Card bill payments are transfers, so they're left out of the totals.
// Card expenses don't change the available balance; they show as card dues until paid.
fun summarize(
    txs: List<Transaction>,
    types: List<TransactionType>,
    accounts: List<BankAccount>
): Summary {
    val today = LocalDate.now()
    val directions = types
        .filter { it.id != TransactionType.CARD_PAYMENT }
        .associate { it.id to it.direction }
    val totals = mutableMapOf<String, Double>()
    var unassigned = 0.0

    for (t in txs) {
        if (t.balanceExcluded) continue
        val direction = directions[t.type] ?: continue
        val count = occurrenceDates(t, t.date.toLocalDate(), today).size
        if (count == 0) continue
        val amount = t.amount * count
        totals[t.type] = (totals[t.type] ?: 0.0) + amount
        if (t.accountId == null && t.cardId == null) {
            unassigned += if (direction == Direction.IN) amount else -amount
        }
    }

    val balances = accounts.associate { it.id to it.currentBalance(txs, types, today) }
    return Summary(totals, balances.values.sum() + unassigned, balances, unassigned)
}