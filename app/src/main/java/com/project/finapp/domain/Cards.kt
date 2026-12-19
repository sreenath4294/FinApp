package com.project.finapp.domain

import com.project.finapp.data.model.CreditCard
import com.project.finapp.data.model.Transaction
import com.project.finapp.data.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth

fun dayInMonth(m: YearMonth, day: Int): LocalDate = m.atDay(day.coerceIn(1, m.lengthOfMonth()))

fun CreditCard.lastStatement(today: LocalDate = LocalDate.now()): LocalDate {
    val thisMonth = dayInMonth(YearMonth.from(today), statementDay)
    return if (thisMonth.isAfter(today)) {
        dayInMonth(YearMonth.from(today).minusMonths(1), statementDay)
    } else {
        thisMonth
    }
}

fun CreditCard.nextStatement(today: LocalDate = LocalDate.now()): LocalDate =
    dayInMonth(YearMonth.from(lastStatement(today)).plusMonths(1), statementDay)

fun CreditCard.dueFor(statement: LocalDate): LocalDate =
    dayInMonth(YearMonth.from(statement).plusMonths(1), dueDay)

fun CreditCard.nextDueDate(today: LocalDate = LocalDate.now()): LocalDate {
    val current = dueFor(lastStatement(today))
    return if (!current.isBefore(today)) current else dueFor(nextStatement(today))
}

// Sum of this card's transactions of one type, from `from` through `to` (both inclusive)
private fun CreditCard.sumFor(
    txs: List<Transaction>,
    from: LocalDate,
    to: LocalDate,
    type: String
): Double {
    if (from.isAfter(to)) return 0.0
    val mine = txs.filter { it.cardId == id && it.type == type }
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

// Outstanding = balance entered + card spending − bill payments, counted from the
// as-of date (inclusive) up to today. Available = limit − outstanding.
fun CreditCard.cardSummary(txs: List<Transaction>, today: LocalDate = LocalDate.now()): CardSummary {
    val asOf = LocalDate.ofEpochDay(outstandingAsOfEpochDay)
    val spent = sumFor(txs, asOf, today, TransactionType.EXPENSE)
    val paid = sumFor(txs, asOf, today, TransactionType.CARD_PAYMENT)
    val outstandingNow = (outstandingAmount + spent - paid).coerceAtLeast(0.0)
    val cycleSpent = sumFor(txs, lastStatement(today).plusDays(1), today, TransactionType.EXPENSE)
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

// Total outstanding across all cards, a bill still to be paid
fun List<CreditCard>.totalOutstanding(txs: List<Transaction>, today: LocalDate = LocalDate.now()): Double =
    sumOf { it.cardSummary(txs, today).outstanding }