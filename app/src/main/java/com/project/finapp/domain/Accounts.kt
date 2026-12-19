package com.project.finapp.domain

import com.project.finapp.data.model.BankAccount
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import java.time.LocalDate

// Opening balance plus money in minus money out tagged to this account, counted after the opening date.
// Card bill payments are tagged to the account they're paid from, so they reduce it.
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
        val count = occurrenceDates(t, asOf.plusDays(1), today).size
        if (count == 0) continue
        val amount = t.amount * count
        balance += if (direction == Direction.IN) amount else -amount
    }
    return balance
}