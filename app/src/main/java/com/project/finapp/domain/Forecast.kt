package com.project.finapp.domain

import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import java.time.LocalDate

data class UpcomingItem(
    val title: String,
    val amount: Double,
    val date: LocalDate,
    val typeId: String,
    val direction: Direction
)

data class Forecast(
    val horizonDays: Int,
    val upcoming: List<UpcomingItem>,
    val expectedIncome: Double,
    val committedOutflows: Double,
    val projectedVariableSpend: Double,
    val projectedBalance: Double
)

fun forecast(
    txs: List<Transaction>,
    types: List<TransactionType>,
    days: Int,
    available: Double
): Forecast {
    val today = LocalDate.now()
    val end = today.plusDays(days.toLong())
    val directions = types.associate { it.id to it.direction }

    // 1. Upcoming occurrences: strictly after today, within the window
    val upcoming = txs.flatMap { t ->
        val direction = directions[t.type] ?: return@flatMap emptyList<UpcomingItem>()
        val items = mutableListOf<UpcomingItem>()
        if (t.frequency == Frequency.NONE) {
            val d = t.date.toLocalDate()
            if (d.isAfter(today) && !d.isAfter(end)) {
                items += UpcomingItem(t.category, t.amount, d, t.type, direction)
            }
        } else {
            var d = (t.nextDue ?: t.date).toLocalDate()
            while (!d.isAfter(today)) d = d.step(t.frequency)
            while (!d.isAfter(end)) {
                items += UpcomingItem(t.category, t.amount, d, t.type, direction)
                d = d.step(t.frequency)
            }
        }
        items
    }.sortedBy { it.date }

    // 2. Scheduled money in and out
    val expectedIncome = upcoming.filter { it.direction == Direction.IN }.sumOf { it.amount }
    val committed = upcoming.filter { it.direction == Direction.OUT }.sumOf { it.amount }

    // 3. Everyday spending: one-time EXPENSE entries from the last 90 days
    val lookback = today.minusDays(90)
    val recentVariable = txs.filter { t ->
        val d = t.date.toLocalDate()
        t.type == TransactionType.EXPENSE &&
                t.frequency == Frequency.NONE &&
                !d.isBefore(lookback) &&
                !d.isAfter(today)
    }
    val projectedVariable = recentVariable.sumOf { it.amount } / 90.0 * days

    val projectedBalance = available + expectedIncome - committed - projectedVariable

    return Forecast(days, upcoming, expectedIncome, committed, projectedVariable, projectedBalance)
}