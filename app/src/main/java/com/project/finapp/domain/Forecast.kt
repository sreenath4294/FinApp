package com.project.finapp.domain

import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TxType
import java.time.LocalDate

data class UpcomingItem(val title: String, val amount: Double, val date: LocalDate, val type: TxType)

data class Forecast(
    val horizonDays: Long,
    val upcoming: List<UpcomingItem>,
    val expectedIncome: Double,
    val committedOutflows: Double,
    val projectedVariableSpend: Double,
    val projectedBalance: Double
)

fun forecast(txs: List<Transaction>, days: Long = 30, available: Double = summarize(txs).available): Forecast {
    val today = LocalDate.now()
    val end = today.plusDays(days)

    // 1. Upcoming occurrences: strictly after today, up to the end of the window
    val upcoming = txs.flatMap { t ->
        val items = mutableListOf<UpcomingItem>()
        if (t.frequency == Frequency.NONE) {
            val d = t.date.toLocalDate()
            if (d.isAfter(today) && !d.isAfter(end)) {
                items += UpcomingItem(t.category, t.amount, d, t.type)
            }
        } else {
            var d = (t.nextDue ?: t.date).toLocalDate()
            while (!d.isAfter(today)) d = d.step(t.frequency)
            while (!d.isAfter(end)) {
                items += UpcomingItem(t.category, t.amount, d, t.type)
                d = d.step(t.frequency)
            }
        }
        items
    }.sortedBy { it.date }

    // 2. Scheduled money in and money committed out
    val expectedIncome = upcoming.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val committed = upcoming.filter { it.type != TxType.INCOME }.sumOf { it.amount }

    // 3. Everyday spending: average daily one-time expense over the last 90 days (past only)
    val lookback = today.minusDays(90)
    val recentVariable = txs.filter { t ->
        val d = t.date.toLocalDate()
        t.frequency == Frequency.NONE &&
                t.type == TxType.EXPENSE &&
                !d.isBefore(lookback) &&
                !d.isAfter(today)
    }
    val projectedVariable = recentVariable.sumOf { it.amount } / 90.0 * days

    val projectedBalance = available + expectedIncome - committed - projectedVariable

    return Forecast(days, upcoming, expectedIncome, committed, projectedVariable, projectedBalance)
}