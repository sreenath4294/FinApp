package com.project.finapp.domain

import com.project.finapp.data.model.CreditCard
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth

// A day of the month, clamped to the month's length (31 becomes 28 in February)
fun dayInMonth(m: YearMonth, day: Int): LocalDate = m.atDay(day.coerceIn(1, m.lengthOfMonth()))

// Latest statement date on or before today
fun CreditCard.lastStatement(today: LocalDate = LocalDate.now()): LocalDate {
    val thisMonth = dayInMonth(YearMonth.from(today), statementDay)
    return if (thisMonth.isAfter(today)) {
        dayInMonth(YearMonth.from(today).minusMonths(1), statementDay)
    } else {
        thisMonth
    }
}

// Next statement date after today
fun CreditCard.nextStatement(today: LocalDate = LocalDate.now()): LocalDate =
    dayInMonth(YearMonth.from(lastStatement(today)).plusMonths(1), statementDay)

// Payment due date for the bill generated on a statement: due day in the following month
fun CreditCard.dueFor(statement: LocalDate): LocalDate =
    dayInMonth(YearMonth.from(statement).plusMonths(1), dueDay)

// The next payment due date that hasn't passed yet
fun CreditCard.nextDueDate(today: LocalDate = LocalDate.now()): LocalDate {
    val current = dueFor(lastStatement(today))
    return if (!current.isBefore(today)) current else dueFor(nextStatement(today))
}

private fun CreditCard.spentBetween(txs: List<Transaction>, from: LocalDate, to: LocalDate): Double {
    if (from.isAfter(to)) return 0.0
    val mine = txs.filter { it.cardId == id && it.type == TransactionType.EXPENSE }
    return occurrencesBetween(mine, from, to).sumOf { it.source.amount }
}

data class CardSummary(
    val outstanding: Double,
    val available: Double,
    val utilization: Float,
    val spentThisCycle: Double,
    val nextStatement: LocalDate,
    val nextDue: LocalDate
)

fun CreditCard.cardSummary(txs: List<Transaction>, today: LocalDate = LocalDate.now()): CardSummary {
    val asOf = LocalDate.ofEpochDay(outstandingAsOfEpochDay)
    val outstandingNow = (outstandingAmount + spentBetween(txs, asOf.plusDays(1), today))
        .coerceAtLeast(0.0)
    val cycleSpent = spentBetween(txs, lastStatement(today).plusDays(1), today)
    val utilization = if (creditLimit > 0) {
        (outstandingNow / creditLimit).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    return CardSummary(
        outstanding = outstandingNow,
        available = creditLimit - outstandingNow,
        utilization = utilization,
        spentThisCycle = cycleSpent,
        nextStatement = nextStatement(today),
        nextDue = nextDueDate(today)
    )
}