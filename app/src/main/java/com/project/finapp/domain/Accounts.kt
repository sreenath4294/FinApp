package com.project.finapp.domain

import com.project.finapp.data.model.BankAccount
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import java.time.LocalDate

// Opening balance plus money in minus money out linked to this account.
// Entries dated on or after the as-of date are counted, up to today.
fun BankAccount.currentBalance(
    txs: List<Transaction>,
    types: List<TransactionType>,
    today: LocalDate = LocalDate.now()
): Double {
    val asOf = LocalDate.ofEpochDay(openingAsOfEpochDay)
    val directions = types.associate { it.id to it.direction }
    var balance = openingBalance
    for (t in txs) {
        if (t.accountId != id || t.balanceExcluded) continue
        val direction = directions[t.type] ?: continue
        val count = occurrenceDates(t, asOf, today).size
        if (count == 0) continue
        val amount = t.amount * count
        balance += if (direction == Direction.IN) amount else -amount
    }
    return balance
}

// Linked entries dated before the balance date. They're treated as already included
// in the opening balance, so they don't change the balance.
fun BankAccount.entriesBeforeAsOf(txs: List<Transaction>): List<Transaction> {
    val asOf = LocalDate.ofEpochDay(openingAsOfEpochDay)
    return txs.filter {
        it.accountId == id && !it.balanceExcluded && it.date.toLocalDate().isBefore(asOf)
    }
}