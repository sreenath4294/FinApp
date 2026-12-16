package com.project.finapp.domain

import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TxType

data class Summary(
    val income: Double,
    val expenses: Double,
    val saved: Double,
    val invested: Double
) {
    val available get() = income - expenses - saved - invested
}

fun summarize(txs: List<Transaction>): Summary {
    val actual = txs.filter { it.frequency == Frequency.NONE }
    fun sum(t: TxType) = actual.filter { it.type == t }.sumOf { it.amount }
    return Summary(
        sum(TxType.INCOME),
        sum(TxType.EXPENSE),
        sum(TxType.SAVING),
        sum(TxType.INVESTMENT)
    )
}