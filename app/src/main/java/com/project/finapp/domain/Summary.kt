package com.project.finapp.domain

import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TxType
import java.time.LocalDate

data class Summary(val income: Double, val expenses: Double, val saved: Double, val invested: Double) {
    val available get() = income - expenses - saved - invested
}

// Counts everything that has already happened, up to and including today.
// One-time entries count once on their date.
// Recurring entries count every occurrence from their start date through today.
fun summarize(txs: List<Transaction>): Summary {
    val today = LocalDate.now()
    val happened = txs.flatMap { t ->
        val start = t.date.toLocalDate()
        if (t.frequency == Frequency.NONE) {
            if (start.isAfter(today)) emptyList() else listOf(t.type to t.amount)
        } else {
            val occurrences = mutableListOf<Pair<TxType, Double>>()
            var d = start
            while (!d.isAfter(today)) {
                occurrences += t.type to t.amount
                d = d.step(t.frequency)
            }
            occurrences
        }
    }
    fun sum(type: TxType) = happened.filter { it.first == type }.sumOf { it.second }
    return Summary(sum(TxType.INCOME), sum(TxType.EXPENSE), sum(TxType.SAVING), sum(TxType.INVESTMENT))
}