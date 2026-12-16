package com.project.finapp.domain

import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TxType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class UpcomingItem(
    val title: String,
    val amount: Double,
    val date: LocalDate,
    val type: TxType
)

data class Forecast(
    val horizonDays: Long,
    val upcoming: List<UpcomingItem>,
    val expectedIncome: Double,
    val committedOutflows: Double,
    val projectedVariableSpend: Double,
    val projectedBalance: Double
)

private fun Long.toDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

private fun LocalDate.step(f: Frequency): LocalDate = when (f) {
    Frequency.WEEKLY -> plusWeeks(1)
    Frequency.MONTHLY -> plusMonths(1)
    Frequency.YEARLY -> plusYears(1)
    Frequency.NONE -> this
}

fun forecast(
    txs: List<Transaction>,
    days: Long = 30,
    available: Double = summarize(txs).available
): Forecast {
    val today = LocalDate.now()
    val end = today.plusDays(days)

    // 1. Expand scheduled items into dated occurrences
    val upcoming = txs.filter { it.frequency != Frequency.NONE }.flatMap { t ->
        val items = mutableListOf<UpcomingItem>()
        var d = (t.nextDue ?: t.date).toDate()
        while (d.isBefore(today)) d = d.step(t.frequency)
        while (!d.isAfter(end)) {
            items += UpcomingItem(t.category, t.amount, d, t.type)
            d = d.step(t.frequency)
        }
        items
    }.sortedBy { it.date }

    // 2. Scheduled money in and money committed out
    val expectedIncome = upcoming.filter { it.type == TxType.INCOME }.sumOf { it.amount }
    val committed = upcoming.filter { it.type != TxType.INCOME }.sumOf { it.amount }

    // 3. Everyday spending: average daily non-scheduled expense over the last 90 days
    val lookback = today.minusDays(90)
    val recentVariable = txs.filter {
        it.frequency == Frequency.NONE &&
                it.type == TxType.EXPENSE &&
                !it.date.toDate().isBefore(lookback)
    }
    val projectedVariable = recentVariable.sumOf { it.amount } / 90.0 * days

    val projectedBalance = available + expectedIncome - committed - projectedVariable

    return Forecast(days, upcoming, expectedIncome, committed, projectedVariable, projectedBalance)
}